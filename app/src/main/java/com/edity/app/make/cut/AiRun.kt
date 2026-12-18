package com.edity.app.make.cut

import com.edity.app.core.net.ApiException
import kotlinx.serialization.Serializable

/**
 * One request to น้อง Edity on the server: its id, and which job does which step of it. The server does and charges a step of a
 * run once and keeps its answer for a week, so a request that was cut short is asked again under the same id: what was paid for
 * comes back at no cost, and only the missing steps are done.
 */
internal class AiRun(kept: Kept) {
    @Serializable
    data class Kept(
        /** one id for all AI calls of a request: one line in the credit history */
        val id: String = Ai.newRun(),
        val projectId: String = "",
        /** step to job; "" when it ran inside one long call and the job is not known */
        val jobs: Map<String, String> = emptyMap(),
        val since: Long = System.currentTimeMillis(),
    ) {
        /** the server lets go of its answers after a week */
        val old get() = jobs.isNotEmpty() && System.currentTimeMillis() - since > WEEK
    }

    constructor(projectId: String) : this(Kept(projectId = projectId))

    var kept = kept
        private set
    /** there is something new to write down */
    var changed: () -> Unit = {}
    /** The person stopped it: only then are its jobs stopped too. When a screen goes away the server finishes what it has begun */
    var dropped = false
        get() = field || parent?.dropped == true
    /** the request this one is a part of */
    var parent: AiRun? = null

    val id get() = kept.id
    val begun get() = kept.jobs.isNotEmpty()
    fun job(step: String) = kept.jobs[step]?.ifEmpty { null }

    fun started(step: String, job: String = "") {
        kept = kept.copy(jobs = kept.jobs + (step to job))
        changed()
    }

    /** begun with the AI, so it goes on with the AI: a plain cut in its place would throw away what was paid for */
    fun check() {
        val s = Ai.status
        if (begun && (s == null || !s.resume || !s.configured)) throw ApiException(0, "ติดต่อเซิร์ฟเวอร์ไม่ได้ ลองใหม่อีกครั้ง")
    }

    companion object {
        const val WEEK = 7 * 86_400_000L
    }
}
