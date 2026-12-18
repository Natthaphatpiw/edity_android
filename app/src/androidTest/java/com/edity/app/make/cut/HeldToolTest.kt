package com.edity.app.make.cut

import com.edity.app.core.net.json
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.serializer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** The smaller AI tools after the app was closed: a request goes on under its own run, and nothing is asked (or paid) for twice. See [FakeApi] */
class HeldToolTest {
    /** each step of a run is done once and its answer is kept */
    private class Server {
        val done = ConcurrentHashMap<String, String>()
        val runs = CopyOnWriteArrayList<String>()
        val gone = CopyOnWriteArrayList<String>()
        @Volatile var jobs = emptyMap<String, String>()
        @Volatile var status = 200
        @Volatile var resume = true
        /** answers that really were made */
        val made = AtomicInteger()
        private val api = FakeApi(::answer)

        private fun answer(c: FakeApi.Call): Pair<Int, String> {
            if (c.path == "/v1/ai/status") return 200 to """{"configured":true,"queue":false,"resume":$resume}"""
            if (c.path.startsWith("/v1/ai/jobs")) return when {
                c.method == "DELETE" -> { gone += c.path.substringAfterLast('/'); 200 to "{}" }
                c.path == "/v1/ai/jobs" -> 200 to """{"jobs":[${jobs.entries.joinToString(",") { """{"id":"${it.key}","status":"${it.value}"}""" }}],"keepDays":7}"""
                else -> 404 to """{"error":"not found"}"""
            }
            if (!c.path.startsWith("/v1/ai")) return 404 to "{}"
            val run = c.headers["x-edity-run"].orEmpty()
            runs += run
            if (status != 200) return status to """{"error":"ไม่สำเร็จ","code":"${if (status == 402) "credits" else "x"}"}"""
            return 200 to done.getOrPut("$run/${c.headers["x-edity-step"].orEmpty()}") { """{"n":${made.incrementAndGet()}}""" }
        }

        fun close() = api.close()
    }

    @Serializable private data class Record(val run: AiRun.Kept, val ask: String, val stopped: ToolStop? = null)
    private val name = "test-tool"
    private lateinit var server: Server
    private val got = CopyOnWriteArrayList<Int>()
    @Volatile private var hold = false

    private fun test(work: suspend () -> Unit) = runBlocking(Dispatchers.Main) {
        withTimeout(20_000) {
            ToolShelf.drop(name)
            Ai.load(again = true)
            work()
            ToolShelf.drop(name)
        }
    }
    @Before fun open() { server = Server() }
    @After fun close() { server.resume = false; runBlocking { Ai.load(again = true) }; server.close() }

    /** the tool as a fresh start of the app has it */
    private fun tool() = HeldTool(name, String.serializer()) { _, run ->
        val a = AiStage.ask("/v1/ai-tools/hooks", json(), run, "hooks")
        // the app is closed before the answer is put away
        while (hold) delay(20)
        got += a.at("n").number!!.toInt()
    }
    private suspend fun record() = ToolShelf.read(name, Record.serializer())
    private fun write(r: Record) = ToolShelf.write(name, Record.serializer(), r)
    private suspend fun until(ready: () -> Boolean) { while (!ready()) delay(30) }

    @Test fun itGoesOnAfterTheAppWasClosed() = test {
        hold = true
        val first = tool()
        first.begin("ลิปสีชมพู")
        until { server.made.get() == 1 }
        // written down with its run, before anything came back
        val r = record()
        assertEquals("ลิปสีชมพู", r?.ask)
        assertEquals(server.runs[0], r?.run?.id)
        assertNotNull(r?.run?.jobs?.get("hooks"))
        first.leave()
        assertFalse(first.busy)
        assertNotNull(record())
        assertTrue(server.gone.isEmpty())

        hold = false
        val next = tool()
        assertTrue(next.open(true) && next.resumed)
        assertEquals("ลิปสีชมพู", next.recalled)
        until { got.isNotEmpty() && !next.busy }
        // the same run, the answer that was paid for, once
        assertEquals(listOf(1), got.toList())
        assertEquals(1, server.made.get())
        assertEquals(1, server.runs.toSet().size)
        assertNull(next.stopped)
        assertNull(record())
        assertFalse(tool().open(true))
    }

    @Test fun aFailureIsShownOnceAndTriedAgainUnderTheSameRun() = test {
        server.status = 502
        val t = tool()
        t.begin("a")
        until { t.stopped != null }
        assertEquals(ToolStop.Failed, t.stopped)
        assertEquals("ไม่สำเร็จ", t.why)
        assertNull(record())
        assertFalse(t.busy)
        server.status = 200
        t.again()
        until { got.isNotEmpty() }
        assertEquals(1, server.runs.toSet().size)
        assertEquals(1, server.made.get())
    }

    @Test fun withoutCreditsItWaitsForThePerson() = test {
        server.status = 402
        val t = tool()
        t.begin("a")
        until { t.stopped != null }
        assertEquals(ToolStop.Credits, t.stopped)
        assertEquals(ToolStop.Credits, record()?.stopped)
        server.status = 200
        // the app was closed: it is shown, and does not start by itself
        val next = tool()
        assertTrue(next.open(true) && !next.busy)
        assertEquals(ToolStop.Credits, next.stopped)
        assertEquals("a", next.recalled)
        assertEquals(1, server.runs.size)
        next.again()
        until { got.isNotEmpty() }
        assertEquals(1, server.runs.toSet().size)
    }

    @Test fun whatExpiredIsBoughtAgainOnlyWhenAsked() = test {
        write(Record(AiRun.Kept("run_old", jobs = mapOf("hooks" to ""), since = System.currentTimeMillis() - 8 * 86_400_000L), "a"))
        val t = tool()
        assertTrue(t.open(true))
        until { t.stopped != null }
        assertEquals(ToolStop.Expired, t.stopped)
        assertTrue(tool().open(true))
        delay(200)
        assertTrue(server.runs.isEmpty())
        t.again()
        until { got.isNotEmpty() }
        assertEquals(1, server.runs.size)
        assertNotEquals("run_old", server.runs[0])
    }

    @Test fun withoutTheServerItWaitsAndGoesOnByItself() = test {
        server.resume = false
        Ai.load(again = true)
        write(Record(AiRun.Kept("run_mine", jobs = mapOf("hooks" to "")), "a"))
        val t = tool()
        t.open(true)
        until { t.stopped != null }
        // asking a server that does not know the run would pay for it again
        assertEquals(ToolStop.Offline, t.stopped)
        assertTrue(server.runs.isEmpty())
        assertTrue(record().let { it != null && it.stopped == null })
        // trying again without it changes nothing, and still says what it was
        t.again()
        until { t.stopped != null }
        assertEquals(ToolStop.Offline, t.stopped)
        assertEquals("a", t.recalled)
        assertTrue(server.runs.isEmpty())
        assertNotNull(record())
        server.resume = true
        Ai.load(again = true)
        tool().open(true)
        until { got.isNotEmpty() }
        assertEquals(listOf("run_mine"), server.runs.toList())
    }

    @Test fun givingUpStopsTheJob() = test {
        hold = true
        server.jobs = mapOf("job_1" to "running", "job_2" to "done")
        val t = tool()
        t.begin("a")
        until { server.made.get() == 1 }
        t.giveUp()
        assertTrue(!t.busy && t.stopped == null)
        assertNull(record())
        until { server.gone.isNotEmpty() }
        assertEquals(listOf("job_1"), server.gone.toList())
        assertTrue(got.isEmpty())
    }

    @Test fun theSameQuestionGoesOnAndAnotherOneIsNew() = test {
        server.status = 502
        val t = tool()
        t.begin("a")
        until { t.stopped != null }
        t.begin("a")
        until { server.runs.size == 2 && t.stopped != null }
        assertEquals(server.runs[0], server.runs[1])
        t.begin("b")
        until { server.runs.size == 3 && t.stopped != null }
        assertNotEquals(server.runs[0], server.runs[2])
    }

    @Test fun aServerThatCannotResumeGetsNoStepsAndNothingIsWrittenDown() = test {
        server.resume = false
        Ai.load(again = true)
        hold = true
        val t = tool()
        t.begin("a")
        until { server.made.get() == 1 }
        assertNull(record())
        assertTrue(server.done.keys.all { it.endsWith("/") })
        hold = false
        until { got.isNotEmpty() }
        assertEquals(listOf(1), got.toList())
    }

    @Test fun aFailureThereCanBeTriedAgainToo() = test {
        server.resume = false
        Ai.load(again = true)
        server.status = 502
        val t = tool()
        t.begin("a")
        until { t.stopped != null }
        assertEquals(ToolStop.Failed, t.stopped)
        server.status = 200
        t.again()
        until { got.isNotEmpty() }
        assertEquals(listOf(1), got.toList())
    }
}
