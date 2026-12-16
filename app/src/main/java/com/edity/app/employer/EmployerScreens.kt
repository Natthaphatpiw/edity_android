package com.edity.app.employer

import androidx.compose.runtime.Composable
import com.edity.app.nav.EmployerRoute

/** group E: which screen draws which route */
@Composable
fun EmployerScreens(route: EmployerRoute) = when (route) {
    EmployerRoute.EmployerHome -> EmployerHomeScreen()
    EmployerRoute.Find -> FindScreen()
    EmployerRoute.MatchResults -> MatchResultsScreen()
    EmployerRoute.Saved -> SavedScreen()
    EmployerRoute.MyJobs -> MyJobsScreen()
    EmployerRoute.Campaigns -> CampaignsScreen()
    is EmployerRoute.Campaign -> CampaignScreen(route)
    is EmployerRoute.CampaignNew -> CampaignFormScreen(pack = route.packOrderId)
    is EmployerRoute.CampaignEdit -> CampaignFormScreen(id = route.id)
    is EmployerRoute.CampaignInvite -> CampaignInviteScreen(route)
    EmployerRoute.Packs -> PacksScreen()
    EmployerRoute.EmployerOrders -> EmployerOrdersScreen()
    EmployerRoute.EmployerPlan -> EmployerPlanScreen()
    EmployerRoute.EmployerProfile -> EmployerProfileScreen()
}
