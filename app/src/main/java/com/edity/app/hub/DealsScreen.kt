package com.edity.app.hub

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.edity.app.core.generated.CampaignInvite
import com.edity.app.core.generated.CampaignMemberStatuss
import com.edity.app.core.generated.DealInvite
import com.edity.app.core.generated.Order
import com.edity.app.core.generated.OrderCounts
import com.edity.app.core.net.Api
import com.edity.app.core.state.Changes
import com.edity.app.core.state.PagedList
import com.edity.app.core.state.Rows
import com.edity.app.core.state.action
import com.edity.app.core.state.page
import com.edity.app.core.state.pages
import com.edity.app.design.AskDialog
import com.edity.app.design.ButtonKind
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityCard
import com.edity.app.design.EmptyState
import com.edity.app.design.Glyph
import com.edity.app.design.Hairline
import com.edity.app.design.Loaded
import com.edity.app.design.MoreRows
import com.edity.app.design.Notice
import com.edity.app.design.NoticeTone
import com.edity.app.design.Page
import com.edity.app.design.Palette
import com.edity.app.design.RoundIconButton
import com.edity.app.design.SectionHead
import com.edity.app.design.SkeletonRows
import com.edity.app.design.Space
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.kept
import com.edity.app.design.loaded
import com.edity.app.design.moreRows
import com.edity.app.hub.deals.CreatorOrderRow
import com.edity.app.hub.deals.DealLinkRow
import com.edity.app.hub.deals.InviteAnswer
import com.edity.app.hub.deals.InviteCard
import com.edity.app.hub.deals.message
import com.edity.app.hub.planner.open
import com.edity.app.market.Folded
import com.edity.app.market.fees
import com.edity.app.market.order.ordersPage
import com.edity.app.market.pct
import com.edity.app.nav.HubRoute
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MarketRoute
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
private class InvitePage(val items: List<CampaignInvite> = emptyList(), val total: Double = 0.0, val nextCursor: String? = null, val waiting: Double = 0.0)

/** Work that came to the creator: invitations that wait for an answer, the orders in progress, then the links made for clients of their own */
@Composable
fun DealsScreen() {
    val nav = LocalNav.current
    val invites = pages("invites", key = CampaignInvite::id, on = "campaigns") { ask ->
        Api.get<InvitePage>("/v1/hub/invites", "unhired" to 1, *ask.query).let { Rows(it.items, it.total.toInt(), it.nextCursor, it.waiting.toInt()) }
    }
    // the same account can also hire other creators; those orders live in the employer's area
    val orders = pages("orders", key = Order::id, on = "orders") { ordersPage(it, "side" to "creator", "state" to "open") }
    val over = pages("orders done", key = Order::id, on = "orders") { ordersPage(it, "side" to "creator", "state" to "finished") }
    val links = pages("deals", key = DealInvite::id, on = "deals") { page<DealInvite>(it, "/v1/market/deals") }
    val fees = fees()
    var asked by rememberSaveable { mutableStateOf<String?>(null) }
    var yes by rememberSaveable { mutableStateOf(true) }
    var cancelling by rememberSaveable { mutableStateOf<String?>(null) }
    /** how many wait for an answer, on every page */
    val waiting = invites.data?.extra ?: 0

    Page(
        "งานที่แบรนด์ส่งมา", gap = Space.cards, onRefresh = { coroutineScope { launch { orders.refresh() }; launch { over.refresh() }; launch { links.refresh() }; invites.refresh() } },
        actions = { RoundIconButton("สร้างลิงก์ให้ลูกค้า", { nav.open(HubRoute.DealNew) }, glyph = Glyph.Plus, ink = waiting == 0) },
    ) {
        item("h1") { SectionHead(titled("คำชวนจากแบรนด์", waiting)) }
        loaded(invites, { EdityCard { SkeletonRows(2) } }) { (list) ->
            if (list.isEmpty()) item("no invites") {
                EdityCard { EmptyState("ยังไม่มีคำชวน", text = "แบรนด์ชวนจากโปรไฟล์ของคุณ ระหว่างนี้ยื่นข้อเสนอในประกาศที่เปิดรับอยู่ได้", icon = DuoIcon.Deal, action = "ดูงานที่เปิดรับ", onAction = { nav.open(MarketRoute.Work()) }) }
            }
            items(list, key = { it.id }) { i -> InviteCard(i) { yes = it; asked = i.id } }
            moreRows(invites, key = "more invites")
        }
        item("h2") { SectionHead(titled("งานที่กำลังทำ", orders.total)) }
        item("orders") { EdityCard { OrdersInHand(orders, over) } }
        item("h3") { SectionHead(titled("ลิงก์งานของลูกค้าที่คุณหามาเอง", links.total)) }
        item("links") {
            EdityCard {
                Text("ลูกค้าจ่ายเข้า Safe Pay ก่อนคุณเริ่มงาน หักค่าบริการ ${pct(fees.byocPct)} ลูกค้าไม่เสียค่าบริการเพิ่ม ถ้าเคยจ้างกันบน Edity มาก่อน คิดค่าบริการตามปกติ", Modifier.padding(bottom = 8.dp), style = Type.Sm, color = Palette.Ink2)
                Loaded(links, skeleton = { SkeletonRows(2) }) { (list) ->
                    if (list.isEmpty()) EmptyState("ยังไม่มีลิงก์", text = "ตกลงราคากับลูกค้าใน LINE หรือ DM แล้ว สร้างลิงก์ให้เขากดรับและจ่ายได้เลย", icon = DuoIcon.Link, action = "สร้างลิงก์แรก", onAction = { nav.open(HubRoute.DealNew) })
                    Column { list.forEachIndexed { i, d -> key(d.id) { if (i > 0) Hairline(); DealLinkRow(d) { cancelling = d.id } } } }
                    MoreRows(links)
                }
            }
        }
    }
    kept(invites.items.firstOrNull { it.id == asked })?.let { i ->
        InviteAnswer(asked != null, i, yes, { asked = null }) { status, price ->
            invites.change { r -> r.copy(items = r.items.map { if (it.id == i.id) it.copy(status = status, price = price) else it }, extra = if (i.status == CampaignMemberStatuss.INVITED) (r.extra - 1).coerceAtLeast(0) else r.extra) }
        }
    }
    CancelLink(links.items.firstOrNull { it.id == cancelling }) { cancelling = null }
}

private fun titled(text: String, n: Int) = if (n > 0) "$text $n" else text

/** the orders in progress, and the ones that ended behind one tap */
@Composable
private fun OrdersInHand(orders: PagedList<Order, OrderCounts>, over: PagedList<Order, OrderCounts>) = Column {
    Loaded(orders, skeleton = { SkeletonRows(3) }) { (active) ->
        if (active.isEmpty()) Text("ตอนนี้ไม่มีงานค้าง", Modifier.padding(vertical = 10.dp), color = Palette.Ink2)
        active.forEachIndexed { i, o -> key(o.id) { if (i > 0) Hairline(); CreatorOrderRow(o) } }
        MoreRows(orders)
    }
    if (orders.data != null) Loaded(over, skeleton = { }) { (done, total) ->
        if (done.isNotEmpty()) {
            Hairline()
            Folded("งานที่จบแล้ว $total") {
                done.forEachIndexed { i, o -> key(o.id) { if (i > 0) Hairline(); CreatorOrderRow(o) } }
                MoreRows(over)
            }
        }
    }
}

@Composable
private fun CancelLink(d: DealInvite?, onClose: () -> Unit) {
    val act = action("cancel link")
    val shown = kept(d) ?: return
    val close = { act.error = null; onClose() }
    AskDialog(
        d != null, close, "ยกเลิกลิงก์นี้", "ยกเลิกลิงก์", { act.run { Api.post<JsonElement>("/v1/market/deals/${shown.id}/cancel"); close(); Changes.tell("deals") } },
        text = "ลูกค้าที่เปิดลิงก์นี้จะกดรับไม่ได้อีก และเปิดกลับมาใช้ใหม่ไม่ได้ ถ้าจะแก้ราคาหรือรายละเอียด ให้ยกเลิกแล้วสร้างลิงก์ใหม่", kind = ButtonKind.Delete, cancel = "ยังก่อน", busy = act.busy,
    ) { act.error?.let { Notice(it.message, tone = NoticeTone.Bad) } }
}
