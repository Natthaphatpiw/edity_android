package com.edity.app.make.versions

import android.graphics.Bitmap
import android.net.Uri
import com.edity.app.core.Core
import com.edity.app.core.generated.Clip
import com.edity.app.core.generated.CreatorVideo
import com.edity.app.core.generated.HookPick
import com.edity.app.core.generated.LayerTransform
import com.edity.app.core.generated.MediaAsset
import com.edity.app.core.generated.Project
import com.edity.app.core.generated.TimelineTrack
import com.edity.app.core.media.Picked
import com.edity.app.core.media.frameAt
import com.edity.app.core.media.jpeg
import com.edity.app.core.net.ApiException
import com.edity.app.core.net.json
import com.edity.app.editor.Editor
import com.edity.app.editor.EditorCatalog
import com.edity.app.make.cut.at
import com.edity.app.make.cut.editStep
import com.edity.app.make.cut.list
import com.edity.app.make.cut.number
import com.edity.app.make.cut.read
import com.edity.app.make.cut.wire
import com.edity.app.shared.ClipLibrary
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonElement

/** New versions of a finished clip: the server lays out the project, this phone renders it, the library keeps the file */
internal object ClipVersions {
    /**
     * The clip as a file of the editor's, for one piece of work; hand it to [Editor.discard] afterwards. Work that is done again after the
     * app was closed gives an [id] of its own, so the copy of the last time is replaced
     */
    suspend fun footage(v: CreatorVideo, id: String = Editor.newId("ast"), onProgress: (Float) -> Unit = {}): MediaAsset {
        val web = "${id}_web"
        if (!Editor.fetch(MediaAsset(id = web, kind = "video", name = v.title, url = v.url), onProgress)) throw ApiException(0, "โหลดวิดีโอไม่สำเร็จ ตรวจสัญญาณแล้วลองใหม่")
        try {
            return Editor.take(Picked.of(Editor.file(web) ?: throw ApiException(400, "เปิดคลิปนี้ไม่ได้"), "video/mp4"), id, v.title)
        } finally {
            withContext(NonCancellable) { Editor.discard(listOf(web)) }
        }
    }

    /** the clip's project, when every file it uses is on this phone */
    fun editable(v: CreatorVideo): Project? = v.project()?.takeIf { p -> p.assets.all { it.url.isNotEmpty() || Editor.file(it.id) != null } }

    suspend fun openings(clip: MediaAsset, picks: List<HookPick>, names: List<String>, editable: Project?): List<Project> = editStep(
        "openings", "clip" to clip.light(), "project" to editable?.light(),
        "picks" to picks.mapIndexed { i, x -> json("headline" to x.headline, "from" to x.from, "to" to x.to, "name" to names[i]) },
    ).at("projects").laidOut(picks.size)

    /** one filmed opening in front of the clip */
    suspend fun take(take: MediaAsset, from: Double, to: Double, headline: String, lines: List<SpokenLine>, clip: MediaAsset, bodyFrom: Double, name: String): Project = editStep(
        "takes", "take" to take.light(), "body" to clip.light(), "bodyFrom" to bodyFrom, "ranges" to listOf(json("from" to from, "to" to to)), "silences" to emptyList<String>(),
        "lines" to lines.wire(), "headlines" to listOf(headline), "name" to name,
    ).at("projects").laidOut(1)[0]

    /** openings filmed in one file, found by the pauses between them */
    suspend fun split(take: MediaAsset, clip: CreatorVideo): List<ClosedFloatingPointRange<Double>> {
        val quiet = Editor.signals(take).silences.map { json("start" to it.start, "end" to it.endInclusive) }
        val body = MediaAsset(id = "body", kind = "video", name = clip.title, duration = clip.duration, width = clip.width, height = clip.height)
        return editStep("takes", "take" to take.light(), "body" to body.light(), "bodyFrom" to 0, "silences" to quiet).at("ranges").list.mapNotNull { r -> r.at("from").number?.let { a -> r.at("to").number?.let { b -> a..b } } }
    }

    suspend fun lemon8(clip: MediaAsset, editable: Project?, name: String): Project =
        (if (editable != null) editStep("lemon8", "project" to editable.light(), "name" to name) else editStep("lemon8", "clip" to clip.light(), "name" to name))
            .at("project").read<Project>()?.takeIf { it.clips.isNotEmpty() } ?: throw lost()

    /** renders a project in full size and keeps the file next to the clip it came from; [progress] tells the part and whether it is being sent */
    suspend fun keep(p: Project, title: String, label: String, parent: CreatorVideo, progress: (Float, Boolean) -> Unit): CreatorVideo {
        val brought = p.assets.filter { it.url.isNotEmpty() && Editor.file(it.id) == null }
        var made: File? = null
        try {
            brought.forEach { Editor.fetch(it) }
            val file = Editor.export(p) { progress(it * 0.8f, false) }.also { made = it }
            return ClipLibrary.save(file, title, shape = p.aspectRatio, parent = parent.id, label = label) { progress(0.8f + it * 0.2f, true) }
        } finally {
            withContext(NonCancellable) {
                made?.delete()
                Editor.discard(brought.map { it.id })
            }
        }
    }

    /** the cover picture for Lemon8: a moment of the clip filling 3:4 with the title over it, in the editor's "editorial" look */
    suspend fun cover(clip: MediaAsset, at: Double, title: String): Bitmap? {
        val film = Editor.file(clip.id) ?: return null
        val frame = frameAt(Uri.fromFile(film), at, 1920) ?: return null
        val photo = File(Core.context.cacheDir, "cover-${Editor.newId("img")}.jpg")
        withContext(Dispatchers.IO) { photo.writeBytes(frame.jpeg(95)) }
        val still = try { Editor.take(Picked.of(photo, "image/jpeg")) } finally { photo.delete() }
        try {
            var p = Editor.make(listOf(still), "cover", "3:4")
            if (title.isNotBlank()) {
                val row = Editor.newId("trk")
                val words = Clip(
                    type = "text", role = "title", id = Editor.newId("clp"), trackId = row, start = 0.0, duration = 2.0, text = title.trim(), style = EditorCatalog.text("editorial-title").style,
                    transform = LayerTransform(x = 0.5, y = 0.24, scale = 1.0, rotation = 0.0, opacity = 1.0),
                )
                p = p.copy(tracks = listOf(TimelineTrack(id = row, kind = "text", name = "ข้อความ")) + p.tracks, clips = p.clips + words)
            }
            return Editor.picture(p, 1.0, 1440)
        } finally {
            withContext(NonCancellable) { Editor.discard(listOf(still.id)) }
        }
    }

    /** the server takes projects without the small pictures */
    private fun MediaAsset.light() = copy(thumbnail = null, gemini = null).wire()
    private fun Project.light() = copy(assets = assets.map { it.copy(thumbnail = null, gemini = null) }).wire()
    private fun JsonElement?.laidOut(n: Int) = read<List<Project>>()?.takeIf { it.size == n } ?: throw lost()
    private fun lost() = ApiException(502, "จัดคลิปใหม่ไม่สำเร็จ ลองอีกครั้ง")
}
