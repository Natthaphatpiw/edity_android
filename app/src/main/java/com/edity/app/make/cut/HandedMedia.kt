package com.edity.app.make.cut

import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.util.Base64
import androidx.core.graphics.createBitmap
import com.edity.app.core.generated.MediaAsset
import com.edity.app.core.image.Images
import com.edity.app.core.media.jpeg
import com.edity.app.core.media.within
import com.edity.app.core.net.ApiException
import com.edity.app.core.net.json
import com.edity.app.editor.Editor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonObject
import kotlin.math.min

/** The person's own pictures and second clips: read by the AI while the footage is watched, and told to the plan (the website's `lib/ai/settle.ts`) */
internal class HandedMedia(private val x: CutContext, private val pictures: List<MediaAsset>, private val extras: List<MediaAsset>) {
    private val notes = HashMap<String, JsonObject>()
    var kept: Map<String, JsonObject>
        get() = notes.toMap()
        set(v) { notes.clear(); notes += v }

    /** what could not be read; an error that ends the cut is thrown */
    suspend fun read(about: String): List<String> = coroutineScope {
        val a = async { trying("อ่านรูปของคุณไม่สำเร็จ จึงวางรูปตามจังหวะคลิปแทน") { readPictures(about) } }
        val b = async { trying("วิเคราะห์คลิปเสริมไม่สำเร็จ จึงวางคลิปรองตามจังหวะคลิปแทน") { coroutineScope { extras.filter { it.id !in notes }.map { async { readExtra(it, about) } }.awaitAll() } } }
        listOfNotNull(a.await(), b.await())
    }

    private suspend fun trying(what: String, work: suspend () -> Unit): String? = try {
        work()
        null
    } catch (e: ApiException) {
        if (e.stopsCut) throw e
        "$what: ${e.message}"
    }

    private suspend fun readPictures(about: String) {
        val todo = pictures.filter { it.id !in notes }
        if (todo.isEmpty()) return
        var sent = todo.associateWith { encode(it, 1024, 82) }
        if (sent.values.sumOf { it?.length ?: 0 } > 3_600_000) sent = todo.associateWith { encode(it, 768, 72) }
        val rows = sent.mapNotNull { (p, data) -> data?.let { json("id" to p.id, "name" to p.name, "width" to p.width, "height" to p.height, "data" to it, "mimeType" to "image/jpeg", "userPrompt" to p.wish) } }
        if (rows.isEmpty()) return
        for (read in x.ai("pictures", "pictures" to rows, "about" to about.take(400)).at("pictures").list) {
            val p = todo.firstOrNull { it.id == read.at("id").words } ?: continue
            keep(p, JsonObject((read as JsonObject) - "id" - "read"))
        }
        x.run.changed()
    }

    private suspend fun readExtra(c: MediaAsset, about: String) {
        val step = "overlays:${c.id}"
        val a = x.before(step) ?: x.ai("overlays", "file" to x.file(c).body, "name" to c.name, "duration" to c.duration, "width" to c.width, "height" to c.height, "about" to about.take(400), "userPrompt" to c.wish, step = step)
        (a.at("overlay") as? JsonObject)?.let { keep(c, it) }
        x.run.changed()
    }

    /** what was read stays on the asset: the next plan reads nothing again */
    private fun keep(m: MediaAsset, read: JsonObject) {
        val o = m.wish?.let { JsonObject(read + json("userPrompt" to it)) } ?: read
        notes[m.id] = o
        x.project = x.project.copy(assets = x.project.assets.map { if (it.id != m.id) it else if (m.kind == "image") it.copy(picture = o.read()) else it.copy(overlay = o.read()) })
    }

    val plannedPictures: List<JsonObject>?
        get() = pictures.mapNotNull { p ->
            val n = notes[p.id] ?: return@mapNotNull null
            JsonObject(json("id" to p.id, "name" to p.name, "width" to p.width, "height" to p.height) + n.filterKeys { it in Told })
        }.ifEmpty { null }

    val plannedExtras: List<JsonObject>?
        get() = extras.map { c ->
            JsonObject((notes[c.id] ?: plain(c)) + json("id" to c.id, "name" to c.name, "duration" to c.duration, "width" to c.width, "height" to c.height, "userPrompt" to c.wish))
        }.ifEmpty { null }

    /** media the person said nothing about: the questions ask where it goes */
    val unexplained get() = (plannedPictures.orEmpty() + plannedExtras.orEmpty()).any { it.at("userPrompt").words.isNullOrBlank() }

    val wishes get() = (if (plannedPictures == null) null else pictures.map(::wishOf)) to (if (plannedExtras == null) null else extras.map(::wishOf))
    private fun wishOf(m: MediaAsset) = json("id" to m.id, "userPrompt" to m.wish)

    /** for the compiler */
    val placed
        get() = pictures.ifEmpty { null }?.map { json("id" to it.id, "name" to it.name, "info" to notes[it.id]) } to
            extras.ifEmpty { null }?.map { json("id" to it.id, "name" to it.name, "duration" to it.duration, "info" to notes[it.id]) }

    private companion object {
        val Told = setOf("description", "shows", "text", "kind", "orientation", "readsSmall", "userPrompt")

        /** an extra clip nobody could read */
        fun plain(c: MediaAsset): JsonObject {
            val w = c.width ?: 0.0
            val h = c.height ?: 0.0
            return json(
                "description" to c.name.substringBeforeLast('.').take(60), "shows" to "", "bestStart" to 0, "bestEnd" to min(if (c.duration > 0) c.duration else 4.0, 4.0),
                "orientation" to if (w > h * 1.15) "landscape" else if (h > w * 1.15) "portrait" else "square", "suggestedPlacement" to "pip", "suggestedMoment" to "",
            )
        }

        /** a small JPEG on white: a cut-out must not turn black */
        suspend fun encode(p: MediaAsset, side: Int, quality: Int): String? {
            val photo = Editor.file(p.id)?.let { Images.bitmap(Uri.fromFile(it).toString(), side, side) } ?: return null
            return withContext(Dispatchers.Default) { Base64.encodeToString(photo.within(side).onWhite().jpeg(quality), Base64.NO_WRAP) }
        }
    }
}

internal fun Bitmap.onWhite(): Bitmap {
    if (!hasAlpha()) return this
    val out = createBitmap(width, height)
    out.eraseColor(android.graphics.Color.WHITE)
    Canvas(out).drawBitmap(this, 0f, 0f, null)
    return out
}
