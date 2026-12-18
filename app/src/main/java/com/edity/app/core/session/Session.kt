package com.edity.app.core.session

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.edity.app.core.Core
import com.edity.app.core.generated.CreatorProfile
import com.edity.app.core.generated.CreditSummary
import com.edity.app.core.generated.User
import com.edity.app.core.image.Images
import com.edity.app.core.net.Api
import com.edity.app.core.net.ApiException
import com.edity.app.core.store.Store
import com.edity.app.core.Waiting
import com.edity.app.editor.media.ProjectShelf
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

/**
 * Who is signed in. Read it in a composable and it redraws by itself.
 *
 * One sign-in gives two strings (MOBILE_API 2.5): [apiToken] goes to the API, [authToken] to the sign-in host and
 * nowhere else. Until the website has its bearer plugin the second one is missing: sign-out then only forgets the
 * first on this phone, and the calls of [Auth] that need it say so.
 */
object Session {
    private lateinit var vault: Vault
    private var savedUser by Store.json<User>("me.user")
    private var savedCreator by Store.json<CreatorProfile>("me.creator")

    var apiToken: String? by mutableStateOf(null)
        private set
    var authToken: String? = null
        private set

    /** the account as the API sees it. After a start it is the copy from last time until the server has answered */
    var user: User? by mutableStateOf(null)
        private set
    var creator: CreatorProfile? by mutableStateOf(null)
        private set

    /** once, right after a new account got its free credits */
    var welcomeCredits: Int? by mutableStateOf(null)

    val signedIn get() = apiToken != null

    /** the server ended the session, not the person: the shell asks them to sign in again */
    var ended by mutableStateOf(false)
        internal set

    internal fun start() {
        vault = Vault(Core.context)
        apiToken = vault.read("api")
        authToken = vault.read("auth")
        if (signedIn) {
            user = savedUser
            creator = savedCreator
        }
        ProjectShelf.select(user?.id)
    }

    /** takes the two strings of a sign-in and loads the account */
    suspend fun begin(api: String, auth: String?) {
        if (apiToken != null && api != apiToken) forget()
        hold(api, auth)
        Store.sessionDay = today()
        ended = false
        try {
            refresh()
            Core.scope.launch { Invite.claim() }
        } catch (e: ApiException) {
            // signed in all the same; the account is read again when the app next comes to the front
            if (e.needsSignIn) throw e
        }
    }

    /** a sign-in host answer can carry new strings (changing the password does) */
    internal fun hold(api: String, auth: String?) {
        vault.write("api", api)
        vault.write("auth", auth)
        apiToken = api
        authToken = auth
    }

    /** reads the account again. Keeps the old copy when there is no network */
    suspend fun refresh() {
        val requested = apiToken ?: return
        val me: Me = Api.get("/v1/auth/me")
        if (apiToken != requested) return
        keep(me.user, me.creator)
        com.edity.app.core.push.RemoteAlerts.refresh()
        me.welcomeCredits?.let { welcomeCredits = it.toInt() }
    }

    /** the balance after AI work or a top-up */
    suspend fun refreshCredits() {
        val before = user ?: return
        val c: CreditSummary = Api.get("/v1/credits")
        val current = user?.takeIf { it.id == before.id } ?: return
        keep(current.copy(credits = c.credits, status = c.status), creator)
    }

    /** after a screen changed the account or the creator profile and got the new one back */
    fun keep(user: User, creator: CreatorProfile? = this.creator) {
        ProjectShelf.select(user.id)
        this.user = user
        this.creator = creator
        savedUser = user
        savedCreator = creator
    }

    /** at a start and when the app comes back: at most once a day, so the 30 days of a session start anew */
    suspend fun extendDaily() {
        val auth = authToken ?: return
        if (Store.sessionDay == today()) return
        try {
            val alive = Auth.sessionAlive()
            Store.sessionDay = today()
            if (!alive && auth == authToken) lost()
        } catch (_: ApiException) {
            // no network, or the host is down: tomorrow is early enough
        }
    }

    /** ends the session on the server as well, when it can be told. Screens call `nav.signOut()`, which also closes what is open */
    internal fun signOut() {
        val auth = authToken
        if (auth != null) Core.scope.launch { runCatching { Auth.signOut(auth) } }
        forget()
    }

    /** the server no longer knows this session */
    internal fun lost() {
        if (!signedIn) return
        forget()
        ended = true
    }

    private fun forget() {
        com.edity.app.core.push.RemoteAlerts.clear(apiToken)
        vault.write("api", null)
        vault.write("auth", null)
        apiToken = null
        authToken = null
        com.edity.app.make.cut.Cut.putAside()
        com.edity.app.make.cut.ToolShelf.putAside()
        com.edity.app.make.cut.CutDesk.forgetAccount()
        ProjectShelf.select(null)
        user = null
        creator = null
        welcomeCredits = null
        Store.remove("me.")
        Waiting.clear()
        Images.forgetPrivate()
    }

    private fun today() = System.currentTimeMillis() / 86_400_000

    @Serializable
    private data class Me(val user: User, val creator: CreatorProfile? = null, val welcomeCredits: Double? = null)
}
