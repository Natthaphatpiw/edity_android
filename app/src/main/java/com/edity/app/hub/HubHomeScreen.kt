package com.edity.app.hub

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import com.edity.app.core.Waiting
import com.edity.app.core.generated.HubOverview
import com.edity.app.core.generated.PlanState
import com.edity.app.core.net.Api
import com.edity.app.core.session.Session
import com.edity.app.core.state.resource
import com.edity.app.design.EdityCard
import com.edity.app.design.Page
import com.edity.app.design.SkeletonRows
import com.edity.app.design.loaded
import com.edity.app.employer.campaign.name
import com.edity.app.hub.me.ClipPath
import com.edity.app.hub.me.ComingUp
import com.edity.app.hub.me.CreatorTools
import com.edity.app.hub.me.HubIntro
import com.edity.app.hub.me.HubMonth
import com.edity.app.hub.me.HubStanding
import com.edity.app.hub.me.MeFacts
import com.edity.app.hub.me.MeToolCard
import com.edity.app.hub.me.StepCard
import com.edity.app.hub.me.WaitingCard
import com.edity.app.hub.me.step
import com.edity.app.hub.me.upcoming
import com.edity.app.hub.me.waiting
import com.edity.app.hub.planner.Day
import com.edity.app.hub.planner.PlannerSums
import com.edity.app.hub.planner.open
import com.edity.app.hub.planner.plannerData
import com.edity.app.nav.HubRoute
import com.edity.app.nav.LocalNav
import com.edity.app.safety.Notices
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/** The front of Creator Hub: the next step, what waits, the month's money, and the way one clip takes */
@Composable
fun HubHomeScreen() {
    val user = Session.user ?: return HubIntro()
    val nav = LocalNav.current
    val overview = resource("hub", on = "orders") { Api.get<HubOverview>("/v1/hub/overview") }
    val plan = resource("plan", on = "plan") { Api.get<PlanState>("/v1/hub/plan") }
    val planner = plannerData()
    // what is counted here changes on the screens it leads to
    LaunchedEffect(user.id) { if (overview.data != null) overview.reload() }
    val sums = remember(planner.data) { planner.data?.let { PlannerSums(it, Day.thisMonth) } }
    Page(
        "สวัสดี ${user.name}",
        onRefresh = { coroutineScope { launch { planner.refresh() }; launch { plan.refresh() }; launch { Waiting.refresh(now = true) }; overview.refresh() } },
    ) {
        if (Waiting.notices > 0) item("notices") { Notices() }
        loaded(overview, { EdityCard { SkeletonRows(4) } }) { o ->
            o.step()?.let { item("step") { StepCard(it) } }
            item("waiting") { WaitingCard(MeFacts(o, null, null).waiting(sums), published = o.profile.status == "published") }
            item("upcoming") { planner.data.let { if (it == null) EdityCard { SkeletonRows(2) } else ComingUp(it.upcoming()) } }
            item("money") { HubMonth(sums) { nav.open(HubRoute.Finance) } }
            if (o.profile.status != "none" || plan.data != null) item("mine") { HubStanding(o, plan.data) }
            item("path") { ClipPath() }
            item("tools") { MeToolCard("เครื่องมือครีเอเตอร์", CreatorTools) }
        }
    }
}
