package com.edity.app.editor

import android.graphics.Bitmap
import com.edity.app.core.generated.AspectRatio
import com.edity.app.core.generated.MediaAsset
import com.edity.app.core.generated.Project
import com.edity.app.core.media.Picked
import com.edity.app.core.net.ApiException
import com.edity.app.design.Toasts
import com.edity.app.editor.engine.PlainPlace
import com.edity.app.editor.engine.ProjectJson
import com.edity.app.editor.engine.TimelineOps
import com.edity.app.editor.engine.cards
import com.edity.app.editor.engine.clipsOn
import com.edity.app.editor.engine.end
import com.edity.app.editor.engine.isAudio
import com.edity.app.editor.engine.isCard
import com.edity.app.editor.engine.isImage
import com.edity.app.editor.engine.isMedia
import com.edity.app.editor.engine.length
import com.edity.app.editor.engine.main
import com.edity.app.editor.engine.rate
import com.edity.app.editor.engine.shapeNear
import com.edity.app.editor.export.VideoExport
import com.edity.app.editor.media.MediaMeasure
import com.edity.app.editor.media.MediaShelf
import com.edity.app.editor.media.ProjectShelf
import com.edity.app.editor.media.SoundCheck
import com.edity.app.nav.EditorRoute
import com.edity.app.nav.Nav
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * What the rest of the app may call of the editor; everything else in this package is its own business.
 *
 * A project is the JSON of `docs/EDITOR_FORMAT.md` ([Project]). The files behind its assets lie in the app's storage and are
 * found by asset id, never by the address in `url`, which stays "" for the person's own files. So the usual way is:
 *
 *     val clip = Editor.take(picked)                              // copies the file in and measures it: a MediaAsset
 *     val p = Editor.make(listOf(clip), "รีวิวคุชชั่น")               // or a project that came from /v1/edit/…
 *     Editor.save(p)
 *     nav.openEditor(p.id)                                        // or: val mp4 = Editor.export(p) { progress = it }
 *
 * Everything that can fail throws an [com.edity.app.core.net.ApiException] with a Thai sentence. Cancelling a coroutine stops the work.
 */
object Editor {
    /** the projects on this phone, the last changed first. Compose state: a list that shows it follows it */
    val projects: List<ProjectCard> get() = ProjectShelf.current.cards

    suspend fun project(id: String): Project? = ProjectShelf.current.read(id)

    /** Keeps a project that was made here on the phone, over the one with the same id. One from somewhere else goes through [adopt]. Without a [cover] its own first picture is drawn. Returns the id */
    suspend fun save(project: Project, cover: Bitmap? = null): String {
        val shelf = ProjectShelf.current
        val art = cover ?: if (project.clips.any { it.isMedia } && !shelf.hasCover(project.id)) runCatching { picture(project) }.getOrNull() else null
        return shelf.write(project, art)
    }

    /** a new name for a project in the list */
    suspend fun rename(id: String, name: String) {
        val shelf = ProjectShelf.current
        while (true) {
            val p = shelf.read(id) ?: return
            if (shelf.writeOver(p.copy(name = name), ProjectJson.mark(p)) == null) return
        }
    }

    /** the id of the copy */
    suspend fun copy(id: String): String? {
        val shelf = ProjectShelf.current
        val p = shelf.read(id) ?: return null
        val copy = p.copy(id = newId("prj"), name = (p.name.take(110) + " (สำเนา)"))
        return shelf.write(copy, shelf.copyCover(id))
    }

    /** the project, and every file no other project uses. One that is in the account goes from there and from every other device too */
    suspend fun delete(id: String): Unit = ProjectShelf.current.delete(id)

    // ---- files

    /** `newId("ast")` → "ast_3f9a1c2e". Prefixes: prj, trk, clp, ast, mrk */
    fun newId(prefix: String): String = TimelineOps.id(prefix)

    /** Copies a picked or downloaded file into the editor's storage under [id] and measures it: kind, seconds, size as it is watched, whether it has sound, a small picture */
    suspend fun take(file: Picked, id: String = newId("ast"), name: String = file.name): MediaAsset {
        val media = MediaShelf.current
        val kept = media.copy(file, id)
        return withContext(Dispatchers.IO) { MediaMeasure.of(kept, id, name, file.type) } ?: run {
            media.delete(id)
            throw ApiException(400, "เครื่องนี้เปิดไฟล์ $name ไม่ได้ ลองไฟล์ MP4, MOV, JPG หรือ PNG")
        }
    }

    /** the file of an asset, null when it is not on this phone */
    fun file(assetId: String): File? = MediaShelf.file(assetId)

    /** Brings the file of an asset with a web address onto the phone, under its id. True when it is there */
    suspend fun fetch(asset: MediaAsset, onProgress: (Float) -> Unit = {}): Boolean = MediaShelf.fetch(asset, onProgress)

    /** deletes taken files that no kept project uses: a clip put aside before anything was made of it */
    suspend fun discard(assetIds: Collection<String>): Unit = ProjectShelf.current.dropUnused(assetIds)

    /** pauses and loudness of a clip's sound, what the AI stages want as `signals` (MOBILE_API 6.1) */
    suspend fun signals(asset: MediaAsset): SoundSignals = withContext(Dispatchers.IO) { SoundCheck.of(asset.id) }

    // ---- making a project

    /** Videos one after the other, pictures three seconds each. [shelf] comes along without a place on the timeline */
    fun make(assets: List<MediaAsset>, name: String, shape: AspectRatio = "9:16", shelf: List<MediaAsset> = emptyList()): Project {
        var p = TimelineOps.create(name.ifBlank { TimelineOps.NEW_NAME }, shape)
        assets.forEach { p = TimelineOps.append(p, it) }
        shelf.forEach { p = TimelineOps.add(p, it) }
        return p
    }

    /**
     * A project that came from the server (`/v1/edit/…`, a template, an order's hand-over) made ready for this phone and kept:
     * [files] are its assets by id where the phone has them as picked files, everything with a web address is downloaded.
     * Assets taken with [take] need nothing. Clips whose file cannot be had stay as gaps: the cut is the work, and the file may turn up.
     *
     * It never takes the place of a project that was worked on since: then it is kept beside that one, and has another id and name than it came with.
     * [from] is the `ProjectJson.mark` of the stored project it was made from, when there is one.
     */
    suspend fun adopt(project: Project, files: Map<String, Picked> = emptyMap(), cover: Bitmap? = null, from: String? = null, onProgress: (Float) -> Unit = {}): Project {
        val assets = ArrayList<MediaAsset>()
        for ((i, a) in project.assets.withIndex()) {
            fun tell(part: Float) = onProgress((i + part) / project.assets.size)
            val mine = files[a.id]
            when {
                mine != null -> assets += take(mine, a.id, a.name).copy(name = a.name.ifBlank { mine.name }, source = a.source, slot = a.slot, libraryId = a.libraryId, credit = a.credit, picture = a.picture, overlay = a.overlay, userPrompt = a.userPrompt)
                a.isCard -> assets += a
                // without its file there is nothing to measure: it stays as it was sent
                else -> { if (file(a.id) == null) fetch(a, ::tell); assets += measured(a) }
            }
            tell(1f)
        }
        // the website gives every fresh page the same id, which cannot be the name of one project
        val p = project.copy(id = project.id.takeUnless { it.isBlank() || it == "prj_initial" } ?: newId("prj"), fps = project.rate, assets = assets)
        val shelf = ProjectShelf.current
        val kept = shelf.settle(p, from)
        if (cover != null || !shelf.hasCover(kept.id)) (cover ?: runCatching { picture(kept) }.getOrNull())?.let { shelf.cover(kept.id, it) }
        return kept
    }

    /** how the stored project with the id of [p] stands to it */
    enum class Stored { None, Same, Changed }

    /** Was the project of a clip or an order worked on since it was kept as [p]? One that is only in the account is brought here for that */
    suspend fun stored(p: Project): Stored {
        val shelf = ProjectShelf.current
        if (shelf.line(p.id) == null) {
            if (shelf.sync.list.none { it.id == p.id }) return Stored.None
            try { shelf.sync.bring(p.id) } catch (_: ApiException) { return Stored.Changed }
        }
        val mark = shelf.mark(p.id) ?: return Stored.None
        // what was adopted has the sizes this phone measured in it
        return if (mark == ProjectJson.mark(p) || mark == ProjectJson.mark(p.copy(fps = p.rate, assets = p.assets.map { if (it.isCard) it else measured(it) }))) Stored.Same else Stored.Changed
    }

    /** Opens the project a clip or an order kept: the stored one when it still says the same, otherwise it goes on as a project of its own. Returns the id */
    suspend fun openKept(p: Project, onProgress: (Float) -> Unit = {}): String {
        if (stored(p) == Stored.Same) return p.id
        return adopt(p, onProgress = onProgress).id.also { if (it != p.id) Toasts.show("โปรเจกต์นี้แก้ต่อไปแล้ว จึงเปิดรุ่นที่บันทึกไว้แยกให้") }
    }

    /** the server does not know what the phone can measure */
    private suspend fun measured(a: MediaAsset): MediaAsset {
        val f = file(a.id) ?: return a
        val real = withContext(Dispatchers.IO) { MediaMeasure.of(f, a.id, a.name, if (a.kind == "image") "image/*" else a.kind + "/*") } ?: return a
        return a.copy(duration = if (real.duration > 0) real.duration else a.duration, width = real.width ?: a.width, height = real.height ?: a.height, hasAudio = if (a.kind == "image") null else real.hasAudio)
    }

    /** A finished clip from the server as a project of one piece, its own shape. [keep] puts it into the list; without it the caller [discard]s the file when it is done */
    suspend fun fromVideo(url: String, name: String, keep: Boolean = true, onProgress: (Float) -> Unit = {}): Project {
        val id = newId("ast")
        if (!fetch(MediaAsset(id = id, kind = "video", name = name, url = url), onProgress)) throw ApiException(0, "โหลดวิดีโอไม่สำเร็จ ตรวจสัญญาณแล้วลองใหม่")
        val a = withContext(Dispatchers.IO) { MediaMeasure.of(file(id)!!, id, name, "video/mp4") } ?: throw ApiException(400, "เครื่องนี้เปิดวิดีโอนี้ไม่ได้")
        val p = make(listOf(a), name, shapeNear(a.width ?: 0.0, a.height ?: 0.0))
        if (keep) save(p)
        return p
    }

    /** at [at], or where the website puts it: a video or the first picture at the end of the main row, a picture over a clip on its own row, a sound at 0 */
    fun addClip(project: Project, asset: MediaAsset, at: Double? = null): Project {
        val p = TimelineOps.add(project, asset)
        if (asset.isAudio) return TimelineOps.add(p, TimelineOps.audioClip(asset, at ?: 0.0))
        val end = p.clipsOn(p.main.id).maxOfOrNull { it.end } ?: 0.0
        if (asset.isImage && at != null && TimelineOps.covered(p, at)) return TimelineOps.add(p, TimelineOps.imageClip(asset, at).copy(fit = "contain", transform = PlainPlace.copy(scale = 0.6)))
        val clip = if (asset.isImage) TimelineOps.imageClip(asset, 0.0) else TimelineOps.videoClip(asset, 0.0)
        return if (at == null || at >= end) TimelineOps.append(p, asset) else TimelineOps.insertOnMain(p, clip, at)
    }

    /** a library or online sound as a clip: music under the whole project, an effect at [at] */
    fun addSound(project: Project, sound: ShelfSound, at: Double = 0.0): Project {
        val p = TimelineOps.add(project, sound.asset)
        if (!sound.isMusic) return TimelineOps.add(p, TimelineOps.audioClip(sound.asset, at, "sfx").copy(volume = sound.volume ?: 0.55))
        val whole = project.length.takeIf { it > 0 } ?: sound.duration
        return TimelineOps.add(p, TimelineOps.audioClip(sound.asset, 0.0, "music").copy(duration = whole, volume = 0.25, loop = true, duck = true, fadeIn = 0.5, fadeOut = 1.0))
    }

    /** the cards of a template that still wait for footage, in order */
    fun emptySlots(project: Project): List<MediaAsset> = project.cards

    /** puts footage into the empty slots in order; what is left over goes to the shelf */
    fun fillSlots(project: Project, assets: List<MediaAsset>): Project {
        val left = ArrayDeque(assets.filter { !it.isAudio })
        var p = project
        for (card in project.cards) {
            val clip = p.clips.firstOrNull { it.assetId == card.id } ?: continue
            p = TimelineOps.fill(p, clip.id, left.removeFirstOrNull() ?: break)
        }
        (left + assets.filter { it.isAudio }).forEach { p = TimelineOps.add(p, it) }
        return p
    }

    /** seconds, sound included */
    fun length(project: Project): Double = project.length

    // ---- files out of a project

    /**
     * Writes the project to an MP4 with the same drawing as the player and returns it (in the cache: move it or send it on).
     * Runs while the app is open; [onProgress] gets 0 to 1 and may come from any thread.
     */
    suspend fun export(project: Project, options: ExportOptions = ExportOptions(), onProgress: (Float) -> Unit = {}): File = VideoExport.run(project, options, onProgress)

    /** one finished picture of the project, at [at] or near its start: a cover */
    suspend fun picture(project: Project, at: Double? = null, longSide: Int = 720): Bitmap? = VideoExport.picture(project, at ?: coverTime(project), longSide)
}

/** a little into the first clip: the very first frame is often black or blurred */
private fun coverTime(p: Project): Double = p.clipsOn(p.main.id).firstOrNull()?.let { it.start + minOf(0.6, it.duration / 3) } ?: minOf(0.6, p.length / 3)

/** one project in a list. [cover] is a file address for `NetImage` */
data class ProjectCard(val id: String, val name: String, val changed: Long, val seconds: Double, val shape: AspectRatio, val cover: String?)

/**
 * [height] 1080 or 720, counted on the shorter side. [fps] 24, 30 or 60. [small] for a smaller file.
 * [watermark] goes slanted over the whole picture (a clip sent to a client to check), [seconds] stops early (the free preview).
 */
data class ExportOptions(val height: Int = 1080, val fps: Int = 30, val small: Boolean = false, val watermark: String? = null, val seconds: Double? = null)

/** MOBILE_API 6.1. [issue] "no-audio", "too-quiet" or null */
class SoundSignals(val silences: List<ClosedFloatingPointRange<Double>>, val loudnessDb: Double, val noiseFloorDb: Double, val peakDb: Double, val issue: String?)

/** Opens a project in the editor. [words] wait in the box of the editor's chat with Edity, unsent: the comments of a client, a wish */
fun Nav.openEditor(projectId: String, words: String? = null) {
    if (words != null) EditorWords.give(words)
    open(EditorRoute.Editor(projectId))
}

/** a request on its way into the editor's chat. The editor takes it once */
object EditorWords {
    private var waiting: String? = null
    fun give(text: String) { waiting = text }
    fun take(): String? = waiting.also { waiting = null }
}
