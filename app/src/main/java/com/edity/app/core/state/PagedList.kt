package com.edity.app.core.state

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.edity.app.core.generated.PageInfo
import com.edity.app.core.net.Api
import com.edity.app.core.net.ApiException
import com.edity.app.core.net.Paged
import com.edity.app.core.session.Session
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Something with more behind it, read when its end comes near: all that `MoreRows` has to know */
@Stable
interface GoesOn {
    /** where it goes on; null at the end */
    val next: String?
    /** it is being read again, so this is not the moment to go on */
    val loading: Boolean
    /** the next page is on its way */
    val adding: Boolean
    /** why the next page did not come */
    val stuck: ApiException?
    /** reads the next page: near the end of the list, or at a tap */
    fun more()
}

/**
 * A list of the server that comes in pages, with the states of a [Resource]: show it with `loaded` or `Loaded`, and
 * put `moreRows(list)` or `MoreRows(list)` after its rows, which reads the next page when the end comes near.
 * With [start] the first page is already here (it came inside another answer).
 */
@Stable
class PagedList<T : Any, X>(scope: CoroutineScope, key: (T) -> Any, size: Int = PageSize, start: Rows<T, X>? = null, internal var ask: suspend (Ask) -> Rows<T, X>) : Loadable<Rows<T, X>>(scope), GoesOn {
    private var stand by mutableStateOf(Pager.Stand(start, loading = start == null))
    private val pager = Pager(start, size, key, { this.ask(it) }) { stand = it }
    private var anew = false

    override val data get() = stand.rows
    override val error get() = stand.error
    override val loading get() = stand.loading
    val items get() = stand.rows?.items.orEmpty()
    /** how many there are in all, 0 until the first answer */
    val total get() = stand.rows?.total ?: 0
    override val next get() = stand.rows?.next
    override val adding get() = stand.adding
    override val stuck get() = stand.stuck

    init { if (start == null) reload() }

    override suspend fun run() = anew.let { anew = false; pager.load(it) }

    /** the question changed: from the first page. The old rows stay until the answer is there */
    fun restart() { anew = true; reload() }

    /** takes the rows away, for a question they have nothing to do with. [restart] follows */
    fun clear() = pager.clear()

    override fun more() { scope.launch { pager.next() } }

    fun change(with: (Rows<T, X>) -> Rows<T, X>) = pager.change(with)
    fun changeItems(with: (List<T>) -> List<T>) = pager.change { it.copy(items = with(it.items)) }
    internal fun take(first: Rows<T, X>) = pager.take(first)
}

/**
 * A [PagedList] that belongs to the screen it is made in, as `resource(…)` is for anything else:
 *
 *     val jobs = pages("jobs", category, key = JobPost::id) { page<JobPost>(it, "/v1/market/jobs", "category" to category) }
 */
@Composable
fun <T : Any, X> pages(name: String, vararg keys: Any?, key: (T) -> Any, on: String? = null, size: Int = PageSize, ask: suspend (Ask) -> Rows<T, X>): PagedList<T, X> {
    val r = retain(name, Session.user?.id, *keys) { scope -> PagedList(scope, key, size, null, ask) }
    // back on the page, the question is written with the state this composition holds, not the one before it
    SideEffect { r.ask = ask }
    StaysFresh(r, on)
    return r
}

/** The pages after one that came inside another answer: the reviews of a profile, the payouts of a year. [first] is that page; keep it in a `remember` */
@Composable
fun <T : Any, X> pagesAfter(name: String, vararg keys: Any?, first: Rows<T, X>, key: (T) -> Any, size: Int = PageSize, ask: suspend (Ask) -> Rows<T, X>): PagedList<T, X> {
    val made = retain(name, Session.user?.id, *keys) { scope -> AfterFirst(PagedList(scope, key, size, first, ask), first) }
    LaunchedEffect(made, first) { if (made.first != first) { made.first = first; made.list.take(first) } }
    return made.list
}

private class AfterFirst<T : Any, X>(val list: PagedList<T, X>, var first: Rows<T, X>)

/** one page of a list that sends nothing but rows */
suspend inline fun <reified T> page(ask: Ask, path: String, vararg query: Pair<String, Any?>): Rows<T, Unit> = Api.get<Paged<T>>(path, *query, *ask.query).rows

val <T> Paged<T>.rows get() = Rows(items, maxOf(total.toInt(), items.size), nextCursor, Unit)

/** the first page of a list as another answer carries it: its rows, and beside them where they go on */
fun <T> firstOf(items: List<T>, page: PageInfo) = Rows(items, maxOf(page.total.toInt(), items.size), page.nextCursor, Unit)

/** Every row of a list that comes in pages, for a calendar or a sum that has to have them all. [first] is the page that came inside another answer */
suspend fun <T, X> everyRow(first: Rows<T, X>, key: (T) -> Any, ask: suspend (Ask) -> Rows<T, X>): List<T> {
    var all = first
    while (all.next != null) all = all.then(ask(Ask(all.next, limit = MostRows)), key)
    return all.items
}

/** the most the server sends on one page */
private const val MostRows = 100
