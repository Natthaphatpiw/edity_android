package com.edity.app.make.cut

import com.edity.app.core.generated.MediaAsset
import com.edity.app.core.generated.Project
import com.edity.app.core.net.Api
import com.edity.app.core.net.json
import kotlinx.serialization.json.JsonElement

/** what every stage of one cut needs: the order, the project as it is now, and the way to the server */
internal class CutContext(val order: CutOrder, val clips: List<MediaAsset>, preview: Boolean, var project: Project) {
    /** the request being done, as the server knows it */
    var run = AiRun(project.id)
        private set
    /** the mark of the stored project this one was made from, see `AccountProjects.settle` */
    var madeFrom: String? = null
    val tier = if (preview) "balanced" else order.tier
    val ids = clips.map { it.id }
    var say: (CutStep) -> Unit = {}

    fun step(stage: Stage, state: StepState, part: Float? = null) {
        say(CutStep(stage, state, part))
        if (state == StepState.Done) run.changed()
    }

    /** the next request starts: the steps of one are never taken for those of another */
    fun begin(r: AiRun = AiRun(project.id)) {
        if (r === run) return
        r.changed = run.changed
        run.changed = {}
        run = r
    }

    suspend fun ai(stage: String, vararg body: Pair<String, Any?>, step: String = stage): JsonElement = AiStage.run(stage, json(*body, "tier" to tier), run, step)
    suspend fun file(clip: MediaAsset) = AiFile.of(clip, run.id, run)
    /** the answer of a step that was asked for before the app was closed: the clip it is about need not be sent again */
    suspend fun before(step: String): JsonElement? = AiStage.earlier(step, run, free = false)?.result

    /** a project on its way out: numbers and names only, no pictures of the footage */
    val slim get() = project.copy(assets = project.assets.map { it.copy(thumbnail = null, gemini = null, url = if (it.source == "upload") "" else it.url) }).wire()

    /** an answer of the server's steps as the project. The small pictures stay on the phone, so they are put back */
    fun keep(answer: JsonElement?): Boolean {
        val p = answer.read<Project>()?.takeIf { it.clips.isNotEmpty() } ?: return false
        val known = (project.assets + order.files + clips).associateBy { it.id }
        project = p.copy(assets = p.assets.map { a -> if (a.thumbnail != null) a else a.copy(thumbnail = known[a.id]?.thumbnail) })
        return true
    }
}

/** `/v1/edit/…`: what lies between the AI stages, worked out on the server with the website's own code. No AI, no credits */
internal suspend fun editStep(step: String, vararg body: Pair<String, Any?>): JsonElement = Api.post("/v1/edit/$step", json(*body), timeout = 60)
