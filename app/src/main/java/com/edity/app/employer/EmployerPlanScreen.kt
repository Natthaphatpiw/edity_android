package com.edity.app.employer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.edity.app.core.AppConfig
import com.edity.app.core.format.baht
import com.edity.app.core.format.thDate
import com.edity.app.core.generated.EmployerPlanIds
import com.edity.app.core.generated.EmployerPlanInfo
import com.edity.app.core.generated.PaymentCatalog
import com.edity.app.core.net.Api
import com.edity.app.core.state.resource
import com.edity.app.core.upload.text
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.CardHead
import com.edity.app.design.EdityCard
import com.edity.app.design.Hairline
import com.edity.app.design.Heading
import com.edity.app.design.NumberText
import com.edity.app.design.Page
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.SkeletonRows
import com.edity.app.design.SkyCard
import com.edity.app.design.Space
import com.edity.app.design.Tag
import com.edity.app.design.TagTone
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.loaded
import com.edity.app.design.semibold
import com.edity.app.design.tabular
import com.edity.app.employer.campaign.name
import com.edity.app.hub.planner.open
import com.edity.app.market.Points
import com.edity.app.nav.LocalNav
import kotlin.math.ceil

private val Order = listOf(EmployerPlanIds.FREE, EmployerPlanIds.PRO, EmployerPlanIds.AGENCY)

/** what the employer pays today, and what each plan changes. Every figure comes from the server */
@Composable
fun EmployerPlanScreen() {
    val plan = employerPlan()
    val mode = resource("pay mode") { Api.get<PaymentCatalog>("/v1/payments/catalog") }.data?.mode
    val features = AppConfig.now.features
    val closed = !features.payments || mode == "closed"
    Page("แพ็กเกจ", onRefresh = { plan.refresh() }) {
        loaded(plan, { EdityCard { SkeletonRows(6) } }) { s ->
            item("head") { Text("ใช้ฟรีได้ตลอด แพ็กเกจแบบจ่ายเงินลดค่าบริการต่องานและเพิ่มจำนวนครีเอเตอร์ต่อแคมเปญ", Modifier.padding(horizontal = Space.text), style = Type.Sm, color = Palette.N700) }
            item("now") { PlanNow(s) }
            Order.forEach { id -> s.plans[id]?.let { p -> item(id) { PlanCard(p, id, s, buys = features.digitalSales && !closed) } } }
            if (closed || features.digitalSales) item("foot") {
                val pro = s.plans[EmployerPlanIds.PRO]
                val agency = s.plans[EmployerPlanIds.AGENCY]
                val carries = if (s.plan == EmployerPlanIds.PRO && s.until != null && pro != null && agency != null) " ถ้าเปลี่ยนเป็น ${agency.name} วันที่เหลือของ${pro.name}จะแปลงเป็นวันเพิ่มให้ตามมูลค่า" else ""
                Text(if (closed) "ตอนนี้ยังไม่เปิดรับชำระเงิน แพ็กเกจฟรีใช้ได้ตามปกติ" else "จ่ายครั้งเดียวต่อ 30 วัน ไม่ตัดเงินเองเดือนถัดไป$carries", Modifier.padding(horizontal = Space.text), style = Type.Sm, color = Palette.Ink2)
            }
        }
    }
}

/** today's plan, what was used, and when the lower fee pays for itself */
@Composable
private fun PlanNow(s: EmployerPlanState) {
    val now = s.now
    val pro = s.plans[EmployerPlanIds.PRO]
    val endless = now.aiMatchesPerMonth < 0
    val free = s.plan == EmployerPlanIds.FREE
    val less = (s.plans[EmployerPlanIds.FREE]?.buyerFeePct ?: 0.0) - (pro?.buyerFeePct ?: 0.0)
    SkyCard {
        Column(Modifier.semantics(mergeDescendants = true) { }) {
            Text("แพ็กเกจตอนนี้", style = Type.Sm, color = Palette.N700)
            Heading(now.name, style = Type.Xl3)
            val until = if (!s.until.isNullOrEmpty()) "ใช้ได้ถึง ${thDate(s.until)}" else if (free) null else "ไม่มีวันหมดอายุ"
            if (until != null) Text(until, style = Type.Sm, color = Palette.N700)
        }
        Column(Modifier.padding(top = 8.dp)) {
            Figure("AI Match เดือนนี้", if (endless) "${s.matchesThisMonth.toInt()} ครั้ง" else "${s.matchesThisMonth.coerceAtMost(now.aiMatchesPerMonth).toInt()} จาก ${now.aiMatchesPerMonth.toInt()} ครั้ง", if (endless) "ไม่จำกัดจำนวนครั้ง" else null)
            Hairline()
            Figure("ค่าจ้างที่จ่ายใน 30 วัน", baht(s.monthlySpendThb), if (free && s.proSavingsThb > 0 && pro != null) "${pro.name} จะลดค่าบริการได้ ${baht(s.proSavingsThb)}" else null)
        }
        if (free && less > 0 && pro != null) Text(
            "ถ้านับเฉพาะค่าบริการ ${pro.name} คุ้มเมื่อจ้างเกินเดือนละ ${baht(ceil(pro.priceThb * 100 / less))} ต่ำกว่านั้นใช้แบบฟรีประหยัดกว่า",
            Modifier.padding(top = 8.dp), style = Type.Sm.tabular, color = Palette.N700,
        )
    }
}

@Composable
private fun Figure(name: String, value: String, sub: String?) = Column(Modifier.padding(vertical = 10.dp).semantics(mergeDescendants = true) { }) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(name, Modifier.weight(1f).alignByBaseline(), style = Type.Row)
        NumberText(value, Modifier.alignByBaseline(), style = Type.Lg.semibold)
    }
    if (sub != null) Text(sub, style = Type.Sm, color = Palette.N700)
}

@Composable
private fun PlanCard(p: EmployerPlanInfo, id: String, s: EmployerPlanState, buys: Boolean) {
    val nav = LocalNav.current
    val mine = id == s.plan
    val lower = Order.indexOf(id) < Order.indexOf(s.plan)
    // given without an end date: there is nothing to renew or buy
    val forever = s.plan != EmployerPlanIds.FREE && s.until.isNullOrEmpty()
    EdityCard {
        CardHead(p.name, action = if (mine) ({ Tag("ใช้อยู่ตอนนี้", tone = TagTone.Ink) }) else null)
        Row(Modifier.padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            NumberText(baht(p.priceThb), Modifier.alignByBaseline(), style = Type.Xl3)
            if (p.priceThb > 0) Text("ต่อ 30 วัน", Modifier.alignByBaseline(), style = Type.Sm, color = Palette.Ink2)
        }
        Points(p.features)
        val foot = when {
            mine && (id == EmployerPlanIds.FREE || forever) -> null
            id == EmployerPlanIds.FREE -> "กลับมาใช้เองเมื่อแพ็กเกจหมดอายุ"
            lower -> "รวมอยู่ในแพ็กเกจของคุณแล้ว"
            forever -> "ติดต่อทีม Edity เพื่อเปลี่ยนแพ็กเกจ"
            else -> {
                if (buys) PillButton(
                    if (mine) "ต่ออีก 30 วัน" else "เลือก ${p.name}", { nav.open(checkoutOf(id)) }, Modifier.fillMaxWidth().padding(top = 16.dp),
                    kind = if (!mine && (id == EmployerPlanIds.PRO || s.plan == EmployerPlanIds.PRO)) ButtonKind.Ink else ButtonKind.Line, size = ButtonSize.Large,
                )
                null
            }
        }
        if (foot != null) Text(foot, Modifier.padding(top = 12.dp), style = Type.Sm, color = Palette.Ink2)
    }
}
