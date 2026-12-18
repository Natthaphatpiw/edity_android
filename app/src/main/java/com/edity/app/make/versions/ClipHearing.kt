package com.edity.app.make.versions

import com.edity.app.core.generated.CreatorVideo
import com.edity.app.core.generated.MediaAsset
import com.edity.app.core.generated.Project
import com.edity.app.core.generated.TimedText
import com.edity.app.core.net.ApiException
import com.edity.app.core.net.json
import com.edity.app.editor.Editor
import com.edity.app.make.cut.AiFile
import com.edity.app.make.cut.AiRun
import com.edity.app.make.cut.AiStage
import com.edity.app.make.cut.ToolShelf
import com.edity.app.make.cut.at
import com.edity.app.make.cut.editStep
import com.edity.app.make.cut.list
import com.edity.app.make.cut.read
import com.edity.app.make.cut.short
import java.io.InputStream
import java.security.MessageDigest
import kotlin.math.min
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject

/** something said in a clip, in seconds of the clip */
@Serializable
internal data class SpokenLine(val from: Double, val to: Double, val text: String)

/** What is said in short clips, line by line, read by the AI for credits. What was heard is kept on this phone, so a clip is paid for once */
internal object ClipHearing {
    /** the words of one clip, and the request they are paid under until they are there */
    @Serializable
    private data class Heard(val run: AiRun.Kept = AiRun.Kept(), val lines: List<SpokenLine>? = null)
    private const val KIND = "speech-"
    private const val MOST = 40

    /** the same file is the same clip, whatever it is called now */
    suspend fun keyOf(clip: MediaAsset): String = withContext(Dispatchers.IO) {
        val file = Editor.file(clip.id) ?: return@withContext clip.id
        val head = runCatching { file.inputStream().use { i -> ByteArray(1 shl 20).let { it.copyOf(maxOf(0, i.readFully(it))) } } }.getOrNull() ?: return@withContext clip.id
        "${file.length()}-" + MessageDigest.getInstance("SHA-256").digest(head).take(12).joinToString("") { "%02x".format(it) }
    }
    private fun InputStream.readFully(into: ByteArray): Int {
        var n = 0
        while (n < into.size) { val k = read(into, n, into.size - n); if (k < 0) break; n += k }
        return n
    }

    /**
     * In seconds of the clip. A request that was cut short goes on under its own run. [key] says which clip it is, [open] gets its file when
     * that is needed. [parent]: the request this is a part of; without one the caller's end is the person's own stop
     */
    suspend fun speech(key: String, parent: AiRun? = null, open: suspend () -> MediaAsset): List<SpokenLine> {
        val name = KIND + key
        val home = ToolShelf.folder
        var h = ToolShelf.read(name, Heard.serializer(), home) ?: Heard()
        h.lines?.let { return it }
        // what it had is gone: it is listened to anew
        if (h.run.old) h = Heard()
        val run = AiRun(h.run)
        run.parent = parent
        run.changed = { ToolShelf.write(name, Heard.serializer(), Heard(run.kept), home) }
        val lines = try {
            listen(open(), "clip-$key", run)
        } catch (e: CancellationException) {
            if (parent == null || parent.dropped) {
                AiStage.letGo(run.id)
                ToolShelf.drop(name, home)
            }
            throw e
        } catch (e: ApiException) {
            if (e.expired) ToolShelf.drop(name, home)
            throw e
        }
        ToolShelf.write(name, Heard.serializer(), Heard(run.kept, lines), home)
        ToolShelf.thin(KIND, MOST, home)
        return lines
    }

    private suspend fun listen(clip: MediaAsset, id: String, run: AiRun): List<SpokenLine> {
        val quiet = Editor.signals(clip).silences
        fun silences(from: Double, to: Double) = quiet.filter { it.endInclusive > from && it.start < to }.map { json("start" to it.start, "end" to it.endInclusive) }
        val file = AiFile.of(clip, run.id, run, id)
        val parts = generateSequence(0.0) { it + 120 }.takeWhile { it == 0.0 || it < clip.duration - 0.05 }.toList().map { start ->
            val end = min(clip.duration, start + 121.5)
            val seen = AiStage.run(
                "analyze",
                json(
                    "file" to file.body, "assetName" to clip.name, "start" to start, "end" to end, "duration" to clip.duration, "silences" to silences(start, end).map { it.short },
                    "brief" to json("refinedPrompt" to "", "contentType" to "product-review"), "fps" to 1, "tier" to "balanced",
                ),
                run, "analyze:clip:${start.toInt()}",
            )
            json("win" to json("start" to start, "end" to end), "analysis" to (seen.at("analysis") ?: JsonNull))
        }
        val all = editStep("understanding", "assets" to listOf(json("assetId" to id, "assetName" to clip.name, "duration" to clip.duration, "signalSilences" to silences(0.0, Double.MAX_VALUE), "parts" to parts)))
        return all.at("understanding").list.firstOrNull().at("transcript").read<List<TimedText>>().orEmpty().filter { it.text.isNotBlank() && it.end > it.start }.map { SpokenLine(it.start, it.end, it.text) }
    }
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
