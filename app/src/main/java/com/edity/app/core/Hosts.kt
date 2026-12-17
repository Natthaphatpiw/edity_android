package com.edity.app.core

import com.edity.app.BuildConfig
import com.edity.app.core.store.Store

/**
 * Every address the app talks to, and the only place they are written. A debug build talks to the servers on the
 * developer's machine; `-Pedity.host=…` changes which machine. A release build talks to production, and
 * GET /v1/app/config may move the two web addresses.
 */
object Hosts {
    private val dev = BuildConfig.LOCAL

    /** all /v1/… calls */
    val api = if (dev) "http://${BuildConfig.DEV_HOST}:8787" else "https://editybackend.vercel.app"

    /** pages, pictures with a relative address */
    val web: String get() = if (dev) "http://${BuildConfig.DEV_HOST}:3000" else moved(Store.webOrigin) ?: "https://www.edityaicreate.com"

    /** /api/auth/… */
    val auth: String get() = if (dev) "http://${BuildConfig.DEV_HOST}:3000" else moved(Store.authOrigin) ?: "https://www.edityaicreate.com"

    /** where files are sent with a short-lived token (debug: scripts/fake-blob.mjs) */
    val blob = if (dev) "http://${BuildConfig.DEV_HOST}:8798" else "https://vercel.com/api/blob"

    /** hosts whose links open in the app */
    val links = setOfNotNull("www.edityaicreate.com", "edityaicreate.com", BuildConfig.DEV_HOST.takeIf { dev })

    /** puts a relative address from the server on the right host (MOBILE_API 1.5). Full and data: addresses stay */
    fun absolute(url: String): String = when {
        url.startsWith("/v1/") -> api + url
        url.startsWith("/") -> web + url
        // a local server writes its own name into addresses; the emulator knows that machine by another
        dev -> url.replace("http://localhost:", "http://${BuildConfig.DEV_HOST}:")
        else -> url
    }

    private fun moved(origin: String) = origin.trimEnd('/').takeIf { it == "https://edityaicreate.com" || it == "https://www.edityaicreate.com" }
}
