package com.edity.app.make.cut

import com.edity.app.core.generated.AIJobList
import com.edity.app.core.net.Api
import com.edity.app.core.net.ApiException
import com.edity.app.core.net.json
import java.time.Instant
import kotlin.math.min
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject

/**
 * One stage of the AI on the server: a queued job while the queue is on, else one long request (MOBILE_API 5.5).
 * The answer, or the error, is the same either way.
 */
internal object AiStage {
    @Serializable private class Queued(val id: String = "")
    @Serializable private class Job(val status: String = "", val createdAt: String? = null, val result: JsonElement? = null, val error: String? = null, val errorStatus: Double? = null)

    /** the queue took the job and nobody ever started it */
    private class NotPickedUp : Exception()

    private const val PICKUP = 45_000L
    private const val LIMIT = 20 * 60_000L
    private const val PAUSE = 5 * 60_000L
    private var pausedUntil = 0L

    suspend fun run(kind: String, body: JsonObject, run: String): JsonElement = go(kind, body, run, kind, null)

    /** One step of a request that can go on after the app was closed. [step] is its name within the request (MOBILE_API 5.5) */
    suspend fun run(kind: String, body: JsonObject, log: AiRun, step: String = kind): JsonElement {
        Ai.load()
        log.check()
        // an API that cannot resume does not know the names
        if (Ai.status?.resume != true) return go(kind, body, log.id, kind, null)
        return earlier(step, log, free = kind == "upload")?.result ?: go(kind, body, log.id, step, log)
    }

    /** A request that is one long call and one step: a picture, the openings of a clip. Asked again it gives back what is there */
    suspend fun ask(path: String, body: JsonObject, log: AiRun, step: String): JsonElement {
        Ai.load()
        if (Ai.status?.resume != true) {
            if (log.begun) throw ApiException(0, "ติดต่อเซิร์ฟเวอร์ไม่ได้ ลองใหม่อีกครั้ง")
            return Api.post(path, body, headers = mapOf("X-Edity-Run" to log.id), timeout = 300)
        }
        return earlier(step, log, free = false)?.result ?: long(path, body, step, log)
    }

    /** Nobody wants a request any more: what still runs for it stops, and is not charged */
    fun letGo(run: String) = quietly {
        Ai.load()
        if (Ai.status?.resume != true) return@quietly
        repeat(2) { n ->
            val l = Api.get<AIJobList>("/v1/ai/jobs", "run" to run, "limit" to 100).jobs
            l.filter { it.status == "queued" || it.status == "running" }.forEach { stop(it.id) }
            // stopped right after it was sent: the server may not have written it down yet
            if (l.isNotEmpty() || n == 1) return@quietly
            delay(2000)
        }
    }

    class Earlier(val result: JsonElement, val at: Long)

    /**
     * The answer of a step that was started before the app was closed: waits for it while it is still being worked on. Null when there is
     * none to be had and the step has to be done again; one that failed cost nothing. [free]: doing it again costs nothing either
     */
    suspend fun earlier(step: String, log: AiRun, free: Boolean, within: Long = Long.MAX_VALUE): Earlier? {
        val id = log.job(step) ?: return null
        val job = try {
            Api.get<Job>("/v1/ai/jobs/$id")
        } catch (e: ApiException) {
            if (e.status != 404 && e.status < 500) throw e
            if (e.status == 404 && !free) throw ApiException(410, "ผลงานนี้เก็บไว้ครบ 7 วันแล้ว", "expired")
            return null
        }
        val at = job.createdAt?.let { runCatching { Instant.parse(it).toEpochMilli() }.getOrNull() } ?: System.currentTimeMillis()
        if (job.status == "failed" || System.currentTimeMillis() - at > within) return null
        if (job.status == "done") return Earlier(job.result ?: JsonNull, at)
        return try {
            Earlier(answer(id, log), at)
        } catch (_: NotPickedUp) {
            pausedUntil = System.currentTimeMillis() + PAUSE
            null
        } catch (e: ApiException) {
            if (e.status < 500) throw e
            null
        }
    }

    private suspend fun go(kind: String, body: JsonObject, run: String, step: String, log: AiRun?): JsonElement {
        val headers = mapOf("X-Edity-Run" to run)
        Ai.load()
        val s = Ai.status
        if (s != null && s.queue && System.currentTimeMillis() > pausedUntil && body.toString().toByteArray().size < s.queueMaxBytes - 1024) {
            val id = try {
                Api.post<Queued>("/v1/ai/jobs", json("kind" to kind, "body" to body, "step" to log?.let { step }, "projectId" to log?.kept?.projectId), headers = headers).id
            } catch (e: ApiException) {
                // 503: the queue is off; 413: too big for it. Both run directly
                if (e.status != 503 && e.status != 413) throw e
                if (e.status == 503) Ai.load(again = true)
                null
            }
            if (id != null) try {
                log?.started(step, id)
                return answer(id, log)
            } catch (_: NotPickedUp) {
                pausedUntil = System.currentTimeMillis() + PAUSE
            }
        }
        return if (log == null) Api.post("/v1/ai/$kind", body, headers = headers, timeout = 300) else long("/v1/ai/$kind", body, step, log)
    }

    private suspend fun long(path: String, body: JsonObject, step: String, log: AiRun): JsonElement {
        log.started(step)
        while (true) try {
            return Api.post(path, body, headers = mapOf("X-Edity-Run" to log.id, "X-Edity-Step" to step, "X-Edity-Project" to log.kept.projectId), timeout = 300)
        } catch (e: ApiException) {
            // asked for before the app was closed, and still being worked on
            val other = e.id?.takeIf { e.code == "running" && it != log.job(step) } ?: throw e
            log.started(step, other)
            earlier(step, log, free = true)?.let { return it.result }
        }
    }

    private suspend fun answer(id: String, log: AiRun?): JsonElement {
        val started = System.currentTimeMillis()
        var wait = 800L
        var misses = 0
        try {
            while (true) {
                delay(wait)
                wait = min(3000, wait + 400)
                val job = try {
                    Api.get<Job>("/v1/ai/jobs/$id").also { misses = 0 }
                } catch (e: ApiException) {
                    // the job goes on without us: a lost connection is not its end
                    if ((e.offline || e.status >= 500) && ++misses < 6) continue
                    throw e
                }
                val waited = System.currentTimeMillis() - started
                when (job.status) {
                    "done" -> return job.result ?: JsonNull
                    "failed" -> throw ApiException(job.errorStatus?.toInt() ?: 502, job.error ?: "งาน AI ไม่สำเร็จ ลองใหม่อีกครั้ง")
                    "queued" -> if (waited > PICKUP) { stop(id); throw NotPickedUp() }
                }
                if (waited > LIMIT) throw ApiException(504, "งาน AI ใช้เวลานานผิดปกติ ลองใหม่อีกครั้ง")
            }
        } catch (e: CancellationException) {
            if (log?.dropped != false) stop(id) // nobody waits for it any more
            throw e
        }
    }

    private fun stop(id: String) = quietly { Api.delete<Unit>("/v1/ai/jobs/$id") }
}

/** ends the whole cut instead of going on with the plain one: a worse clip would hide the reason */
internal val ApiException.stopsCut get() = needsSignIn || needsCredits || suspended || offline || expired
