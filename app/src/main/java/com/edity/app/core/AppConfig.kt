package com.edity.app.core

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.edity.app.BuildConfig
import com.edity.app.core.generated.AppSettings
import com.edity.app.core.generated.AppSettingsFeatures
import com.edity.app.core.net.Api
import com.edity.app.core.net.ApiException
import com.edity.app.core.store.Store

/**
 * What the owner can switch without a new app version: GET /v1/app/config. Until it has answered once, or when a
 * server does not know the call, the defaults below hold: nothing can be bought and Google sign-in is hidden.
 */
object AppConfig {
    /** digital goods stay hidden until the server allows them: the stores have rules about selling those */
    private val Default = AppSettings(update = "none", features = AppSettingsFeatures(styles = true))

    private var saved by Store.json<AppSettings>("config.values")

    var now by mutableStateOf(Default)
        private set

    /** shows what it knew last time at once, so a switched-off feature does not flash up */
    internal fun start() { saved?.let { now = it.copy(update = "none") } }

    private var askedAt = 0L

    /** at a start and when the app comes to the front, at most every quarter of an hour */
    suspend fun refresh() {
        if (System.currentTimeMillis() - askedAt < 900_000) return
        val next = try {
            Api.get<AppSettings>("/v1/app/config", "platform" to "android", "version" to BuildConfig.VERSION_NAME)
        } catch (e: ApiException) {
            if (e.status != 404) return
            Default
        }
        askedAt = System.currentTimeMillis()
        now = next
        saved = next
        Store.webOrigin = next.webOrigin
        Store.authOrigin = next.authOrigin
    }
}
