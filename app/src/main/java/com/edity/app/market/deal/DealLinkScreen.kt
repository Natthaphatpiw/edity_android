package com.edity.app.market.deal

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.error
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.baht
import com.edity.app.core.format.count
import com.edity.app.core.format.thDate
import com.edity.app.core.format.whole
import com.edity.app.core.generated.CreatorCard
import com.edity.app.core.generated.DealInvite
import com.edity.app.core.generated.Labels
import com.edity.app.core.media.shareText
import com.edity.app.core.net.Api
import com.edity.app.core.session.Session
import com.edity.app.core.state.Changes
import com.edity.app.core.state.action
import com.edity.app.core.state.resource
import com.edity.app.design.Avatar
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.CardHead
import com.edity.app.design.Duo
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityCard
import com.edity.app.design.EmptyState
import com.edity.app.design.Fill
import com.edity.app.design.Glyph
import com.edity.app.design.Heading
import com.edity.app.design.Icon
import com.edity.app.design.Notice
import com.edity.app.design.NoticeTone
import com.edity.app.design.NumberText
import com.edity.app.design.Page
import com.edity.app.design.PairRow
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.PlatformIcon
import com.edity.app.design.SkyCard
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.loaded
import com.edity.app.design.medium
import com.edity.app.design.pressRow
import com.edity.app.design.semibold
import com.edity.app.market.Fact
import com.edity.app.market.PersonName
import com.edity.app.market.Points
import com.edity.app.market.adRights
import com.edity.app.market.fees
import com.edity.app.market.order.OrderView
import com.edity.app.market.order.path
import com.edity.app.market.order.post
import com.edity.app.market.top
import com.edity.app.market.work.CardSkeletons
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MarketRoute
import com.edity.app.shared.RatingText
import com.edity.app.shared.copyText
import com.edity.app.shared.siteLink
import kotlinx.serialization.Serializable

@Serializable
private class DealPage(val deal: DealInvite = DealInvite(), val mine: Boolean = false, val buyerFee: Double = 0.0, val total: Double = 0.0) {
    val open get() = deal.status == "open" && !mine
}

/** What a creator's own client sees behind the link they were sent: the offer, the price, the terms, and one button to take it */
@Composable
fun DealLinkScreen(route: MarketRoute.DealLink) {
    val nav = LocalNav.current
    val path = "/v1/market/deals/${route.token}"
    val page = resource("deal", route.token, on = "deals") { Api.get<DealPage>(path) }
    val accept = action("accept deal")
    val d = page.data
    fun take() = accept.run {
        val made = Api.post<OrderView>("$path/accept")
        Changes.tell("orders")
        // the offer is a job now: back from it leads to what was before, not to the offer
        nav.replace(MarketRoute.OrderRoom(made.order.id))
    }
    Page(
        "ข้อเสนองาน", onRefresh = page::refresh,
        bottom = if (d?.open != true) null else ({
            accept.error?.let { Notice(it.message, tone = NoticeTone.Bad) }
            if (Session.signedIn) PillButton("รับข้อเสนอนี้ ไปชำระเงิน", ::take, Modifier.fillMaxWidth(), size = ButtonSize.Large, busy = accept.busy)
            else PillButton("เข้าสู่ระบบเพื่อรับข้อเสนอ", { nav.withAccount("รับข้อเสนองานนี้") {} }, Modifier.fillMaxWidth(), size = ButtonSize.Large)
        }),
    ) {
        val e = page.error
        if (d == null && e != null) item {
            EdityCard { EmptyState("เปิดข้อเสนองานนี้ไม่ได้", text = "${e.message} ตรวจว่าลิงก์ครบทั้งบรรทัด หรือขอลิงก์ใหม่จากครีเอเตอร์", icon = DuoIcon.Deal, action = "ลองใหม่", onAction = page::reload) }
        } else loaded(page, skeleton = { CardSkeletons(190.dp) }) { p ->
            item(key = "title") {
                Column(Modifier.padding(horizontal = 4.dp)) {
                    if (p.deal.clientName.isNotEmpty()) Text("ข้อเสนองานถึง ${p.deal.clientName}", color = Palette.N700)
                    Heading(p.deal.title, style = Type.Xl2)
                }
            }
            p.deal.creator?.let { c -> item(key = "who") { DealSender(c, p.deal.note) { nav.open(MarketRoute.CreatorDetail(c.handle)) } } }
            item(key = "price") { DealPrice(p, route.token) }
            item(key = "gets") {
                EdityCard {
                    CardHead("สิ่งที่คุณจะได้")
                    Points(p.deal.deliverables + if (p.deal.editableHandoff) listOf("ไฟล์โปรเจกต์ที่เปิดแก้ข้อความหรือราคาเองได้ใน Edity") else emptyList(), Modifier.padding(top = 12.dp))
                }
            }
            item(key = "terms") { DealTerms(p.deal) }
        }
    }
}

@Composable
private fun DealSender(c: CreatorCard, note: String, onClick: () -> Unit) {
    EdityCard {
        Row(Modifier.fillMaxWidth().pressRow(label = "ดูโปรไฟล์", onClick = onClick), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Avatar(c.name, c.avatar, size = 56.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                PersonName(c.name, c.verified, c.demo == true, style = Type.Lg.semibold)
                c.platforms.top?.let { p ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        PlatformIcon(p.platform, size = 16.dp)
                        Text("${Labels.platforms[p.platform].orEmpty()} ${count(p.followers)} ผู้ติดตาม", style = Type.Sm, color = Palette.Ink2)
                    }
                }
                RatingText(c.rating, c.reviewCount)
            }
            Icon(Glyph.Next, size = 18.dp, tint = Palette.N400)
        }
        if (note.isNotEmpty()) Fill(Modifier.padding(top = 14.dp)) { Text(note) }
    }
}

/** what it comes to; or why there is nothing to take here, and where to go instead */
@Composable
private fun DealPrice(p: DealPage, token: String) {
    val deal = p.deal
    SkyCard {
        Text("รวมที่ต้องชำระ", style = Type.Sm.medium, color = Palette.N700)
        NumberText(baht(p.total), Modifier.padding(bottom = 6.dp), style = Type.Xl3)
        PairRow("ราคางาน", baht(deal.price))
        if (deal.editableHandoff) PairRow("ไฟล์โปรเจกต์", baht(fees().editableHandoffThb))
        PairRow("ค่าบริการ", if (p.buyerFee > 0) baht(p.buyerFee) else "ไม่มี")
        Column(Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (p.open) Text((if (Session.signedIn) "ยังไม่ตัดเงินตอนนี้ หน้าถัดไปมีข้อตกลงให้อ่านอีกครั้งก่อนชำระ" else "ใช้บัญชี Google หรืออีเมลได้ เข้าแล้วจะกลับมาที่หน้านี้") + " ลิงก์ใช้ได้ถึง ${thDate(deal.expiresAt)}", style = Type.Sm, color = Palette.N700)
            else ClosedDeal(deal, token)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Duo(DuoIcon.Shield, size = 22.dp)
                Text("ชำระเงิน ดูร่าง ขอแก้ และคุยกับครีเอเตอร์ในหน้าเดียวหลังกดรับ", Modifier.weight(1f), style = Type.Sm, color = Palette.N700)
            }
        }
    }
}

@Composable
private fun ClosedDeal(deal: DealInvite, token: String) {
    val nav = LocalNav.current
    val context = LocalContext.current
    val order = deal.orderId
    when {
        deal.status == "accepted" && !order.isNullOrEmpty() -> PillButton("เปิดงานนี้", { nav.open(MarketRoute.OrderRoom(order)) }, Modifier.fillMaxWidth(), size = ButtonSize.Large)
        deal.status == "accepted" -> {
            Text("ข้อเสนอนี้มีคนกดรับแล้ว" + if (Session.signedIn) "" else " ถ้าเป็นคุณ เข้าสู่ระบบด้วยบัญชีเดิมเพื่อเปิดงาน")
            if (!Session.signedIn) PillButton("เข้าสู่ระบบ", { nav.withAccount("เปิดงานนี้") {} }, kind = ButtonKind.Line)
        }
        deal.status == "cancelled" -> Text("ลิงก์นี้ปิดไปแล้ว ขอลิงก์ใหม่จาก ${deal.creator?.name ?: "ครีเอเตอร์"} ได้")
        else -> {
            val link = siteLink("/deal/$token")
            Text("นี่คือหน้าที่ลูกค้าจะเห็น ส่งลิงก์นี้ให้เขากดรับ")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PillButton("ส่งลิงก์", { context.shareText(link) }, glyph = Glyph.Share)
                PillButton("คัดลอกลิงก์", { context.copyText(link) }, kind = ButtonKind.Line, glyph = Glyph.Copy)
            }
        }
    }
}

@Composable
private fun DealTerms(deal: DealInvite) {
    val hours = fees().autoApproveHours.whole
    EdityCard {
        CardHead("ข้อตกลง")
        Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Fact("ส่งร่างแรก", "ภายใน ${deal.days.whole} วัน " + if (deal.sendsProduct) "นับจากวันที่ครีเอเตอร์ได้รับสินค้าจากคุณ" else "นับจากวันที่ชำระเงิน")
            Fact("ขอแก้", if (deal.revisions > 0) "ได้ ${deal.revisions.whole} ครั้ง" else "ไม่รวมรอบแก้")
            Fact("ยิงแอด", adRights(deal.sparkAdsDays))
            Fact("การจ่ายเงิน", "เงินพักไว้ที่ Edity ครีเอเตอร์ได้รับเมื่องานเสร็จ ถ้าคุณไม่ตอบภายใน $hours ชั่วโมงหลังส่งงาน ถือว่าอนุมัติ")
            if (deal.termsText.isNotEmpty()) Fact("เพิ่มเติม", deal.termsText)
        }
    }
}
