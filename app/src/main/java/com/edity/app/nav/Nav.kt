package com.edity.app.nav

import android.net.Uri
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import com.edity.app.core.Core
import com.edity.app.core.net.AppJson
import com.edity.app.core.session.Invite
import com.edity.app.core.session.Session
import com.edity.app.core.state.ScreenStore
import com.edity.app.design.Undo
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

/** one open screen. [id] is never used twice, so what a screen keeps can hang on it */
@Serializable
data class Entry(val id: Long, val route: Route, val tab: Tab, val depth: Int)

val LocalNav = staticCompositionLocalOf<Nav> { error("no Nav here") }

/** the chat a stack has beside its list of chats, in a [wide] window */
internal fun roomOf(stack: List<Entry>, wide: Boolean) = stack.getOrNull(1)?.takeIf { wide && stack[0].route == MarketRoute.Chats && it.route is MarketRoute.OrderRoom }

/** the screen of [stack] that fills the window, and what lies under it */
internal fun frontOf(stack: List<Entry>, wide: Boolean) = if (stack.size == 2 && roomOf(stack, wide) != null) stack[0] else stack.last()
internal fun behindOf(stack: List<Entry>, wide: Boolean) = if (frontOf(stack, wide) === stack[0]) null else frontOf(stack.dropLast(1), wide)

/**
 * Where the person is: one stack of screens per tab, and the tab in front. Screens get it from [LocalNav]:
 *
 *     val nav = LocalNav.current
 *     nav.open(MarketRoute.JobDetail(job.id))
 *     nav.back()
 *     nav.withAccount("บันทึกครีเอเตอร์ไว้ดูทีหลัง") { model.save() }
 *
 * It lives in a ViewModel and is saved as JSON, so it survives rotation and the system closing the app.
 */
@Stable
class Nav(saved: String? = null) {
    @Serializable
    private data class State(val tab: Tab, val stacks: Map<Tab, List<Entry>>, val next: Long)

    private var state by mutableStateOf(saved?.let { runCatching { AppJson.decodeFromString<State>(it) }.getOrNull() } ?: fresh(0))
    private val stores = HashMap<Long, ScreenStore>()

    /** what to do once somebody has signed in, while the sign-in is asked for or under way */
    internal class Ask(val why: String?, val then: () -> Unit)
    internal var asking: Ask? by mutableStateOf(null)
    private var waiting: Ask? = null
    /** whose screens these are */
    private var owner = Session.user?.id

    /** goes up when the tab that is already open is tapped: its first screen scrolls to the top */
    var homeTaps by mutableIntStateOf(0)
        private set
    internal var barHides by mutableIntStateOf(0)

    /** The window has room for the list of chats and a chat beside it. The shell sets it before anything is drawn */
    var wide by mutableStateOf(false)
        internal set

    val tab get() = state.tab
    private val stack get() = state.stacks.getValue(state.tab)
    /** the screen that was opened last */
    val top get() = stack.last()
    /** the screen that fills the window: [top], or the list of chats it stands beside */
    val front get() = frontOf(stack, wide)
    /** false for somebody who has no chats: the list then says so in the whole page, without a place for one beside it */
    var chatsToChoose by mutableStateOf(true)
    /** the chat beside the list of chats; null where there is no room for both, and while none is chosen */
    val room get() = roomOf(state.stacks.getValue(Tab.Chat), wide)
    /** what the back gesture uncovers; null when it leaves the app */
    val behind: Entry? get() = behindOf(stack, wide) ?: if (tab != Tab.Home) state.stacks.getValue(Tab.Home).last() else null

    /** Opens a screen on top of this one. The first screen of a tab opens in its tab. One that needs an account asks for it first */
    fun open(route: Route) {
        if (route is NeedsAccount && !Session.signedIn) return withAccount(null) { open(route) }
        val place = Tab.of(route) ?: return push(route)
        val stack = state.stacks.getValue(place)
        // a plain address goes back to the tab as it was left; one with settings starts it anew
        val root = if (route == place.root || stack.first().route == route) stack.first() else Entry(state.next, route, place, 0)
        state = state.copy(tab = place, stacks = state.stacks + (place to listOf(root)), next = state.next + 1)
    }

    /** opens a screen in place of this one: the next step of a flow nobody should go back into */
    fun replace(route: Route) {
        val stack = state.stacks.getValue(tab)
        if (stack.size == 1 || Tab.of(route) != null) return open(route)
        state = state.copy(stacks = state.stacks + (tab to stack.dropLast(1) + Entry(state.next, route, tab, stack.size - 1)), next = state.next + 1)
    }

    /** false when there is nothing to go back to */
    fun back(): Boolean {
        val stack = state.stacks.getValue(tab)
        state = when {
            stack.size > 1 -> state.copy(stacks = state.stacks + (tab to stack.dropLast(1)))
            tab != Tab.Home -> state.copy(tab = Tab.Home)
            else -> return false
        }
        return true
    }

    /** The back gesture. The list of chats and the chat beside it are one page: both are left, and both are there on return */
    internal fun leave() { if (front.depth == 0 && tab != Tab.Home) state = state.copy(tab = Tab.Home) else back() }

    /** back to the last open screen that fits, e.g. `nav.backTo { it is HubRoute.Videos }`; to the tab's first one if none does */
    fun backTo(fits: (Route) -> Boolean) {
        val stack = state.stacks.getValue(tab)
        val at = stack.indexOfLast { fits(it.route) }.coerceAtLeast(0)
        state = state.copy(stacks = state.stacks + (tab to stack.take(at + 1)))
    }

    /** a tap on the bar: goes to the tab as it was left; the tab that is open goes to its first screen */
    fun openTab(next: Tab) {
        if (next != tab) { state = state.copy(tab = next); return }
        if (front.depth == 0) homeTaps++ else backTo { false }
    }

    /** false when the address is not one of ours */
    fun openLink(link: Uri): Boolean {
        val route = routeOf(link) ?: return false
        if (route is StartRoute) {
            Invite.keep(link)
            if (Session.signedIn) Core.scope.launch { Invite.claim() } else open(route)
            return true
        }
        val needsSession = route is NeedsAccount || (route is MakeRoute.Studio && route.orderId != null)
        if (needsSession && !Session.signedIn) {
            withAccount { openLink(link) }
            return true
        }
        val place = Tab.of(route) ?: placeOf(route)
        if (tab != place) state = state.copy(tab = place)
        // Reapply explicit deep links even if the recipient changed tabs in the same screen.
        if (route is MakeRoute.Studio || route == MarketRoute.Chats) {
            state = state.copy(stacks = state.stacks + (place to listOf(Entry(state.next, route, place, 0))), next = state.next + 1)
        } else if (top.route != route) open(route)
        else if (route is MakeRoute.Templates || route == HubRoute.ReviewLinks || route is HubRoute.OrderVideos) replace(route)
        return true
    }

    /**
     * Runs [then] now for somebody who is signed in, else after they have signed in and come back to this screen.
     * [why] finishes the sheet's sentence. [then] may use `nav` and models made with `retain`, not `remember`ed state.
     */
    fun withAccount(why: String? = null, then: () -> Unit) {
        if (Session.signedIn) then() else asking = Ask(why, then)
    }

    /** the session ran out: the screen stays, and the sheet asks to sign in again */
    internal fun askAgain() {
        if (top.route !is StartRoute) asking = Ask(null) {}
    }

    /** from the sheet to the sign-in screens */
    internal fun goSignIn(first: StartRoute) {
        waiting = asking
        asking = null
        open(first)
    }

    /** the sign-in screens call this when there is a session: they close, and what was waiting goes on */
    fun signedIn() {
        val next = waiting
        waiting = null
        val me = Session.user?.id
        // somebody else's screens are not for this person
        if (owner != null && me != owner) reset() else {
            leaveStart()
            next?.then?.invoke()
        }
        owner = me
    }

    /** "ลองดูก่อน" */
    fun leaveStart() {
        state = state.copy(stacks = state.stacks.mapValues { (_, stack) -> stack.filter { it.route !is StartRoute } })
    }

    /**
     * Something was just taken away on the screen in front: offers it back for a moment, and sends [forGood] when the
     * time is up or the person goes elsewhere. After closing a screen call this last: `nav.back(); nav.offerUndo(…)`.
     */
    fun offerUndo(said: String, back: () -> Unit, forGood: suspend () -> Unit) = Undo.offer(said, top.id, back, forGood)

    /** the button "ออกจากระบบ" */
    fun signOut() {
        Session.signOut()
        owner = null
        reset()
    }

    /** every tab starts over */
    fun reset() {
        asking = null
        waiting = null
        state = fresh(state.next)
    }

    fun save(): String = AppJson.encodeToString(State.serializer(), state)

    internal fun storeOf(entry: Entry) = stores.getOrPut(entry.id) { ScreenStore() }

    /** closes what closed screens kept; returns their ids */
    internal fun sweep(): List<Long> {
        val open = state.stacks.values.flatten().mapTo(HashSet()) { it.id }
        val gone = stores.keys.filter { it !in open }
        gone.forEach { stores.remove(it)?.close() }
        return gone
    }

    internal fun close() = stores.values.forEach(ScreenStore::close)

    internal fun push(route: Route) {
        val open = state.stacks.getValue(tab)
        if (open.last().route == route) return // a double tap
        // another chat takes the place of the one beside the list
        val stack = if (route is MarketRoute.OrderRoom && open.size == 2 && roomOf(open, wide) != null) open.take(1) else open
        state = state.copy(stacks = state.stacks + (tab to stack + Entry(state.next, route, tab, stack.size)), next = state.next + 1)
    }

    private fun fresh(next: Long) = State(Tab.Home, Tab.entries.associateWith { listOf(Entry(next + it.ordinal, it.root, it, 0)) }, next + Tab.entries.size)
}
