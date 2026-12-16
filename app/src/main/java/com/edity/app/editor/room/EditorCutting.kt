package com.edity.app.editor.room

import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import com.edity.app.core.Core
import com.edity.app.core.generated.Clip
import com.edity.app.core.generated.Project
import com.edity.app.core.generated.TimelineTrack
import com.edity.app.core.media.Picked
import com.edity.app.core.net.ApiException
import com.edity.app.editor.Editor
import com.edity.app.editor.engine.Keys
import com.edity.app.editor.engine.TimelineOps
import com.edity.app.editor.engine.asset
import com.edity.app.editor.engine.clip
import com.edity.app.editor.engine.clipsOn
import com.edity.app.editor.engine.end
import com.edity.app.editor.engine.inner
import com.edity.app.editor.engine.isLocked
import com.edity.app.editor.engine.isMedia
import com.edity.app.editor.engine.isPlaced
import com.edity.app.editor.engine.isVideo
import com.edity.app.editor.engine.main
import com.edity.app.editor.engine.onMain
import com.edity.app.editor.engine.rate
import com.edity.app.editor.engine.runs
import com.edity.app.editor.engine.sourceTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.max
import kotlin.math.min
import kotlin.math.round

// The row of actions under the timeline.

/** a tap on a clip: alone, or added and taken away while several are being chosen */
internal fun EditorModel.tap(id: String) = select(if (choosing) { if (id in selection) selection - id else selection + id } else if (selection == listOf(id)) emptyList() else listOf(id))

internal fun EditorModel.open(page: ClipTab) {
    val c = clip ?: return
    tab = page
    panel = EditorPanel.Clip
    // what is being set has to be on the picture; a little in, where it has finished coming in
    if (!playing && (time < c.start || time >= c.end)) seek(c.start + min(c.duration / 2, 0.7))
}

/** picked clips whose row is not locked */
private val EditorModel.editable get() = picked.filter { !project.isLocked(it) }

/** what a tool works on: the picked clips, or the main clip under the playhead */
private val EditorModel.targets: List<Clip> get() {
    if (selection.isNotEmpty()) return editable
    val main = project.main
    return if (main.locked) emptyList() else listOfNotNull(project.clips.firstOrNull { it.trackId == main.id && it.start <= time && it.end > time })
}

/** what a cut goes through: the picked clips under the playhead, else everything there, or only the main clip */
private fun EditorModel.under(onlyMain: Boolean): List<Clip> {
    val here = project.clips.filter { !project.isLocked(it) && it.start < time - 0.03 && it.end > time + 0.03 }
    return here.filter { it.id in selection }.ifEmpty { here.filter { !onlyMain || project.onMain(it) } }
}

private fun EditorModel.settled(p: Project) = if (magnet) TimelineOps.pack(p) else p

/** after a clip of the main row got longer or shorter: the row closes up, or with the magnet off what follows is pushed along */
internal fun EditorModel.fit(p: Project, id: String): Project {
    val c = p.clip(id) ?: return p
    if (!p.onMain(c)) return p
    if (magnet) return TimelineOps.pack(p)
    val next = p.clipsOn(c.trackId).firstOrNull { it.id != id && it.start >= c.start } ?: return p
    return if (next.start < c.end - 1e-4) TimelineOps.shift(p, c.trackId, next.start, c.end - next.start) else p
}

internal fun EditorModel.split() {
    val ids = under(onlyMain = false).map { it.id }
    if (ids.isEmpty()) return say("วางหัวอ่านไว้กลางคลิปที่จะตัดก่อน")
    pause()
    buzz()
    commit { ids.fold(it) { p, id -> TimelineOps.split(p, id, time).project } }
}

internal fun EditorModel.split(id: String, at: Double) {
    val c = project.clip(id) ?: return
    if (project.isLocked(c)) return
    buzz()
    commit { TimelineOps.split(it, id, at).project }
}

internal fun EditorModel.cut(left: Boolean) {
    val hits = under(onlyMain = true)
    val first = hits.firstOrNull() ?: return say("วางหัวอ่านไว้กลางคลิปที่จะตัดก่อน")
    pause()
    buzz()
    val at = time
    commit { settled(TimelineOps.cutSide(it, hits.map(Clip::id), at, left)) }
    // the rest slid back: the playhead stays on the same picture
    if (left && magnet && project.onMain(first)) project.clip(first.id)?.let { seek(it.start) }
}

internal fun EditorModel.delete() {
    if (selection.isEmpty()) return
    val ids = editable.mapTo(HashSet()) { it.id }
    if (ids.isEmpty()) return say("แทร็กนี้ล็อกอยู่ ปลดล็อกก่อนจึงจะลบได้")
    pause()
    commit(emptyList()) { TimelineOps.remove(it, ids, magnet) }
    choosing = false
}

internal fun EditorModel.duplicate() {
    val clips = editable.sortedByDescending { it.start }
    if (clips.isEmpty()) return
    val before = project.clips.mapTo(HashSet()) { it.id }
    commit { settled(clips.fold(it) { p, c -> TimelineOps.duplicate(p, c.id).first }) }
    select(project.clips.filter { it.id !in before }.map { it.id })
}

internal fun EditorModel.copy() {
    if (picked.isEmpty()) return
    clipboard = picked
    say("คัดลอก ${clipboard.size} ชิ้นแล้ว วางที่หัวอ่านได้")
}

internal fun EditorModel.cutOut() {
    val clips = editable
    if (clips.isEmpty()) return
    clipboard = clips
    commit(emptyList()) { TimelineOps.remove(it, clips.mapTo(HashSet(), Clip::id), magnet) }
}

internal fun EditorModel.paste() {
    if (clipboard.isEmpty()) return say("ยังไม่ได้คัดลอกอะไร")
    val (next, ids) = TimelineOps.paste(project, clipboard, time)
    if (ids.isEmpty()) return say("วางไม่ได้ ไฟล์ของคลิปที่คัดลอกไม่อยู่ในโปรเจกต์นี้แล้ว")
    commit { settled(next) }
    select(ids)
}

internal fun EditorModel.mirror() {
    val ids = targets.filter { it.isMedia }.map { it.id }
    if (ids.isEmpty()) return say("เลือกคลิปวิดีโอหรือรูปก่อน")
    commit { p -> ids.fold(p) { n, id -> TimelineOps.change(n, id) { it.copy(flipH = if (it.flipH == true) null else true) } } }
}

internal fun EditorModel.rotate() {
    val hits = targets.filter { it.isPlaced }
    if (hits.isEmpty()) return say("เลือกคลิปที่จะหมุนก่อน")
    commit { p ->
        hits.fold(p) { n, c ->
            val lt = c.inner(time)
            val now = Keys.shown(c, "rotation", lt) ?: 0.0
            TimelineOps.change(n, c.id) { Keys.write(it, lt, mapOf("rotation" to ((round(now / 90) + 1) * 90) % 360)) }
        }
    }
}

internal fun EditorModel.mute() {
    val hits = targets.filter { it.runs }
    if (hits.isEmpty()) return say("เลือกคลิปวิดีโอหรือเสียงก่อน")
    val off = !hits.all { it.muted == true }
    commit { p -> hits.fold(p) { n, c -> TimelineOps.change(n, c.id) { it.copy(muted = off) } } }
    say(if (off) "ปิดเสียงคลิปแล้ว" else "เปิดเสียงคลิปแล้ว")
}

/** opens a page of settings for the picked clip, or for the one under the playhead */
internal fun EditorModel.open(page: ClipTab, otherwise: String, wanted: (Clip) -> Boolean) {
    val c = targets.firstOrNull(wanted) ?: return say(otherwise)
    pause()
    select(listOf(c.id))
    open(page)
}

internal fun EditorModel.openSpeed() = open(ClipTab.Speed, "เลือกคลิปวิดีโอหรือเสียงก่อน") { it.runs }
internal fun EditorModel.openColour() = open(ClipTab.Adjust, "เลือกคลิปวิดีโอหรือรูปก่อน") { it.isMedia }
internal fun EditorModel.openCrop() = open(ClipTab.Basic, "เลือกคลิปวิดีโอหรือรูปก่อน") { it.isMedia }

/** holds the picture under the playhead for 3 seconds, between the two halves of the clip */
internal suspend fun EditorModel.freeze() {
    pause()
    val t = time
    val here = project.clips.filter { it.isVideo && !project.isLocked(it) && it.start <= t && it.end >= t }
    val c = here.firstOrNull { it.id in selection } ?: here.firstOrNull { project.onMain(it) } ?: return say("วางหัวอ่านบนคลิปวิดีโอที่จะหยุดภาพก่อน")
    val a = project.asset(c.assetId)
    val file = a?.let { Editor.file(it.id) } ?: return say("อ่านภาพจากคลิปนี้ไม่ได้")
    val at = c.sourceTime(min(t, c.end - 1 / project.rate)).coerceIn(0.0, max(0.0, a.duration - 0.05))
    val still = try {
        withContext(Dispatchers.IO) {
            val r = MediaMetadataRetriever()
            try {
                r.setDataSource(file.path)
                r.getFrameAtTime((at * 1e6).toLong(), MediaMetadataRetriever.OPTION_CLOSEST)?.let { b ->
                    File.createTempFile("still", ".jpg", Core.context.cacheDir).also { f -> f.outputStream().use { b.compress(Bitmap.CompressFormat.JPEG, 95, it) } }
                }
            } finally { r.release() }
        }?.let { f -> Editor.take(Picked.of(f), name = "ภาพนิ่ง ${a.name.substringBeforeLast('.')}.jpg").also { f.delete() } }
    } catch (_: ApiException) { null } catch (_: RuntimeException) { null } ?: return say("อ่านภาพจากคลิปนี้ไม่ได้")
    var hold: String? = null
    commit { p -> TimelineOps.freeze(p, c.id, t, still).also { hold = it.second }.first }
    hold?.let { select(listOf(it)) }
}

internal fun EditorModel.changeRow(id: String, edit: (TimelineTrack) -> TimelineTrack) = commit { TimelineOps.changeTrack(it, id, edit) }

internal fun EditorModel.addMarker() {
    val before = project.markers.orEmpty().size
    commit { TimelineOps.addMarker(it, time) }
    if (project.markers.orEmpty().size == before) say("มีหมุดอยู่ตรงนี้แล้ว") else buzz()
}

/** to the next or last edge, marker or end */
internal fun EditorModel.jump(forward: Boolean) {
    pause()
    val points = listOf(0.0, length) + project.clips.flatMap { listOf(it.start, it.end) } + project.markers.orEmpty().map { it.t }
    (if (forward) points.filter { it > time + 0.01 }.minOrNull() else points.filter { it < time - 0.01 }.maxOrNull())?.let { seek(it) }
}
