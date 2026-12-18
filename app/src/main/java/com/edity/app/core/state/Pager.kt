package com.edity.app.core.state

import com.edity.app.core.net.ApiException

/** rows per page where a screen has no reason to want another number */
const val PageSize = 24

/** what one page of a list is asked for with. [query] goes along with the list's own filters */
class Ask(val cursor: String? = null, val limit: Int = PageSize) {
    val query: Array<Pair<String, Any?>> get() = arrayOf("limit" to limit, "cursor" to cursor)
}

/**
 * The rows of a list read so far, or one page of it. [total] is how many there are in all, [next] leads to the rows
 * after these (null: there are none), and [extra] is what the list sends besides its rows: counts, packs, categories.
 */
data class Rows<T, X>(val items: List<T>, val total: Int, val next: String?, val extra: X) {
    fun <R> map(by: (T) -> R) = Rows(items.map(by), total, next, extra)

    /** the same list with one more [page]. A row that moved while somebody read on can come a second time: it is left out */
    fun then(page: Rows<T, X>, key: (T) -> Any): Rows<T, X> {
        val have = items.mapTo(HashSet(), key)
        return page.copy(items = items + page.items.filter { have.add(key(it)) })
    }

    /** the list told its [first] page again: what was read after it stays, unless the two no longer meet */
    fun startingWith(first: Rows<T, X>, key: (T) -> Any): Rows<T, X> {
        val last = first.items.lastOrNull()?.let(key)
        val at = items.indexOfLast { key(it) == last }
        if (last == null || first.next == null || at < 0 || at == items.lastIndex) return first
        val have = first.items.mapTo(HashSet(), key)
        return first.copy(items = first.items + items.drop(at + 1).filter { have.add(key(it)) }, next = next)
    }
}

/** every row of a list, for a file or a sum: goes on from the rows that are here, page by page */
suspend fun <T, X> Rows<T, X>.toTheEnd(key: (T) -> Any, ask: suspend (Ask) -> Rows<T, X>): Rows<T, X> {
    var rows = this
    while (true) {
        val from = rows.next ?: return rows
        rows = rows.then(ask(Ask(from, 100)), key)
        if (rows.next == from) return rows
    }
}

/**
 * Reads a list page by page. Plain code without a screen, so that it can be tested; screens use [PagedList].
 *
 * Whatever is asked for last wins: an answer that comes after a newer question is dropped. [tell] hears every change.
 */
class Pager<T, X>(
    start: Rows<T, X>? = null,
    private val size: Int = PageSize,
    private val key: (T) -> Any,
    private val ask: suspend (Ask) -> Rows<T, X>,
    private val tell: (Stand<T, X>) -> Unit = {},
) {
    /** where the list stands. [error] belongs to the first page, [stuck] to the one after the rows on screen */
    data class Stand<T, X>(
        val rows: Rows<T, X>? = null,
        val loading: Boolean = false,
        val error: ApiException? = null,
        val adding: Boolean = false,
        val stuck: ApiException? = null,
    )

    var now: Stand<T, X> = Stand(start)
        private set(v) { field = v; tell(v) }
    private var turn = 0
    /** another question was asked and has no answer yet: the rows on screen belong to the one before */
    private var changed = false
    /** the cursor was refused and the list read again; a second refusal in a row is shown */
    private var refused = false

    /**
     * Reads the list from its first page, as far as it was read before, so nobody loses their place. [anew] for
     * another question (a filter, a search): one page, and if that fails the old rows go, because they answer something else.
     */
    suspend fun load(anew: Boolean = false): Boolean {
        val mine = ++turn
        if (anew) changed = true
        val shown = if (changed) 0 else now.rows?.items?.size ?: 0
        now = now.copy(loading = true, adding = false, stuck = null)
        try {
            val rows = read(shown)
            if (mine != turn) return false
            changed = false
            now = Stand(rows)
            return true
        } catch (e: ApiException) {
            if (mine == turn) now = Stand(now.rows.takeIf { !changed }, error = e)
            return false
        }
    }

    /** a list gives only so many rows at a time: goes on until there are as many as there were */
    private suspend fun read(shown: Int): Rows<T, X> {
        val first = ask(Ask(limit = maxOf(size, shown)))
        var rows = first.copy(items = first.items.distinctBy(key))
        while (rows.items.size < shown) {
            val before = rows.items.size
            rows = rows.then(ask(Ask(rows.next ?: break, maxOf(size, shown - before))), key)
            if (rows.items.size == before) break
        }
        return rows
    }

    /** reads the page after the rows that are here; does nothing while something is under way or at the end */
    suspend fun next() {
        val cursor = now.rows?.next ?: return
        if (now.loading || now.adding) return
        val mine = turn
        now = now.copy(adding = true, stuck = null)
        try {
            val page = ask(Ask(cursor, size))
            if (mine != turn) return
            refused = false
            now = now.copy(rows = now.rows?.then(page, key), adding = false)
        } catch (e: ApiException) {
            if (mine != turn) return
            if (e.code != "cursor" || refused) {
                now = now.copy(adding = false, stuck = e)
                return
            }
            // the place in the list is gone, so it is read again from the top
            refused = true
            if (!load()) now.error?.let { if (!now.loading) now = now.copy(stuck = it) }
        }
    }

    /** changes the rows on screen without asking the server; the total follows the rows that came or went */
    fun change(with: (Rows<T, X>) -> Rows<T, X>) {
        val rows = now.rows ?: return
        val new = with(rows)
        val total = if (new.total != rows.total) new.total else (rows.total + new.items.size - rows.items.size).coerceAtLeast(0)
        now = now.copy(rows = new.copy(total = total))
    }

    /** takes the rows away: what is asked for next has nothing to do with them */
    fun clear() {
        turn++
        now = Stand()
    }

    /** the [first] page came again inside another answer */
    fun take(first: Rows<T, X>) {
        turn++
        changed = false
        now = Stand(now.rows?.startingWith(first, key) ?: first)
    }
}
