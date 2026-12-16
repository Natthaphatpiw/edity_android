package com.edity.app.market

import androidx.compose.runtime.Composable
import com.edity.app.market.about.ForBrandsScreen
import com.edity.app.market.about.ForCreatorsScreen
import com.edity.app.market.chats.ChatsScreen
import com.edity.app.market.deal.DealLinkScreen
import com.edity.app.market.hire.CreatorDetailScreen
import com.edity.app.market.hire.ServiceDetailScreen
import com.edity.app.market.job.JobDetailScreen
import com.edity.app.market.job.JobNewScreen
import com.edity.app.market.job.JobProposalScreen
import com.edity.app.market.kit.MediaKitScreen
import com.edity.app.market.order.OrderRoomScreen
import com.edity.app.market.pay.CheckoutScreen
import com.edity.app.market.review.ReviewRoomScreen
import com.edity.app.market.work.WorkScreen
import com.edity.app.nav.MarketRoute

/** group D: which screen draws which route */
@Composable
fun MarketScreens(route: MarketRoute) = when (route) {
    is MarketRoute.Work -> WorkScreen(route)
    MarketRoute.Chats -> ChatsScreen()
    is MarketRoute.JobDetail -> JobDetailScreen(route)
    is MarketRoute.JobProposal -> JobProposalScreen(route)
    is MarketRoute.JobNew -> JobNewScreen(route)
    MarketRoute.ForCreators -> ForCreatorsScreen()
    MarketRoute.ForBrands -> ForBrandsScreen()
    is MarketRoute.ServiceDetail -> ServiceDetailScreen(route)
    is MarketRoute.CreatorDetail -> CreatorDetailScreen(route)
    is MarketRoute.MediaKit -> MediaKitScreen(route)
    is MarketRoute.OrderRoom -> OrderRoomScreen(route)
    is MarketRoute.Checkout -> CheckoutScreen(route)
    is MarketRoute.DealLink -> DealLinkScreen(route)
    is MarketRoute.ReviewRoom -> ReviewRoomScreen(route)
}
