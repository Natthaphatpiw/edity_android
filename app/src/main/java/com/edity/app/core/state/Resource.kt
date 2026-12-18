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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Something loaded from the server: what [Resource] and [PagedList] have in common, and all that `Loaded` has to know */
abstract class Loadable<T : Any>(protected val scope: CoroutineScope) {
    abstract val data: T?
    abstract val error: ApiException?
    abstract val loading: Boolean
    private var job: Job? = null
    private var loadedAt = 0L
    private var seen = -1

    /** loads once; true when the answer came */
    protected abstract suspend fun run(): Boolean

    private suspend fun look() { if (run()) loadedAt = System.currentTimeMillis() }

    /** starts again and does not wait: the button "ลองใหม่" */
    fun reload() { job?.cancel(); job = scope.launch { look() } }

    /** starts again and waits: pull to refresh */
    suspend fun refresh() {
        job?.cancel()
        scope.async { look() }.also { job = it }.join()
    }

    /** loads again when the page is shown after being away for a minute, or when what it shows has changed since */
    internal fun see(version: Int) {
        val changed = version != seen && seen >= 0
        seen = version
        if (changed || !loading && System.currentTimeMillis() - loadedAt > 60_000) reload()
    }
}

/**
 * Something loaded from the server and its three states. Old [data] stays while it loads again and when that fails,
 * so a page never goes blank. Show it with [com.edity.app.design.Loaded]. A list that comes in pages is a [PagedList].
 *
 *     val job = resource("job", id) { Api.get<JobPage>("/v1/market/jobs/$id") }
 */
@Stable
class Resource<T : Any>(scope: CoroutineScope, start: T? = null, private val load: suspend () -> T) : Loadable<T>(scope) {
    override var data: T? by mutableStateOf(start)
    override var error: ApiException? by mutableStateOf(null)
        private set
    override var loading by mutableStateOf(true)
        private set

    init { reload() }

    override suspend fun run(): Boolean {
        loading = true
        try {
            data = load()
            error = null
        } catch (e: ApiException) {
            error = e
        }
        loading = false
        return error == null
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
    StaysFresh(r, on)
    return r
}

/** loads [of] again after `Changes.tell(on)`, after a minute away, and when the network is back */
@Composable
internal fun StaysFresh(of: Loadable<*>, on: String?) {
    val version = if (on == null) 0 else Changes[on]
    LaunchedEffect(of, version) { of.see(version) }
    LaunchedEffect(of, Online.now) {
        if (!Online.now) return@LaunchedEffect
        if (of.error?.offline == true) of.reload()
        else if (of is GoesOn && of.stuck?.offline == true) of.more()
    }
}

/** runs a call started by a button: `busy` while it runs, `done` for a moment after it went well, and its error for the line under the button */
@Stable
class Action(private val scope: CoroutineScope) {
    var busy by mutableStateOf(false)
        private set
    /** the tick on the button, or the word beside the switch. Show it only where the screen stays after saving */
    var done by mutableStateOf(false)
        private set
    var error: ApiException? by mutableStateOf(null)
    private var fading: Job? = null

    /** a second tap while the first call runs does nothing */
    fun run(block: suspend () -> Unit) = run(BUTTON, block)

    /** [shows] is how long `done` lasts, in milliseconds */
    fun run(shows: Long, block: suspend () -> Unit) {
        if (busy) return
        busy = true
        fading?.cancel()
        done = false
        error = null
        scope.launch {
            try {
                block()
                done = true
                fading = scope.launch { delay(shows); done = false }
            } catch (e: CancellationException) {
                throw e
            } catch (e: ApiException) {
                error = e
            } finally {
                busy = false
            }
        }
    }

    companion object {
        /** how long a button shows its tick, and a switch its word */
        const val BUTTON = 1000L
        const val WORD = 1500L
    }
}

/** an [Action] that survives rotation with its screen: `val send = action("send")` */
@Composable
fun action(name: String): Action = retain("action $name") { Action(it) }
