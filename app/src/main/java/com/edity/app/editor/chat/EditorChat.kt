package com.edity.app.editor.chat

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.edity.app.core.generated.Clip
import com.edity.app.core.generated.CreditSummary
import com.edity.app.core.generated.Labels
import com.edity.app.core.generated.MediaAsset
import com.edity.app.core.generated.Project
import com.edity.app.core.net.Api
import com.edity.app.core.net.ApiException
import com.edity.app.core.net.json
import com.edity.app.core.session.Session
import com.edity.app.editor.Editor
import com.edity.app.editor.engine.asset
import com.edity.app.editor.engine.clipsOn
import com.edity.app.editor.engine.isImage
import com.edity.app.editor.engine.isVideo
import com.edity.app.editor.engine.main
import com.edity.app.editor.room.EditorModel
import com.edity.app.editor.room.EditorPanel
import com.edity.app.make.cut.Ai
import com.edity.app.make.cut.AiStage
import com.edity.app.make.cut.AppInFront
import com.edity.app.make.cut.CutOrder
import com.edity.app.make.cut.CutQuestions
import com.edity.app.make.cut.CutReply
import com.edity.app.make.cut.CutStep
import com.edity.app.make.cut.CutWork
import com.edity.app.make.cut.EasedProgress
import com.edity.app.make.cut.Made
import com.edity.app.make.cut.Stage
import com.edity.app.make.cut.StepState
import com.edity.app.make.cut.at
import com.edity.app.make.cut.done
import com.edity.app.make.cut.editStep
import com.edity.app.make.cut.list
import com.edity.app.make.cut.number
import com.edity.app.make.cut.plainWords
import com.edity.app.make.cut.quietly
import com.edity.app.make.cut.read
import com.edity.app.make.cut.wire
import com.edity.app.make.cut.withoutPictographs
import com.edity.app.make.cut.words
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** what Edity did for one request, and what there is to know about it */
internal data class ChatResult(
    val done: Boolean = false,
    val trouble: String? = null,
    val reply: String = "",
    val warnings: List<String> = emptyList(),
    val made: Made? = null,
    /** the request to send again when the plain cut stood in for the AI */
    val again: String? = null,
    /** [EditorModel.turn] right after the change */
    val turn: Int? = null,
    val bill: Bill? = null,
) {
    class Bill(val spent: Double, val left: Double, val free: Boolean)
}

/** a line of the conversation: [words] of the person, or the [result] */
internal data class ChatLine(val id: Int, val words: String? = null, val about: String? = null, val result: ChatResult? = null)

/**
 * The conversation with Edity about the open project. A first request, or one that needs a new plan, cuts the whole clip with the studio's own
 * [CutWork]; anything else changes only what was asked for. Either way the result is one step of undo.
 */
@Stable
internal class EditorChat(private val scope: CoroutineScope, private val model: EditorModel) {
    var lines by mutableStateOf(emptyList<ChatLine>())
        private set
    var busy by mutableStateOf(false)
        private set
    var questions by mutableStateOf<CutQuestions?>(null)
        private set
    /** 0 to 1 */
    var shown by mutableFloatStateOf(0f)
        private set
    var draft by mutableStateOf("")
    var tier by mutableStateOf("pro")
    var style by mutableStateOf<String?>(null)

    private var work: CutWork? = null
    private var job: Job? = null
    private var waiting: CompletableDeferred<CutReply>? = null
    private var steps = emptyList<CutStep>()
    private var next = 0
    /** AI runs of the request being done, with what they had used before it */
    private val runs = LinkedHashSet<String>()
    private val paid = HashMap<String, Double>()

    /** Edity worked on this clip before */
    val edited get() = model.project.clips.any { it.aiNote != null }

    // ---- asking

    /** for somebody who is signed in. [whole] cuts the clip anew; [prompt] is what the AI reads when it is not [text] */
    fun send(text: String, whole: Boolean = false, prompt: String? = null) {
        val words = text.trim()
        if (busy || words.isEmpty()) return
        val full = prompt ?: style?.takeIf { !edited }?.let { "$words\n(สไตล์ที่เลือก: $it — ${Labels.stylePresets[it]})" } ?: words
        model.pause()
        model.endGesture()
        draft = ""
        val mine = next + 1
        lines = lines + ChatLine(next, words, model.clip?.let(::nameOf)) + ChatLine(mine, result = ChatResult())
        next += 2
        busy = true
        shown = 0f
        runs.clear()
        steps = listOf(CutStep(Stage.Revise))
        job = scope.launch {
            val clock = launch { watch() }
            try {
                val ai = try { Ai.load(); Ai.status?.configured == true } catch (e: ApiException) { if (e.offline) throw e; false }
                if (whole || !edited || !ai || !change(full, mine)) cut(full, mine)
                answer(mine) { it.copy(done = true) }
            } catch (e: ApiException) {
                answer(mine) { it.copy(done = true, trouble = e.message) }
            } catch (e: CancellationException) {
                answer(mine) { it.copy(done = true, trouble = "ยกเลิกแล้ว") }
                throw e
            } finally {
                clock.cancel()
                busy = false
                questions = null
                waiting = null
                withContext(NonCancellable) { count(mine) }
            }
        }
    }

    fun stop() { job?.cancel() }

    fun reply(r: CutReply) {
        questions = null
        waiting?.complete(r)
    }

    /** a fresh conversation: what was learnt about the footage is forgotten too */
    fun clear() {
        if (busy) return
        lines = emptyList()
        work = null
    }

    /** only while the change is still the last thing that was done */
    fun canUndo(r: ChatResult) = r.turn != null && r.turn == model.turn

    private fun answer(id: Int, edit: (ChatResult) -> ChatResult) { lines = lines.map { if (it.id == id && it.result != null) it.copy(result = edit(it.result)) else it } }

    // ---- the work

    /** Changes what was asked for. False: this needs a new plan for the whole clip */
    private suspend fun change(request: String, mine: Int): Boolean {
        steps = listOf(CutStep(Stage.Revise, StepState.Running), CutStep(Stage.Apply))
        quietly { Api.post<Unit>("/v1/me/memory/events", json("kind" to "revise", "text" to request)) }
        val run = Ai.newRun().also { runs += it }
        val timeline = editStep("timeline", "project" to slim(model.project), "selection" to model.selection, "playhead" to model.time).at("timeline")
        val r = AiStage.run("revise", json("request" to request, "timeline" to timeline, "tier" to tier), run).at("result")
        val patches = r.at("patches").list
        if (r.at("action").words == "replan" || patches.isEmpty()) return false
        steps = listOf(CutStep(Stage.Revise, StepState.Done), CutStep(Stage.Apply, StepState.Running))
        val a = editStep("apply", "project" to slim(model.project), "patches" to patches)
        val applied = (a.at("applied").number ?: 0.0) > 0
        if (applied) a.at("project").read<Project>()?.let(::take)
        answer(mine) { it.copy(reply = withoutPictographs(plainWords(r.at("reply").words.orEmpty())), warnings = a.at("warnings").list.mapNotNull { w -> w.words }, turn = if (applied) model.turn else null) }
        return true
    }

    /** Cuts the whole clip anew from its footage */
    private suspend fun cut(prompt: String, mine: Int) {
        val order = order(prompt)
        val old = work?.takeIf { it.x.order.copy(words = "") == order.copy(words = "") }
        val w = old ?: CutWork(order).also { work = it }
        runs += w.x.run
        w.next(prompt)
        w.x.project = model.project
        steps = w.steps
        w.x.say = { s ->
            steps = if (steps.any { it.stage == s.stage }) steps.map { if (it.stage == s.stage) s else it } else steps + s
            // what was changed by hand while the AI was thinking is built upon, not lost
            if (s.stage == Stage.Apply && s.state == StepState.Running) w.x.project = merged(model.project, w.x.project)
        }
        w.ask = { q ->
            val d = CompletableDeferred<CutReply>().also { waiting = it }
            questions = q
            model.panel = EditorPanel.Chat
            model.buzz()
            d.await()
        }
        while (true) {
            val began = System.currentTimeMillis()
            try {
                w.cut()
                break
            } catch (e: ApiException) {
                // the phone cut the line while the app was away: go on as soon as it is back
                if (!e.offline || AppInFront.leftAt < began) throw e
                AppInFront.wait()
            }
        }
        take(w.x.project)
        model.seek(0.0)
        val made = w.made
        answer(mine) {
            it.copy(
                made = made, reply = withoutPictographs(plainWords(made?.summary.orEmpty())), warnings = made?.warnings.orEmpty(),
                again = prompt.takeIf { made != null && made.fallbacks.isNotEmpty() && !made.plain }, turn = model.turn,
            )
        }
    }

    private fun take(p: Project) = model.commit(emptyList()) { now ->
        // the small pictures of the footage never went to the server
        val known = now.assets.associateBy { it.id }
        p.copy(id = now.id, name = now.name, assets = p.assets.map { a -> a.copy(thumbnail = a.thumbnail ?: known[a.id]?.thumbnail, url = a.url.ifEmpty { known[a.id]?.url.orEmpty() }) })
    }

    private fun slim(p: Project) = p.copy(assets = p.assets.map { it.copy(thumbnail = null, gemini = null, url = if (it.source == "upload") "" else it.url) }).wire()

    /** what the AI read about the pictures, on the project as it is now */
    private fun merged(now: Project, notes: Project) = now.copy(assets = now.assets.map { a -> notes.asset(a.id)?.let { a.copy(picture = it.picture ?: a.picture, overlay = it.overlay ?: a.overlay) } ?: a })

    /** The footage on the main row, the pictures and extra clips Edity was asked to place */
    private suspend fun order(prompt: String): CutOrder {
        val p = model.project
        val main = p.main.id
        val byHand = p.clips.filter { it.trackId != main && it.aiNote == null }.mapNotNullTo(HashSet()) { it.assetId }
        val onMain = p.clipsOn(main).filter { it.isVideo }.mapNotNull { it.assetId }.distinct()
        val uploads = p.assets.filter { it.source == "upload" && it.id !in byHand && it.id !in onMain }
        fun told(a: MediaAsset) = !a.userPrompt.isNullOrBlank() || a.picture != null || a.overlay != null
        val extras = uploads.filter { it.isVideo && told(it) }.take(CutOrder.EXTRAS)
        val pictures = uploads.filter { it.isImage && told(it) && it.credit == null }.take(CutOrder.PICTURES)
        val clips = onMain.mapNotNull { p.asset(it) }.ifEmpty { uploads.filter { it.isVideo && it !in extras } }
        if (clips.isEmpty()) throw ApiException(400, "ยังไม่มีวิดีโอในโปรเจกต์ เพิ่มคลิปก่อน แล้วค่อยสั่ง AI")
        (clips + extras + pictures).forEach { if (!Editor.fetch(it)) throw ApiException(400, "ไม่พบไฟล์ “${it.name}” ในเครื่องนี้ เลือกไฟล์อีกครั้งแล้วค่อยสั่ง AI") }
        return CutOrder(clips = clips, pictures = pictures, extras = extras, words = prompt, platform = if (p.aspectRatio == "3:4") "lemon8" else "tiktok", tier = tier)
    }

    // ---- how far it is, and what it took

    private suspend fun watch() {
        val eased = EasedProgress()
        while (true) {
            eased.tick(steps.done(), moving = questions == null)
            shown = eased.shown.toFloat()
            delay(200)
        }
    }

    private suspend fun count(mine: Int) {
        var spent = 0.0
        var last: CreditSummary? = null
        for (r in runs.toList()) {
            val c = try { Api.get<CreditSummary>("/v1/credits", "run" to r) } catch (_: ApiException) { continue }
            val now = c.runSpent ?: 0.0
            spent += now - (paid[r] ?: 0.0)
            paid[r] = now
            last = c
        }
        last?.let { c -> if (spent > 0) answer(mine) { it.copy(bill = ChatResult.Bill(spent, c.credits, c.free)) } }
        if (Session.signedIn) Session.refreshCredits()
    }
}

/** how a clip is called in the conversation */
internal fun nameOf(c: Clip): String = when (c.type) {
    "text" -> "ข้อความ “${c.text.orEmpty().let { if (it.length > 22) it.take(22) + "…" else it }}”"
    "sticker" -> "สติกเกอร์"
    "effect" -> "เอฟเฟกต์ ${Labels.effectLabels[c.effect].orEmpty()}"
    "audio" -> when (c.role) { "music" -> "เพลง"; "sfx" -> "เสียงเอฟเฟกต์"; else -> "เสียง" }
    "video" -> "คลิปวิดีโอ"
    else -> "รูปภาพ"
}
