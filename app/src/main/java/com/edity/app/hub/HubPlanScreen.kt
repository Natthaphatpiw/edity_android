package com.edity.app.hub

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.edity.app.core.AppConfig
import com.edity.app.core.format.baht
import com.edity.app.core.format.fileSize
import com.edity.app.core.format.thDate
import com.edity.app.core.generated.PaymentKinds
import com.edity.app.core.generated.PlanIds
import com.edity.app.core.generated.PlanInfo
import com.edity.app.core.generated.PlanState
import com.edity.app.core.net.Api
import com.edity.app.core.state.resource
import com.edity.app.core.upload.text
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.Corner
import com.edity.app.design.EdityCard
import com.edity.app.design.Heading
import com.edity.app.design.LinkButton
import com.edity.app.design.Page
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.ProgressBar
import com.edity.app.design.Skeleton
import com.edity.app.design.SkeletonRows
import com.edity.app.design.SkyCard
import com.edity.app.design.Space
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.loaded
import com.edity.app.design.tabular
import com.edity.app.hub.plan.PlanSavings
import com.edity.app.hub.plan.PlanTable
import com.edity.app.hub.planner.open
import com.edity.app.market.pct
import com.edity.app.nav.AccountRoute
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MarketRoute
import com.edity.app.shared.InviteFriends

/** Creator Hub's plan. Every figure comes from the server's plan table and the account's own work */
@Composable
fun HubPlanScreen() {
    val state = resource("plan", on = "plan") { Api.get<PlanState>("/v1/hub/plan") }
    Page("แพ็กเกจ", onRefresh = { state.refresh() }) {
        loaded(state, { Column(verticalArrangement = Arrangement.spacedBy(Space.cards)) { Skeleton(Modifier.fillMaxWidth().height(260.dp), Corner.card); EdityCard { SkeletonRows(5) } } }) { s ->
            val free = s.plans[PlanIds.FREE] ?: return@loaded
            val pro = s.plans[PlanIds.PRO] ?: return@loaded
            val before = free.creatorFeePct ?: 0.0
            val after = pro.creatorFeePct ?: 0.0
            item("head") { Text("Pro ${baht(pro.priceThb)} ต่อเดือน ค่าบริการรับงานลดจาก ${pct(before)} เหลือ ${pct(after)} และได้เครื่องมือส่งงานลูกค้าครบชุด", Modifier.padding(horizontal = Space.text), style = Type.Sm, color = Palette.N700) }
            item("now") { PlanNow(s, pro) }
            if (s.plan != PlanIds.PRO && before > after) item("savings") { PlanSavings(s.feeMath?.monthlyOrderVolume ?: 0.0, pro.priceThb, before - after, pro.monthlyCredits) }
            item("table") { PlanTable(free, pro) }
            item("friends") { InviteFriends() }
        }
    }
}

/** what the account has now */
@Composable
private fun PlanNow(s: PlanState, pro: PlanInfo) {
    val nav = LocalNav.current
    val features = AppConfig.now.features
    val isPro = s.plan == PlanIds.PRO
    val st = s.storage
    val buy = { nav.open(MarketRoute.Checkout(PaymentKinds.PRO_PLAN, "")) }
    SkyCard {
        Column(Modifier.semantics(mergeDescendants = true) { }) {
            Text("ตอนนี้คุณใช้", style = Type.Sm, color = Palette.N700)
            Heading(if (isPro) "Edity Pro" else "แพ็กเกจฟรี", style = Type.Xl3)
        }
        Column(Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (isPro) {
                Text(if (s.until.isNullOrEmpty()) "ไม่มีวันหมดอายุ" else "ใช้ได้ถึง ${thDate(s.until)}", style = Type.Row.tabular, color = Palette.N700)
                if (!s.nextCreditsAt.isNullOrEmpty()) Text("ได้อีก ${pro.monthlyCredits.toInt()} เครดิต วันที่ ${thDate(s.nextCreditsAt)}", style = Type.Row.tabular, color = Palette.N700)
            }
            Text("คลังวิดีโอใช้ไป ${if (st.usedBytes > 0) fileSize(st.usedBytes) else "0 MB"} จาก ${fileSize(st.limitBytes)} (${st.videos.toInt()}${st.maxVideos?.takeIf { it > 0 }?.let { " จาก ${it.toInt()}" } ?: ""} คลิป)", style = Type.Row.tabular, color = Palette.N700)
            if (st.limitBytes > 0) ProgressBar((st.usedBytes / st.limitBytes).toFloat().coerceIn(0f, 1f), label = "พื้นที่ที่ใช้ไป")
        }
        if (features.digitalSales) Column(Modifier.padding(top = 18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // an account with no end date has nothing to renew
            if (!isPro) PillButton("สมัคร Pro ${baht(pro.priceThb)}", buy, Modifier.fillMaxWidth(), size = ButtonSize.Large)
            else if (!s.until.isNullOrEmpty()) PillButton("ต่ออายุ 30 วัน ${baht(pro.priceThb)}", buy, Modifier.fillMaxWidth(), kind = ButtonKind.Line, size = ButtonSize.Large)
            PillButton("เติมเครดิต AI", { nav.open(MarketRoute.Checkout(PaymentKinds.CREDITS)) }, Modifier.fillMaxWidth(), kind = ButtonKind.Line, size = ButtonSize.Large)
            if (!isPro) Text("จ่ายทีละเดือน ไม่ต่ออายุเอง" + if (pro.monthlyCredits > 0) " ได้ ${pro.monthlyCredits.toInt()} เครดิตทันที" else "", style = Type.Sm, color = Palette.N700)
        } else if (!features.payments) Text("ตอนนี้ยังไม่เปิดรับชำระเงิน แพ็กเกจฟรีใช้ได้ตามปกติ", Modifier.padding(top = 12.dp), style = Type.Sm, color = Palette.N700)
        LinkButton("ดูเครดิตคงเหลือและประวัติการใช้", { nav.open(AccountRoute.Credits) }, Modifier.padding(top = 6.dp).offset(x = (-8).dp))
    }
}
