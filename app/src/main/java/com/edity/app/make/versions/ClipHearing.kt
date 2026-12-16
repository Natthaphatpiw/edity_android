package com.edity.app.make.versions

import com.edity.app.core.generated.CreatorVideo
import com.edity.app.core.generated.MediaAsset
import com.edity.app.core.generated.Project
import com.edity.app.core.generated.TimedText
import com.edity.app.core.net.json
import com.edity.app.editor.Editor
import com.edity.app.make.cut.Ai
import com.edity.app.make.cut.AiFile
import com.edity.app.make.cut.AiStage
import com.edity.app.make.cut.at
import com.edity.app.make.cut.editStep
import com.edity.app.make.cut.list
import com.edity.app.make.cut.read
import com.edity.app.make.cut.short
import kotlin.math.min
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject

/** something said in a clip, in seconds of the clip */
@Serializable
internal data class SpokenLine(val from: Double, val to: Double, val text: String)

/** what is said in a short clip, line by line, read by the AI for credits */
internal suspend fun speechIn(clip: MediaAsset): List<SpokenLine> {
    val run = Ai.newRun()
    val quiet = Editor.signals(clip).silences
    fun silences(from: Double, to: Double) = quiet.filter { it.endInclusive > from && it.start < to }.map { json("start" to it.start, "end" to it.endInclusive) }
    val file = AiFile.of(clip, run)
    val parts = generateSequence(0.0) { it + 120 }.takeWhile { it == 0.0 || it < clip.duration - 0.05 }.toList().map { start ->
        val end = min(clip.duration, start + 121.5)
        val seen = AiStage.run(
            "analyze",
            json(
                "file" to file.body, "assetName" to clip.name, "start" to start, "end" to end, "duration" to clip.duration, "silences" to silences(start, end).map { it.short },
                "brief" to json("refinedPrompt" to "", "contentType" to "product-review"), "fps" to 1, "tier" to "balanced",
            ),
            run,
        )
        json("win" to json("start" to start, "end" to end), "analysis" to (seen.at("analysis") ?: JsonNull))
    }
    val all = editStep("understanding", "assets" to listOf(json("assetId" to clip.id, "assetName" to clip.name, "duration" to clip.duration, "signalSilences" to silences(0.0, Double.MAX_VALUE), "parts" to parts)))
    return all.at("understanding").list.firstOrNull().at("transcript").read<List<TimedText>>().orEmpty().filter { it.text.isNotBlank() && it.end > it.start }.map { SpokenLine(it.start, it.end, it.text) }
}

/** what is said, from the captions of the clip's project: pieces joined back into sentences */
internal fun CreatorVideo.captions(): List<SpokenLine> {
    val p = project() ?: return emptyList()
    val out = ArrayList<SpokenLine>()
    for (c in p.clips.filter { it.type == "text" && it.role == "caption" }.sortedBy { it.start }) {
        val text = c.text.orEmpty().split(Regex("\\s+")).filter { it.isNotEmpty() }.joinToString(" ")
        if (text.isEmpty()) continue
        val end = c.start + c.duration
        val last = out.lastOrNull()
        if (last != null && c.start - last.to < 0.35 && end - last.from <= 6) out[out.lastIndex] = last.copy(to = end, text = last.text + text)
        else out += SpokenLine(c.start, end, text)
    }
    return out
}

internal fun CreatorVideo.project(): Project? = projectJson?.let { JsonObject(it).read<Project>() }?.takeIf { it.clips.isNotEmpty() }
