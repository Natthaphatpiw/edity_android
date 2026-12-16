package com.edity.app.core.session

import android.net.Uri
import com.edity.app.core.net.Api
import com.edity.app.core.net.ApiException
import com.edity.app.core.net.json
import com.edity.app.core.store.Store

/** The code of a friend's invite link, /auth/sign-up?ref=EDxxxxxx: kept until there is an account, then claimed once */
object Invite {
    private var code by Store.text("invite", "")
    private var busy = false

    internal fun keep(link: Uri) {
        val ref = runCatching { link.getQueryParameter("ref") }.getOrNull()?.trim().orEmpty()
        if (Regex("(?i)ED[0-9A-F]{6}").matches(ref)) code = ref.uppercase()
    }

    internal suspend fun claim() {
        val mine = code
        if (mine.isEmpty() || busy || !Session.signedIn) return
        busy = true
        try {
            Api.post<Unit>("/v1/referrals/claim", json("code" to mine))
            code = ""
            Session.refresh()
        } catch (e: ApiException) {
            // refused for good: used, too old, a wrong code. Anything else is tried again at the next start
            if (e.status in 400..499 && e.status != 401 && e.status != 429) code = ""
        } finally {
            busy = false
        }
    }
}
