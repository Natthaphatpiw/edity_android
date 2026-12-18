package com.edity.app.editor.room

import com.edity.app.core.generated.Clip
import com.edity.app.core.generated.ClipAnimation
import com.edity.app.core.generated.ClipTransition
import com.edity.app.core.generated.MediaAsset
import com.edity.app.core.generated.Project
import com.edity.app.editor.Editor
import com.edity.app.editor.EditorCatalog
import com.edity.app.editor.ShelfSound
import com.edity.app.editor.engine.PlainLook
import com.edity.app.editor.engine.PlainPlace
import com.edity.app.editor.engine.TimelineOps
import com.edity.app.editor.engine.clip
import com.edity.app.editor.engine.clipsOn
import com.edity.app.editor.engine.end
import com.edity.app.editor.engine.frameOf
import com.edity.app.editor.engine.isAudio
import com.edity.app.editor.engine.isCaption
import com.edity.app.editor.engine.isImage
import com.edity.app.editor.engine.isMedia
import com.edity.app.editor.engine.isVideo
import com.edity.app.editor.engine.main
import com.edity.app.editor.engine.track
import com.edity.app.core.media.Picked
import com.edity.app.core.net.ApiException
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.math.min

// Everything that puts something new on the timeline, with the website's starting values.

/** Files picked from the phone. The first one starts the main row; the rest wait in "คลิปของฉัน" unless asked onto the timeline */
internal fun EditorModel.take(files: List<MediaAsset>, onTimeline: Boolean = false) {
    if (files.isEmpty()) return
    if (project.clips.isEmpty() && project.assets.isEmpty() && project.name == TimelineOps.NEW_NAME) rename(files.first().name.substringBeforeLast('.'))
    commit { old ->
        files.fold(old) { p, a -> if (!a.isAudio && (onTimeline || p.clipsOn(p.main.id).isEmpty())) TimelineOps.append(p, a) else TimelineOps.add(p, a) }
    }
}

/** Copies picked files into the app and gives them to [use], one after the other: a long video does not hold up a picture */
internal fun EditorModel.bring(files: List<Picked>, id: String? = null, use: (MediaAsset) -> Unit) {
    if (files.isEmpty()) return
    bringing += files.size
    refused = emptyList()
    scope.launch {
        for (f in files) try {
            use(if (id == null) Editor.take(f) else Editor.take(f, id))
        } catch (e: ApiException) {
            refused = refused + e.message
        } finally {
            bringing--
        }
    }
}

/** the + on a file of the shelf */
internal fun EditorModel.add(a: MediaAsset) {
    val t = time
    when {
        a.isAudio -> put(TimelineOps.audioClip(a, t), a)
        a.isImage && TimelineOps.covered(project, t) -> addLayer(a)
        else -> {
            commit { TimelineOps.append(it, a) }
            project.clipsOn(project.main.id).lastOrNull()?.let { select(listOf(it.id), reveal = true) }
        }
    }
}

private fun EditorModel.put(c: Clip, a: MediaAsset? = null) = commit(listOf(c.id)) { p -> TimelineOps.add(if (a == null) p else TimelineOps.add(p, a), c) }

/** A picture or video on a row above the main clip. A picture comes as a small framed one, so it does not hide the footage */
internal fun EditorModel.addLayer(a: MediaAsset, newRow: Boolean = false) {
    if (a.isAudio) return add(a)
    var c = if (a.isVideo) TimelineOps.videoClip(a, time) else TimelineOps.imageClip(a, time).copy(fit = "contain", transform = PlainPlace.copy(scale = 0.6))
    var row = ""
    var made = false
    commit(listOf(c.id)) { old ->
        val p = TimelineOps.add(old, a)
        val (n, id) = if (newRow) TimelineOps.addTrack(p, "overlay").let { it.first to it.second.id } else TimelineOps.findTrack(p, "overlay", time, time + c.duration)
        made = n.tracks.size > p.tracks.size
        row = n.track(id)?.name.orEmpty()
        c = c.copy(trackId = id)
        n.copy(clips = n.clips + c)
    }
    say(if (made) "เพิ่มแถวใหม่ “$row” เหนือคลิปหลักแล้ว" else "วางบนแถว “$row” เหนือคลิปหลักแล้ว")
}

internal fun EditorModel.addRow(kind: String) {
    var name = ""
    commit { p -> TimelineOps.addTrack(p, kind).also { name = it.second.name }.first }
    say("เพิ่มแถว “$name” แล้ว")
}

/** music under the whole clip, an effect at the playhead */
internal fun EditorModel.add(s: ShelfSound) {
    val before = project.clips.size
    commit { Editor.addSound(it, s, time) }
    if (project.clips.size > before) select(listOf(project.clips.last { it.assetId == s.asset.id }.id))
}

internal fun textClip(preset: EditorCatalog.TextLook, words: String, at: Double, duration: Double = 3.0) = Clip(
    type = "text", id = TimelineOps.id("clp"), start = at, duration = duration, name = words.take(24), role = preset.role, text = words, style = preset.style,
    transform = PlainPlace.copy(y = when (preset.role) { "caption" -> 0.64; "cta" -> 0.8; "price" -> 0.62; else -> 0.2 }),
    animationIn = ClipAnimation(if (preset.role == "caption") "none" else "fade", 0.2),
)

internal fun EditorModel.addText(preset: EditorCatalog.TextLook) {
    put(textClip(preset, if (preset.role == "caption") "พิมพ์ซับตรงนี้" else preset.label, time))
    open(ClipTab.Text)
}

internal fun EditorModel.addSticker(emoji: String) =
    put(Clip(type = "sticker", id = TimelineOps.id("clp"), start = time, duration = 2.0, emoji = emoji, size = 160.0, transform = PlainPlace.copy(x = 0.75, y = 0.35), animationIn = ClipAnimation("pop", 0.3)))

internal fun EditorModel.addEffect(kind: String) =
    put(Clip(type = "effect", id = TimelineOps.id("clp"), start = time, duration = when (kind) { "flash" -> 0.4; "zoom-pulse" -> 0.6; else -> 1.5 }, effect = kind, intensity = 0.8))

private class PictureLook(val frame: String, val floats: Boolean, val width: Double)
private val pictureLooks = mapOf(
    "photo-cutout" to PictureLook("outline", true, 0.38), "cartoon" to PictureLook("outline", true, 0.36), "3d" to PictureLook("none", true, 0.36),
    "flat-icon" to PictureLook("none", true, 0.28), "realistic" to PictureLook("polaroid", false, 0.46), "painting" to PictureLook("torn", false, 0.46),
)

/** a picture that was found or drawn: lower right, clear of a talking face and over the captions */
internal fun EditorModel.addPicture(a: MediaAsset, look: String, at: Double = time) {
    val l = pictureLooks[look] ?: pictureLooks.getValue("photo-cutout")
    val (fw, fh) = frameOf(project.aspectRatio)
    val shown = min(fw.toDouble(), fh * (a.width ?: 1.0) / (a.height ?: 1.0)) / fw
    put(
        Clip(
            type = "image", id = TimelineOps.id("clp"), start = at, duration = 3.0, name = a.name, assetId = a.id, fit = "contain", filter = PlainLook,
            transform = PlainPlace.copy(x = 0.72, y = 0.56, scale = l.width / max(0.05, shown)), animationIn = ClipAnimation("pop", 0.35), animationOut = ClipAnimation("fade", 0.2),
            frame = l.frame, motion = if (l.floats) EditorCatalog.motion("float")?.copy(amount = 0.22) else null,
        ),
        a,
    )
}

/** another picture in the same place, size and movement */
internal fun EditorModel.swapPicture(id: String, a: MediaAsset) =
    commit(listOf(id)) { p -> TimelineOps.change(TimelineOps.add(p, a), id) { if (it.isImage) it.copy(assetId = a.id, name = a.name) else it } }

/** on the picked pictures, or the one under the playhead. False when there is none */
internal fun EditorModel.applyTransition(type: String): Boolean {
    val ids = picked.filter { it.isMedia }.ifEmpty { listOfNotNull(project.clips.firstOrNull { it.isMedia && it.start <= time && time < it.end }) }.map { it.id }
    if (ids.isEmpty()) return false
    commit { p -> ids.fold(p) { n, id -> TimelineOps.change(n, id) { it.copy(transition = ClipTransition(type, 0.4)) } } }
    return true
}

/** on the picked pictures, or on every one when nothing is picked */
internal fun EditorModel.applyLook(look: EditorCatalog.Look) = commit { p ->
    p.copy(clips = p.clips.map { if (it.isMedia && (selection.isEmpty() || it.id in selection)) it.copy(filter = look.filter) else it })
}

/** the look of one caption is the look of all */
internal fun EditorModel.captionLook(preset: EditorCatalog.TextLook) = commit { p -> p.copy(clips = p.clips.map { if (it.isCaption) it.copy(style = preset.style) else it }) }

/** what puts footage of the phone into a template's card */
internal fun EditorModel.fillSlot(clipId: String, a: MediaAsset) = commit(listOf(clipId)) { p: Project -> if (p.clip(clipId) == null) p else TimelineOps.fill(p, clipId, a) }
