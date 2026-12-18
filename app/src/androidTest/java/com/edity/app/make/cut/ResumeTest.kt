package com.edity.app.make.cut

import com.edity.app.core.net.ApiException
import com.edity.app.core.net.AppJson
import com.edity.app.core.net.json
import java.net.InetAddress
import java.net.ServerSocket
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.concurrent.thread
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.JsonElement
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test

/**
 * Going on with an AI request never asks, or pays, for a step twice. A small server on the phone itself stands in for the API, so this needs
 * a debug build made with `-Pedity.host=localhost` and no `adb reverse` of port 8787.
 */
class ResumeTest {
    private class Server {
        val jobs = ConcurrentHashMap<String, String>()
        val calls = CopyOnWriteArrayList<String>()
        val bodies = CopyOnWriteArrayList<JsonElement>()
        @Volatile var resume = true
        private val socket = ServerSocket(8787, 50, InetAddress.getByName("localhost"))
        val posts get() = calls.count { it.startsWith("POST") }

        init {
            thread(isDaemon = true) {
                while (!socket.isClosed) {
                    val s = runCatching { socket.accept() }.getOrNull() ?: break
                    thread(isDaemon = true) { s.use { runCatching { serve(it.getInputStream().buffered(), it.getOutputStream()) } } }
                }
            }
        }

        private fun serve(input: java.io.InputStream, out: java.io.OutputStream) {
            fun line() = buildString { while (true) { val c = input.read(); if (c < 0 || c == '\n'.code) break; if (c != '\r'.code) append(c.toChar()) } }
            val (method, path) = line().split(" ")
            var length = 0
            while (true) { val h = line(); if (h.isEmpty()) break; if (h.startsWith("content-length:", true)) length = h.substringAfter(':').trim().toInt() }
            val body = ByteArray(length).also { var n = 0; while (n < length) n += input.read(it, n, length - n) }.decodeToString()
            val (status, text) = answer(method, path.substringBefore('?'), body)
            out.write("HTTP/1.1 $status X\r\nContent-Type: application/json\r\nContent-Length: ${text.toByteArray().size}\r\nConnection: close\r\n\r\n$text".toByteArray())
            out.flush()
        }

        private fun answer(method: String, path: String, body: String): Pair<Int, String> {
            if (path == "/v1/ai/status") return 200 to """{"configured":true,"queue":true,"resume":$resume}"""
            if (!path.startsWith("/v1/ai/")) return 404 to "{}"
            calls += "$method $path"
            if (method == "POST" && path == "/v1/ai/jobs") {
                bodies += AppJson.parseToJsonElement(body)
                val id = "job_${jobs.size + 1}"
                jobs[id] = """{"status":"running"}"""
                return 202 to """{"id":"$id","status":"queued"}"""
            }
            if (method == "DELETE") return 200 to "{}"
            return jobs[path.removePrefix("/v1/ai/jobs/")]?.let { 200 to it } ?: (404 to """{"error":"not found"}""")
        }

        fun close() = socket.close()
    }

    private lateinit var server: Server
    private fun run(vararg jobs: Pair<String, String>) = AiRun(AiRun.Kept("run_test", "prj", jobs.toMap()))
    private fun test(work: suspend kotlinx.coroutines.CoroutineScope.() -> Unit) = runBlocking(Dispatchers.Main) { withTimeout(20_000) { Ai.load(again = true); work() } }
    private suspend fun until(ready: () -> Boolean) { while (!ready()) delay(30) }

    @Before fun open() { server = Server() }
    @After fun close() { server.resume = false; runBlocking { Ai.load(again = true) }; server.close() }

    @Test fun aStepGoesOnAfterTheAppWasClosed() = test {
        val run = run()
        val first = launch { AiStage.run("plan", json("a" to 1), run) }
        until { run.job("plan") != null }
        assertEquals("job_1", run.job("plan"))
        assertEquals("plan", server.bodies[0].at("step").words)
        assertEquals("prj", server.bodies[0].at("projectId").words)
        first.cancelAndJoin()
        delay(300)
        assertFalse(server.calls.any { it.startsWith("DELETE") })

        server.jobs["job_1"] = """{"status":"done","result":{"script":7}}"""
        assertEquals(7.0, AiStage.run("plan", json("a" to 1), AiRun(run.kept)).at("script").number)
        assertEquals(1, server.posts)
    }

    @Test fun stoppingItStopsTheJob() = test {
        val run = run()
        val work = launch { AiStage.run("plan", json(), run) }
        until { run.job("plan") != null }
        run.dropped = true
        work.cancelAndJoin()
        until { "DELETE /v1/ai/jobs/job_1" in server.calls }
    }

    @Test fun onlyAFailedStepIsDoneAgain() = test {
        server.jobs["job_1"] = """{"status":"failed","error":"x"}"""
        val run = run("plan" to "job_1")
        val work = async { AiStage.run("plan", json(), run) }
        until { run.job("plan") == "job_2" }
        server.jobs["job_2"] = """{"status":"done","result":{"script":1}}"""
        assertEquals(1.0, work.await().at("script").number)
        assertEquals(1, server.posts)
    }

    @Test fun whatTheServerLetGoOfIsNotBoughtAgainByItself() = test {
        val run = run("plan" to "job_9", "upload:a" to "job_8")
        try { AiStage.run("plan", json(), run); fail("expired") } catch (e: ApiException) { assertTrue(e.expired && e.stopsCut) }
        assertEquals(0, server.posts)
        // handing a clip over costs nothing: that is simply done again
        assertNull(AiStage.earlier("upload:a", run, free = true))
    }

    @Test fun aServerThatCannotResumeIsNotAskedAgain() = test {
        server.resume = false
        Ai.load(again = true)
        try { AiStage.run("plan", json(), run("refine" to "job_1")); fail("offline") } catch (e: ApiException) { assertTrue(e.offline) }
        assertEquals(0, server.posts)
    }
}
