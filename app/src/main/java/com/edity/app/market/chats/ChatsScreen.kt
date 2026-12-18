package com.edity.app.market.chats

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.edity.app.core.Waiting
import com.edity.app.core.format.dateTime
import com.edity.app.core.format.number
import com.edity.app.core.format.thDateNear
import com.edity.app.core.generated.Labels
import com.edity.app.core.generated.Order
import com.edity.app.core.generated.OrderCounts
import com.edity.app.core.session.Session
import com.edity.app.core.state.PagedList
import com.edity.app.core.state.retain
import com.edity.app.core.upload.text
import com.edity.app.design.Avatar
import com.edity.app.design.ChipRow
import com.edity.app.design.Corner
import com.edity.app.design.CountMark
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityCard
import com.edity.app.design.EmptyState
import com.edity.app.design.Hairline
import com.edity.app.design.HowMany
import com.edity.app.design.LinkButton
import com.edity.app.design.ListRow
import com.edity.app.design.NumberText
import com.edity.app.design.Page
import com.edity.app.design.Palette
import com.edity.app.design.SectionHead
import com.edity.app.design.SkeletonRows
import com.edity.app.design.Space
import com.edity.app.design.Tag
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.chosenRow
import com.edity.app.design.loaded
import com.edity.app.design.medium
import com.edity.app.design.moreRows
import com.edity.app.design.pressRow
import com.edity.app.design.semibold
import com.edity.app.market.KeepFresh
import com.edity.app.market.order.creatorNext
import com.edity.app.market.order.employerNext
import com.edity.app.market.order.ordersPage
import com.edity.app.market.order.tone
import com.edity.app.nav.HubRoute
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MarketRoute
import com.edity.app.nav.Nav
import com.edity.app.nav.ToTopOnTap
import com.edity.app.safety.chats
import com.edity.app.safety.withoutChat
import java.util.Locale
import kotlin.math.max
import kotlinx.coroutines.CoroutineScope

private enum class Side(val state: String? = null, val side: String? = null) { All, Waiting(state = "waiting"), Take(side = "creator"), Hire(side = "buyer") }

private val OrderCounts.none get() = buying + selling == 0.0

/** The list and the part of it that is asked for; the old rows stay until the other part is there */
@Stable
private class ChatList(scope: CoroutineScope, private var side: Side) {
    /** of all orders, whichever part is shown */
    var counts by mutableStateOf(OrderCounts())
        private set
    val rows = PagedList<Order, OrderCounts>(scope, Order::id) { ask ->
        val asked = this.side
        ordersPage(ask, "chats" to 1, "sort" to "activity", "state" to asked.state, "side" to asked.side).also { r ->
            // asked for one side, the states are counted on that side only
            counts = if (asked.side == null) r.extra else counts.copy(buying = r.extra.buying, selling = r.extra.selling)
        }
    }

    fun show(side: Side) {
        if (side == this.side) return
        this.side = side
        rows.restart()
    }
}

/** Every job with somebody at the other end, the creator's and the employer's in one list, newest first */
@Composable
fun ChatsScreen() {
    val nav = LocalNav.current
    val list = rememberLazyListState()
    ToTopOnTap(list)
    if (!Session.signedIn) return Page("แชท", state = list) {
        item {
            EdityCard {
                EmptyState("เข้าสู่ระบบเพื่อดูแชทของคุณ", text = "ทุกงานคุยกันในออเดอร์ของงานนั้น ทั้งงานที่รับและงานที่จ้าง", icon = DuoIcon.Chat, action = "เข้าสู่ระบบ", onAction = { nav.withAccount("ดูแชทของคุณ") {} })
            }
        }
    }
    var side by rememberSaveable { mutableStateOf(Side.All) }
    val chats = retain("chats", Session.user?.id) { ChatList(it, side) }
    val orders = chats.rows
    LaunchedEffect(chats, side) { chats.show(side) }
    KeepFresh(orders, "orders")
    // back from an order or from another tab: somebody may have written
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { if (!orders.loading) orders.reload() }
    // the chat that is open beside the list
    val open = (nav.room?.route as? MarketRoute.OrderRoom)?.id
    LaunchedEffect(open) { if (open != null && !orders.loading) orders.reload() }
    val none = orders.data != null && chats.counts.none
    LaunchedEffect(none) { nav.chatsToChoose = !none }
    Page("แชท", state = list, gap = 0.dp, onRefresh = { Waiting.refresh(now = true); orders.refresh() }) {
        if (Session.creator != null) item(key = "invites") { Invites { nav.open(HubRoute.Deals) } }
        loaded(orders, skeleton = { SkeletonRows(5, Modifier.padding(top = 12.dp), height = 84.dp) }) { chatRows(chats, open, side, { side = it }, nav) }
    }
}

private fun LazyListScope.chatRows(chats: ChatList, open: String?, side: Side, onSide: (Side) -> Unit, nav: Nav) {
    val c = chats.counts
    if (c.none) {
        item {
            EdityCard(Modifier.padding(top = 10.dp)) {
                EmptyState("ยังไม่มีออเดอร์", text = "จ้างครีเอเตอร์ หรือรับงานจากประกาศของแบรนด์ แล้วคุยกันได้ที่นี่", icon = DuoIcon.Chat, action = "ดูประกาศงาน", onAction = { nav.open(MarketRoute.Work()) })
                LinkButton("หาครีเอเตอร์", { nav.open(MarketRoute.Work(hire = true)) }, Modifier.align(Alignment.CenterHorizontally))
            }
        }
        return
    }
    val both = c.buying > 0 && c.selling > 0
    val due = c.waiting > 0
    if (both || due || side != Side.All) item(key = "side") {
        ChipRow(
            listOfNotNull(
                Side.All to "ทั้งหมด ${number(c.buying + c.selling)}", if (due) Side.Waiting to "รอคุณ ${number(c.waiting)}" else if (side == Side.Waiting) side to "รอคุณ" else null,
                if (both || side == Side.Take) Side.Take to "งานที่รับ ${number(c.selling)}" else null, if (both || side == Side.Hire) Side.Hire to "งานที่จ้าง ${number(c.buying)}" else null,
            ),
            side, onSide, Modifier.padding(bottom = 4.dp),
        )
    } else item(key = "side") { HowMany((c.buying + c.selling).toInt(), "งาน", Modifier.padding(top = 10.dp, bottom = 4.dp)) }
    val shown = chats.rows.items.chats.map(::ChatLine)
    val silent = chats.rows.items.withoutChat
    if (shown.isEmpty() && silent.isEmpty()) item(key = "none") { EmptyState(if (side == Side.Waiting) "ไม่มีงานที่รอคุณ" else "ยังไม่มีงานในส่วนนี้", icon = DuoIcon.Chat, action = "ดูทั้งหมด", onAction = { onSide(Side.All) }) }
    // the server sends what is over after the rest, and closed chats after that
    val (over, live) = shown.partition { it.next.done }
    itemsIndexed(live, key = { _, it -> it.order.id }) { i, l -> ChatRow(l, first = i == 0, l.order.id == open) { nav.open(MarketRoute.OrderRoom(l.order.id)) } }
    if (over.isNotEmpty()) item(key = "over") { SectionHead("จบแล้ว", Modifier.padding(top = if (live.isEmpty()) 0.dp else 10.dp)) }
    itemsIndexed(over, key = { _, it -> it.order.id }) { i, l -> ChatRow(l, first = i == 0, l.order.id == open) { nav.open(MarketRoute.OrderRoom(l.order.id)) } }
    if (silent.isNotEmpty()) item(key = "silent") { SectionHead("งานที่แชตปิดอยู่", Modifier.padding(top = if (shown.isEmpty()) 0.dp else 10.dp)) }
    itemsIndexed(silent, key = { _, it -> it.id }) { i, o -> ChatRow(ChatLine(o), first = i == 0, o.id == open) { nav.open(MarketRoute.OrderRoom(o.id)) } }
    moreRows(chats.rows)
}

/** an order as the list tells it */
private class ChatLine(val order: Order) {
    /** this person pays for it */
    val mine = order.buyerId == Session.user?.id
    val next = if (mine) order.employerNext else order.creatorNext
    val other = if (mine) order.creatorName else order.buyerName
    private val me = if (mine) "buyer" else "creator"
    val unread get() = ChatReads.unread(order, me)

    /** a message newer than the last step says more than the step; a job that waits for this person always says so */
    val preview: String
        get() {
            val m = order.messages.lastOrNull { it.from != "system" }
            if (next.mine || m == null || m.at < order.events.lastOrNull()?.at.orEmpty()) return next.text
            return (if (m.from == me) "คุณ: " else "") + m.text.replace('\n', ' ')
        }
}

private val Order.lastAt get() = listOfNotNull(events.lastOrNull()?.at, messages.lastOrNull()?.at, createdAt).max()

/** who, about what, whose move it is, and how long ago something happened */
@Composable
private fun ChatRow(l: ChatLine, first: Boolean, open: Boolean, onClick: () -> Unit) {
    val o = l.order
    val unread = l.unread
    val more = unread >= ChatReads.InList
    val loud = l.next.mine || unread > 0
    if (!first) Hairline(Modifier.padding(start = 70.dp))
    Row(
        Modifier.fillMaxWidth().then(if (open) Modifier.chosenRow() else Modifier).pressRow(onClick = onClick)
            .semantics(mergeDescendants = true) { if (open) selected = true; stateDescription = listOfNotNull(if (unread > 0) "ข้อความใหม่ $unread${if (more) " ขึ้นไป" else ""}" else null, if (l.next.mine) "รอคุณ" else null).joinToString(", ") }
            .padding(vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Avatar(l.other, null, size = 56.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(l.other, Modifier.weight(1f), style = Type.Base.semibold, maxLines = 1)
                NumberText(chatTime(o.lastAt), style = Type.Xs, color = Palette.Ink2)
            }
            Text(o.title, style = Type.Sm, color = Palette.Ink2, maxLines = 1)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(l.preview, Modifier.weight(1f), style = if (loud) Type.Sm.medium else Type.Sm, color = if (loud) Palette.Ink else Palette.Ink2, maxLines = 2)
                if (unread > 0) CountMark(unread, orMore = more) else if (l.next.mine) Spacer(Modifier.padding(top = 6.dp).size(10.dp).background(Palette.Alert, Corner.pill))
            }
            Tag(Labels.orderStatus[o.status].orEmpty(), Modifier.padding(top = 4.dp), o.tone)
        }
    }
}

/** "10:24" today, "เมื่อวาน", else the day */
private fun chatTime(iso: String): String {
    val t = dateTime(iso) ?: return ""
    val near = thDateNear(iso)
    return if (near == "วันนี้") String.format(Locale.US, "%02d:%02d", t.hour, t.minute) else near
}

/** brands that ask for this creator, and the offers they sent to clients of their own */
@Composable
private fun Invites(onClick: () -> Unit) {
    // only what the next screen holds: messages from the media kit have their own line on "ฉัน"
    val n = Waiting.invites
    EdityCard(Modifier.padding(bottom = 10.dp), padding = PaddingValues(horizontal = Space.card, vertical = 4.dp)) {
        ListRow("คำเชิญและลิงก์ลูกค้า", sub = if (n != null && n > 0) "มี $n คำชวนใหม่จากแบรนด์" else "แบรนด์ที่ชวนคุณ และข้อเสนอที่คุณส่งให้ลูกค้าเอง", icon = DuoIcon.Deal, badge = n, onClick = onClick)
    }
}
