package com.edity.app.hub.channel

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.edity.app.core.generated.ChannelConnect
import com.edity.app.core.generated.ChannelStats
import com.edity.app.core.media.openInBrowser
import com.edity.app.core.net.Api
import com.edity.app.core.net.ApiException
import com.edity.app.core.net.json

/**
 * The way to TikTok and back. TikTok's page opens in the browser and returns to edity://hub/channel/connected, which
 * may find the app closed in the meantime: so the answer waits here for the screen, and the screen asks for nothing.
 * A code from somewhere else is worth nothing: the server takes it only from the account its state was made for.
 */
internal object ChannelLink {
    /** what came back: a code to hand in, or none when the person said no */
    class Answer(val code: String?, val state: String)

    var answer by mutableStateOf<Answer?>(null)

    /** keeps the answer when [link] is one; the address itself opens the screen like every other */
    fun hear(link: Uri) {
        if (link.scheme != "edity" || link.host != "hub" || link.path != "/channel/connected") return
        answer = Answer(link.getQueryParameter("code")?.takeIf { it.isNotEmpty() }, link.getQueryParameter("state").orEmpty())
    }

    suspend fun ask(context: Context) {
        val page = Api.post<ChannelConnect>("/v1/hub/channel/connect", json("client" to "app")).url
        if (!context.openInBrowser(page)) throw ApiException(400, "เปิดเบราว์เซอร์ไม่ได้ ใส่ตัวเลขเองได้เลย")
    }

    suspend fun handIn(a: Answer): ChannelStats = Api.post("/v1/hub/channel/connected", json("code" to a.code, "state" to a.state))
}
