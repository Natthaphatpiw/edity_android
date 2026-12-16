package com.edity.app.make.cut

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.edity.app.core.Core
import com.edity.app.core.generated.MediaAsset
import com.edity.app.core.generated.Project
import com.edity.app.core.generated.StyleDNA
import com.edity.app.core.media.Picked
import com.edity.app.core.net.Api
import com.edity.app.core.net.ApiException
import com.edity.app.core.net.json
import com.edity.app.core.session.Session
import com.edity.app.editor.Editor
import com.edity.app.editor.ExportOptions
import com.edity.app.shared.shareFile
import java.io.File
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonElement

/** The clip น้อง Edity is working on. It lives outside the screens: they can be left and opened again while it runs */
@Stable
object Cut {
    sealed interface Phase {
        data object Idle : Phase
        data object Working : Phase
        data object Asking : Phase
        data object Rendering : Phase
        /** the AI works on an account */
        data object SignIn : Phase
        data object Credits : Phase
        data object Done : Phase
        data class Failed(val why: String) : Phase
    }

    private sealed interface Job {
        data object Whole : Job
        data class Change(val request: String) : Job
        data object Render : Job
    }

    var phase: Phase by mutableStateOf(Phase.Idle)
        private set
    var order: CutOrder? by mutableStateOf(null)
        private set
    var steps: List<CutStep> by mutableStateOf(emptyList())
        private set
    var questions: CutQuestions? by mutableStateOf(null)
        private set

    /** the finished video, and everything that belongs to it */
    var file: File? by mutableStateOf(null)
        private set
    var made: Made? by mutableStateOf(null)
        private set
    var project: Project? by mutableStateOf(null)
        private set
    var style: StyleDNA? by mutableStateOf(null)
        private set
    /** what Edity answered to the last change */
    var reply: String? by mutableStateOf(null)
        private set
    /** the free look at the first 15 seconds, not the clip itself */
    var preview by mutableStateOf(false)
        private set
    /** what the server said when a free look was refused */
    var refused: String? by mutableStateOf(null)
        private set
    var startedAt by mutableLongStateOf(0L)
        private set
    /** 0 to 1, as it is shown */
    var shown by mutableFloatStateOf(0f)
        private set
    /** counts the tries: the tips for the wait are drawn anew for each */
    var run by mutableIntStateOf(0)
        private set

    private var work: CutWork? = null
    private var job: Job = Job.Whole
    private var task: kotlinx.coroutines.Job? = null
    private var ticker: kotlinx.coroutines.Job? = null
    private var answer: CompletableDeferred<CutReply>? = null
    private var rendered = 0f

    val busy get() = phase == Phase.Working || phase == Phase.Asking || phase == Phase.Rendering
    /** something is going on, or waits to be looked at */
    val open get() = phase != Phase.Idle
    val lines get() = linesOf(steps, rendering = phase == Phase.Rendering)
    private val overall get() = if (phase == Phase.Rendering) 0.85f + 0.15f * rendered else 0.85f * steps.done()

    // ---- starting and stopping

    fun start(o: CutOrder, preview: Boolean = false) {
        stop()
        clear()
        order = o
        this.preview = preview
        job = Job.Whole
        // asked before the slow part; the clips stay where they are
        if (!Session.signedIn) { phase = Phase.SignIn; return }
        go {
            work = if (!preview) CutWork(o) else CutWork(o, listOf(opening(o.clips[0])), preview = true).also {
                Api.post<JsonElement>("/v1/ai/preview", json(), headers = mapOf("X-Edity-Run" to it.x.run))
            }
        }
    }

    /** goes on where it stopped; nothing that was done is done, or paid for, again */
    fun again() {
        val o = order
        if (work == null && o != null) start(o, preview) else go()
    }

    fun change(request: String) {
        if (request.isBlank() || busy || work == null) return
        job = Job.Change(request.trim())
        go()
    }

    /** the whole cut once more, after a plain one stood in for the AI */
    fun redo() {
        val o = order ?: return
        (work ?: return).next(o.prompt())
        job = Job.Whole
        go()
    }

    fun answer(r: CutReply) {
        questions = null
        phase = Phase.Working
        answer?.complete(r)
    }

    /** stops the work; a finished clip stays on screen */
    fun cancel() {
        stop()
        if (file == null) clear() else phase = Phase.Done
    }

    /** done with this clip: the desk is free for the next one */
    fun reset() {
        stop()
        clear()
    }

    private fun stop() {
        task?.cancel()
        ticker?.cancel()
        answer = null
        questions = null
    }

    private fun clear() {
        val mine = if (preview) work?.x?.ids.orEmpty() - order?.clips.orEmpty().map { it.id }.toSet() else emptyList()
        if (mine.isNotEmpty()) Core.scope.launch { Editor.discard(mine) }
        work = null
        order = null
        file = null
        made = null
        project = null
        style = null
        reply = null
        preview = false
        refused = null
        steps = emptyList()
        phase = Phase.Idle
    }

    // ---- the work itself

    private fun go(prepare: (suspend () -> Unit)? = null) {
        task?.cancel()
        startedAt = System.currentTimeMillis()
        rendered = 0f
        refused = null
        run++
        steps = work?.steps ?: listOf(CutStep(Stage.Signals, StepState.Running))
        phase = Phase.Working
        tick()
        task = Core.scope.launch {
            var first = prepare
            while (true) {
                val began = System.currentTimeMillis()
                try {
                    first?.invoke()
                    first = null
                    step()
                    break
                } catch (e: ApiException) {
                    // the system cut the line while the app was away: go on as soon as it is back
                    if (!e.offline || AppInFront.leftAt < began) return@launch fail(e)
                    AppInFront.wait()
                }
            }
            phase = Phase.Done
            ticker?.cancel()
            // the desk is free for the next clip, unless it was changed meanwhile
            if (!preview && CutDesk.order == order) CutDesk.clear()
            try { Session.refresh() } catch (_: ApiException) { }
        }
    }

    private suspend fun step() {
        val w = work ?: return
        w.x.say = { s -> steps = if (steps.any { it.stage == s.stage }) steps.map { if (it.stage == s.stage) s else it } else steps + s }
        w.ask = { q ->
            val wait = CompletableDeferred<CutReply>()
            answer = wait
            questions = q
            phase = Phase.Asking
            wait.await()
        }
        (job as? Job.Change)?.let { change(w, it.request) }
        if (job == Job.Whole) whole(w)
        phase = Phase.Rendering
        // a free look is only for watching: it never becomes a project
        if (!preview) project = Editor.adopt(w.x.project).also { w.x.project = it }
        val options = if (preview) ExportOptions(height = 720, small = true, watermark = "ตัวอย่างจาก Edity", seconds = 15.0) else ExportOptions()
        val out = Editor.export(w.x.project, options) { rendered = it }
        file = withContext(Dispatchers.IO) { shareFile("edity-${System.currentTimeMillis().toString(36)}.${out.extension}").also { out.copyTo(it, overwrite = true); out.delete() } }
        if (!preview) w.x.project.templateId?.let { quietly { Api.post<Unit>("/v1/templates/$it/export") } }
    }

    private suspend fun change(w: CutWork, request: String) {
        steps = listOf(CutStep(Stage.Revise), CutStep(Stage.Apply))
        // it may have been worked on in the editor since
        project?.let { Editor.project(it.id) }?.let { w.x.project = it }
        val said = if (w.made?.plain == true) null else w.revise(request)
        if (said == null) {
            w.next(request)
            job = Job.Whole
            return
        }
        reply = said
        made = w.made
        project = w.x.project
        job = Job.Render
    }

    private suspend fun whole(w: CutWork) {
        steps = w.steps
        w.cut()
        made = w.made
        project = w.x.project
        style = w.style
        reply = if (file != null) w.made?.summary else null
        job = Job.Render
    }

    private fun fail(e: ApiException) {
        ticker?.cancel()
        if (e.needsSignIn) { phase = Phase.SignIn; return }
        if (e.needsCredits || e.suspended) {
            if (preview && work?.made == null) refused = e.message
            phase = Phase.Credits
            quietly { Session.refresh() }
            return
        }
        phase = Phase.Failed(e.message)
    }

    private fun tick() {
        ticker?.cancel()
        shown = 0f
        val eased = EasedProgress()
        ticker = Core.scope.launch {
            while (true) {
                eased.tick(overall, moving = phase != Phase.Asking)
                shown = eased.shown.toFloat()
                delay(200)
            }
        }
    }

    /** the first 24 seconds of a clip as a small file of its own: what the free look works on */
    private suspend fun opening(clip: MediaAsset): MediaAsset {
        if (clip.duration <= 24) return clip
        val shape = if ((clip.width ?: 9.0) > (clip.height ?: 16.0)) "16:9" else "9:16"
        val short = Editor.export(Editor.make(listOf(clip), clip.name, shape), ExportOptions(height = 720, small = true, seconds = 24.0))
        return Editor.take(Picked.of(short), name = clip.name).also { short.delete() }
    }
}
