package com.edity.app.market.job

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.error
import androidx.compose.ui.unit.dp
import com.edity.app.core.AppConfig
import com.edity.app.core.Waiting
import com.edity.app.core.format.baht
import com.edity.app.core.format.count
import com.edity.app.core.format.thDate
import com.edity.app.core.format.whole
import com.edity.app.core.generated.JobPost
import com.edity.app.core.generated.Labels
import com.edity.app.core.generated.PaymentCatalog
import com.edity.app.core.generated.Proposal
import com.edity.app.core.net.Api
import com.edity.app.core.state.Changes
import com.edity.app.core.state.action
import com.edity.app.core.state.resource
import com.edity.app.design.AskDialog
import com.edity.app.design.Avatar
import com.edity.app.design.ButtonKind
import com.edity.app.design.CardHead
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityCard
import com.edity.app.design.EmptyState
import com.edity.app.design.Hairline
import com.edity.app.design.MoreLink
import com.edity.app.design.Notice
import com.edity.app.design.NoticeTone
import com.edity.app.design.NumberText
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.Tag
import com.edity.app.design.TagTone
import com.edity.app.design.Text
import com.edity.app.design.Toasts
import com.edity.app.design.Type
import com.edity.app.design.VerifiedName
import com.edity.app.design.pressRow
import com.edity.app.design.semibold
import com.edity.app.market.isOpen
import com.edity.app.market.order.OrderView
import com.edity.app.market.order.post
import com.edity.app.market.top
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MarketRoute
import com.edity.app.safety.OtherPerson
import com.edity.app.safety.Reportable
import com.edity.app.safety.SafetyMenu
import com.edity.app.safety.pastEdge
import com.edity.app.safety.removed
import com.edity.app.shared.Facts
import com.edity.app.shared.RatingText

/** The offers a post received, for its owner: who, for how much, how soon; picking one makes an order */
@Composable
internal fun JobOffers(page: JobPage) {
    val nav = LocalNav.current
    val job = page.job
    val offers = page.proposals
    val close = action("close job")
    val accept = action("accept offer")
    var closing by rememberSaveable { mutableStateOf(false) }
    var picking by remember { mutableStateOf<String?>(null) }

    EdityCard {
        CardHead("ข้อเสนอ ${offers.size}") { if (job.isOpen) MoreLink({ closing = true }, "ปิดรับ") }
        FeatureJob(job)
        accept.error?.let { Notice(it.message, Modifier.padding(top = 10.dp), NoticeTone.Bad) }
        if (offers.isEmpty()) EmptyState(
            if (job.isOpen) "ยังไม่มีข้อเสนอ" else "ไม่มีข้อเสนอ", icon = DuoIcon.Clock,
            text = if (job.removed) "ครีเอเตอร์ไม่เห็นประกาศนี้แล้ว จึงยื่นข้อเสนอเข้ามาไม่ได้" else if (job.isOpen) "ครีเอเตอร์จะเห็นประกาศนี้ในหน้างานจากแบรนด์" else "ประกาศนี้ปิดรับไปโดยไม่มีข้อเสนอ ถ้ายังอยากหาครีเอเตอร์ ให้ลงประกาศใหม่",
            action = if (job.isOpen || job.removed) null else "ลงประกาศใหม่", onAction = { nav.postAgain(job) },
        )
        offers.forEachIndexed { i, p ->
            if (i > 0) Hairline()
            OfferRow(
                p, taken = !job.removed, alone = offers.size == 1, busy = accept.busy && picking == p.id, enabled = !accept.busy,
                onWho = { nav.open(MarketRoute.CreatorDetail(p.creator?.handle?.ifEmpty { null } ?: p.creatorId)) },
            ) {
                picking = p.id
                accept.run {
                    val made = Api.post<OrderView>("/v1/market/jobs/${job.id}/proposals/${p.id}/accept")
                    nav.open(MarketRoute.OrderRoom(made.order.id))
                    Changes.tell("jobs", "orders")
                    Waiting.refresh(now = true)
                }
            }
        }
    }
    AskDialog(
        closing, { closing = false }, "ปิดรับข้อเสนอ", if (close.busy) "กำลังปิดรับ" else "ปิดรับข้อเสนอ",
        { close.run { Api.post<Unit>("/v1/market/jobs/${job.id}/close"); closing = false; Toasts.show("ปิดรับข้อเสนอแล้ว"); Changes.tell("jobs") } },
        text = close.error?.message ?: "ครีเอเตอร์จะยื่นเพิ่มไม่ได้ และเปิดกลับมาใหม่ไม่ได้ ข้อเสนอที่ได้มาแล้วยังเลือกรับได้",
        kind = ButtonKind.Danger, cancel = "ยังก่อน", busy = close.busy,
    )
}

/** [taken] offers are still taken: nobody can be hired from a post the Edity team took down */
@Composable
private fun OfferRow(p: Proposal, taken: Boolean, alone: Boolean, busy: Boolean, enabled: Boolean, onWho: () -> Unit, onAccept: () -> Unit) {
    val who = p.creator
    val name = who?.name?.ifEmpty { null } ?: "ครีเอเตอร์คนนี้"
    Column(Modifier.padding(vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth().pressRow(label = "ดูโปรไฟล์", onClick = onWho), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Avatar(who?.name ?: "?", null, size = 48.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                VerifiedName(who?.name.orEmpty(), who?.verified == true)
                Facts(who?.let { Labels.levelLabel[it.level] }, who?.platforms?.top?.takeIf { it.followers > 0 }?.let { "ผู้ติดตาม ${count(it.followers)}" })
                if (who != null) RatingText(who.rating, who.reviewCount)
            }
            Column(horizontalAlignment = Alignment.End) {
                NumberText(baht(p.price), style = Type.Xl.semibold)
                Text("ส่งใน ${p.days.whole} วัน", style = Type.Sm, color = Palette.Ink2)
            }
        }
        if (p.message.isNotBlank()) SelectionContainer { Text(p.message) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            // the date goes under the button where there is no room beside it
            FlowRow(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp), itemVerticalAlignment = Alignment.CenterVertically) {
                if (p.status == "accepted") Tag("รับข้อเสนอนี้แล้ว", tone = TagTone.Good)
                else if (taken) PillButton(
                    if (busy) "กำลังสร้างออเดอร์" else if (p.price > 0) "รับข้อเสนอ ไปชำระเงิน" else "รับข้อเสนอ", onAccept,
                    kind = if (alone) ButtonKind.Ink else ButtonKind.Line, enabled = enabled || busy, busy = busy,
                )
                Text(thDate(p.createdAt), style = Type.Sm, color = Palette.Ink2)
            }
            SafetyMenu(Reportable("user", p.creatorId, name), "รายงานครีเอเตอร์คนนี้", OtherPerson(p.creatorId, name), Modifier.pastEdge(), raised = false)
        }
    }
}

/** Paying to have a post shown first. The price and the number of days come from the server */
@Composable
private fun FeatureJob(job: JobPost) {
    val nav = LocalNav.current
    val sells = AppConfig.now.features.let { it.payments && it.digitalSales }
    val promoted = job.featured == true
    if (!job.isOpen || !promoted && !sells) return
    val catalog = if (sells) resource("boost price") { Api.get<PaymentCatalog>("/v1/payments/catalog") }.data else null
    val addon = catalog?.takeIf { it.mode != "closed" }?.addons?.firstOrNull { it.kind == "job_featured" }
    if (!promoted && addon == null) return
    Column(Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (promoted && job.featuredUntil != null) Text("ประกาศนี้อยู่บนสุดถึง ${thDate(job.featuredUntil)} พร้อมป้ายโปรโมต", style = Type.Sm, color = Palette.Ink2)
        if (addon != null) {
            PillButton("${if (promoted) "ต่ออีก ${addon.days.whole} วัน" else "ดันขึ้นบนสุด"} ${baht(addon.priceThb)}", { nav.open(MarketRoute.Checkout("job_featured", job.id)) }, kind = ButtonKind.Line)
            if (!promoted) Text("แสดงก่อนประกาศอื่น ${addon.days.whole} วัน พร้อมป้ายโปรโมต", style = Type.Sm, color = Palette.Ink2)
        }
    }
}
