package com.edity.app.make.cut

import com.edity.app.core.net.ApiException
import com.edity.app.core.net.AppJson
import com.edity.app.core.net.json
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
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
 * Going on with an AI request never asks, or pays, for a step twice. See [FakeApi] for what this needs.
 */
class ResumeTest {
    private class Server {
        val jobs = ConcurrentHashMap<String, String>()
        val calls = CopyOnWriteArrayList<String>()
        val bodies = CopyOnWriteArrayList<JsonElement>()
        @Volatile var resume = true
        val posts get() = calls.count { it.startsWith("POST") }
        private val api = FakeApi { answer(it.method, it.path, it.body) }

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

        fun close() = api.close()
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
