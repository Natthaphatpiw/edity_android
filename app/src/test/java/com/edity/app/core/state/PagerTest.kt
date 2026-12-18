package com.edity.app.core.state

import com.edity.app.core.net.ApiException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private data class Row(val id: Int, val words: String = "")

/** A list as the server keeps it: rows in order, a cursor that names the last row given, and a most per page */
private class Server(var rows: List<Row>, private val most: Int = 100) {
    val asked = ArrayList<Ask>()
    /** questions wait here for [answer] while this is on */
    var slow = false
    val waiting = ArrayDeque<CompletableDeferred<Unit>>()
    var fails: ApiException? = null

    suspend fun page(ask: Ask): Rows<Row, String> {
        asked += ask
        val now = rows
        if (slow) CompletableDeferred<Unit>().also { waiting += it }.await()
        fails?.let { fails = null; throw it }
        val from = if (ask.cursor == null) 0 else now.indexOfFirst { "after ${it.id}" == ask.cursor }.also { if (it < 0) throw ApiException(400, "ลองใหม่", "cursor") } + 1
        val items = now.drop(from).take(minOf(ask.limit, most))
        val more = from + items.size < now.size
        return Rows(items, now.size, if (more) "after ${items.last().id}" else null, "of ${now.size}")
    }

    fun answer() = waiting.removeFirst().complete(Unit)
}

private fun rows(ids: IntRange) = ids.map { Row(it) }

class PagerTest {
    private fun pager(server: Server, size: Int = 3) = Pager(size = size, key = Row::id, ask = server::page)
    private val Pager<Row, String>.ids get() = now.rows?.items.orEmpty().map { it.id }

    /** starts right away and runs until it has to wait, as a tap on the main thread does */
    private fun CoroutineScope.begin(what: suspend () -> Unit) = launch(start = CoroutineStart.UNDISPATCHED) { what() }

    @Test fun aSumReadsEveryPageOnce() = runBlocking {
        val server = Server(rows(1..250))
        val first = server.page(Ask(limit = 50))
        // one that moved down while the list was read comes twice
        val all = everyRow(first, Row::id) { ask -> server.page(ask).let { r -> r.copy(items = listOf(Row(50)) + r.items) } }
        assertEquals((1..250).toList(), all.map { it.id })
        assertEquals(listOf(null, "after 50", "after 150"), server.asked.map { it.cursor })
        assertEquals(listOf(50, 100, 100), server.asked.map { it.limit })
    }

    @Test fun aShortListIsAskedForOnce() = runBlocking {
        val server = Server(rows(1..3))
        assertEquals(3, everyRow(server.page(Ask()), Row::id, server::page).size)
        assertEquals(1, server.asked.size)
    }

    @Test fun firstPage() = runBlocking {
        val list = pager(Server(rows(1..7)))
        assertTrue(list.load())
        assertEquals(listOf(1, 2, 3), list.ids)
        assertEquals(7, list.now.rows?.total)
        assertEquals("of 7", list.now.rows?.extra)
        assertFalse(list.now.loading)
        assertNotNull(list.now.rows?.next)
    }

    @Test fun nextPagesUntilTheEnd() = runBlocking {
        val server = Server(rows(1..7))
        val list = pager(server)
        list.load()
        list.next()
        assertEquals((1..6).toList(), list.ids)
        list.next()
        assertEquals((1..7).toList(), list.ids)
        assertNull(list.now.rows?.next)
        list.next()
        assertEquals("nothing is asked at the end", 3, server.asked.size)
    }

    @Test fun aListShorterThanAPageHasNoNextPage() = runBlocking {
        val list = pager(Server(rows(1..2)))
        list.load()
        assertNull(list.now.rows?.next)
        assertEquals(2, list.now.rows?.total)
    }

    @Test fun anEmptyListHasNoNextPage() = runBlocking {
        val list = pager(Server(emptyList()))
        list.load()
        assertEquals(0, list.now.rows?.total)
        assertNull(list.now.rows?.next)
        assertNull(list.now.error)
    }

    @Test fun aRowThatMovedComesOnce() = runBlocking {
        val server = Server(rows(1..6))
        val list = pager(server)
        list.load()
        server.rows = listOf(Row(4), Row(5), Row(1), Row(2), Row(3), Row(1), Row(6))
        list.next()
        assertEquals(listOf(1, 2, 3, 6), list.ids)
        assertEquals("the newest count counts", 7, list.now.rows?.total)
    }

    @Test fun onlyOneNextPageAtATime() = runBlocking {
        val server = Server(rows(1..9))
        val list = pager(server)
        list.load()
        server.slow = true
        val one = begin { list.next() }
        val two = begin { list.next() }
        assertTrue(list.now.adding)
        server.answer()
        one.join(); two.join()
        assertEquals(2, server.asked.size)
        assertEquals((1..6).toList(), list.ids)
    }

    @Test fun aPageThatFailedIsAskedForAgain() = runBlocking {
        val server = Server(rows(1..5))
        val list = pager(server)
        list.load()
        server.fails = ApiException(0, "ไม่มีเน็ต")
        list.next()
        assertEquals("ไม่มีเน็ต", list.now.stuck?.message)
        assertFalse(list.now.adding)
        assertNull("the rows on screen are fine", list.now.error)
        assertEquals(listOf(1, 2, 3), list.ids)
        list.next()
        assertNull(list.now.stuck)
        assertEquals((1..5).toList(), list.ids)
    }

    @Test fun aRefusedCursorReadsFromTheTop() = runBlocking {
        val server = Server(rows(1..9))
        val list = pager(server)
        list.load()
        server.rows = rows(11..19)
        list.next()
        assertEquals(listOf(11, 12, 13), list.ids)
        assertNull(list.now.stuck)
        list.next()
        assertEquals((11..16).toList(), list.ids)
    }

    @Test fun aCursorRefusedAgainAndAgainDoesNotGoRound() = runBlocking {
        val server = Server(rows(1..9))
        val list = pager(server)
        list.load()
        server.fails = ApiException(400, "ลองใหม่", "cursor")
        list.next()
        server.fails = ApiException(400, "ลองใหม่", "cursor")
        list.next()
        assertEquals("cursor", list.now.stuck?.code)
        assertEquals(listOf(1, 2, 3), list.ids)
        list.next()
        assertEquals((1..6).toList(), list.ids)
    }

    @Test fun refreshKeepsThePlace() = runBlocking {
        val server = Server(rows(1..20))
        val list = pager(server)
        list.load(); list.next(); list.next()
        server.rows = listOf(Row(0)) + rows(1..20)
        server.slow = true
        val again = begin { list.load() }
        assertTrue(list.now.loading)
        assertEquals("old rows stay", (1..9).toList(), list.ids)
        server.answer()
        again.join()
        assertEquals((0..8).toList(), list.ids)
        assertEquals(21, list.now.rows?.total)
    }

    @Test fun refreshOfManyRowsTakesSeveralQuestions() = runBlocking {
        val server = Server(rows(1..30), most = 4)
        val list = pager(server)
        list.load()
        repeat(3) { list.next() }
        assertEquals((1..12).toList(), list.ids)
        server.asked.clear()
        list.load()
        assertEquals((1..12).toList(), list.ids)
        assertEquals(3, server.asked.size)
    }

    @Test fun aListThatShrankIsReadToItsEnd() = runBlocking {
        val server = Server(rows(1..9))
        val list = pager(server)
        list.load(); list.next()
        server.rows = rows(1..2)
        list.load()
        assertEquals(listOf(1, 2), list.ids)
        assertNull(list.now.rows?.next)
    }

    @Test fun aRefreshThatFailsKeepsTheRows() = runBlocking {
        val server = Server(rows(1..5))
        val list = pager(server)
        list.load()
        server.fails = ApiException(500, "ระบบขัดข้อง")
        assertFalse(list.load())
        assertEquals("ระบบขัดข้อง", list.now.error?.message)
        assertEquals(listOf(1, 2, 3), list.ids)
        assertFalse(list.now.loading)
    }

    @Test fun refreshDuringANextPage() = runBlocking {
        val server = Server(rows(1..9))
        val list = pager(server)
        list.load()
        server.slow = true
        val next = begin { list.next() }
        server.rows = rows(21..29)
        val again = begin { list.load() }
        assertFalse("the refresh takes over", list.now.adding)
        server.answer() // the next page of before
        next.join()
        assertEquals("a late page is not put under the rows", listOf(1, 2, 3), list.ids)
        assertTrue(list.now.loading)
        server.answer()
        again.join()
        assertEquals(listOf(21, 22, 23), list.ids)
        assertFalse(list.now.loading)
    }

    @Test fun nothingIsAddedDuringARefresh() = runBlocking {
        val server = Server(rows(1..9))
        val list = pager(server)
        list.load()
        server.slow = true
        val again = begin { list.load() }
        list.next()
        assertEquals(2, server.asked.size)
        server.answer()
        again.join()
    }

    @Test fun anotherFilterDuringALoad() = runBlocking {
        val server = Server(rows(1..9))
        val list = pager(server)
        list.load(); list.next()
        server.slow = true
        val old = begin { list.load() }
        server.rows = rows(51..59)
        val new = begin { list.load(anew = true) }
        server.waiting.removeLast().complete(Unit) // the newer question is answered first
        new.join()
        assertEquals("one page of the new list", listOf(51, 52, 53), list.ids)
        server.answer()
        old.join()
        assertEquals("the answer for the old filter is dropped", listOf(51, 52, 53), list.ids)
        assertFalse(list.now.loading)
        assertEquals(3, server.asked.last().limit)
    }

    @Test fun anotherFilterThatFailsShowsNoOldRows() = runBlocking {
        val server = Server(rows(1..9))
        val list = pager(server)
        list.load()
        server.fails = ApiException(500, "ระบบขัดข้อง")
        list.load(anew = true)
        assertNull(list.now.rows)
        assertNotNull(list.now.error)
        // "ลองใหม่" asks for the new list from its first page
        list.load()
        assertEquals(listOf(1, 2, 3), list.ids)
    }

    @Test fun theTotalFollowsRowsThatComeAndGo() = runBlocking {
        val list = pager(Server(rows(1..7)))
        list.load()
        list.change { r -> r.copy(items = r.items.filter { it.id != 2 }) }
        assertEquals(6, list.now.rows?.total)
        list.change { r -> r.copy(items = r.items.map { if (it.id == 3) it.copy(words = "ใหม่") else it }, extra = "ใหม่") }
        assertEquals(6, list.now.rows?.total)
        assertEquals("ใหม่", list.now.rows?.extra)
        assertEquals("ใหม่", list.now.rows?.items?.last()?.words)
    }

    @Test fun aFirstPageThatCameInsideAnotherAnswer() = runBlocking {
        val server = Server(rows(1..9))
        val list = Pager(server.page(Ask(limit = 3)), 3, Row::id, server::page)
        assertEquals(listOf(1, 2, 3), list.ids)
        list.next()
        assertEquals((1..6).toList(), list.ids)
        // the other answer comes again: what was read after its page stays
        list.take(server.page(Ask(limit = 3)))
        assertEquals((1..6).toList(), list.ids)
        list.next()
        assertEquals((1..9).toList(), list.ids)
        // and goes when the two do not meet any more
        server.rows = rows(31..39)
        list.take(server.page(Ask(limit = 3)))
        assertEquals(listOf(31, 32, 33), list.ids)
        list.next()
        assertEquals((31..36).toList(), list.ids)
    }

    @Test fun everyRowForAFile() = runBlocking {
        val server = Server(rows(1..250))
        val all = server.page(Ask(limit = 3)).toTheEnd(Row::id, server::page)
        assertEquals((1..250).toList(), all.items.map { it.id })
        assertNull(all.next)
    }
}
