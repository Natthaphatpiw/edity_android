package com.edity.app.make.home

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.edity.app.core.AppConfig
import com.edity.app.core.Waiting
import com.edity.app.core.generated.ClipTemplate
import com.edity.app.core.generated.JobPost
import com.edity.app.core.generated.PlannerData
import com.edity.app.core.generated.ServiceCard
import com.edity.app.core.net.Api
import com.edity.app.core.net.ApiException
import com.edity.app.core.net.Paged
import com.edity.app.core.session.Session
import com.edity.app.core.state.resource
import com.edity.app.design.EdityCard
import com.edity.app.design.Page
import com.edity.app.design.Sky
import com.edity.app.nav.ToTopOnTap
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

@Composable
fun HomeScreen() {
    val jobs = resource("jobs") { Api.get<Paged<JobPost>>("/v1/market/jobs", "limit" to 6) }
    val services = resource("services") { Api.get<Paged<ServiceCard>>("/v1/market/services", "sort" to "recommended", "limit" to 3) }
    // enough to find one of every kind
    val templates = resource("templates") { Api.get<Paged<ClipTemplate>>("/v1/templates", "sort" to "popular", "limit" to 60) }
    val planner = if (Session.signedIn) resource("planner", on = "planner") { Api.get<PlannerData>("/v1/hub/planner") } else null

    val list = rememberLazyListState()
    ToTopOnTap(list)

    Page(
        title = "",
        sky = Sky.Tall,
        state = list,
        onRefresh = {
            coroutineScope {
                listOfNotNull(jobs, services, templates, planner).forEach { launch { it.refresh() } }
                launch { Waiting.refresh(now = true) }
                launch { try { Session.refresh() } catch (_: ApiException) { } }
            }
        },
    ) {
        item { HomeBar() }
        if (AppConfig.now.message.isNotBlank() || AppConfig.now.update == "offer") item { TeamNotice() }
        item { Hero() }
        item { StrolledOn { if (planner != null) NextUp(planner) else GuestCard() } }
        item { EdityCard(padding = PaddingValues(horizontal = 6.dp, vertical = 10.dp)) { ToolGrid(Tools.home) } }
        item { NewJobs(jobs) }
        item { HirePeople(services) }
        item { TemplateRack(templates) }
    }
}
