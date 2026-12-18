package com.edity.app.employer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.edity.app.core.AppConfig
import com.edity.app.core.format.thDate
import com.edity.app.core.generated.Campaign
import com.edity.app.core.generated.CampaignMemberStatuss
import com.edity.app.core.generated.Labels
import com.edity.app.core.generated.OrderStatuss
import com.edity.app.core.generated.PaymentKinds
import com.edity.app.core.net.Api
import com.edity.app.core.net.json
import com.edity.app.core.state.Changes
import com.edity.app.core.state.action
import com.edity.app.core.state.resource
import com.edity.app.core.upload.text
import com.edity.app.design.AskDialog
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.CardHead
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityCard
import com.edity.app.design.EmptyState
import com.edity.app.design.Glyph
import com.edity.app.design.Hairline
import com.edity.app.design.Heading
import com.edity.app.design.Notice
import com.edity.app.design.NoticeTone
import com.edity.app.design.Page
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.RoundIconButton
import com.edity.app.design.SkeletonRows
import com.edity.app.design.SkyCard
import com.edity.app.design.Space
import com.edity.app.design.Text
import com.edity.app.design.Toasts
import com.edity.app.design.Type
import com.edity.app.design.loaded
import com.edity.app.employer.campaign.CampaignDetail
import com.edity.app.employer.campaign.CampaignNews
import com.edity.app.employer.campaign.MemberRow
import com.edity.app.employer.campaign.adDaysLabel
import com.edity.app.employer.campaign.ended
import com.edity.app.employer.campaign.isDemo
import com.edity.app.employer.campaign.payEach
import com.edity.app.hub.deals.message
import com.edity.app.hub.planner.open
import com.edity.app.market.Fact
import com.edity.app.market.WrittenBrief
import com.edity.app.market.fees
import com.edity.app.nav.EmployerRoute
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MarketRoute
import com.edity.app.safety.RemovedLine
import com.edity.app.shared.CallError
import com.edity.app.shared.Facts
import kotlinx.serialization.json.JsonElement

/** one campaign: what to do next on top, every creator under it, then the job post and the brief */
@Composable
fun CampaignScreen(route: EmployerRoute.Campaign) {
    val nav = LocalNav.current
    val id = route.id
    val changes = Changes["orders"]
    val one = resource("campaign", id, on = "campaigns") { Api.get<CampaignDetail>("/v1/employer/campaigns/$id") }
    var seen by rememberSaveable { mutableIntStateOf(changes) }
    LaunchedEffect(changes) { if (changes != seen) { seen = changes; one.reload() } }
    val plan = employerPlan().data
    val feePct = plan?.now?.buyerFeePct ?: fees().buyerPct
    var said by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(CampaignNews.said[id]) { CampaignNews.said.remove(id)?.let { said = it } }
    var finishing by rememberSaveable { mutableStateOf(false) }
    val change = action("change campaign")
    fun patch(words: String, vararg body: Pair<String, Any?>) = change.run {
        Api.patch<JsonElement>("/v1/employer/campaigns/$id", json(*body))
        finishing = false
        said = null
        Toasts.show(words)
        Changes.tell("campaigns", "jobs")
    }
    val c = one.data?.campaign
    val owed = one.data?.members.orEmpty().count { it.order?.status == OrderStatuss.AWAITING_PAYMENT && it.order.stuck != true && !it.isDemo }
    val ready = one.data?.members.orEmpty().any { it.order == null && it.status == CampaignMemberStatuss.APPLIED }
    val live = c != null && !c.ended
    Page(
        "แคมเปญ", onRefresh = { one.refresh() },
        actions = if (!live) null else ({ RoundIconButton("แก้แคมเปญ", { nav.open(EmployerRoute.CampaignEdit(id)) }, glyph = Glyph.Edit) }),
        bottom = if (!live || c.jobRemoved == true) null else ({ PillButton("ชวนครีเอเตอร์", { nav.open(EmployerRoute.CampaignInvite(id)) }, Modifier.fillMaxWidth(), kind = if (owed > 0 || ready) ButtonKind.Line else ButtonKind.Ink, size = ButtonSize.Large) }),
    ) {
        loaded(one, { EdityCard { SkeletonRows(5) } }) { d ->
            item("head") {
                Column(Modifier.padding(horizontal = Space.text), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Heading(d.campaign.title, style = Type.Xl2)
                    Facts(
                        Labels.campaignGoals[d.campaign.goal], d.campaign.payEach, "จ้างแล้ว ${d.members.count { it.order != null }} จาก ${(d.pack?.clipsTotal ?: d.campaign.creatorsWanted).toInt()} คน",
                        d.pack?.let { "ใช้แพ็กไป ${it.clipsUsed.toInt()} จาก ${it.clipsTotal.toInt()} คลิป" }, color = Palette.N700,
                    )
                }
            }
            said?.let { item("said") { Notice(it) } }
            if (d.campaign.jobRemoved == true) item("removed") { RemovedLine("ทีม Edity นำประกาศรับสมัครของแคมเปญนี้ออกแล้ว จึงชวนหรือจ้างคนเพิ่มไม่ได้ งานที่จ่ายเงินแล้วทำต่อได้ตามเดิม") }
            if (owed > 0) item("pay") { PayAll(owed) { nav.open(MarketRoute.Checkout(PaymentKinds.CAMPAIGN, id)) } }
            item("crew") { Crew(d, feePct) }
            item("board") {
                val open = d.campaign.jobOpen == true
                val gone = d.campaign.jobRemoved == true
                EdityCard {
                    CardHead("รับสมัครบนบอร์ดงาน", sub = if (gone) "ทีม Edity นำประกาศออกแล้ว เปิดรับสมัครไม่ได้" else if (open) "เปิดรับอยู่ ครีเอเตอร์ที่ยื่นเข้ามาจะขึ้นในรายชื่อนี้เอง" else if (d.campaign.ended) "ปิดรับแล้ว" else "ปิดอยู่ มีเฉพาะคนที่คุณชวน")
                    if (!finishing) CallError(change.error, Modifier.padding(top = 10.dp), EmployerRoute.EmployerPlan)
                    FlowRow(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (!d.campaign.ended && !gone) PillButton(if (open) "ปิดรับสมัคร" else "เปิดรับสมัคร", { patch(if (open) "ปิดรับสมัครแล้ว" else "เปิดรับสมัครบนบอร์ดงานแล้ว", "publish" to !open) }, kind = ButtonKind.Line, enabled = !change.busy)
                        if (!d.campaign.jobId.isNullOrEmpty()) PillButton("ดูประกาศ", { nav.open(MarketRoute.JobDetail(d.campaign.jobId)) }, kind = ButtonKind.Line)
                        if (d.campaign.ended) PillButton("เปิดแคมเปญอีกครั้ง", { patch("เปิดแคมเปญอีกครั้งแล้ว", "status" to "active") }, kind = ButtonKind.Line, enabled = !change.busy)
                        else PillButton("จบแคมเปญ", { finishing = true }, kind = ButtonKind.Line, enabled = !change.busy)
                    }
                }
            }
            item("terms") { CampaignTerms(d.campaign) }
        }
    }
    AskDialog(
        finishing, { change.error = null; finishing = false }, "จบแคมเปญนี้", "จบแคมเปญ", { patch("จบแคมเปญแล้ว", "status" to "completed") },
        text = "ประกาศจะปิดรับสมัคร และชวนหรือจ้างเพิ่มไม่ได้ งานที่จ้างไปแล้วเดินต่อจนเสร็จตามปกติ เปิดแคมเปญอีกครั้งได้ทุกเมื่อ", cancel = "ยังไม่จบ", busy = change.busy,
    ) { change.error?.let { Notice(it.message, tone = NoticeTone.Bad) } }
}

@Composable
private fun PayAll(n: Int, onPay: () -> Unit) = SkyCard {
    Heading("จ้างแล้ว $n คน ยังไม่ได้ชำระ")
    Text("งานเริ่มหลังเงินเข้า Safe Pay" + if (n > 1) " จ่ายรวมครั้งเดียวหรือแยกทีละคนก็ได้" else "", Modifier.padding(top = 4.dp), color = Palette.N700)
    if (AppConfig.now.features.payments) PillButton(if (n > 1) "ชำระทั้ง $n คน" else "ชำระเงิน", onPay, Modifier.fillMaxWidth().padding(top = 16.dp), size = ButtonSize.Large)
    else Text("ตอนนี้ยังไม่เปิดรับชำระเงิน", Modifier.padding(top = 10.dp), style = Type.Sm, color = Palette.N700)
}

/** everyone in the campaign */
@Composable
private fun Crew(d: CampaignDetail, feePct: Double) {
    val nav = LocalNav.current
    val c = d.campaign
    val ready = if (c.jobRemoved == true) 0 else d.members.count { it.order == null && it.status == CampaignMemberStatuss.APPLIED }
    val check = d.members.count { it.order?.status == OrderStatuss.DRAFT_SUBMITTED || it.order?.status == OrderStatuss.POSTED }
    val todo = listOfNotNull(if (ready > 0) "$ready คนพร้อมรับงาน กดจ้างคนที่ใช่ได้เลย" else null, if (check > 0) "$check งานรอคุณตรวจ" else null)
    EdityCard {
        if (d.members.isEmpty()) {
            if (c.ended) EmptyState("แคมเปญนี้จบแล้วโดยไม่ได้จ้างใคร", icon = DuoIcon.Users)
            else if (c.jobRemoved == true) EmptyState("ยังไม่มีครีเอเตอร์ในแคมเปญ", icon = DuoIcon.Users)
            else EmptyState(
                "ยังไม่มีครีเอเตอร์ในแคมเปญ", text = if (c.jobOpen == true) "ประกาศเปิดรับอยู่ คนที่สนใจจะขึ้นที่นี่เอง หรือจะชวนคนที่ชอบก่อนก็ได้" else "ชวนคนที่ชอบได้ทีละหลายคน หรือเปิดรับสมัครบนบอร์ดงาน",
                icon = DuoIcon.Users, action = "ให้ AI ช่วยหา", onAction = { nav.open(EmployerRoute.Find) },
            )
        } else {
            CardHead("ครีเอเตอร์ในแคมเปญ ${d.members.size}", sub = if (c.ended || todo.isEmpty()) null else todo.joinToString(" และ "))
            d.members.forEachIndexed { i, m -> key(m.id) { if (i > 0) Hairline(); MemberRow(d, m, feePct) } }
        }
    }
}

/** the brief and the terms everyone in the campaign works by */
@Composable
private fun CampaignTerms(c: Campaign) {
    val b = WrittenBrief(c.brief)
    val more = listOfNotNull(if (c.threeHooks) "เปิดคลิป 3 แบบ" else null, if (c.evergreen) "พูดแบบใช้ได้นาน" else null, if (c.editableHandoff) "ไฟล์โปรเจกต์ไปแก้ต่อ" else null)
    val lines = listOf(
        "สินค้า" to b.product.ifEmpty { c.productName }, "จุดขายที่ต้องพูด" to b.sellingPoints.joinToString("\n"), "ห้ามใช้คำเหล่านี้" to b.bannedClaims.joinToString("\n"), "ต้องเห็นในคลิป" to b.mustShow,
        "ความยาว" to if (b.seconds > 0) "ประมาณ ${b.seconds} วินาที" else "", "สิทธิ์ยิงแอด" to adDaysLabel(c.sparkAdsDays), "ขอเพิ่ม" to more.joinToString(", "), "ร่างแรก" to "ภายใน ${c.days.toInt()} วัน",
        "ข้อตกลงเพิ่มเติม" to c.agreementText, "รายละเอียดอื่น" to b.extra,
    ).filter { it.second.isNotEmpty() }
    EdityCard {
        CardHead("บรีฟและเงื่อนไข", sub = if (b.isEmpty) "ยังไม่ได้เขียนบรีฟ กดแก้แคมเปญเพื่อเติม ครีเอเตอร์จะได้รู้ว่าต้องทำอะไร" else null)
        SelectionContainer { Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) { lines.forEach { (name, text) -> Fact(name, text) } } }
        Text("สร้างเมื่อ ${thDate(c.createdAt)}", Modifier.padding(top = 14.dp), style = Type.Sm, color = Palette.Ink2)
    }
}
