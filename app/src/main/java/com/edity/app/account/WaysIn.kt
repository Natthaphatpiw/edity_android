package com.edity.app.account

import com.edity.app.core.net.ApiException
import com.edity.app.core.net.AppJson
import com.edity.app.core.net.json
import com.edity.app.core.session.Auth
import com.edity.app.core.session.Session
import com.edity.app.nav.Nav
import com.edity.app.nav.StartRoute
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.decodeFromJsonElement

/** one way into the account: "credential" is the password, else the provider's name */
@Serializable
internal class WayIn(val id: String = "", val providerId: String = "") {
    val isPassword get() = providerId == "credential"
    val name get() = when (providerId) { "google" -> "Google"; "apple" -> "Apple"; else -> providerId }
}

internal suspend fun waysIn(): List<WayIn> = AppJson.decodeFromJsonElement(Auth.withSession("GET", "/list-accounts"))

/** the server wants the id of the row here, not the provider's number */
internal suspend fun WayIn.cut() { Auth.withSession("POST", "/unlink-account", json("accountId" to id)) }

/** devices and ways in change only for somebody who signed in within the last day */
internal val ApiException.needsFreshSignIn get() = code == "SESSION_NOT_FRESH"

/** somebody who is signed in signs in once more; then [then] goes on from here */
internal fun Nav.signInAgain(then: () -> Unit) {
    asking = Nav.Ask(null, then)
    goSignIn(StartRoute.SignIn(Session.user?.email.orEmpty()))
}
