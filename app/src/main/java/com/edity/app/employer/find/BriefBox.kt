package com.edity.app.employer.find

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.number
import com.edity.app.core.generated.Labels
import com.edity.app.core.generated.MatchRequest
import com.edity.app.core.generated.UserStatuss
import com.edity.app.core.session.Session
import com.edity.app.core.state.Changes
import com.edity.app.core.state.action
import com.edity.app.design.BottomSheet
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.ChipFlow
import com.edity.app.design.DuoIcon
import com.edity.app.design.ListRow
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.Text
import com.edity.app.design.TextArea
import com.edity.app.design.Type
import com.edity.app.employer.EmployerPlanState
import com.edity.app.employer.PlanLimit
import com.edity.app.employer.employerPlan
import com.edity.app.hub.planner.open
import com.edity.app.nav.EmployerRoute
import com.edity.app.nav.LocalNav
import com.edity.app.shared.CallError
import com.edity.app.shared.NumberField
import com.edity.app.shared.PickField
import com.edity.app.shared.jsonSaver

/** The employer describes the work and Edity proposes up to five creators. [remembers]: the brief of the last answer stays in the box */
@Composable
internal fun BriefBox(modifier: Modifier = Modifier, remembers: Boolean = false) {
    val nav = LocalNav.current
    val plan = employerPlan()
    val find = action("match")
    var r by rememberSaveable(stateSaver = jsonSaver()) { mutableStateOf(MatchStore.last?.request?.takeIf { remembers } ?: MatchRequest()) }
    var more by rememberSaveable { mutableStateOf(false) }
    var trouble by rememberSaveable { mutableStateOf<String?>(null) }
    val picked = listOf(r.category, r.platform, r.budgetMax, r.followerMin, r.dealType).count { it != null }

    fun start() {
        val brief = r.brief.trim()
        trouble = when {
            brief.isEmpty() -> "ยังไม่ได้เล่างาน บอกว่าขายอะไร ขายให้ใคร และอยากได้คลิปแบบไหน อย่างน้อย ${MatchLimits.BriefMin} ตัวอักษร"
            brief.length < MatchLimits.BriefMin -> "เล่าเพิ่มอีกนิด อย่างน้อย ${MatchLimits.BriefMin} ตัวอักษร ตอนนี้มี ${brief.length} ตัว"
            else -> null
        }
        if (trouble == null) find.run {
            MatchStore.find(r.copy(brief = brief))
            nav.open(EmployerRoute.MatchResults)
            Changes.tell("employer plan")
            Session.refreshCredits()
        }
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        TextArea(
            r.brief, { r = r.copy(brief = it); trouble = null }, label = "เล่าว่าขายอะไร ขายให้ใคร และอยากได้คลิปแบบไหน",
            placeholder = "เช่น ขายสบู่สมุนไพรทำมือ ลูกค้าเป็นคนผิวแพ้ง่ายอายุ 25-40 อยากได้คลิปรีวิวใช้จริง พูดตรง ๆ ลง TikTok งบคนละไม่เกิน 3,000 บาท",
            error = trouble, enabled = !find.busy, minLines = 4, maxLines = 9, maxLength = MatchLimits.BriefMax,
        )
        ChipFlow(MatchLimits.examples.map { (name, text) -> text to name }, { it == r.brief }, { r = r.copy(brief = it); trouble = null }, Modifier.semantics { contentDescription = "ลองจากตัวอย่าง" }, enabled = { !find.busy })
        ListRow("ตั้งเงื่อนไขเพิ่ม", sub = if (picked > 0) "ตั้งไว้ $picked ข้อ" else null, icon = DuoIcon.Sliders, enabled = !find.busy, onClick = { more = true })
        find.error?.takeIf { !it.needsPlan }?.let { CallError(it) }
        PillButton(if (find.busy) "กำลังหา" else "หาครีเอเตอร์จากบรีฟนี้", ::start, Modifier.fillMaxWidth(), size = ButtonSize.Large, busy = find.busy)
        Text(if (find.busy) "กำลังอ่านบรีฟและโปรไฟล์ครีเอเตอร์ ใช้เวลาราว 10 วินาที" else cost(plan.data), style = Type.Sm, color = Palette.Ink2)
    }
    MatchConditions(more, { more = false }, r) { r = it }
    PlanLimit(find.error) { find.error = null }
}

@Composable
private fun cost(plan: EmployerPlanState?): String {
    val most = plan?.now?.aiMatchesPerMonth?.toInt() ?: -1
    val used = if (plan != null && most >= 0) "เดือนนี้ใช้ไป ${plan.matchesThisMonth.toInt().coerceAtMost(most)} จาก $most ครั้ง " else ""
    val user = Session.user
    if (user?.status == UserStatuss.TRIAL) return used + "บัญชีทดลองใช้ฟรี หาครีเอเตอร์ด้วย AI ได้โดยไม่ตัดเครดิต"
    return used + "ใช้ประมาณ 2 เครดิตต่อครั้ง" + (user?.let { " ตอนนี้คุณมี ${number(it.credits)} เครดิต" } ?: "") + " ถ้าเครดิตไม่พอ Edity ยังจัดอันดับให้จากข้อมูลในโปรไฟล์ แต่ AI จะไม่ได้อ่านบรีฟ"
}

@Composable
private fun MatchConditions(open: Boolean, onClose: () -> Unit, r: MatchRequest, onChange: (MatchRequest) -> Unit) {
    fun any(of: Map<String, String>) = listOf("" to "ไม่กำหนด") + of.toList()
    BottomSheet(
        open, onClose, "ตั้งเงื่อนไขเพิ่ม", help = "ไม่บังคับ",
        bottom = {
            PillButton("ใช้เงื่อนไขนี้", onClose, Modifier.fillMaxWidth(), size = ButtonSize.Large)
            PillButton("ล้างเงื่อนไข", { onChange(MatchRequest(brief = r.brief)) }, Modifier.fillMaxWidth(), kind = ButtonKind.Line, size = ButtonSize.Large)
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
            PickField("หมวดสินค้า", any(Labels.marketCategories), r.category.orEmpty(), { onChange(r.copy(category = it.ifEmpty { null })) })
            PickField("ช่องทางที่อยากให้ลง", any(Labels.platforms), r.platform.orEmpty(), { onChange(r.copy(platform = it.ifEmpty { null })) })
            NumberField("งบต่อครีเอเตอร์ 1 คน", r.budgetMax ?: 0.0, { onChange(r.copy(budgetMax = it.takeIf { n -> n > 0 })) }, suffix = "บาท", placeholder = "เช่น 3000", help = "เว้นว่างไว้ถ้าไม่กำหนด", ime = ImeAction.Done)
            PickField("ผู้ติดตามขั้นต่ำ", MatchLimits.followers, (r.followerMin ?: 0.0).toInt(), { onChange(r.copy(followerMin = it.toDouble().takeIf { n -> n > 0 })) })
            PickField("รูปแบบค่าตอบแทน", any(Labels.dealTypes), r.dealType.orEmpty(), { onChange(r.copy(dealType = it.ifEmpty { null })) })
        }
    }
}
