package com.edity.app.core.state

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.edity.app.core.Online
import com.edity.app.core.net.ApiException
import com.edity.app.core.session.Session
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.launch

/**
 * Something loaded from the server and its three states. Old [data] stays while it loads again and when that fails,
 * so a page never goes blank. Show it with [com.edity.app.design.Loaded].
 *
 *     val jobs = resource("jobs", category) { Api.get<Paged<JobPost>>("/v1/market/jobs", "category" to category) }
 */
@Stable
class Resource<T : Any>(private val scope: CoroutineScope, start: T? = null, private val load: suspend () -> T) {
    var data: T? by mutableStateOf(start)
    var error: ApiException? by mutableStateOf(null)
        private set
    var loading by mutableStateOf(true)
        private set
    private var job: Job? = null
    private var loadedAt = 0L
    private var seen = -1

    init { reload() }

    /** starts again and does not wait: the button "ลองใหม่" */
    fun reload() { job?.cancel(); job = scope.launch { run() } }

    /** starts again and waits: pull to refresh */
    suspend fun refresh() {
        job?.cancel()
        scope.async { run() }.also { job = it }.join()
    }

    /** loads again when the page is shown after being away for a minute, or when what it shows has changed since */
    internal fun see(version: Int) {
        val changed = version != seen && seen >= 0
        seen = version
        if (changed || !loading && System.currentTimeMillis() - loadedAt > 60_000) reload()
    }

    private suspend fun run() {
        loading = true
        try {
            data = load()
            error = null
            loadedAt = System.currentTimeMillis()
        } catch (e: ApiException) {
            error = e
        }
        loading = false
    }
}

/**
 * A resource that belongs to the screen it is made in: it lives through rotation and while another page or tab is
 * in front, and goes when the screen is closed. [name] is free to choose, once per screen. Other [keys] or another
 * account make a new one. [start] is shown until the first answer is there (a copy from last time).
 * It loads again when somebody calls `Changes.tell` with the subject [on], and when the network is back.
 */
@Composable
fun <T : Any> resource(name: String, vararg keys: Any?, start: T? = null, on: String? = null, load: suspend () -> T): Resource<T> {
    val r = retain(name, Session.user?.id, *keys) { scope -> Resource(scope, start, load) }
    val version = if (on == null) 0 else Changes[on]
    LaunchedEffect(r, version) { r.see(version) }
    LaunchedEffect(r, Online.now) { if (Online.now && r.error?.offline == true) r.reload() }
    return r
}

/** runs a call started by a button: `busy` while it runs, and its error for the line under the button */
@Stable
class Action(private val scope: CoroutineScope) {
    var busy by mutableStateOf(false)
        private set
    var error: ApiException? by mutableStateOf(null)

    /** a second tap while the first call runs does nothing */
    fun run(block: suspend () -> Unit) {
        if (busy) return
        busy = true
        error = null
        scope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: ApiException) {
                error = e
            } finally {
                busy = false
            }
        }
    }
}

/** an [Action] that survives rotation with its screen: `val send = action("send")` */
@Composable
fun action(name: String): Action = retain("action $name") { Action(it) }
