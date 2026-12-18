package com.edity.app.core

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.edity.app.core.generated.EmployerOverview
import com.edity.app.core.generated.HubOverview
import com.edity.app.core.generated.WaitingCounts
import com.edity.app.core.net.Api
import com.edity.app.core.net.ApiException
import com.edity.app.core.session.Session
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

/** What waits for this person, for the red counts. Answered at most once a minute; call [refresh] with `now = true` after an order changed */
object Waiting {
    var counts by mutableStateOf(WaitingCounts())
        private set
    /** asked for, and answered. Until then the counts below are null, so that the first answer does not look like news */
    private var known by mutableStateOf(false)
    /** orders where it is this person's turn, as a creator or as an employer: the chat tab */
    val orders get() = (counts.hub + counts.employerOrders).toInt().takeIf { known }
    val invites get() = counts.invites.toInt().takeIf { known }
    /** what the Edity team told them and they have not read: the card on top of both workspaces (safety/Notices.kt) */
    val notices get() = counts.notices.toInt()
    /** everything: the bell */
    val total get() = (counts.hub + counts.employer + counts.invites + counts.inquiries + counts.notices).toInt().takeIf { known }
    /** when the last answer came. Not when it was asked for: the question goes with the page that asked when somebody leaves it early */
    private var answeredAt = 0L
    /** a server from before /v1/me/waiting: the two overviews say the same */
    private var old = false

    suspend fun refresh(now: Boolean = false) {
        val token = Session.apiToken ?: return clear()
        if (!now && System.currentTimeMillis() - answeredAt < 60_000) return
        try {
            val current = if (old) fromOverviews() else Api.get<WaitingCounts>("/v1/me/waiting")
            if (token == Session.apiToken) take(current)
        } catch (e: ApiException) {
            if (token != Session.apiToken || e.status != 404) return
            old = true
            runCatching { fromOverviews() }.onSuccess { if (token == Session.apiToken) take(it) }
        }
    }

    internal fun take(now: WaitingCounts) { counts = now; known = true; answeredAt = System.currentTimeMillis() }

    /** some were read just now, here */
    fun noticesLeft(n: Int) { if (known && notices != n) counts = counts.copy(notices = n.toDouble()) }

    internal fun clear() {
        known = false
        counts = WaitingCounts()
        answeredAt = 0
    }

    private suspend fun fromOverviews(): WaitingCounts = coroutineScope {
        val hub = async { Api.get<HubOverview>("/v1/hub/overview") }
        val employer = async { Api.get<EmployerOverview>("/v1/employer/overview") }
        val (orders, offers) = employer.await().let { it.ordersToDo to it.proposalsNew }
        WaitingCounts(hub.await().ordersToDo, orders + offers, orders, offers, hub.await().invitesNew)
    }
}
