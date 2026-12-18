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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.edity.app.core.Waiting
import com.edity.app.core.format.dateTime
import com.edity.app.core.format.thDateNear
import com.edity.app.core.generated.Labels
import com.edity.app.core.generated.Order
import com.edity.app.core.net.Api
import com.edity.app.core.net.Paged
import com.edity.app.core.session.Session
import com.edity.app.core.state.resource
import com.edity.app.core.upload.text
import com.edity.app.design.Avatar
import com.edity.app.design.ChipRow
import com.edity.app.design.Corner
import com.edity.app.design.CountMark
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityCard
import com.edity.app.design.EmptyState
import com.edity.app.design.Hairline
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
import com.edity.app.design.loaded
import com.edity.app.design.medium
import com.edity.app.design.pressRow
import com.edity.app.design.semibold
import com.edity.app.market.order.creatorNext
import com.edity.app.market.order.employerNext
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

private enum class Side { All, Waiting, Take, Hire }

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
    val orders = resource("chats", on = "orders") { Api.get<Paged<Order>>("/v1/market/orders").items.sortedByDescending { it.lastAt } }
    var side by rememberSaveable { mutableStateOf(Side.All) }
    // back from an order or from another tab: somebody may have written
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { if (!orders.loading) orders.reload() }
    Page("แชท", state = list, gap = 0.dp, onRefresh = { Waiting.refresh(now = true); orders.refresh() }) {
        if (Session.creator != null) item(key = "invites") { Invites { nav.open(HubRoute.Deals) } }
        loaded(orders, skeleton = { SkeletonRows(5, Modifier.padding(top = 12.dp), height = 84.dp) }) { all -> chatRows(all, side, { side = it }, nav) }
    }
}

private fun LazyListScope.chatRows(all: List<Order>, side: Side, onSide: (Side) -> Unit, nav: Nav) {
    val chats = all.chats
    val silent = all.withoutChat
    if (chats.isEmpty() && silent.isEmpty()) {
        item {
            EdityCard(Modifier.padding(top = 10.dp)) {
                EmptyState("ยังไม่มีออเดอร์", text = "จ้างครีเอเตอร์ หรือรับงานจากประกาศของแบรนด์ แล้วคุยกันได้ที่นี่", icon = DuoIcon.Chat, action = "ดูประกาศงาน", onAction = { nav.open(MarketRoute.Work()) })
                LinkButton("หาครีเอเตอร์", { nav.open(MarketRoute.Work(hire = true)) }, Modifier.align(Alignment.CenterHorizontally))
            }
        }
        return
    }
    if (chats.isNotEmpty()) conversations(chats, side, onSide, nav)
    if (silent.isNotEmpty()) {
        item(key = "silent") { SectionHead("งานที่แชตปิดอยู่", Modifier.padding(top = if (chats.isEmpty()) 0.dp else 10.dp)) }
        itemsIndexed(silent, key = { _, it -> it.id }) { i, o -> ChatRow(ChatLine(o), first = i == 0) { nav.open(MarketRoute.OrderRoom(o.id)) } }
    }
}

private fun LazyListScope.conversations(all: List<Order>, side: Side, onSide: (Side) -> Unit, nav: Nav) {
    val rows = all.map(::ChatLine)
    val due = rows.count { it.next.mine }
    val both = rows.any { it.mine } && rows.any { !it.mine }
    if (both || due > 0) item(key = "side") {
        ChipRow(
            listOfNotNull(Side.All to "ทั้งหมด", if (due > 0) Side.Waiting to "รอคุณ $due" else null, if (both) Side.Take to "งานที่รับ" else null, if (both) Side.Hire to "งานที่จ้าง" else null),
            side, onSide, Modifier.padding(bottom = 4.dp),
        )
    }
    val shown = rows.filter { when (side) { Side.All -> true; Side.Waiting -> it.next.mine; Side.Take -> !it.mine; Side.Hire -> it.mine } }
    if (shown.isEmpty()) item(key = "none") { EmptyState("ไม่มีงานที่รอคุณ", icon = DuoIcon.Chat, action = "ดูทั้งหมด", onAction = { onSide(Side.All) }) }
    val (over, live) = shown.partition { it.next.done }
    itemsIndexed(live, key = { _, it -> it.order.id }) { i, l -> ChatRow(l, first = i == 0) { nav.open(MarketRoute.OrderRoom(l.order.id)) } }
    if (over.isNotEmpty()) item(key = "over") { SectionHead("จบแล้ว", Modifier.padding(top = if (live.isEmpty()) 0.dp else 10.dp)) }
    itemsIndexed(over, key = { _, it -> it.order.id }) { i, l -> ChatRow(l, first = i == 0) { nav.open(MarketRoute.OrderRoom(l.order.id)) } }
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
private fun ChatRow(l: ChatLine, first: Boolean, onClick: () -> Unit) {
    val o = l.order
    val unread = l.unread
    val loud = l.next.mine || unread > 0
    if (!first) Hairline(Modifier.padding(start = 70.dp))
    Row(
        Modifier.fillMaxWidth().pressRow(onClick = onClick)
            .semantics(mergeDescendants = true) { stateDescription = listOfNotNull(if (unread > 0) "ข้อความใหม่ $unread" else null, if (l.next.mine) "รอคุณ" else null).joinToString(", ") }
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
                if (unread > 0) CountMark(unread) else if (l.next.mine) Spacer(Modifier.padding(top = 6.dp).size(10.dp).background(Palette.Alert, Corner.pill))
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
    val n = (Waiting.counts.invites + Waiting.counts.inquiries).toInt()
    EdityCard(Modifier.padding(bottom = 10.dp), padding = PaddingValues(horizontal = Space.card, vertical = 4.dp)) {
        ListRow("คำเชิญและลิงก์ลูกค้า", sub = if (n > 0) "มี $n เรื่องใหม่จากแบรนด์" else "แบรนด์ที่ชวนคุณ และข้อเสนอที่คุณส่งให้ลูกค้าเอง", icon = DuoIcon.Deal, badge = n, onClick = onClick)
    }
}
