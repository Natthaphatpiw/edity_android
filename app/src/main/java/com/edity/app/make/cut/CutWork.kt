package com.edity.app.make.cut

import com.edity.app.core.generated.ClarifyPayload
import com.edity.app.core.generated.CompileStats
import com.edity.app.core.generated.ConfirmProduct
import com.edity.app.core.generated.MediaAsset
import com.edity.app.core.generated.Project
import com.edity.app.core.generated.StyleDNA
import com.edity.app.core.net.Api
import com.edity.app.core.net.ApiException
import com.edity.app.core.net.json
import com.edity.app.editor.Editor
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject

/** what the result page says about a cut */
@Serializable
data class Made(
    val summary: String = "",
    val stats: CompileStats = CompileStats(),
    val warnings: List<String> = emptyList(),
    /** why a stage the AI could not do was covered by the plain cut */
    val fallbacks: List<String> = emptyList(),
    /** made without any AI */
    val plain: Boolean = false,
)

/**
 * One clip being cut: the order, and everything worked out for it so far. The order of the stages and what happens when
 * one fails is the website's (`lib/ai/pipeline-client.ts`). A second try goes on from what is already here.
 */
internal class CutWork(order: CutOrder, clips: List<MediaAsset> = order.clips, private val preview: Boolean = false) {
    private val pictures = if (preview) emptyList() else order.pictures
    private val extras = if (preview) emptyList() else order.extras
    val x = CutContext(order, clips, preview, Editor.make(clips, order.name, order.shape, shelf = pictures + extras))
    private val footage = FootageReading(x)
    private val media = HandedMedia(x, pictures, extras)

    /** one request, and how far it has got */
    @Serializable
    data class Request(
        val prompt: String,
        val follows: Boolean,
        var typed: String = prompt,
        var brief: JsonElement? = null,
        var questions: JsonElement? = null,
        var insight: String? = null,
        var reply: CutReply? = null,
        var named: Boolean = false,
        var draft: JsonElement? = null,
        var script: JsonElement? = null,
        var settled: Boolean = false,
    )

    /** What was worked out so far, as it is written down while the AI works */
    @Serializable
    class Kept(
        val order: CutOrder, val clips: List<MediaAsset>, val preview: Boolean, val project: Project, val now: Request, val known: Boolean, val holdCards: Boolean,
        val parts: Map<String, JsonElement>, val understanding: JsonElement? = null, val products: List<ConfirmProduct>, val notes: Map<String, JsonObject>,
        val style: StyleDNA? = null, val brief: JsonElement? = null, val preferences: JsonObject? = null, val made: Made? = null,
        val madeFrom: String? = null,
    ) {
        /** everything it needs on this phone */
        val files get() = order.files + (clips - order.clips.toSet())
    }

    val kept
        get() = Kept(
            x.order, x.clips, preview, x.project, now.copy(), known, holdCards, footage.read, footage.understanding, footage.products, media.kept,
            style, brief, preferences, made, x.madeFrom,
        )

    /** goes on with one that was written down */
    constructor(k: Kept, run: AiRun) : this(k.order, k.clips, k.preview) {
        x.begin(run)
        x.project = k.project
        x.madeFrom = k.madeFrom
        footage.goOn(k.parts, k.understanding, k.products)
        media.kept = k.notes
        now = k.now.copy()
        known = k.known
        holdCards = k.holdCards
        style = k.style
        brief = k.brief
        preferences = k.preferences
        made = k.made
    }

    private var now = Request(order.firstPrompt, follows = false)
    private var brief: JsonElement? = null
    private var preferences: JsonObject? = null
    private var holdCards = false
    /** the footage was read well enough to build the next request on it */
    private var known = false
    private val warnings = ArrayList<String>()
    private val fallbacks = ArrayList<String>()

    var style: StyleDNA? = null
        private set
    var made: Made? = null
        private set
    var ask: suspend (CutQuestions) -> CutReply = { it.skipped() }

    /** a new request for the same footage */
    fun next(prompt: String) {
        now = Request(prompt, follows = known)
        if (!known) { preferences = null; footage.forget() }
    }

    val steps
        get() = (listOf(Stage.Signals) + (if (!now.follows && x.order.follows) listOf(Stage.Style) else emptyList()) + listOf(Stage.Refine, Stage.Analyze, Stage.Clarify, Stage.Plan, Stage.Review, Stage.Apply)).map { CutStep(it) }

    suspend fun cut() = coroutineScope {
        warnings.clear()
        fallbacks.clear()
        val ai = try { Ai.load(); Ai.status?.configured == true } catch (e: ApiException) { if (e.offline || x.run.begun) throw e; false }
        x.run.check()
        val seen = if (ai) async { media.read(now.prompt) } else null
        stage(Stage.Signals) { warnings += footage.listen() }
        if (!now.follows && x.order.follows) stage(Stage.Style) { readStyle(ai) }
        val words = now.prompt.ifEmpty { style?.let { "ตัดคลิปนี้ให้เหมือนสไตล์คลิปตัวอย่างของฉัน: ${it.summary}" } ?: "ตัดคลิปให้กระชับ ใส่ซับ พร้อมลง TikTok" }
        if (ai) {
            stage(Stage.Refine) { refine(words) }
            stage(Stage.Analyze) { watch() }
            warnings += seen?.await().orEmpty()
            stage(Stage.Clarify) { decide(words) }
            stage(Stage.Plan) { plan() }
            stage(Stage.Review) { review() }
        } else {
            val l = local(words, null)
            now.brief = l.at("brief")
            now.script = l.at("script")
            listOf(Stage.Refine, Stage.Analyze, Stage.Clarify, Stage.Plan, Stage.Review).forEach { x.step(it, StepState.Done) }
        }
        stage(Stage.Apply) { compile(ai) }
    }

    private suspend fun stage(s: Stage, work: suspend () -> Unit) {
        x.step(s, StepState.Running)
        work()
        x.step(s, StepState.Done)
    }

    /** a stage failed: go on with the plain way, unless the reason ends the cut */
    private fun stand(e: ApiException, what: String) {
        if (e.stopsCut) throw e
        fallbacks += "$what: ${e.message}"
    }

    private suspend fun local(words: String, brief: JsonElement?) = editStep("local", "prompt" to words, "project" to x.slim, "signals" to footage.heard, "brief" to brief)
    private suspend fun context() = editStep("context", "project" to x.slim, "assetIds" to x.ids).at("context")
    private val dna get() = style?.wire()

    private suspend fun readStyle(ai: Boolean) {
        x.order.style?.let { style = it.dna; return }
        val clip = x.order.reference
        if (style != null || clip == null) return
        if (!ai) { warnings += "ยังอ่านสไตล์จากคลิปตัวอย่างไม่ได้ เพราะไม่ได้เชื่อมต่อ AI ระบบตัดตามค่าเริ่มต้นแทน"; return }
        try {
            val a = x.before("style-reference") ?: x.ai("style-reference", "file" to x.file(clip).body, "name" to clip.name, "duration" to clip.duration, "note" to now.prompt.ifEmpty { null })
            style = a.at("dna").read()
        } catch (e: ApiException) {
            if (e.stopsCut) throw e
            warnings += "อ่านสไตล์จากคลิปตัวอย่างไม่สำเร็จ: ${e.message}"
        }
    }

    private suspend fun refine(words: String) {
        if (now.brief != null) return
        try {
            val context = JsonObject((context() as? JsonObject).orEmpty() + json("previousBrief" to brief.takeIf { now.follows }))
            now.brief = x.ai("refine", "prompt" to words, "context" to context, "styleReference" to dna).at("brief")
        } catch (e: ApiException) {
            stand(e, "AI อ่านคำขอไม่สำเร็จ")
            now.brief = local(words, brief.takeIf { now.follows }).at("brief")
        }
    }

    private var blind = false
    private suspend fun watch() {
        val why = footage.watch(now.brief) { warnings += it }
        blind = why != null
        if (why != null) fallbacks += why
    }

    private suspend fun decide(words: String) {
        val asks = footage.understanding != null && !preview && !now.follows
        val s = style
        if (s != null && now.prompt.isEmpty() && !media.unexplained && !now.follows) preferences = s.preferences()
        else if (asks) {
            try {
                question(words)
            } catch (e: ApiException) {
                if (e.stopsCut) throw e
                if (s != null) preferences = s.preferences(now.prompt)
            }
        } else if (s != null && preferences == null) preferences = s.preferences(now.prompt)
        // no questions, yet the names still need a look before they go on screen
        if (asks && !now.named && footage.products.isNotEmpty()) take(ask(CutQuestions(ClarifyPayload(), products = footage.products)))
    }

    private suspend fun question(words: String) {
        val u = footage.understanding
        if (now.questions == null) {
            val a = x.ai("clarify", "prompt" to words, "brief" to now.brief, "understanding" to u?.short, "styleReference" to dna, "askIllustrations" to false, "userPictures" to media.plannedPictures, "userOverlays" to media.plannedExtras)
            now.questions = a.at("clarify") ?: JsonNull
            now.insight = a.at("assessment").at("videoInsightSummary").words
            x.run.changed()
        }
        val payload = now.questions.read<ClarifyPayload>()
        if (payload == null || payload.questions.isEmpty()) {
            style?.let { preferences = it.preferences(now.prompt) }
            return
        }
        val r = now.reply ?: ask(CutQuestions(payload, now.insight ?: u.list.mapNotNull { it.at("summary").words }.joinToString(" "), footage.products)).also {
            now.reply = it
            now.typed = (listOf(now.typed) + it.custom.values + it.note).joinToString("\n")
            take(it)
            x.run.changed()
        }
        preferences = try {
            val a = x.ai(
                "synthesize",
                "prompt" to words, "clarify" to now.questions, "answers" to r.answers, "customAnswers" to r.custom.ifEmpty { null }, "extraNote" to r.note.ifEmpty { null },
                "videoSummary" to now.insight, "userPictures" to media.plannedPictures, "userOverlays" to media.plannedExtras,
            )
            JsonObject((a.at("preferences") as? JsonObject).orEmpty() - "illustrations")
        } catch (e: ApiException) {
            if (e.stopsCut) throw e
            plainPreferences(payload, r, now.brief)
        }
    }

    private suspend fun take(r: CutReply) {
        now.named = true
        footage.fix(r.products)
    }

    private suspend fun plan() {
        if (now.draft != null || now.script != null) return
        val u = footage.understanding
        if (u != null) try {
            now.draft = x.ai(
                "plan",
                "brief" to now.brief, "understanding" to u.short, "project" to context(), "preferences" to preferences, "request" to now.prompt.takeIf { now.follows },
                "styleReference" to dna, "userPictures" to media.plannedPictures, "userOverlays" to media.plannedExtras,
            ).at("script")
        } catch (e: ApiException) {
            stand(e, "AI วางแผนไม่สำเร็จ")
        }
        if (now.draft == null) now.script = local(now.prompt, now.brief).at("script")
    }

    private suspend fun check(script: JsonElement) = editStep(
        "check",
        "project" to x.slim, "script" to script, "understanding" to (footage.understanding ?: JsonNull), "brief" to now.brief, "preferences" to preferences,
        "pictures" to media.wishes.first, "overlays" to media.wishes.second, "tier" to x.tier,
    )

    private suspend fun reviewed(script: JsonElement, errors: List<JsonElement>, step: String = "review") = x.ai(
        "review",
        "brief" to now.brief, "understanding" to footage.understanding?.short, "script" to script, "preferences" to preferences, "errors" to errors.ifEmpty { null },
        "styleReference" to dna, "userPictures" to media.plannedPictures, "userOverlays" to media.plannedExtras, step = step,
    ).at("script")

    private suspend fun review() {
        val draft = now.draft
        if (draft == null || now.settled) return
        val first = check(draft)
        val findings = first.at("findings").list
        var read = true
        val script = if (first.at("review").flag == false && findings.isEmpty()) {
            JsonObject((draft as? JsonObject).orEmpty() + json("review" to json("issues" to emptyList<String>(), "fixes" to emptyList<String>(), "warnings" to (first.at("warnings") ?: emptyList<String>()))))
        } else try {
            reviewed(draft, findings) ?: draft
        } catch (e: ApiException) {
            stand(e, "AI ตรวจงานไม่สำเร็จ")
            read = false
            draft
        }
        var after = check(script)
        // one round of repair for what the timeline cannot run
        val wrong = after.at("errors").list
        if (wrong.isNotEmpty() && read) try {
            val fixed = reviewed(after.at("script") ?: script, wrong, "review:repair")?.let { check(it) }
            if (fixed.at("script").at("segments").list.isNotEmpty()) after = fixed!!
        } catch (e: ApiException) {
            if (e.stopsCut) throw e
        }
        now.script = after.at("script") ?: script
        now.settled = true
    }

    private suspend fun compile(ai: Boolean) {
        val script = now.script
        val (p, o) = media.placed
        val a = editStep(
            "compile",
            "project" to x.slim, "assetIds" to x.ids, "script" to script, "understanding" to (footage.understanding ?: JsonNull), "brief" to now.brief, "style" to dna,
            "prompt" to now.typed.take(8000), "holdCards" to (now.follows && holdCards), "pictures" to p, "overlays" to o,
        )
        if (!x.keep(a.at("project"))) throw ApiException(500, "ประกอบคลิปไม่สำเร็จ ลองใหม่อีกครั้ง")
        warnings += (script.at("review").at("warnings").list + a.at("warnings").list).mapNotNull { it.words }
        val summary = a.at("script").at("summary").words.orEmpty()
        made = Made(summary, a.at("stats").read() ?: CompileStats(), warnings.toList(), fallbacks.toList(), plain = !ai)
        known = !blind
        brief = now.brief
        holdCards = a.at("holdCards").flag == true
        val said = json("preferences" to preferences, "summary" to now.prompt.ifEmpty { summary })
        if (ai) quietly { Api.post<Unit>("/v1/me/memory/edits", said) }
    }

    /** Changes only what was asked for and returns what Edity says to it. Null: this needs a whole new cut */
    suspend fun revise(request: String): String? {
        if (x.run.begun) Ai.load()
        x.run.check()
        x.step(Stage.Revise, StepState.Running)
        if (!x.run.begun) quietly { Api.post<Unit>("/v1/me/memory/events", json("kind" to "revise", "text" to request)) }
        val timeline = editStep("timeline", "project" to x.slim, "selection" to emptyList<String>(), "playhead" to 0).at("timeline")
        val r = x.ai("revise", "request" to request, "timeline" to timeline, "brief" to brief).at("result")
        x.step(Stage.Revise, StepState.Done)
        val patches = r.at("patches").list
        if (r.at("action").words == "replan" || patches.isEmpty()) return null
        var said = ""
        stage(Stage.Apply) {
            val a = editStep("apply", "project" to x.slim, "patches" to patches)
            if (!x.keep(a.at("project"))) throw ApiException(500, "แก้คลิปไม่สำเร็จ ลองใหม่อีกครั้ง")
            made = made?.copy(warnings = a.at("warnings").list.mapNotNull { it.words })
            said = if ((a.at("applied").number ?: 0.0) > 0) r.at("reply").words.orEmpty() else "ไม่มีอะไรถูกแก้ ลองบอกให้ชัดขึ้นว่าอยากแก้ตรงไหน"
        }
        return said
    }
}

/** where the pictures of a project come from: free ones need their credit under the post */
internal val Project.credits
    get() = clips.filter { it.type == "image" }.mapNotNull { c -> assets.firstOrNull { it.id == c.assetId }?.credit }.distinctBy { it.title to it.creator }
