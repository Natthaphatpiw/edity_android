package com.edity.app.editor.chat

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.edity.app.core.Core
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
import com.edity.app.editor.engine.hasAll
import com.edity.app.editor.engine.asset
import com.edity.app.editor.engine.clipsOn
import com.edity.app.editor.engine.isImage
import com.edity.app.editor.engine.isVideo
import com.edity.app.editor.engine.main
import com.edity.app.editor.media.ProjectShelf
import com.edity.app.editor.room.EditorModel
import com.edity.app.editor.room.EditorPanel
import com.edity.app.make.cut.Ai
import com.edity.app.make.cut.AiRun
import com.edity.app.make.cut.AiStage
import com.edity.app.make.cut.AppInFront
import com.edity.app.make.cut.CutOrder
import com.edity.app.make.cut.CutQuestions
import com.edity.app.make.cut.CutReply
import com.edity.app.make.cut.CutStep
import com.edity.app.make.cut.CutWork
import com.edity.app.make.cut.EasedProgress
import com.edity.app.make.cut.HeldCut
import com.edity.app.make.cut.HeldState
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
    /** it stopped and can go on */
    val held: HeldState? = null,
    /** it was begun before the room was closed */
    val resumed: Boolean = false,
) {
    class Bill(val spent: Double, val left: Double, val free: Boolean)
}

/** a line of the conversation: [words] of the person, or the [result] */
internal data class ChatLine(val id: Int, val words: String? = null, val about: String? = null, val result: ChatResult? = null)

/**
 * The conversation with Edity about the open project. A first request, or one that needs a new plan, cuts the whole clip with the studio's own
 * [CutWork]; anything else changes only what was asked for. Either way the result is one step of undo.
 * A request is written down as it goes ([HeldCut]): when the room or the app was closed in the middle, it goes on the next time the project opens.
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
    /** the request being done as it is written down, and its steps on the server */
    private var asked: HeldCut? = null
    private var run: AiRun? = null
    private val shelf = ProjectShelf.current.held
    /** the app may be closed: this request goes on later */
    var keeping by mutableStateOf(false)
        private set

    init { model.workers += { busy } }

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
        settle()
        perform(HeldCut(AiRun.Kept(projectId = model.project.id), words, full, model.clip?.let(::nameOf), whole = whole || !edited, tier = tier, selection = model.selection, time = model.time))
    }

    private fun show(h: HeldCut, r: ChatResult): Int {
        lines = lines + ChatLine(next, h.words, h.about) + ChatLine(next + 1, result = r)
        next += 2
        return next - 1
    }

    private fun perform(h: HeldCut, resumed: Boolean = false) {
        val mine = show(h, ChatResult(resumed = resumed))
        val run = AiRun(h.run)
        this.run = run
        asked = h
        busy = true
        shown = 0f
        steps = listOf(CutStep(Stage.Revise))
        job = scope.launch {
            val clock = launch { watch() }
            try {
                val ai = try { Ai.load(); Ai.status?.configured == true } catch (e: ApiException) { if (e.offline || run.begun) throw e; false }
                run.check()
                keeping = Ai.status?.resume == true
                run.changed = { keep(run) }
                keep(run)
                if (h.whole || !ai) cut(h, run, mine)
                else if (!change(h, run, mine)) {
                    asked = asked?.copy(whole = true)
                    keep(run)
                    cut(h, run, mine)
                }
                // what was done is on the phone before the request is forgotten
                withContext(NonCancellable) { model.saved() }
                drop(run)
                answer(mine) { it.copy(done = true) }
            } catch (e: ApiException) {
                var held: HeldState? = null
                if (!run.begun && !resumed) drop(run)
                else if (keeping || resumed) {
                    keeping = true
                    // signing in again or a lost connection is no reason to ask: it goes on by itself the next time
                    val why = if (e.expired) HeldState.Expired else if (e.needsCredits) HeldState.Credits else if (e.offline || e.needsSignIn) null else HeldState.Failed
                    asked = asked?.copy(stopped = why, why = e.message)
                    keep(run)
                    held = why ?: HeldState.Offline
                }
                answer(mine) { it.copy(done = true, trouble = e.message, held = held) }
            } catch (e: CancellationException) {
                // a room that was closed leaves it for the next time; only the person's own stop ends it
                if (run.dropped) drop(run)
                answer(mine) { it.copy(done = true, trouble = "ยกเลิกแล้ว") }
                throw e
            } finally {
                clock.cancel()
                busy = false
                keeping = false
                questions = null
                waiting = null
                withContext(NonCancellable) { count(run, mine) }
            }
        }
    }

    fun stop() {
        run?.dropped = true
        job?.cancel()
    }

    // ---- going on later

    private fun keep(r: AiRun) {
        val h = asked
        if (!keeping || r !== run || h == null) return
        val w = work?.takeIf { h.whole && it.x.run === r }
        asked = h.copy(run = r.kept, work = w?.kept ?: h.work).also { shelf.save(it, r.kept.projectId) }
    }

    private fun drop(r: AiRun) {
        if (r !== run) return
        keeping = false
        shelf.drop(r.kept.projectId)
    }

    /** The project opened: a request that was under way on it goes on, one that stopped is shown with a way to go on */
    suspend fun goOn() {
        if (busy || !Session.signedIn || lines.any { it.result?.held != null } || model.project.id !in shelf.states) return
        // the same project is open in another tab, and the request goes on there
        if (model.shelf.rooms.any { it !== model && it.id == model.project.id && it.atWork }) return
        val h = shelf.open(model.project.id) ?: return
        if (busy) return
        // footage it needs was taken out of the project since: it goes on beside it, on the project as it was
        if (h.here && h.work != null && !model.project.hasAll(h.work.files)) {
            val old = model.shelf.settle(h.work.project)
            shelf.move(model.project.id, old.id)
            return model.say("คลิปที่ AI ตัดค้างไว้ไม่อยู่ในโปรเจกต์นี้แล้ว งานนั้นแยกไปอยู่ใน “${old.name}”")
        }
        val state = if (h.here) h.state else HeldState.Lost
        model.panel = EditorPanel.Chat
        if (state.alive) perform(h, resumed = true)
        else show(h, ChatResult(done = true, trouble = h.why.takeIf { state == HeldState.Failed && it.isNotEmpty() } ?: state.title, held = state))
    }

    /** the button under a request that stopped */
    fun again() {
        if (busy) return
        scope.launch {
            val h = shelf.open(model.project.id) ?: return@launch
            if (busy) return@launch
            forget()
            val run = if (h.state == HeldState.Expired) AiRun.Kept(projectId = h.run.projectId) else h.run
            perform(h.copy(run = run, stopped = null, why = ""), resumed = run.jobs.isNotEmpty())
        }
    }

    /** takes the stopped request out of the conversation, with its words */
    private fun forget() {
        val i = lines.indexOfFirst { it.result?.held != null }
        if (i >= 0) lines = lines.filterIndexed { n, _ -> n != i && n != i - 1 }
    }

    /** something else is asked instead of going on */
    private fun settle() {
        if (lines.none { it.result?.held != null }) return
        lines = lines.map { if (it.result?.held != null) it.copy(result = it.result.copy(held = null)) else it }
        Core.scope.launch { shelf.discard(model.project.id) }
    }

    /** the person does not want it any more */
    fun giveUp() {
        forget()
        Core.scope.launch { shelf.discard(model.project.id) }
    }

    fun reply(r: CutReply) {
        questions = null
        waiting?.complete(r)
    }

    /** a fresh conversation: what was learnt about the footage is forgotten too */
    fun clear() {
        if (busy) return
        settle()
        lines = emptyList()
        work = null
    }

    /** only while the change is still the last thing that was done */
    fun canUndo(r: ChatResult) = r.turn != null && r.turn == model.turn

    private fun answer(id: Int, edit: (ChatResult) -> ChatResult) { lines = lines.map { if (it.id == id && it.result != null) it.copy(result = edit(it.result)) else it } }

    // ---- the work

    /** Changes what was asked for. False: this needs a new plan for the whole clip */
    private suspend fun change(h: HeldCut, run: AiRun, mine: Int): Boolean {
        steps = listOf(CutStep(Stage.Revise, StepState.Running), CutStep(Stage.Apply))
        if (!run.begun) quietly { Api.post<Unit>("/v1/me/memory/events", json("kind" to "revise", "text" to h.prompt)) }
        val timeline = editStep("timeline", "project" to slim(model.project), "selection" to h.selection, "playhead" to h.time).at("timeline")
        val r = AiStage.run("revise", json("request" to h.prompt, "timeline" to timeline, "tier" to h.tier), run).at("result")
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
    private suspend fun cut(h: HeldCut, run: AiRun, mine: Int) {
        val prompt = h.prompt
        val w = if (h.work != null) CutWork(h.work, run) else prepared(h, run)
        work = w
        w.x.project = model.project
        keep(run)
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

    /** the work for a new request: what was learnt about the same footage is used again */
    private suspend fun prepared(h: HeldCut, run: AiRun): CutWork {
        val order = order(h.prompt, h.tier)
        val w = work?.takeIf { it.x.order.copy(words = "") == order.copy(words = "") } ?: CutWork(order)
        val changed = run.changed
        w.x.begin(run)
        run.changed = changed
        w.next(h.prompt)
        return w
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
    private suspend fun order(prompt: String, tier: String): CutOrder {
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

    private suspend fun count(run: AiRun, mine: Int) {
        val c = try { Api.get<CreditSummary>("/v1/credits", "run" to run.id) } catch (_: ApiException) { null }
        val spent = c?.runSpent ?: 0.0
        if (c != null && spent > 0) answer(mine) { it.copy(bill = ChatResult.Bill(spent, c.credits, c.free)) }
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
