package com.edity.app.employer.campaign

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.baht
import com.edity.app.core.generated.CampaignGoals
import com.edity.app.core.generated.EmployerPlanInfo
import com.edity.app.core.generated.Labels
import com.edity.app.core.generated.UgcPackDef
import com.edity.app.design.ButtonKind
import com.edity.app.design.ChipFlow
import com.edity.app.design.Corner
import com.edity.app.design.EdityTextField
import com.edity.app.design.Hairline
import com.edity.app.design.Heading
import com.edity.app.design.Labelled
import com.edity.app.design.OptionCard
import com.edity.app.design.PairRow
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.SkyCard
import com.edity.app.design.StepperRow
import com.edity.app.design.SwitchRow
import com.edity.app.design.Text
import com.edity.app.design.TextArea
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.design.tabular
import com.edity.app.employer.ProductCategories
import com.edity.app.hub.kit.clips
import com.edity.app.market.AdRightsDays
import com.edity.app.market.FormCard
import com.edity.app.market.Points
import com.edity.app.market.fees
import com.edity.app.market.pct
import com.edity.app.shared.ChipPicks
import com.edity.app.shared.NumberField
import com.edity.app.shared.PickField

internal typealias CampaignSpots = Map<Part, BringIntoViewRequester>

private fun Modifier.at(spots: CampaignSpots, part: Part) = bringIntoViewRequester(spots.getValue(part))

@Composable
internal fun CampaignProductStep(d: CampaignDraft, set: (CampaignDraft) -> Unit, says: CampaignSays, spots: CampaignSpots, packed: Boolean, agency: Boolean) {
    FormCard("อยากได้งานแบบไหน") {
        EdityTextField(d.product, { set(d.copy(product = it)) }, Modifier.at(spots, Part.Product), label = "ชื่อสินค้า", placeholder = "เช่น สบู่สมุนไพรบ้านสวน", check = says.check(Part.Product), asked = says.asked, maxLength = 120, ime = ImeAction.Next)
        EdityTextField(d.title, { set(d.copy(title = it)) }, Modifier.at(spots, Part.Title), label = "ชื่อแคมเปญ", placeholder = "เช่น รีวิวสบู่สมุนไพร ใช้จริง 7 วัน", help = "ครีเอเตอร์เห็นชื่อนี้ในคำชวนและบนบอร์ดงาน", check = says.check(Part.Title), asked = says.asked, maxLength = 120, ime = ImeAction.Next)
        if (agency) EdityTextField(d.brandName, { set(d.copy(brandName = it)) }, label = "แบรนด์ของลูกค้า (ไม่บังคับ)", help = "ขึ้นแทนชื่อคุณในแคมเปญนี้ เว้นว่างไว้จะใช้ชื่อในข้อมูลนายจ้าง", maxLength = 60)
        if (!packed) Labelled("รูปแบบงาน") {
            Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Labels.campaignGoals.forEach { (id, name) -> OptionCard(name, d.goal == id, { set(d.copy(goal = id)) }, text = GoalHelp[id]) }
            }
        }
        PickField("หมวดสินค้า", ProductCategories.toList(), d.category, { set(d.copy(category = it)) })
        Labelled("ช่องทาง", help = "เลือกได้ไม่เกิน 4", error = says.error(Part.Platforms), modifier = Modifier.at(spots, Part.Platforms)) { ChipPicks(Labels.platforms, d.platforms, { set(d.copy(platforms = it)) }, most = 4) }
    }
}

@Composable
internal fun CampaignBriefStep(d: CampaignDraft, set: (CampaignDraft) -> Unit, says: CampaignSays, spots: CampaignSpots, warnings: List<String>, onWarnings: (List<String>) -> Unit, fixedPrice: Boolean) {
    var writing by rememberSaveable { mutableStateOf(false) }
    FormCard("บอกครีเอเตอร์ว่าต้องทำอะไร", sub = "บรีฟนี้ตามไปถึงห้องงานของครีเอเตอร์ทุกคน เขียนสั้นและเจาะจงได้ผลกว่าเขียนยาว") {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            PillButton("ให้ AI ร่างให้", { writing = true }, kind = ButtonKind.Sky)
            Text("หรือกรอกเองด้านล่าง", Modifier.weight(1f), style = Type.Sm, color = Palette.Ink2)
        }
        if (warnings.isNotEmpty()) Column(Modifier.fillMaxWidth().background(Palette.WarnTint, Corner.inner).padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("AI เตือนเรื่องที่ควรระวัง", style = Type.Sm.medium)
            Points(warnings, small = true)
        }
        TextArea(d.points, { set(d.copy(points = it)) }, Modifier.at(spots, Part.Points), label = "จุดขายที่ต้องพูด", placeholder = "ไม่มีน้ำหอม\nก้อนหนึ่งใช้ได้ราวหนึ่งเดือน", help = "บรรทัดละข้อ เรียงจากสำคัญที่สุด", check = says.check(Part.Points), asked = says.asked, minLines = 4, maxLines = 10, maxLength = 2000)
        TextArea(d.banned, { set(d.copy(banned = it)) }, label = "คำหรือคำอ้างที่ห้ามใช้ (ไม่บังคับ)", placeholder = "รักษาสิว\nขาวใน 7 วัน", help = "บรรทัดละข้อ โดยเฉพาะสินค้าที่ อย. ดูแล", minLines = 3, maxLines = 8, maxLength = 2000)
        TextArea(d.mustShow, { set(d.copy(mustShow = it)) }, label = "ต้องเห็นอะไรในคลิป (ไม่บังคับ)", placeholder = "เช่น ฉลากหน้ากล่อง และเนื้อสบู่ตอนขึ้นฟอง", minLines = 1, maxLines = 3, maxLength = 300)
        NumberField("ความยาวคลิป (ไม่บังคับ)", d.lengthSec, { set(d.copy(lengthSec = it)) }, suffix = "วินาที", placeholder = "เช่น 30", help = "เว้นว่างไว้ให้ครีเอเตอร์เลือกเอง", max = 600.0)
        TextArea(d.extra, { set(d.copy(extra = it)) }, label = "รายละเอียดอื่น (ไม่บังคับ)", placeholder = "โทนคลิป ตัวอย่างที่ชอบ หรือสิ่งที่อยากให้เลี่ยง", minLines = 4, maxLines = 12, maxLength = 2000)
        Column {
            SwitchRow("ใช้ได้นาน", d.evergreen, { set(d.copy(evergreen = it)) }, sub = "ไม่พูดถึงโปรโมชันหรือวันที่ คลิปจะได้ไม่หมดอายุ")
            Hairline()
            SwitchRow("ขอแบบเปิดคลิป 3 แบบ", d.threeHooks, { set(d.copy(threeHooks = it)) }, sub = "เรื่องเดียวกัน เปิด 3 แบบ รวม 3 ไฟล์ เอาไว้ลองว่าแบบไหนคนหยุดดู")
        }
    }
    SmartBrief(writing, { writing = false }, d, fixedPrice) { next, found -> set(next); onWarnings(found) }
}

@Composable
internal fun CampaignMoneyStep(d: CampaignDraft, set: (CampaignDraft) -> Unit, says: CampaignSays, spots: CampaignSpots, plan: EmployerPlanInfo, most: Int, packed: Boolean, isNew: Boolean) {
    val barter = d.goal == CampaignGoals.BARTER
    FormCard("ค่าจ้าง สิทธิ์ และเวลา") {
        if (!packed) {
            NumberField(if (barter) "เงินเพิ่มต่อคน (ไม่บังคับ)" else "ค่าจ้างต่อคน", d.budget, { set(d.copy(budget = it)) }, Modifier.at(spots, Part.Budget), suffix = "บาท", help = "ครีเอเตอร์เสนอราคาอื่นได้ คุณเลือกว่าจะจ้างใคร", check = says.check(Part.Budget), asked = says.asked)
            StepperRow("อยากได้กี่คน", d.wanted.toInt(), { set(d.copy(wanted = it.toDouble())) }, 1..most.coerceAtLeast(1), "คน", Modifier.at(spots, Part.Wanted), help = "แพ็กเกจ${plan.name}ได้ไม่เกิน ${plan.maxCreatorsPerCampaign.toInt()} คน", error = says.error(Part.Wanted))
            Labelled("สิทธิ์เอาคลิปไปยิงแอด", help = "เขียนลงข้อตกลงของทุกงานให้เอง ครีเอเตอร์มักคิดค่าจ้างเพิ่มตามจำนวนวัน") { ChipFlow(AdRightsDays, { it == d.sparkAdsDays.toInt() }, { set(d.copy(sparkAdsDays = it.toDouble())) }) }
            SwitchRow("ขอไฟล์โปรเจกต์ไปแก้ต่อ", d.editableHandoff, { set(d.copy(editableHandoff = it)) }, sub = "${baht(fees().editableHandoffThb)} ต่อคน เปิดใน Edity แล้วเปลี่ยนข้อความหรือตัดใหม่เองได้")
        }
        StepperRow("ส่งร่างแรกภายใน", d.days.toInt(), { set(d.copy(days = it.toDouble())) }, 1..60, "วัน", Modifier.at(spots, Part.Days), help = if (d.sendsProduct) "นับจากวันที่ครีเอเตอร์ได้รับสินค้า" else "นับจากวันที่เริ่มงาน", error = says.error(Part.Days))
        SwitchRow("ส่งสินค้าให้ครีเอเตอร์", d.sendsProduct, { set(d.copy(sendsProduct = it)) }, sub = "ใส่เลขพัสดุของแต่ละคนได้ในหน้าแคมเปญหลังจ้าง")
        TextArea(d.agreementText, { set(d.copy(agreementText = it)) }, label = "ข้อตกลงเพิ่มเติม (ไม่บังคับ)", placeholder = "เช่น ไม่ต้องคืนสินค้า", help = "รอบแก้ การจ่ายเงิน และสิทธิ์ยิงแอดมีในข้อตกลงมาตรฐานแล้ว", minLines = 3, maxLines = 10, maxLength = 3000)
        if (isNew) SwitchRow("เปิดรับสมัครบนบอร์ดงานด้วย", d.publish, { set(d.copy(publish = it)) }, sub = "ครีเอเตอร์ที่สนใจยื่นเข้ามาเอง ไม่มีค่าลงประกาศ ปิดรับเมื่อไรก็ได้")
    }
}

/** what it will cost, before it is made */
@Composable
internal fun CampaignSummary(d: CampaignDraft, plan: EmployerPlanInfo, pack: UgcPackDef?, clips: Double?) {
    val cost = CampaignCost(d.budget, d.editableHandoff, plan.buyerFeePct)
    val barter = d.goal == CampaignGoals.BARTER
    SkyCard {
        Heading(d.title.trim().ifEmpty { "แคมเปญของคุณ" }, Modifier.padding(bottom = 10.dp), maxLines = 3)
        PairRow("รูปแบบงาน", Labels.campaignGoals[d.goal].orEmpty())
        if (pack != null) {
            PairRow("จำนวนคลิป", "${(clips ?: pack.clips).toInt()} คลิป")
            PairRow("ครีเอเตอร์ได้รับข้อเสนอ", "${baht(pack.creatorThb)} ต่อคลิป")
            PairRow("สิทธิ์ยิงแอด", adDaysLabel(pack.adDays))
            PairRow("ไฟล์โปรเจกต์ไปแก้ต่อ", if (pack.editableHandoff) "ได้" else "ไม่รวม")
            return@SkyCard
        }
        PairRow("อยากได้กี่คน", "${d.wanted.toInt()} คน")
        PairRow(if (barter) "เงินเพิ่มต่อคน" else "ค่าจ้างต่อคน", if (d.budget > 0) baht(d.budget) else if (barter) "ไม่มี" else "ยังไม่ได้ใส่")
        if (d.budget <= 0) return@SkyCard
        if (cost.project > 0) PairRow("ไฟล์โปรเจกต์", baht(cost.project))
        PairRow("ค่าบริการ ${pct(plan.buyerFeePct)}", baht(cost.fee))
        Hairline(Modifier.padding(vertical = 4.dp))
        PairRow("คุณจ่ายต่อคน", baht(cost.total), strong = true)
        if (d.wanted > 1) Text("ถ้าจ้างครบ ${d.wanted.toInt()} คน ประมาณ ${baht(cost.total * d.wanted)} จ่ายเฉพาะคนที่กดจ้างจริง ครีเอเตอร์อาจเสนอราคาอื่นมาได้", Modifier.padding(top = 8.dp), style = Type.Sm.tabular, color = Palette.N700)
    }
}
