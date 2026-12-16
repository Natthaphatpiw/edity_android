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

/** What waits for this person, for the red counts. Asked at most once a minute; call [refresh] with `now = true` after an order changed */
object Waiting {
    var counts by mutableStateOf(WaitingCounts())
        private set
    /** orders where it is this person's turn, as a creator or as an employer: the chat tab */
    val orders get() = (counts.hub + counts.employerOrders).toInt()
    /** everything: the bell */
    val total get() = (counts.hub + counts.employer + counts.invites + counts.inquiries).toInt()
    private var askedAt = 0L
    /** a server from before /v1/me/waiting: the two overviews say the same */
    private var old = false

    suspend fun refresh(now: Boolean = false) {
        if (!Session.signedIn) return clear()
        val t = System.currentTimeMillis()
        if (!now && t - askedAt < 60_000) return
        askedAt = t
        try {
            counts = if (old) fromOverviews() else Api.get("/v1/me/waiting")
        } catch (e: ApiException) {
            if (e.status != 404) { askedAt = 0; return }
            old = true
            runCatching { counts = fromOverviews() }
        }
    }

    internal fun clear() {
        counts = WaitingCounts()
        askedAt = 0
    }

    private suspend fun fromOverviews(): WaitingCounts = coroutineScope {
        val hub = async { Api.get<HubOverview>("/v1/hub/overview") }
        val employer = async { Api.get<EmployerOverview>("/v1/employer/overview") }
        val (orders, offers) = employer.await().let { it.ordersToDo to it.proposalsNew }
        WaitingCounts(hub.await().ordersToDo, orders + offers, orders, offers, hub.await().invitesNew)
    }
}
