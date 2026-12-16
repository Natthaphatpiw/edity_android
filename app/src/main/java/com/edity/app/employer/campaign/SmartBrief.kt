package com.edity.app.employer.campaign

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.baht
import com.edity.app.core.generated.SmartBriefDraft
import com.edity.app.core.net.Api
import com.edity.app.core.net.json
import com.edity.app.core.session.Session
import com.edity.app.core.state.action
import com.edity.app.design.BottomSheet
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.EdityTextField
import com.edity.app.design.Fill
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.Text
import com.edity.app.design.TextArea
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.design.semibold
import com.edity.app.design.tabular
import com.edity.app.market.Points
import com.edity.app.nav.EmployerRoute
import com.edity.app.shared.CallError
import com.edity.app.shared.jsonSaver
import kotlinx.serialization.Serializable

@Serializable
private data class SmartAsk(val product: String = "", val points: String = "", val audience: String = "")

@Serializable
private data class SmartAnswer(val draft: SmartBriefDraft = SmartBriefDraft())

/** The AI writes a first version of the brief; nothing in the form changes until the employer takes it */
@Composable
internal fun SmartBrief(open: Boolean, onClose: () -> Unit, d: CampaignDraft, fixedPrice: Boolean, onUse: (CampaignDraft, List<String>) -> Unit) {
    var ask by rememberSaveable(stateSaver = jsonSaver()) { mutableStateOf(SmartAsk()) }
    var out by rememberSaveable(stateSaver = jsonSaver<SmartBriefDraft?>()) { mutableStateOf(null) }
    var bad by rememberSaveable { mutableStateOf(false) }
    val write = action("smart brief")
    LaunchedEffect(open) {
        if (open) ask = ask.copy(product = d.product.ifEmpty { ask.product }, points = d.points.ifEmpty { ask.points }.take(600))
    }
    fun start() {
        val name = ask.product.trim()
        bad = name.length < 2
        if (!bad) write.run {
            out = Api.post<SmartAnswer>(
                "/v1/ai-tools/smart-brief",
                json(
                    "productName" to name, "goal" to d.goal, "category" to d.category, "targetAudience" to ask.audience.trim(), "keyPoints" to CampaignDraft.linesOf(ask.points).joinToString(", "),
                    "evergreen" to d.evergreen, "threeHooks" to d.threeHooks, "sparkAdsDays" to d.sparkAdsDays, "editableHandoff" to d.editableHandoff,
                ),
                timeout = 90_000,
            ).draft
            Session.refreshCredits()
        }
    }
    fun take(o: SmartBriefDraft) {
        val hooks = if (o.hookSuggestions.isEmpty()) "" else "\n\nแนวเปิดคลิปที่ลองได้:\n" + o.hookSuggestions.joinToString("\n") { "- $it" }
        onUse(
            d.copy(
                product = ask.product.trim(), points = ask.points, title = d.title.ifBlank { o.title }, extra = (o.body.trim() + hooks).take(2000), agreementText = d.agreementText.ifBlank { o.agreementText },
                budget = if (!fixedPrice && d.budget == 0.0 && o.recommendedBudgetMin >= 300) o.recommendedBudgetMin else d.budget,
            ),
            o.complianceWarnings,
        )
        out = null
        onClose()
    }
    val o = out
    BottomSheet(
        open, { if (!write.busy) onClose() }, "ให้ AI ร่างบรีฟ", help = if (o == null) "ใช้เฉพาะข้อมูลที่คุณใส่ ยิ่งบอกละเอียดยิ่งตรง ใช้เครดิตเมื่อเขียนสำเร็จเท่านั้น" else "อ่านก่อนใช้ แก้ทุกอย่างได้ในแบบฟอร์ม",
        bottom = {
            if (o == null) {
                CallError(write.error, plans = EmployerRoute.EmployerPlan)
                PillButton(if (write.busy) "กำลังเขียน" else "เขียนบรีฟ", ::start, Modifier.fillMaxWidth(), size = ButtonSize.Large, busy = write.busy)
            } else {
                PillButton("ใช้ร่างนี้", { take(o) }, Modifier.fillMaxWidth(), size = ButtonSize.Large)
                PillButton("แก้ข้อมูลแล้วเขียนใหม่", { out = null }, Modifier.fillMaxWidth(), kind = ButtonKind.Line, size = ButtonSize.Large)
            }
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
            if (o == null) {
                EdityTextField(ask.product, { ask = ask.copy(product = it); bad = false }, label = "สินค้า", placeholder = "เช่น สบู่สมุนไพรทำมือ ก้อนละ 89 บาท", error = if (bad) "ใส่ชื่อสินค้าก่อน AI จะได้รู้ว่าเขียนถึงอะไร" else null, enabled = !write.busy, maxLength = 120, ime = ImeAction.Next)
                TextArea(ask.points, { ask = ask.copy(points = it) }, label = "จุดขาย (ไม่บังคับ)", placeholder = "ไม่มีน้ำหอม\nกลิ่นใบเตยจากใบจริง", help = "บรรทัดละข้อ", enabled = !write.busy, minLines = 3, maxLines = 7, maxLength = 600)
                EdityTextField(ask.audience, { ask = ask.copy(audience = it) }, label = "ลูกค้าเป็นใคร (ไม่บังคับ)", placeholder = "เช่น คนผิวแพ้ง่าย อายุ 25 ถึง 40", enabled = !write.busy, maxLength = 200)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) { Text(o.title, style = Type.Lg.semibold); Text(o.body) }
                listOf("แนวเปิดคลิป" to o.hookSuggestions, "ข้อควรระวังของสินค้าหมวดนี้" to o.complianceWarnings).forEach { (name, lines) ->
                    if (lines.isNotEmpty()) Column(verticalArrangement = Arrangement.spacedBy(6.dp)) { Text(name, style = Type.Base.medium); Points(lines) }
                }
                if (!fixedPrice && o.recommendedBudgetMin > 0) Fill {
                    Text("งบตั้งต้นที่ AI เสนอ ${baht(o.recommendedBudgetMin)} ถึง ${baht(o.recommendedBudgetMax)} ต่อคน", style = Type.Base.medium.tabular)
                    Text("เป็นตัวเลขไว้เริ่มคุย ไม่ใช่ราคากลางของตลาด", style = Type.Sm, color = Palette.Ink2)
                }
            }
        }
    }
}
