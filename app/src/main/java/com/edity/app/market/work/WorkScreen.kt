package com.edity.app.market.work

import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.edity.app.core.net.Api
import com.edity.app.core.session.Session
import com.edity.app.core.state.resource
import com.edity.app.core.state.retain
import com.edity.app.design.DuoIcon
import com.edity.app.design.Glyph
import com.edity.app.design.HoldPlace
import com.edity.app.design.Page
import com.edity.app.design.RoundIconButton
import com.edity.app.design.SearchField
import com.edity.app.design.Segmented
import com.edity.app.design.Sky
import com.edity.app.design.cardsAcross
import com.edity.app.market.Debounced
import com.edity.app.market.KeepFresh
import com.edity.app.market.job.OfferSheet
import com.edity.app.market.job.offerDesk
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MarketRoute
import com.edity.app.nav.ToTopOnTap

/** The work tab: jobs to take on one side, people and services to hire on the other */
@Composable
fun WorkScreen(route: MarketRoute.Work) {
    val nav = LocalNav.current
    val jobs = retain("jobs") { JobBoard(it) }
    val hire = retain("hire") { HireBoard(it, route.category.orEmpty()) }
    val offers = resource("offers", on = "proposals") { if (Session.signedIn) Api.get<MyJobPosts>("/v1/market/jobs/mine").offered else emptyList() }
    var hiring by rememberSaveable { mutableStateOf(route.hire) }
    var searching by rememberSaveable { mutableStateOf(false) }
    var showOffers by rememberSaveable { mutableStateOf(false) }
    var filtering by rememberSaveable { mutableStateOf(false) }
    val answers = offerDesk()
    val list = rememberLazyListState()
    ToTopOnTap(list)
    val across = cardsAcross()
    HoldPlace(list, across, if (hiring) hire.list.items.map { it.id } else emptyList())
    KeepFresh(jobs.list, "jobs")
    KeepFresh(hire.list, "services")
    Debounced(jobs::question, jobs.list::restart)
    Debounced(hire::question, hire.list::restart)

    Page(
        "งาน", state = list, sky = Sky.Short, wide = true,
        onRefresh = { if (hiring) hire.list.refresh() else { offers.reload(); jobs.list.refresh() } },
        actions = {
            RoundIconButton(if (searching) "ปิดการค้นหา" else "ค้นหา", {
                searching = !searching
                if (!searching) { jobs.q = ""; hire.q = "" }
            }, glyph = if (searching) Glyph.Close else null, icon = if (searching) null else DuoIcon.Search)
            // the feed of jobs has its own line to write in
            if (hiring) RoundIconButton("ลงประกาศงาน", { nav.open(MarketRoute.JobNew()) }, glyph = Glyph.Plus, ink = true)
        },
    ) {
        item(key = "side") { Segmented(listOf(false to "รับงาน", true to "จ้างงาน"), hiring, { hiring = it }) }
        if (searching) item(key = "search") {
            if (hiring) SearchField(hire.q, { hire.q = it }, placeholder = "ค้นหา เช่น สกินแคร์, รีวิวอาหาร")
            else SearchField(jobs.q, { jobs.q = it }, placeholder = "ค้นหา เช่น เซรั่ม, ร้านอาหาร")
        }
        if (hiring) hireSide(hire, across, nav, onFilter = { filtering = true }) else jobsSide(jobs, offers.data.orEmpty(), nav, onAnswer = { answers.answer(it, nav) }, onOffers = { showOffers = true })
    }
    HireFilterSheet(filtering, { filtering = false }, hire)
    OfferSheet(answers)
    MyOffersSheet(showOffers, { showOffers = false }, offers.data.orEmpty())
}
