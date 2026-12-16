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
import com.edity.app.core.generated.OrderStatuss
import com.edity.app.core.net.Api
import com.edity.app.core.net.Paged
import com.edity.app.core.session.Session
import com.edity.app.core.state.Changes
import com.edity.app.core.state.action
import com.edity.app.core.state.resource
import com.edity.app.design.AskDialog
import com.edity.app.design.ButtonKind
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityCard
import com.edity.app.design.EmptyState
import com.edity.app.design.Glyph
import com.edity.app.design.Hairline
import com.edity.app.design.Loaded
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
import com.edity.app.hub.deals.CreatorOrderRow
import com.edity.app.hub.deals.DealLinkRow
import com.edity.app.hub.deals.InviteAnswer
import com.edity.app.hub.deals.InviteCard
import com.edity.app.hub.deals.message
import com.edity.app.hub.planner.open
import com.edity.app.market.Folded
import com.edity.app.market.fees
import com.edity.app.market.order.isLive
import com.edity.app.market.pct
import com.edity.app.nav.HubRoute
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MarketRoute
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonElement

/** Work that came to the creator: invitations that wait for an answer, the orders in progress, then the links made for clients of their own */
@Composable
fun DealsScreen() {
    val nav = LocalNav.current
    val me = Session.user?.id
    val invites = resource("invites", on = "campaigns") { Api.get<Paged<CampaignInvite>>("/v1/hub/invites").items.filter { it.orderId.isNullOrEmpty() } }
    // the same account can also hire other creators; those orders live in the employer's area
    val orders = resource("orders", on = "orders") { Api.get<Paged<Order>>("/v1/market/orders").items.filter { it.buyerId != me } }
    val links = resource("deals", on = "deals") { Api.get<Paged<DealInvite>>("/v1/market/deals").items }
    val fees = fees()
    var asked by rememberSaveable { mutableStateOf<String?>(null) }
    var yes by rememberSaveable { mutableStateOf(true) }
    var cancelling by rememberSaveable { mutableStateOf<String?>(null) }
    val waiting = invites.data.orEmpty().count { it.status == CampaignMemberStatuss.INVITED }

    Page(
        "งานที่แบรนด์ส่งมา", gap = Space.cards, onRefresh = { coroutineScope { launch { orders.refresh() }; launch { links.refresh() }; invites.refresh() } },
        actions = { RoundIconButton("สร้างลิงก์ให้ลูกค้า", { nav.open(HubRoute.DealNew) }, glyph = Glyph.Plus, ink = waiting == 0) },
    ) {
        item("h1") { SectionHead(titled("คำชวนจากแบรนด์", waiting)) }
        loaded(invites, { EdityCard { SkeletonRows(2) } }) { list ->
            if (list.isEmpty()) item("no invites") {
                EdityCard { EmptyState("ยังไม่มีคำชวน", text = "แบรนด์ชวนจากโปรไฟล์ของคุณ ระหว่างนี้ยื่นข้อเสนอในประกาศที่เปิดรับอยู่ได้", icon = DuoIcon.Deal, action = "ดูงานที่เปิดรับ", onAction = { nav.open(MarketRoute.Work()) }) }
            }
            items(list, key = { it.id }) { i -> InviteCard(i) { yes = it; asked = i.id } }
        }
        item("h2") { SectionHead(titled("งานที่กำลังทำ", orders.data.orEmpty().count { it.isLive })) }
        item("orders") { EdityCard { Loaded(orders, skeleton = { SkeletonRows(3) }) { OrdersInHand(it) } } }
        item("h3") { SectionHead("ลิงก์งานของลูกค้าที่คุณหามาเอง") }
        item("links") {
            EdityCard {
                Text("ลูกค้าจ่ายเข้า Safe Pay ก่อนคุณเริ่มงาน หักค่าบริการ ${pct(fees.byocPct)} ลูกค้าไม่เสียค่าบริการเพิ่ม ถ้าเคยจ้างกันบน Edity มาก่อน คิดค่าบริการตามปกติ", Modifier.padding(bottom = 8.dp), style = Type.Sm, color = Palette.Ink2)
                Loaded(links, skeleton = { SkeletonRows(2) }) { list ->
                    if (list.isEmpty()) EmptyState("ยังไม่มีลิงก์", text = "ตกลงราคากับลูกค้าใน LINE หรือ DM แล้ว สร้างลิงก์ให้เขากดรับและจ่ายได้เลย", icon = DuoIcon.Link, action = "สร้างลิงก์แรก", onAction = { nav.open(HubRoute.DealNew) })
                    Column { list.forEachIndexed { i, d -> key(d.id) { if (i > 0) Hairline(); DealLinkRow(d) { cancelling = d.id } } } }
                }
            }
        }
    }
    kept(invites.data?.firstOrNull { it.id == asked })?.let { i ->
        InviteAnswer(asked != null, i, yes, { asked = null }) { status, price -> invites.data = invites.data.orEmpty().map { if (it.id == i.id) it.copy(status = status, price = price) else it } }
    }
    CancelLink(links.data?.firstOrNull { it.id == cancelling }) { cancelling = null }
}

private fun titled(text: String, n: Int) = if (n > 0) "$text $n" else text

@Composable
private fun OrdersInHand(all: List<Order>) {
    val active = all.filter { it.isLive }
    val done = all.filter { it.status == OrderStatuss.COMPLETED || it.status == OrderStatuss.REFUNDED }
    Column {
        if (active.isEmpty()) Text("ตอนนี้ไม่มีงานค้าง", Modifier.padding(vertical = 10.dp), color = Palette.Ink2)
        active.forEachIndexed { i, o -> key(o.id) { if (i > 0) Hairline(); CreatorOrderRow(o) } }
        if (done.isNotEmpty()) { Hairline(); Folded("งานที่จบแล้ว ${done.size}") { done.forEachIndexed { i, o -> key(o.id) { if (i > 0) Hairline(); CreatorOrderRow(o) } } } }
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
