package com.edity.app.hub

import androidx.compose.runtime.Composable
import com.edity.app.nav.HubRoute

/** group E: which screen draws which route */
@Composable
fun HubScreens(route: HubRoute) = when (route) {
    HubRoute.HubHome -> HubHomeScreen()
    is HubRoute.Planner -> PlannerScreen(route)
    is HubRoute.PlannerItem -> PlannerItemScreen(route)
    is HubRoute.PlannerScript -> PlannerScriptScreen(route)
    HubRoute.Videos -> VideosScreen()
    is HubRoute.OrderVideos -> VideosScreen(orderId = route.orderId)
    HubRoute.ReviewLinks -> VideosScreen(links = true)
    is HubRoute.VideoDetail -> VideoDetailScreen(route)
    is HubRoute.ReviewLinkNew -> ReviewLinkNewScreen(route)
    is HubRoute.Portfolio -> PortfolioScreen(route)
    HubRoute.Channel -> ChannelScreen()
    HubRoute.HubProfile -> HubProfileScreen()
    HubRoute.Services -> ServicesScreen()
    is HubRoute.ServiceEdit -> ServiceEditScreen(route)
    HubRoute.Deals -> DealsScreen()
    HubRoute.DealNew -> DealNewScreen()
    HubRoute.HubMediaKit -> HubMediaKitScreen()
    HubRoute.KitBrands -> HubMediaKitScreen(brands = true)
    HubRoute.Finance -> FinanceScreen()
    is HubRoute.JobPapers -> JobPapersScreen(route)
    is HubRoute.JobMoney -> JobMoneyScreen(route)
    HubRoute.TaxInfo -> TaxInfoScreen()
    HubRoute.HubPlan -> HubPlanScreen()
}
