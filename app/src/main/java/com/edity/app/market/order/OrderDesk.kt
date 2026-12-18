package com.edity.app.market.order

import android.content.Context
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.error
import com.edity.app.core.Hosts
import com.edity.app.core.Waiting
import com.edity.app.core.generated.Clip
import com.edity.app.core.generated.OrderDelivery
import com.edity.app.core.generated.OrderMessage
import com.edity.app.core.generated.PageInfo
import com.edity.app.core.generated.PaymentOrder
import com.edity.app.core.media.openLink
import com.edity.app.core.net.Api
import com.edity.app.core.net.ApiException
import com.edity.app.core.net.Paged
import com.edity.app.core.net.json
import com.edity.app.core.state.Action
import com.edity.app.core.state.Changes
import com.edity.app.core.state.GoesOn
import com.edity.app.core.state.Resource
import com.edity.app.core.state.action
import com.edity.app.core.upload.text
import com.edity.app.design.Toasts
import com.edity.app.design.press
import com.edity.app.market.safeLink
import com.edity.app.nav.HubRoute
import com.edity.app.nav.MarketRoute
import com.edity.app.nav.Nav
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

/** what can be open over the order room */
internal enum class OrderSheet { Approve, Release, Revise, Cancel, Tracking, Draft, Clip, Post, Spark, Handoff, Rate, Dispute }

/** The order room at work: reads the order, presses its buttons, keeps looking while it is on screen */
@Stable
internal class OrderDesk(private val id: String, private val scope: CoroutineScope) {
    private val path = "/v1/market/orders/$id"
    /** counts up around every press, so a quiet look that was under way never overwrites its answer */
    private var turn = 0
    private var looked = System.currentTimeMillis()
    private var chat: Chat? = null
    val room = Resource(scope) { joined(Api.get<OrderView>(path, "messages" to ChatPage)) }
    val d get() = room.data
    /** the action on its way, and what went wrong with the last one */
    val press = Action(scope)
    val talk = Action(scope)

    var sheet by mutableStateOf<OrderSheet?>(null)
    var details by mutableStateOf(false)
    /** a clip playing over the screen */
    var clip by mutableStateOf<String?>(null)
    /** the newest look failed, so what is shown may be old */
    var stale by mutableStateOf<String?>(null)
        private set
    /** a slip for this order that a person is checking */
    var checking by mutableStateOf<PaymentOrder?>(null)
        private set
    /** a creator who already owns the product does not have to wait for the parcel */
    var skipsParcel by mutableStateOf(false)
    /** a message being written; it survives a visit to the details */
    var words by mutableStateOf("")
    /** with a sample creator the buyer may also write as them */
    var asCreator by mutableStateOf(false)
    /** counts up when the conversation should jump to its end */
    var said by mutableIntStateOf(0)
        private set

    /** the same rows as `items`, under the name every server has */
    @Serializable private class Payments(val payments: List<PaymentOrder> = emptyList(), val nextCursor: String? = null)

    fun open(what: OrderSheet) {
        press.error = null
        sheet = what
    }

    fun close() { sheet = null }

    /** back from another app: the other side may have moved */
    fun lookSoon() { if (System.currentTimeMillis() - looked > 5_000) scope.launch { look() } }

    /** the other side works in this room too */
    suspend fun look() {
        if (room.data == null) return
        looked = System.currentTimeMillis()
        val mine = turn
        try {
            val r = Api.get<OrderView>(path, "messages" to ChatPage)
            if (mine != turn) return
            take(r)
        } catch (e: ApiException) {
            if (mine == turn) stale = e.message
        }
        lookAtSlip()
    }

    suspend fun lookAtSlip() {
        val d = d
        if (d == null || !d.isBuyer || d.freePay || d.order.status != "awaiting_payment") { checking = null; return }
        var cursor: String? = null
        do {
            val page = try { Api.get<Payments>("/v1/payments", "cursor" to cursor) } catch (_: ApiException) { return }
            page.payments.firstOrNull { it.kind == "order" && it.itemId == id && it.status == "review" }?.let { checking = it; return }
            // the newest stand first, and nobody pays for an order before there is one
            cursor = page.nextCursor.takeIf { page.payments.lastOrNull().let { last -> last != null && last.createdAt >= d.order.createdAt } }
        } while (cursor != null)
        checking = null
    }

    suspend fun act(action: String, vararg more: Pair<String, Any?>) {
        send("/actions", json("action" to action, *more))
        sheet = null
        Changes.tell("orders")
        Waiting.refresh(now = true)
    }

    /** the button was held: the question of the sheet is answered */
    fun cancel() = press.run { act("cancel") }

    fun say() = talk.run {
        val text = words.trim()
        if (text.isEmpty()) return@run
        send("/messages", json("text" to text, "as" to if (asCreator && d?.actingAsDemoCreator == true) "creator" else null))
        words = ""
    }

    suspend fun rate(scores: Map<String, Int>, text: String) {
        send("/review", json("scores" to json(*scores.toList().toTypedArray()), "text" to text))
        sheet = null
        Changes.tell("orders")
    }

    private suspend fun send(to: String, body: JsonElement) {
        turn++
        try {
            take(Api.post<OrderView>(path + to, body, "messages" to ChatPage))
        } finally {
            turn++
        }
        said++
    }

    private fun take(r: OrderView) {
        stale = null
        room.data = joined(r)
    }

    /** an answer carries the newest messages only: the older ones that were read stay above them */
    private fun joined(r: OrderView): OrderView = Chat.of(chat, r.order.messages, r.messagesPage).let { chat = it; r.with(it) }

    private fun OrderView.with(c: Chat) = copy(order = order.copy(messages = c.messages), messagesPage = PageInfo(c.older, c.total))

    /** the messages before the ones on screen, read when somebody scrolls up to them */
    val older = object : GoesOn {
        override val next get() = d?.messagesPage?.nextCursor
        override val loading get() = room.loading
        override var adding by mutableStateOf(false)
            private set
        override var stuck: ApiException? by mutableStateOf(null)
            private set

        override fun more() {
            val from = next ?: return
            if (adding) return
            adding = true
            stuck = null
            scope.launch {
                try {
                    val page = Api.get<Paged<OrderMessage>>("$path/messages", "limit" to ChatPage, "cursor" to from)
                    // the room may have started again from its newest messages in the meantime
                    val c = chat?.takeIf { it.older == from }?.withOlder(page)
                    if (c != null) { chat = c; room.data = room.data?.with(c) }
                } catch (e: ApiException) {
                    if (e.code == "cursor") { chat = null; look() }
                    if (e.code != "cursor" || chat == null) stuck = e
                } finally {
                    adding = false
                }
            }
        }
    }

    fun run(what: OrderAct, nav: Nav, context: Context) {
        when (what) {
            OrderAct.Look -> press.run { look() }
            OrderAct.Pay -> press.run { pay(nav) }
            OrderAct.Terms -> press.run { act("accept_terms") }
            OrderAct.Received -> press.run { act("confirm_received") }
            OrderAct.SkipParcel -> skipsParcel = true
            OrderAct.Finance -> nav.open(HubRoute.Finance)
            is OrderAct.Open -> open(what.sheet)
            is OrderAct.Room -> nav.open(MarketRoute.ReviewRoom(what.token))
            is OrderAct.Show -> show(what.sent, nav, context)
        }
    }

    /** a draft in its review room, a clip in the player, anything else where it lives */
    fun show(x: OrderDelivery, nav: Nav, context: Context) {
        val token = x.reviewToken
        when {
            token != null -> nav.open(MarketRoute.ReviewRoom(token))
            x.isClip -> clip = Hosts.absolute(x.link)
            else -> if (!context.openLink(if (x.isStored) Hosts.absolute(x.link) else safeLink(x.link).orEmpty())) Toasts.show("เปิดลิงก์นี้ไม่ได้")
        }
    }

    /** the buyer's way into Safe Pay */
    private suspend fun pay(nav: Nav) {
        val d = d ?: return
        if (d.order.hasTerms && d.order.buyerAgreedAt.isNullOrEmpty()) act("accept_terms")
        if (d.freePay) act("pay") else nav.open(MarketRoute.Checkout("order", id))
    }
}
