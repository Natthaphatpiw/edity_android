package com.edity.app.market.job

import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.baht
import com.edity.app.core.format.whole
import com.edity.app.core.generated.Labels
import com.edity.app.core.media.pickMedia
import com.edity.app.core.state.Action
import com.edity.app.design.Avatar
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.CardHead
import com.edity.app.design.ChipFlow
import com.edity.app.design.Corner
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityCard
import com.edity.app.design.EdityTextField
import com.edity.app.design.Fill
import com.edity.app.design.Glyph
import com.edity.app.design.Hairline
import com.edity.app.design.Icon
import com.edity.app.design.Labelled
import com.edity.app.design.LinkButton
import com.edity.app.design.MoreLink
import com.edity.app.design.PairRow
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.Segmented
import com.edity.app.design.Space
import com.edity.app.design.StepperRow
import com.edity.app.design.SwitchRow
import com.edity.app.design.Text
import com.edity.app.design.TextArea
import com.edity.app.design.Type
import com.edity.app.design.VerifiedName
import com.edity.app.design.leaves
import com.edity.app.design.medium
import com.edity.app.design.press
import com.edity.app.design.raised
import com.edity.app.design.semibold
import com.edity.app.design.tabular
import com.edity.app.market.AdRightsDays
import com.edity.app.market.Fees
import com.edity.app.market.Folded
import com.edity.app.market.Points
import com.edity.app.market.Wish
import com.edity.app.market.adRights
import com.edity.app.market.hire.adDays
import com.edity.app.market.pct
import com.edity.app.market.top
import com.edity.app.nav.EmployerRoute
import com.edity.app.nav.LocalNav
import com.edity.app.shared.CallError
import com.edity.app.shared.ComplianceHints
import com.edity.app.shared.DayField
import com.edity.app.shared.NumberField
import com.edity.app.shared.PickField
import com.edity.app.shared.PickRow
import java.time.LocalDate

internal typealias Spots = Map<JobSpot, BringIntoViewRequester>

private fun Modifier.spot(spots: Spots, s: JobSpot) = bringIntoViewRequester(spots.getValue(s))

/** what is sold, without the two kinds of work that are not a product */
private val ProductCategories = Labels.marketCategories.toList().filter { it.first != "ugc" && it.first != "live" }

/** The post itself, written the way people write one: who says it, the words, the pictures, and the AI beside them */
@Composable
internal fun JobPostPart(d: JobDraft, spots: Spots, onWrite: () -> Unit, writing: Action) {
    val nav = LocalNav.current
    val f = d.f
    var pasting by rememberSaveable { mutableStateOf(false) }
    val pick = pickMedia(PickVisualMedia.ImageOnly, (JobForm.MaxPictures - f.pictures.size).coerceAtLeast(1)) { d.add(it) }
    EdityCard {
        val shop = d.employer
        if (shop != null) Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Avatar(shop.name, shop.logo, size = 44.dp)
            VerifiedName(shop.name, shop.verified, Modifier.weight(1f))
            MoreLink({ nav.open(EmployerRoute.EmployerProfile) }, "แก้ไข")
        }
        else EdityTextField(
            f.brandName, { d.f = f.copy(brandName = it) }, Modifier.spot(spots, JobSpot.BrandName), label = "ชื่อร้านหรือแบรนด์", help = "ครีเอเตอร์เห็นชื่อนี้บนประกาศ ครั้งต่อไปจะใช้ชื่อเดียวกัน",
            check = d.rule(JobSpot.BrandName), asked = d.asked, maxLength = 60,
        )
        Column(Modifier.padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
            TextArea(
                f.title, { d.f = f.copy(title = it) }, Modifier.spot(spots, JobSpot.Title), label = "หัวข้อ", placeholder = "เช่น หาครีเอเตอร์รีวิวเซรั่มวิตามินซี สายผิวแพ้ง่าย",
                check = d.rule(JobSpot.Title), asked = d.asked, minLines = 1, maxLines = 3, maxLength = JobForm.MaxTitle,
            )
            TextArea(
                f.body, { d.f = f.copy(body = it) }, Modifier.spot(spots, JobSpot.Body), label = "เล่างานให้ครีเอเตอร์ฟัง", placeholder = "กำลังหาครีเอเตอร์แบบไหน อยากให้ใครดู\nอยากได้คลิปแนวไหน โทนแบบไหน\nมีอะไรที่ต้องรู้ก่อนรับงาน",
                check = d.rule(JobSpot.Body), asked = d.asked, minLines = 7, maxLines = 18, maxLength = JobForm.MaxBody,
            )
            ComplianceHints("${f.title}\n${f.body}")
            PictureRow(f.pictures, d::drop, d::send)
        }
        FlowRow(Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PillButton(if (f.pictures.isEmpty()) "ใส่รูป" else "รูป ${f.pictures.size}/${JobForm.MaxPictures}", pick, kind = ButtonKind.Line, icon = DuoIcon.Image, enabled = f.pictures.size < JobForm.MaxPictures)
            PillButton(if (writing.busy) "กำลังเขียน" else "ให้ AI เขียนให้", onWrite, kind = ButtonKind.Sky, busy = writing.busy)
            PillButton("วางโพสต์เดิม", { pasting = true }, kind = ButtonKind.Line, enabled = !writing.busy)
        }
        Text("AI เขียนจากสินค้าและจุดขายด้านล่าง ใช้เครดิตตามจริง แก้ได้ทุกช่อง", Modifier.padding(top = 8.dp), style = Type.Sm, color = Palette.Ink2)
        CallError(writing.error, Modifier.padding(top = 10.dp))
        if (d.ai != null || d.read) Column(Modifier.padding(top = 14.dp).fillMaxWidth().background(Palette.NoteSky, Corner.field).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(if (d.read) "แยกลงช่องให้แล้ว ตรวจและเติมช่องที่โพสต์เดิมไม่ได้บอก" else "เขียนให้แล้ว อ่านและแก้ก่อนลงประกาศ", Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = Type.Sm.medium)
            d.ai?.complianceWarnings?.takeIf { it.isNotEmpty() }?.let { Points(it, small = true) }
            if (d.before != null) LinkButton("เอาที่ฉันเขียนไว้กลับมา", d::undo, Modifier.offset(x = (-8).dp))
        }
    }
    OldPostSheet(pasting, { pasting = false }, d)
}

/** what stands under the post: a chip for each fact, and one of them open at a time */
@Composable
internal fun JobFactsPart(d: JobDraft, spots: Spots) {
    val wrong = if (d.asked) d.wrong.keys.mapNotNull { it.part } else emptyList()
    EdityCard {
        CardHead("ข้อมูลที่ขึ้นใต้โพสต์")
        FlowRow(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            JobPart.entries.forEach { p -> FactChip(p.title, d.f.words(p), d.part == p, p in wrong || p == JobPart.Product && d.needsName) { d.part = if (d.part == p) null else p } }
        }
        d.part?.let { part ->
            Hairline(Modifier.padding(vertical = 18.dp))
            Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                when (part) {
                    JobPart.Product -> ProductFields(d, spots)
                    JobPart.Goal -> Column(Modifier.selectableGroup()) {
                        Labels.jobGoal.toList().forEachIndexed { i, (id, name) ->
                            if (i > 0) Hairline()
                            PickRow(name, d.f.goal == id, { d.pick(id) }, sub = Labels.jobGoalSub[id])
                        }
                    }
                    JobPart.Budget -> BudgetFields(d, spots)
                    JobPart.People -> StepperRow("รับกี่คน", d.f.people.toInt(), { d.f = d.f.copy(creatorsWanted = it.toDouble()) }, 1..50, "คน")
                    JobPart.Due -> DueFields(d, spots)
                    JobPart.Platforms -> Labelled(if (d.f.goal == "ugc_ads") "จะเอาคลิปไปใช้ที่ไหน" else "ให้ลงช่องทางไหน", Modifier.spot(spots, JobSpot.Platforms), error = d.said(JobSpot.Platforms)) {
                        ChipFlow(
                            Labels.platforms.toList(), { it in d.f.platforms }, { d.f = d.f.copy(platforms = if (it in d.f.platforms) d.f.platforms - it else d.f.platforms + it) },
                            enabled = { d.f.platforms.size < 4 },
                        )
                    }
                    JobPart.Followers -> NumberField("ผู้ติดตามขั้นต่ำ (ไม่บังคับ)", d.f.followerMin, { d.f = d.f.copy(followerMin = it) }, suffix = "คน", placeholder = "ไม่กำหนด", help = "เว้นว่างไว้ถ้ารับทุกขนาดช่อง", ime = ImeAction.Done)
                }
            }
        }
    }
}

/** a fact and what it is now. Open: an ink edge and the arrow up; red while something in it is wrong */
@Composable
private fun FactChip(name: String, value: String, open: Boolean, bad: Boolean, onClick: () -> Unit) = Row(
    Modifier.raised(Corner.pill)
        .then(if (bad || open) Modifier.border(1.5.dp, if (bad) Palette.Bad else Palette.Ink, Corner.pill) else Modifier)
        .press(Corner.pill, onClick = onClick).semantics(mergeDescendants = true) { stateDescription = if (bad) "ต้องแก้" else if (open) "เปิดอยู่" else "ปิดอยู่" }
        .heightIn(min = 48.dp).padding(horizontal = 16.dp, vertical = 4.dp),
    horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically,
) {
    Text(name, style = Type.Sm, color = if (bad) Palette.Bad else Palette.Ink2, maxLines = 1)
    Text(value, Modifier.weight(1f, fill = false), style = Type.Sm.medium.tabular, color = if (bad) Palette.Bad else Palette.Ink, maxLines = if (LocalDensity.current.fontScale > 1.4f) 2 else 1)
    Icon(if (open) Glyph.Up else Glyph.Down, size = 14.dp, tint = if (bad) Palette.Bad else Palette.Ink2)
}

@Composable
private fun ProductFields(d: JobDraft, spots: Spots) {
    val f = d.f
    EdityTextField(
        f.product, { d.f = f.copy(product = it) }, Modifier.spot(spots, JobSpot.Product), label = "ชื่อสินค้าหรือบริการ", placeholder = "เช่น เซรั่มวิตามินซี 30 มล.",
        error = if (d.needsName) "ใส่ชื่อสินค้าก่อน AI จะได้เขียนถูก" else null, check = d.rule(JobSpot.Product), asked = d.asked, maxLength = 120,
    )
    PickField("หมวดสินค้า", ProductCategories, f.category, { d.f = f.copy(category = it) })
    TextArea(f.sellingLines, { d.f = f.copy(sellingLines = it) }, label = "จุดขายที่อยากให้พูด (ไม่บังคับ)", placeholder = "ซึมไว ไม่เหนียว\nผิวแพ้ง่ายใช้ได้", help = "บรรทัดละ 1 ข้อ เรียงจากสำคัญที่สุด")
    ComplianceHints("${f.product}\n${f.sellingLines}")
    SwitchRow(
        "ส่งสินค้าให้ครีเอเตอร์", f.sendsProduct, { d.f = f.copy(sendsProduct = it) }, enabled = f.dealType != "barter",
        sub = if (f.dealType == "barter") "งานแลกสินค้าต้องส่งสินค้าให้เสมอ" else "เปิดแล้วกำหนดส่งจะเริ่มนับตอนครีเอเตอร์ได้รับของ",
    )
}

@Composable
private fun BudgetFields(d: JobDraft, spots: Spots) {
    val f = d.f
    if (f.goal == "organic" || f.goal == "ugc_ads") Segmented(listOf(false to "จ่ายต่อคลิป", true to Labels.dealTypes["retainer"].orEmpty()), f.monthly, { d.f = f.copy(monthly = it) })
    // the two belong together: their one line speaks up once both were left
    var left by rememberSaveable { mutableStateOf(false) }
    val upsideDown = f.budgetMax > 0 && f.budgetMin > f.budgetMax
    val bad = d.wrong[JobSpot.Budget].takeIf { d.asked || left && upsideDown }
    Labelled(
        null, Modifier.spot(spots, JobSpot.Budget).leaves { left = true }, error = bad,
        help = when (f.dealType) {
            "affiliate" -> "ถ้าจ่ายเฉพาะค่าคอม ใส่ 0 ได้ แล้วบอกอัตราค่าคอมในรายละเอียด"
            "barter" -> "ถ้าให้เฉพาะสินค้า ใส่ 0 ได้"
            "retainer" -> "ค่าจ้างต่อเดือน ต่อครีเอเตอร์ 1 คน"
            else -> "ค่าจ้างต่อครีเอเตอร์ 1 คน ครีเอเตอร์จะเสนอราคาในช่วงนี้"
        },
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            NumberField("งบต่ำสุด", f.budgetMin, { d.f = f.copy(budgetMin = it) }, Modifier.weight(1f), suffix = "บาท")
            NumberField("งบสูงสุด", f.budgetMax, { d.f = f.copy(budgetMax = it) }, Modifier.weight(1f), suffix = "บาท", ime = ImeAction.Done)
        }
    }
    BudgetCoach(d)
}

@Composable
private fun DueFields(d: JobDraft, spots: Spots) {
    val due = d.f.due
    DayField("ส่งงานภายใน", due, { d.f = d.f.copy(due = it) }, Modifier.spot(spots, JobSpot.Due), from = LocalDate.now(), clears = false, error = d.said(JobSpot.Due))
    SwitchRow(
        "งานด่วน ส่งภายใน 48 ชั่วโมง", due != null && due <= dayFromNow(2), { d.f = d.f.copy(due = dayFromNow(if (it) 2 else 14)) },
        sub = "ประกาศจะติดป้ายงานด่วน ครีเอเตอร์อาจเสนอราคาสูงกว่าปกติ",
    )
}

private val Lengths = listOf(0 to "แล้วแต่ครีเอเตอร์", 15 to "15 วินาที", 30 to "30 วินาที", 45 to "45 วินาที", 60 to "60 วินาที", 90 to "90 วินาที")

/** what most posts leave as it is, behind one line that says how it stands */
@Composable
internal fun JobMorePart(d: JobDraft, spots: Spots) {
    val f = d.f
    EdityCard(padding = PaddingValues(horizontal = Space.card, vertical = 10.dp)) {
        Folded(
            "ตั้งค่าเพิ่ม", d.more, { d.more = it }, style = Type.Lg.semibold,
            sub = "ต้องส่ง ${f.deliverables.size} อย่าง, ${adRights(f.adDays.toDouble())}, ${if (f.agreement.isBlank()) "ใช้ข้อตกลงมาตรฐาน" else "มีข้อตกลงเพิ่ม"}",
        ) {
            Column(Modifier.padding(top = 12.dp, bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                TextArea(
                    f.deliverableLines, { d.f = f.copy(deliverableLines = it) }, Modifier.spot(spots, JobSpot.Deliverables), label = "สิ่งที่ต้องส่ง",
                    help = "บรรทัดละ 1 ข้อ ไม่เกิน 8 ข้อ ใช้เป็นข้อตกลงและรายการตรวจตอนส่งร่าง", check = d.rule(JobSpot.Deliverables), asked = d.asked, minLines = 2, maxLines = 8,
                )
                EdityTextField(
                    f.referenceUrl, { d.f = f.copy(referenceUrl = it) }, Modifier.spot(spots, JobSpot.Reference), label = "ลิงก์คลิปตัวอย่าง (ไม่บังคับ)", placeholder = "วางลิงก์จาก TikTok, Instagram หรือ YouTube",
                    help = "คลิปแนวที่อยากได้ ช่วยให้เข้าใจตรงกันเร็วขึ้น", check = d.rule(JobSpot.Reference), asked = d.asked, keyboard = KeyboardType.Uri, maxLength = 300,
                )
                Subject("กติกาของคลิป", "ครีเอเตอร์จะเห็นเป็นรายการเช็กก่อนส่งร่าง ยิ่งชัดยิ่งแก้น้อยรอบ")
                RuleFields(d)
                Subject("สิทธิ์ใช้คลิป")
                RightsFields(d)
                Subject("ข้อตกลง")
                AgreementFields(d)
            }
        }
    }
}

@Composable
private fun Subject(title: String, sub: String? = null) {
    Hairline()
    CardHead(title, sub = sub)
}

/** what the clip has to follow */
@Composable
private fun RuleFields(d: JobDraft) {
    val f = d.f
    TextArea(f.bannedLines, { d.f = f.copy(bannedLines = it) }, label = "คำหรือคำอ้างที่ห้ามพูด (ไม่บังคับ)", placeholder = "ห้ามบอกว่ารักษาสิว\nห้ามเทียบกับแบรนด์อื่น", help = "บรรทัดละ 1 ข้อ")
    TextArea(f.mustShow, { d.f = f.copy(mustShow = it) }, label = "สิ่งที่ต้องเห็นในคลิป (ไม่บังคับ)", placeholder = "เช่น ฉลากหน้าขวด และตอนทาจริง", minLines = 1, maxLines = 3, maxLength = 300)
    Labelled("ความยาวคลิป") { ChipFlow(Lengths, { it == f.seconds }, { d.f = f.copy(seconds = it) }) }
    Column {
        SwitchRow(Wish.ThreeHooks, f.threeHooks, { d.f = f.copy(threeHooks = it) }, sub = Wish.ThreeHooksSub)
        SwitchRow(Wish.Evergreen, f.evergreen, { d.f = f.copy(evergreen = it) }, sub = Wish.EvergreenSub)
    }
}

/** what the brand may do with the clip */
@Composable
private fun RightsFields(d: JobDraft) {
    val f = d.f
    Labelled("แบรนด์นำคลิปไปยิงแอดได้นานแค่ไหน", help = if (f.goal == "ugc_ads" && f.adDays == 0) "งานนี้เป็นคลิปไว้ยิงแอด เลือกระยะเวลาไว้ด้วย" else "ครีเอเตอร์จะคิดราคารวมสิทธิ์นี้") {
        ChipFlow(AdRightsDays, { it == f.adDays }, { d.f = f.copy(adDays = it) })
    }
    EdityTextField(f.usageRights, { d.f = f.copy(usageRights = it) }, label = "ใช้ที่อื่นด้วยไหม (ไม่บังคับ)", placeholder = "เช่น ลงเพจร้านและหน้าสินค้า", maxLength = 120)
    SwitchRow(
        "ขอไฟล์โปรเจกต์ด้วย +${baht(Fees.now.editableHandoffThb)} ต่อคน", f.editableHandoff, { d.f = f.copy(editableHandoff = it) },
        sub = "เปิดใน Edity แล้วแก้ข้อความ ราคา หรือช่วงเปิดคลิปเองได้ โดยไม่ต้องถ่ายใหม่",
    )
}

@Composable
private fun AgreementFields(d: JobDraft) {
    val f = d.f
    TextArea(
        f.agreement, { d.f = f.copy(agreement = it) }, label = "ข้อตกลงเพิ่มเติม (ไม่บังคับ)", placeholder = "เช่น ห้ามรับงานแบรนด์คู่แข่งใน 30 วัน",
        help = "Edity ใส่ข้อตกลงมาตรฐาน 5 ข้อให้แล้ว: สิ่งที่ส่ง กำหนดส่ง รอบแก้ สิทธิ์ยิงแอด และการจ่ายเงิน", maxLength = 3000,
    )
    val written = d.ai?.agreementText.orEmpty()
    if (written.isNotBlank() && f.agreement.isEmpty()) Folded("ดูข้อตกลงที่ AI ร่างไว้") {
        Fill { Text(written, style = Type.Sm) }
        PillButton("ใช้ข้อความนี้", { d.f = f.copy(agreement = written.take(3000)) }, Modifier.padding(top = 10.dp), kind = ButtonKind.Line, size = ButtonSize.Small)
    }
}

/** what the numbers add up to, and the range the AI suggested for this brief */
@Composable
private fun BudgetCoach(d: JobDraft) {
    val f = d.f
    val lo = d.ai?.recommendedBudgetMin ?: 0.0
    val hi = d.ai?.recommendedBudgetMax ?: 0.0
    val suggests = hi > 0 && lo <= hi
    if (f.top <= 0 && !suggests) return
    val asks = listOfNotNull(if (f.adDays > 0) "สิทธิ์ยิงแอด" else null, if (f.threeHooks) "ช่วงเปิด 3 แบบ" else null, if (f.editableHandoff) "ไฟล์โปรเจกต์" else null).joinToString(" และ ")
    Fill(padding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)) {
        if (f.top > 0) {
            PairRow("จ่ายสูงสุดรวม", baht(d.most), strong = true)
            Text("สำหรับ ${f.people.whole} คน รวมค่าบริการ ${pct(d.fee)}${if (f.editableHandoff) " และไฟล์โปรเจกต์" else ""}", style = Type.Sm, color = Palette.Ink2)
        }
        if (suggests) Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("AI แนะนำงบต่อคน ${baht(lo)} ถึง ${baht(hi)}", Modifier.weight(1f), style = Type.Sm)
            LinkButton("ใช้ช่วงนี้", { d.f = f.copy(budgetMin = lo, budgetMax = hi) })
        }
        if (f.top > 0 && asks.isNotEmpty()) Text("งานนี้ขอ${asks}ด้วย ครีเอเตอร์จะคิดราคารวมส่วนนี้", Modifier.padding(top = 4.dp), style = Type.Sm, color = Palette.Ink2)
    }
}
