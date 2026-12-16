package com.edity.app.make.cut

import com.edity.app.core.generated.ClarifyPayload
import com.edity.app.core.net.json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/** the answers read as preferences without the AI, when the stage that sums them up fails */
internal fun plainPreferences(ask: ClarifyPayload, r: CutReply, brief: JsonElement?): JsonObject {
    var sfx = when (brief.at("audio").at("sfxDensity").words) { "high" -> 70.0; "low" -> 20.0; "none" -> 0.0; else -> 45.0 }
    var pace = when (brief.at("pacing").at("cutAggressiveness").words) { "low" -> 25.0; "high" -> 75.0; else -> 50.0 }
    val lines = ask.questions.mapNotNull { q ->
        val words = r.custom[q.id]?.trim().orEmpty()
        val s = q.slider
        val v = r.answers[q.id].number
        if (q.inputType == "slider" && s != null && v != null) {
            if (q.topic == "sfx") sfx = v
            if (q.topic == "pacing") pace = v
            return@mapNotNull "${q.topic}: ${s.text(v)}${s.zones.firstOrNull { v >= it.min && v <= it.max }?.let { " (${it.label})" }.orEmpty()}"
        }
        val picks = r.answers[q.id].list.mapNotNull { it.words }
        if (picks.firstOrNull() == CutQuestions.OWN && words.isNotEmpty()) return@mapNotNull "${q.topic} (ผู้ใช้กำหนดเอง): $words"
        val names = q.options.orEmpty().filter { it.id in picks }.map { it.label } + listOfNotNull(words.ifEmpty { null }?.let { "เพิ่มเติม: $it" })
        if (names.isEmpty()) null else "${q.topic}: ${names.joinToString(", ")}"
    }
    val clean = brief.at("stylePreset").words.let { it == "beauty-glam" || it == "lemon8-minimal" }
    return JsonObject(
        loudness(sfx) + json(
            "summaryForUser" to lines.joinToString(", ").ifEmpty { "ใช้ค่าแนะนำ" },
            "summaryForPlanner" to lines.joinToString(" | ") + if (r.note.isEmpty()) "" else " | เพิ่มเติม: ${r.note}",
            "captionMode" to (brief.at("captions").at("mode") ?: "selective-focus"),
            "textArchetype" to if (clean) "editorial-clean" else "kol-pro",
            "textEnergy" to if (clean) "minimal-clean" else "balanced-kol",
            "musicMode" to if (brief.at("audio").at("music").words == "none") "none" else "subtle-bed",
            "pacingTightnessPct" to pace,
            "pacingStyle" to if (pace <= 30) "natural" else if (pace <= 70) "tight-kol" else "ultra-fast",
            "keepFunnyMoments" to true,
            "directives" to lines,
        ),
    )
}
