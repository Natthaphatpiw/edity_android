package com.edity.app.make.cut

import com.edity.app.core.generated.ConfirmProduct
import com.edity.app.core.generated.MediaAsset
import com.edity.app.core.net.ApiException
import com.edity.app.core.net.json
import com.edity.app.editor.Editor
import com.edity.app.editor.SoundSignals
import kotlin.math.min
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject

/** The clips of a cut, listened to on the phone and watched by the AI two minutes at a time. What was read is not read again */
internal class FootageReading(private val x: CutContext) {
    private val sounds = HashMap<String, SoundSignals>()
    private val parts = HashMap<String, JsonElement>()
    var understanding: JsonElement? = null
        private set
    var products: List<ConfirmProduct> = emptyList()
        private set
    val read: Map<String, JsonElement> get() = parts.toMap()

    /** goes on with a reading that was written down */
    fun goOn(read: Map<String, JsonElement>, understanding: JsonElement?, products: List<ConfirmProduct>) {
        parts += read
        this.understanding = understanding
        this.products = products
    }

    private class Window(val clip: MediaAsset, val start: Double) {
        val end = min(clip.duration, start + 121.5)
        val key = "${clip.id}@${start.toInt()}"
        val step = "analyze:${clip.id}:${start.toInt()}"
    }

    private fun windows(clip: MediaAsset) = generateSequence(0.0) { it + 120 }.takeWhile { it == 0.0 || it < clip.duration - 0.05 }.map { Window(clip, it) }.toList()

    /** the exact silences, heard by the phone itself; returns what is wrong with the sound */
    suspend fun listen(): List<String> = x.clips.mapNotNull { c ->
        if (c.hasAudio == true && c.id !in sounds) sounds[c.id] = Editor.signals(c)
        val s = sounds[c.id]
        when {
            s == null || s.issue == "no-audio" -> "ไฟล์ \"${c.name}\" ไม่มีเสียงหรือเสียงเงียบสนิท จึงข้ามการตัดช่วงเงียบอัตโนมัติ ลองตรวจเสียงของไฟล์ต้นฉบับ"
            s.issue == "too-quiet" -> "ไฟล์ \"${c.name}\" มีเสียงต้นฉบับเบาผิดปกติ (พีค ${short(s.peakDb)} dBFS) จึงข้ามการตัดช่วงเงียบอัตโนมัติเพื่อไม่ให้ตัดพลาด"
            else -> null
        }
    }

    private fun silences(clip: String, from: Double = 0.0, to: Double = Double.MAX_VALUE) =
        sounds[clip]?.silences.orEmpty().filter { it.endInclusive > from && it.start < to }.map { json("start" to it.start, "end" to it.endInclusive) }

    /** `signals` of /v1/edit/local */
    val heard get() = JsonObject(sounds.keys.associateWith { json("silences" to silences(it)) })

    /** null when the footage could be read, else why not at all; parts that could not be read are told to [problem] */
    suspend fun watch(brief: JsonElement?, problem: (String) -> Unit): String? {
        if (understanding != null) return null
        x.step(Stage.Analyze, StepState.Running, 0f)
        try {
            // a part that was asked for before does not need its clip again
            coroutineScope { x.clips.filter { c -> windows(c).any { it.key !in parts && x.run.job(it.step) == null } }.map { async { x.file(it) } }.awaitAll() }
        } catch (e: ApiException) {
            if (e.stopsCut) throw e
            return "อัปโหลดคลิปไม่สำเร็จ: ${e.message}"
        }
        val all = x.clips.flatMap(::windows)
        val four = Semaphore(4)
        var done = 0
        val problems = coroutineScope {
            all.map { w ->
                async { four.withPermit { look(w, brief) }.also { x.step(Stage.Analyze, StepState.Running, ++done / all.size.toFloat()) } }
            }.awaitAll().filterNotNull()
        }
        if (all.none { it.key in parts }) return "วิเคราะห์วิดีโอไม่สำเร็จทุกช่วง (${problems.firstOrNull() ?: "ไม่ทราบสาเหตุ"})"
        problems.forEach(problem)
        merge(emptyList())
        return null
    }

    private suspend fun look(w: Window, brief: JsonElement?): String? {
        if (w.key in parts) return null
        val c = w.clip
        try {
            val a = x.before(w.step) ?: x.ai(
                "analyze",
                "file" to x.file(c).body, "assetName" to c.name, "start" to w.start, "end" to w.end, "duration" to c.duration,
                "silences" to silences(c.id, w.start, w.end).map { it.short }, "brief" to brief, "fps" to if (c.duration <= 150) 1.5 else 1.0,
                step = w.step,
            )
            a.at("analysis")?.let { parts[w.key] = it }
            x.run.changed()
            return null
        } catch (e: ApiException) {
            if (e.stopsCut) throw e
            return "วิเคราะห์ ${c.name} ช่วง ${w.start.toInt()}–${w.end.toInt()} วินาทีไม่สำเร็จ: ${e.message}"
        }
    }

    /** the windows as one reading of each file, with the names the person corrected */
    private suspend fun merge(fixes: List<ConfirmProduct>) {
        val a = editStep(
            "understanding",
            "assets" to x.clips.map { c ->
                json(
                    "assetId" to c.id, "assetName" to c.name, "duration" to c.duration, "signalSilences" to silences(c.id),
                    "parts" to windows(c).map { w -> json("win" to json("start" to w.start, "end" to w.end), "analysis" to (parts[w.key] ?: JsonNull)) },
                )
            },
            "productFixes" to fixes.ifEmpty { null }?.wire(),
        )
        understanding = a.at("understanding")
        if (fixes.isEmpty()) products = a.at("products").read<List<ConfirmProduct>>().orEmpty()
    }

    suspend fun fix(names: List<ConfirmProduct>) {
        if (names.isEmpty()) return
        products = names
        merge(names)
    }

    /** a reading that failed is not kept: the next request looks at the footage again */
    fun forget() {
        parts.clear()
        understanding = null
    }
}
