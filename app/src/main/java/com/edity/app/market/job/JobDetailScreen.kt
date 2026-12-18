package com.edity.app.market.job

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.ago
import com.edity.app.core.format.baht
import com.edity.app.core.format.count
import com.edity.app.core.format.thDate
import com.edity.app.core.format.whole
import com.edity.app.core.generated.EmployerPublic
import com.edity.app.core.generated.JobPost
import com.edity.app.core.generated.Labels
import com.edity.app.core.generated.Proposal
import com.edity.app.core.net.Api
import com.edity.app.core.session.Session
import com.edity.app.core.state.resource
import com.edity.app.core.upload.text
import com.edity.app.design.Avatar
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.CardHead
import com.edity.app.design.Duo
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityCard
import com.edity.app.design.Fill
import com.edity.app.design.Heading
import com.edity.app.design.MoreLink
import com.edity.app.design.NumberText
import com.edity.app.design.Page
import com.edity.app.design.PairRow
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.SkyCard
import com.edity.app.design.Tag
import com.edity.app.design.TagTone
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.VerifiedName
import com.edity.app.design.loaded
import com.edity.app.design.semibold
import com.edity.app.market.BriefFacts
import com.edity.app.market.Folded
import com.edity.app.market.Points
import com.edity.app.market.WebLink
import com.edity.app.market.adRights
import com.edity.app.market.brief
import com.edity.app.market.fees
import com.edity.app.market.isOpen
import com.edity.app.market.isRush
import com.edity.app.market.pay
import com.edity.app.market.safeLink
import com.edity.app.market.work.CardSkeletons
import com.edity.app.market.work.poster
import com.edity.app.nav.EmployerRoute
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MarketRoute
import com.edity.app.nav.Tab
import com.edity.app.safety.OtherPerson
import com.edity.app.safety.REMOVED
import com.edity.app.safety.RemovedNote
import com.edity.app.safety.Reportable
import com.edity.app.safety.SafetyMenu
import com.edity.app.safety.removed
import com.edity.app.shared.Facts
import com.edity.app.shared.Photos
import com.edity.app.shared.ShareLink

/** One job post. A creator reads the work and sends an offer; whoever posted it sees the offers and picks */
@Composable
fun JobDetailScreen(route: MarketRoute.JobDetail) {
    val nav = LocalNav.current
    val page = resource("job", route.id, on = "jobs") { Api.get<JobPage>("/v1/market/jobs/${route.id}") }
    val answers = offerDesk()
    val d = page.data
    val open = d != null && !d.isOwner && d.job.isOpen && d.mine == null
    Page(
        "ประกาศงาน", onRefresh = page::refresh,
        actions = if (d == null) null else ({
            if (!d.job.removed) ShareLink("/jobs/${d.job.id}", d.job.title)
            if (!d.isOwner) SafetyMenu(Reportable("job", d.job.id, d.job.title), "รายงานประกาศนี้", OtherPerson(d.job.ownerId, d.job.poster)) { nav.back() }
        }),
        bottom = if (!open) null else ({
            PillButton(if (Session.signedIn) "ยื่นข้อเสนอ" else "เข้าสู่ระบบเพื่อยื่นข้อเสนอ", { d?.job?.let { answers.answer(it, nav) } }, Modifier.fillMaxWidth(), size = ButtonSize.Large)
        }),
    ) {
        loaded(page, skeleton = { CardSkeletons(210.dp) }) { p ->
            item(key = "title") { JobTitle(p.job) }
            if (p.job.removed) item(key = "removed") { RemovedNote("job") }
            p.mine?.let { item(key = "mine") { SentOffer(it) { nav.openTab(Tab.Chat) } } }
            if (p.isOwner) item(key = "offers") { JobOffers(p) }
            item(key = "money") { JobMoneyCard(p.job) }
            item(key = "brief") { JobBriefCard(p.job, p.isOwner) }
            p.employer?.let { item(key = "employer") { EmployerCard(it, p.isOwner) } }
        }
    }
    OfferSheet(answers)
}

@Composable
private fun JobTitle(job: JobPost) {
    Column(Modifier.padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Heading(job.title, style = Type.Xl2)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Avatar(job.poster, job.employer?.logo, size = 36.dp)
            Column(Modifier.weight(1f).semantics(mergeDescendants = true) { }) {
                VerifiedName(job.poster, job.employer?.verified == true)
                Facts(ago(job.createdAt), color = Palette.N700)
            }
        }
        if (job.isRush || job.featured == true) Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (job.isRush) Tag("งานด่วน", tone = TagTone.Warn)
            if (job.featured == true) Tag("โปรโมต", tone = TagTone.White)
        }
    }
}

@Composable
private fun SentOffer(p: Proposal, onOrders: () -> Unit) {
    val won = p.status == "accepted"
    EdityCard {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Duo(DuoIcon.ChatCheck, size = 28.dp)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("คุณยื่นข้อเสนอแล้ว", style = Type.Lg.semibold)
                Text("เสนอ ${baht(p.price)} ส่งใน ${p.days.whole} วัน " + if (won) "แบรนด์รับข้อเสนอแล้ว ดูที่ออเดอร์ของคุณ" else "รอแบรนด์ตัดสินใจ", style = Type.Sm, color = Palette.Ink2)
            }
        }
        if (won) PillButton("ไปที่ออเดอร์ของคุณ", onOrders, Modifier.padding(top = 14.dp), kind = ButtonKind.Line)
    }
}

@Composable
private fun JobMoneyCard(job: JobPost) {
    SkyCard {
        Text(if (job.creatorsWanted > 1) "งบประมาณต่อคน" else "งบประมาณ", style = Type.Sm, color = Palette.N700)
        NumberText(job.pay, Modifier.padding(bottom = 10.dp), style = if (job.budgetMax > 0) Type.Xl3.semibold else Type.Lg.semibold)
        Labels.jobGoal[job.goal]?.let { PairRow("แบบของงาน", it) }
        Labels.dealTypes[job.dealType]?.let { PairRow("ค่าตอบแทน", it) }
        PairRow("รับ", "${job.creatorsWanted.coerceAtLeast(1.0).whole} คน")
        if (job.due.isNotEmpty()) PairRow("ส่งงานภายใน", thDate(job.due))
        PairRow("ข้อเสนอ", "${job.proposalCount.whole} รายการ")
        PairRow("สถานะ", if (job.removed) REMOVED else if (job.isOpen) "เปิดรับข้อเสนอ" else "ปิดรับแล้ว")
    }
}

@Composable
private fun JobBriefCard(job: JobPost, isOwner: Boolean) {
    val brief = job.brief
    val f = fees()
    EdityCard {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            CardHead("รายละเอียดงาน")
            // a campaign writes its post from the same brief: showing both would say everything twice
            if (job.campaignId == null || brief.isEmpty) SelectionContainer { Text(job.body) }
            Photos(job.images, job.title)
            if (job.deliverables.isNotEmpty()) Part("สิ่งที่ต้องส่ง") { Points(job.deliverables) }
            BriefFacts(brief, evergreen = job.evergreen == true, threeHooks = job.threeHooks == true)
            Fill(padding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)) {
                PairRow("สินค้า", if (job.sendsProduct) "ร้านส่งสินค้าให้" else "ไม่ได้ส่งสินค้าให้")
                PairRow("สิทธิ์ยิงแอด", job.sparkAdsDays?.takeIf { it > 0 }?.let(::adRights) ?: "ไม่รวม")
                if (job.usageRights.isNotEmpty()) PairRow("ใช้คลิปที่อื่น", job.usageRights)
                if (job.editableHandoff == true) PairRow("ไฟล์โปรเจกต์", if (isOwner) "ขอด้วย +${baht(f.editableHandoffThb)} ต่อคน" else "ส่งให้แบรนด์ด้วย ได้เพิ่ม ${baht(f.editableHandoffCreatorThb)}")
                PairRow("ช่องทาง", job.platforms.joinToString(", ") { Labels.platforms[it] ?: it })
                PairRow("ผู้ติดตามขั้นต่ำ", if (job.followerMin > 0) count(job.followerMin) else "ไม่กำหนด")
            }
            job.agreementText?.takeIf { it.isNotBlank() }?.let { text ->
                Folded("ข้อตกลงเพิ่มเติมจากแบรนด์") { Fill { SelectionContainer { Text(text, style = Type.Sm) } } }
            }
            safeLink(job.referenceUrl)?.let { Part("คลิปตัวอย่างแนวที่อยากได้") { WebLink(it) } }
        }
    }
}

@Composable
private fun Part(title: String, content: @Composable () -> Unit) = Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Text(title, style = Type.Base.semibold)
    content()
}

/** who is hiring, as creators see it: only what the employer made public */
@Composable
private fun EmployerCard(e: EmployerPublic, isOwner: Boolean) {
    val nav = LocalNav.current
    EdityCard {
        CardHead("นายจ้าง") { if (isOwner) MoreLink({ nav.open(EmployerRoute.EmployerProfile) }, "แก้ไข") }
        Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Avatar(e.name, e.logo, size = 52.dp)
            Column(Modifier.weight(1f)) {
                VerifiedName(e.name, e.verified, style = Type.Lg.semibold)
                Facts(Labels.employerKinds[e.kind], e.city, if (e.verified) "ยืนยันตัวตนแล้ว" else null)
            }
        }
        Facts("ลงประกาศแล้ว ${e.jobsPosted.whole} งาน", if (e.hires > 0) "จ้างผ่าน Edity แล้ว ${e.hires.whole} งาน" else "ยังไม่เคยจ้างผ่าน Edity", modifier = Modifier.padding(top = 12.dp))
        if (e.about.isNotBlank()) Text(e.about, Modifier.padding(top = 10.dp))
        val shop = safeLink(e.shopUrl)
        val site = safeLink(e.website)
        if (shop != null || site != null) Column(Modifier.padding(top = 6.dp)) {
            shop?.let { WebLink(it, before = "ร้าน: ") }
            site?.let { WebLink(it, before = "เว็บไซต์: ") }
        }
    }
}
