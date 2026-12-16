package com.edity.app.make.cut

import com.edity.app.core.net.Api
import com.edity.app.core.net.ApiException
import com.edity.app.core.net.json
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
    @Serializable private class Job(val status: String = "", val result: JsonElement? = null, val error: String? = null, val errorStatus: Double? = null)

    /** the queue took the job and nobody ever started it */
    private class NotPickedUp : Exception()

    private const val PICKUP = 45_000L
    private const val LIMIT = 20 * 60_000L
    private const val PAUSE = 5 * 60_000L
    private var pausedUntil = 0L

    suspend fun run(kind: String, body: JsonObject, run: String): JsonElement {
        val headers = mapOf("X-Edity-Run" to run)
        Ai.load()
        val s = Ai.status
        if (s != null && s.queue && System.currentTimeMillis() > pausedUntil && body.toString().toByteArray().size < s.queueMaxBytes - 1024) {
            val id = try {
                Api.post<Queued>("/v1/ai/jobs", json("kind" to kind, "body" to body), headers = headers).id
            } catch (e: ApiException) {
                // 503: the queue is off; 413: too big for it. Both run directly
                if (e.status != 503 && e.status != 413) throw e
                if (e.status == 503) Ai.load(again = true)
                null
            }
            if (id != null) try {
                return answer(id)
            } catch (_: NotPickedUp) {
                pausedUntil = System.currentTimeMillis() + PAUSE
            }
        }
        return Api.post("/v1/ai/$kind", body, headers = headers, timeout = 300)
    }

    private suspend fun answer(id: String): JsonElement {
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
            stop(id) // nobody waits for it any more
            throw e
        }
    }

    private fun stop(id: String) = quietly { Api.delete<Unit>("/v1/ai/jobs/$id") }
}

/** ends the whole cut instead of going on with the plain one: a worse clip would hide the reason */
internal val ApiException.stopsCut get() = needsSignIn || needsCredits || suspended || offline
