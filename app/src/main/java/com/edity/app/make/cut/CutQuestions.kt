package com.edity.app.make.cut

import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.edity.app.core.format.whole
import com.edity.app.core.generated.ClarifyCondition
import com.edity.app.core.generated.ClarifyOption
import com.edity.app.core.generated.ClarifyPayload
import com.edity.app.core.generated.ClarifyQuestion
import com.edity.app.core.generated.ClarifySliderConfig
import com.edity.app.core.generated.ClarifySliderZone
import com.edity.app.core.generated.ConfirmProduct
import com.edity.app.core.net.asJson
import java.util.Locale
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.round
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/** an answer: a place on a scale, or the ids of what was picked */
sealed interface Answer {
    data class Level(val value: Double) : Answer
    data class Picks(val ids: List<String>) : Answer
}

internal val Answer?.picks get() = (this as? Answer.Picks)?.ids.orEmpty()
private val Answer?.first get() = picks.firstOrNull()

/** what goes back to the AI */
@Serializable
class CutReply(val answers: JsonObject, val custom: Map<String, String> = emptyMap(), val note: String = "", val products: List<ConfirmProduct> = emptyList())

/** What the AI asks before it cuts, and the answers so far. Every question starts on the recommended answer */
@Stable
class CutQuestions(val ask: ClarifyPayload, summary: String = "", products: List<ConfirmProduct> = emptyList()) {
    val summary = withoutPictographs(plainWords(summary))
    var products by mutableStateOf(products)
    var note by mutableStateOf("")
    private var answers by mutableStateOf(start())
    /** answers typed instead of picked, or on top of them where several may be picked */
    private val typed = mutableStateMapOf<String, String>()

    private fun start(): Map<String, Answer> = ask.questions.associate { q ->
        val options = q.options.orEmpty()
        val s = q.slider
        q.id to when {
            q.inputType == "slider" && s != null -> Answer.Level(s.defaultValue)
            q.inputType == "multi" -> Answer.Picks(options.filter { it.recommended }.map { it.id })
            else -> Answer.Picks(listOfNotNull((options.firstOrNull { it.recommended } ?: options.firstOrNull())?.id))
        }
    }

    private fun holds(c: ClarifyCondition?, now: Map<String, Answer>): Boolean {
        val v = now[(c ?: return true).question].first
        return (c.`in` == null || v != null && v in c.`in`) && (c.notIn == null || v == null || v !in c.notIn)
    }

    private fun options(q: ClarifyQuestion, now: Map<String, Answer>) = q.options.orEmpty().filter { holds(it.showWhen, now) }

    /** the answers with every single choice on an option that is still offered (twice: one condition may hang on another) */
    private val effective by derivedStateOf {
        val out = answers.toMutableMap()
        repeat(2) {
            for (q in ask.questions) {
                if (q.inputType == "slider" || q.inputType == "multi") continue
                val offered = options(q, out)
                val now = out[q.id].first
                if (now == OWN || offered.any { it.id == now }) continue
                out[q.id] = Answer.Picks(listOfNotNull((offered.firstOrNull { it.recommended } ?: offered.firstOrNull { it.id != "none" } ?: offered.firstOrNull())?.id))
            }
        }
        out.toMap()
    }

    val shown by derivedStateOf { ask.questions.filter { holds(it.showWhen, effective) } }
    fun offered(q: ClarifyQuestion) = options(q, effective)
    fun picks(q: ClarifyQuestion) = effective[q.id].picks
    fun level(q: ClarifyQuestion) = (answers[q.id] as? Answer.Level)?.value ?: q.slider?.defaultValue ?: 0.0
    fun isOwn(q: ClarifyQuestion) = effective[q.id].first == OWN
    fun typed(q: ClarifyQuestion) = typed[q.id].orEmpty()
    fun picture(q: ClarifyQuestion, o: ClarifyOption) = q.previewFrom?.let { effective[it].first }?.let { o.previews?.get(it) } ?: o.preview

    fun pick(q: ClarifyQuestion, id: String) { answers = answers + (q.id to Answer.Picks(listOf(id))) }
    fun flip(q: ClarifyQuestion, id: String) { answers = answers + (q.id to Answer.Picks(answers[q.id].picks.let { if (id in it) it - id else it + id })) }
    fun set(q: ClarifyQuestion, level: Double) { answers = answers + (q.id to Answer.Level(level)) }
    fun type(q: ClarifyQuestion, text: String) {
        typed[q.id] = text
        if (q.inputType != "multi" && text.isNotBlank() && !isOwn(q)) pick(q, OWN)
    }

    /** the answer in one line, for a question that is folded */
    fun said(q: ClarifyQuestion): String {
        val s = q.slider
        if (q.inputType == "slider" && s != null) return "${s.text(level(q))} ${withoutPictographs(s.zone(level(q))?.label.orEmpty())}"
        val words = typed(q).trim()
        val offered = offered(q)
        if (isOwn(q)) return words.ifEmpty { withoutPictographs((offered.firstOrNull { it.recommended } ?: offered.firstOrNull())?.label.orEmpty()) }
        val names = offered.filter { it.id in picks(q) }.map { withoutPictographs(it.label) } + listOfNotNull(words.takeIf { q.inputType == "multi" && it.isNotEmpty() })
        return names.joinToString(", ").ifEmpty { "ไม่เลือก" }
    }

    /** only what was really asked goes back */
    fun reply(): CutReply {
        val out = HashMap<String, JsonElement>()
        val custom = HashMap<String, String>()
        for (q in shown) {
            val words = typed(q).trim()
            when (val a = effective[q.id]) {
                is Answer.Level -> out[q.id] = JsonPrimitive(a.value)
                is Answer.Picks ->
                    if (a.first != OWN) {
                        out[q.id] = a.ids.asJson()
                        if (q.inputType == "multi" && words.isNotEmpty()) custom[q.id] = words
                    } else if (words.isNotEmpty()) {
                        out[q.id] = listOf(OWN).asJson()
                        custom[q.id] = words
                    } else (offered(q).firstOrNull { it.recommended } ?: offered(q).firstOrNull())?.let { out[q.id] = listOf(it.id).asJson() }
                null -> Unit
            }
        }
        return CutReply(JsonObject(out), custom, note.trim(), products)
    }

    /** "ข้าม ใช้ค่าแนะนำ": the first answers, the names as they were read */
    fun skipped() = CutReply(JsonObject(start().mapValues { (_, a) -> when (a) { is Answer.Level -> JsonPrimitive(a.value); is Answer.Picks -> a.ids.asJson() } }))

    companion object { const val OWN = "__custom__" }
}

/** the part of the scale a value lies in, or the nearest one */
internal fun ClarifySliderConfig.zone(v: Double): ClarifySliderZone? =
    zones.firstOrNull { v >= it.min && v <= it.max } ?: zones.minByOrNull { min(abs(v - it.min), abs(v - it.max)) }

/** where a press on a zone's name puts the knob */
internal fun ClarifySliderConfig.anchor(i: Int): Double {
    val z = zones[i]
    val by = if (step > 0) step else 1.0
    return when {
        i == 0 -> min
        i == zones.lastIndex -> max
        defaultValue >= z.min && defaultValue <= z.max -> defaultValue
        else -> (Math.round(((z.min + z.max) / 2 - min) / by) * by + min).coerceIn(z.min, z.max)
    }
}

internal fun ClarifySliderConfig.text(v: Double) = short(v) + unit

internal fun short(v: Double) = if (v == Math.rint(v)) v.whole else String.format(Locale.US, "%.1f", v)
