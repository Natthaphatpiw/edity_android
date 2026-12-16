package com.edity.app.employer

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.edity.app.core.AppConfig
import com.edity.app.core.format.baht
import com.edity.app.core.generated.EmployerPlanIds
import com.edity.app.core.generated.EmployerPlanInfo
import com.edity.app.core.generated.Labels
import com.edity.app.core.generated.PaymentKinds
import com.edity.app.core.net.Api
import com.edity.app.core.net.ApiException
import com.edity.app.core.state.resource
import com.edity.app.design.BottomSheet
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.kept
import com.edity.app.design.medium
import com.edity.app.employer.campaign.name
import com.edity.app.hub.deals.message
import com.edity.app.hub.planner.open
import com.edity.app.nav.EmployerRoute
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MarketRoute
import kotlinx.serialization.Serializable

/** `GET /v1/employer/plan`: the plan, what each plan changes, and what was used this month */
@Serializable
data class EmployerPlanState(
    val plan: String = EmployerPlanIds.FREE,
    val until: String? = null,
    val plans: Map<String, EmployerPlanInfo> = emptyMap(),
    val matchesThisMonth: Double = 0.0,
    /** work paid for in the last 30 days, baht */
    val monthlySpendThb: Double = 0.0,
    /** what the lower fee of Employer Pro would have saved on that */
    val proSavingsThb: Double = 0.0,
) {
    val now get() = plans[plan] ?: EmployerPlanInfo()
    /** the one plan that lifts the limits of this one */
    val next get() = when (plan) { EmployerPlanIds.FREE -> plans[EmployerPlanIds.PRO]; EmployerPlanIds.PRO -> plans[EmployerPlanIds.AGENCY]; else -> null }
}

@Composable
fun employerPlan() = resource("employer plan", on = "employer plan") { Api.get<EmployerPlanState>("/v1/employer/plan") }

internal fun checkoutOf(plan: String) = MarketRoute.Checkout(if (plan == EmployerPlanIds.AGENCY) PaymentKinds.AGENCY_PLAN else PaymentKinds.EMPLOYER_PRO, "")

/** The server says a plan limit was reached (402 `plan`): its sentence, and the one plan that lifts it. Any other error shows nothing here */
@Composable
fun PlanLimit(error: ApiException?, onClose: () -> Unit) {
    val nav = LocalNav.current
    val wall = error?.takeIf { it.needsPlan }
    val shown = kept(wall) ?: return
    val next = employerPlan().data?.next
    val sells = next != null && AppConfig.now.features.digitalSales
    BottomSheet(
        wall != null, onClose, "ต้องใช้แพ็กเกจที่สูงขึ้น",
        bottom = {
            if (next != null && sells) PillButton("อัปเกรดเป็น ${next.name}", { onClose(); nav.open(checkoutOf(next.id)) }, Modifier.fillMaxWidth(), size = ButtonSize.Large)
            PillButton("เทียบแพ็กเกจ", { onClose(); nav.open(EmployerRoute.EmployerPlan) }, Modifier.fillMaxWidth(), kind = if (sells) ButtonKind.Line else ButtonKind.Ink, size = ButtonSize.Large)
        },
    ) {
        Text(shown.message, style = Type.Base.medium)
        if (next != null) Text("${next.name} ${baht(next.priceThb)} ต่อ 30 วัน ได้${next.features.joinToString(", ")}", Modifier.padding(top = 6.dp), style = Type.Sm, color = Palette.N700)
    }
}

/** what a shop sells: the market's categories without the two that are kinds of work */
val ProductCategories = Labels.marketCategories.filterKeys { it != "ugc" && it != "live" }
