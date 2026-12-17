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
import com.edity.app.core.session.Auth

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
    private var browser by mutableStateOf(emptySet<String>())
    val googleBrowser get() = "google" in browser
    val appleBrowser get() = now.features.apple && "apple" in browser
    internal fun start() { saved?.let { now = it.copy(update = "none", features = it.features.copy(payments = false, digitalSales = false, apple = false, push = false)) } }

    /** Revalidate purchase rights every time the app comes back to the front. */
    suspend fun refresh() {
        val next = try {
            Api.get<AppSettings>("/v1/app/config", "platform" to "android", "version" to BuildConfig.VERSION_NAME)
        } catch (_: ApiException) {
            now = now.copy(features = now.features.copy(payments = false, digitalSales = false, apple = false, push = false))
            browser = Auth.browserProviders()
            return
        }
        now = next.copy(features = next.features.copy(digitalSales = next.features.payments && next.features.digitalSales))
        saved = now
        Store.webOrigin = next.webOrigin
        Store.authOrigin = next.authOrigin.ifBlank { next.webOrigin }
        browser = Auth.browserProviders()
    }
}
