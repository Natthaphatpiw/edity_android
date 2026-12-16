package com.edity.app.editor.engine

import com.edity.app.core.generated.Clip
import com.edity.app.core.generated.Marker
import com.edity.app.core.generated.MediaAsset
import com.edity.app.core.generated.Project
import com.edity.app.core.generated.TimelineTrack
import com.edity.app.core.generated.ZoomKey
import java.util.UUID
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * The rules of the timeline. Every change is a new project, so undo is keeping the old one.
 * The same rules run on the website (`lib/editor/ops.ts`) and shape what the AI writes.
 */
object TimelineOps {
    private const val EPS = 1e-4
    const val SHORTEST = 0.1
    const val NEW_NAME = "โปรเจกต์ใหม่"

    fun id(prefix: String) = prefix + "_" + UUID.randomUUID().toString().take(8)

    fun create(name: String = NEW_NAME, shape: String = "9:16") = Project(
        id = id("prj"), name = name, aspectRatio = shape, fps = 30.0, background = "#000000",
        tracks = listOf(TimelineTrack(id("trk"), "video", "วิดีโอหลัก"), TimelineTrack(id("trk"), "audio", "เสียง")),
    )

    // ---- rows

    fun rowFor(c: Clip) = when { c.isMedia -> "overlay"; c.isAudio -> "audio"; c.isEffect -> "effect"; else -> "text" }

    fun takes(kind: String, c: Clip) = when (kind) {
        "video", "overlay" -> c.isMedia
        "audio" -> c.isAudio
        "text" -> c.isText || c.isSticker
        else -> c.isEffect
    }

    fun rowName(kind: String) = when (kind) { "video" -> "วิดีโอ"; "overlay" -> "ซ้อนภาพ"; "text" -> "ข้อความ"; "audio" -> "เสียง"; else -> "เอฟเฟกต์" }

    /** an empty row in its usual place: effects on top, text under them, pictures just over the main row, sound at the bottom */
    fun addTrack(p: Project, kind: String): Pair<Project, TimelineTrack> {
        val same = p.tracks.count { it.kind == kind }
        val row = TimelineTrack(id("trk"), kind, if (same > 0) "${rowName(kind)} ${same + 1}" else rowName(kind))
        val at = when (kind) {
            "audio" -> p.tracks.size
            "overlay" -> p.tracks.indexOfFirst { it.kind == "video" }.coerceAtLeast(0)
            "effect" -> 0
            else -> p.tracks.indexOfFirst { it.kind != "effect" }.coerceAtLeast(0)
        }
        return p.copy(tracks = p.tracks.take(at) + row + p.tracks.drop(at)) to row
    }

    /** only an empty row goes; the main row always stays */
    fun removeTrack(p: Project, id: String) = if (p.track(id)?.kind == "video" || p.clips.any { it.trackId == id }) p else p.copy(tracks = p.tracks.filter { it.id != id })

    fun changeTrack(p: Project, id: String, edit: (TimelineTrack) -> TimelineTrack) = p.copy(tracks = p.tracks.map { if (it.id == id) edit(it) else it })

    /** is there a main clip at [t] */
    fun covered(p: Project, t: Double) = p.main.id.let { m -> p.clips.any { it.trackId == m && it.start <= t + EPS && it.end > t + EPS } }

    fun isFree(p: Project, track: String, start: Double, end: Double, except: String? = null) =
        p.clips.none { it.trackId == track && it.id != except && it.start < end - EPS && it.end > start + EPS }

    fun findTrack(p: Project, kind: String, start: Double, end: Double, prefer: String? = null, except: String? = null): Pair<Project, String> {
        if (prefer != null && p.track(prefer) != null && isFree(p, prefer, start, end, except)) return p to prefer
        val rows = p.tracks.filter { it.kind == kind && !it.locked }
        (if (kind == "audio") rows else rows.reversed()).firstOrNull { isFree(p, it.id, start, end, except) }?.let { return p to it.id }
        return addTrack(p, kind).let { (n, row) -> n to row.id }
    }

    /** empty rows go; the main row and one sound row stay */
    fun prune(p: Project): Project {
        val used = p.clips.mapTo(HashSet()) { it.trackId }
        val left = p.tracks.filter { it.kind == "video" || it.id in used }
        val sound = if (left.any { it.kind == "audio" }) null else p.tracks.firstOrNull { it.kind == "audio" }
        return p.copy(tracks = left + listOfNotNull(sound))
    }

    // ---- adding

    fun add(p: Project, a: MediaAsset) = if (p.asset(a.id) != null) p else p.copy(assets = p.assets + a)

    /** `clip.trackId` is the row asked for, "" for any */
    fun add(p: Project, clip: Clip): Project {
        val wanted = clip.trackId.ifEmpty { null }
        val onMain = clip.isVideo && (wanted == null || p.track(wanted)?.kind == "video")
        val (n, row) = findTrack(p, if (onMain) "video" else rowFor(clip), clip.start, clip.end, wanted)
        return n.copy(clips = n.clips + clip.copy(trackId = row))
    }

    fun videoClip(a: MediaAsset, start: Double, from: Double = 0.0, to: Double = a.duration) = Clip(
        type = "video", transform = PlainPlace, fit = "cover", filter = PlainLook, id = id("clp"), start = start, duration = max(0.05, to - from), name = a.name,
        assetId = a.id, trimStart = from, speed = 1.0, volume = 1.0, muted = false, fadeIn = 0.0, fadeOut = 0.0,
    )

    fun imageClip(a: MediaAsset, start: Double, duration: Double = 3.0) =
        Clip(type = "image", transform = PlainPlace, fit = "cover", filter = PlainLook, id = id("clp"), start = start, duration = duration, name = a.name, assetId = a.id)

    fun audioClip(a: MediaAsset, start: Double, role: String? = null) = Clip(
        type = "audio", id = id("clp"), start = start, duration = max(SHORTEST, a.duration), name = a.name, assetId = a.id, trimStart = 0.0, speed = 1.0, volume = 1.0, muted = false,
        fadeIn = 0.0, fadeOut = 0.0, role = role,
    )

    /** to the end of the main row; a sound to the end of its row */
    fun append(before: Project, a: MediaAsset, duration: Double = 3.0): Project {
        val p = add(before, a)
        val end = p.clipsOn(p.main.id).maxOfOrNull { it.end } ?: 0.0
        if (a.isAudio) return add(p, audioClip(a, end))
        val c = if (a.isImage) imageClip(a, end, duration) else videoClip(a, end)
        return p.copy(clips = p.clips + c.copy(trackId = p.main.id))
    }

    // ---- changing

    fun change(p: Project, id: String, edit: (Clip) -> Clip) = p.copy(clips = p.clips.map { if (it.id == id) edit(it) else it })

    /** the main row end to end from 0. Other rows never move with it */
    fun pack(p: Project): Project {
        val at = HashMap<String, Double>()
        var t = 0.0
        for (c in p.clipsOn(p.main.id)) { at[c.id] = t; t += c.duration }
        return p.copy(clips = p.clips.map { c -> at[c.id]?.let { if (it == c.start) c else c.copy(start = it) } ?: c })
    }

    fun remove(p: Project, ids: Set<String>, magnet: Boolean): Project {
        val n = p.copy(clips = p.clips.filter { it.id !in ids })
        return if (magnet && p.clips.any { it.id in ids && p.onMain(it) }) pack(n) else n
    }

    class Cut(val project: Project, val left: String?, val right: String?)

    fun split(p: Project, id: String, t: Double): Cut {
        val c = p.clip(id) ?: return Cut(p, null, null)
        if (t <= c.start + 0.03 || t >= c.end - 0.03) return Cut(p, null, null)
        val cut = t - c.start
        var left = c.copy(duration = cut, animationOut = null, zoom = c.zoom?.filter { it.t <= cut })
        var right = c.copy(
            id = id("clp"), start = t, duration = c.duration - cut, trimStart = if (c.runs) c.from + cut * c.rate else c.trimStart, transition = null, animationIn = null,
            zoom = c.zoom?.filter { it.t >= cut }?.map { it.copy(t = it.t - cut) }, keys = Keys.shifted(c.keys, -cut),
        )
        if (c.runs) { left = left.copy(fadeOut = 0.0); right = right.copy(fadeIn = 0.0) }
        return Cut(p.copy(clips = p.clips.flatMap { if (it.id == id) listOf(left, right) else listOf(it) }), left.id, right.id)
    }

    /** seconds of timeline the file still has from the clip's start; infinite when nothing limits it */
    fun room(p: Project, c: Clip): Double {
        val a = p.asset(c.assetId)
        return if (!c.runs || c.isAudio && c.loop == true || a == null || a.duration <= 0) Double.POSITIVE_INFINITY else (a.duration - c.from) / c.rate
    }

    fun trimEnd(p: Project, id: String, t: Double): Project {
        val c = p.clip(id) ?: return p
        return change(p, id) { it.copy(duration = max(SHORTEST, min(t - c.start, room(p, c)))) }
    }

    fun trimStart(p: Project, id: String, t: Double): Project {
        val c = p.clip(id) ?: return p
        val end = c.end
        var start = max(0.0, min(t, end - SHORTEST))
        if (!c.runs) return change(p, id) { it.copy(start = start, duration = end - start, keys = Keys.shifted(c.keys, c.start - start)) }
        var from = c.from + (start - c.start) * c.rate
        if (from < 0) { start -= from / c.rate; from = 0.0 }
        val moved = start - c.start
        return change(p, id) {
            it.copy(
                start = start, duration = end - start, trimStart = from, keys = Keys.shifted(c.keys, -moved),
                zoom = if (c.isVideo) c.zoom?.map { z -> z.copy(t = z.t - moved) }?.filter { z -> z.t >= -EPS } else c.zoom,
            )
        }
    }

    /** after a trim or a new length on the main row: closed up with the magnet, else later clips make way by the overlap */
    fun settle(p: Project, id: String, magnet: Boolean): Project {
        val c = p.clip(id) ?: return p
        if (!p.onMain(c)) return p
        if (magnet) return pack(p)
        val row = p.clipsOn(c.trackId).filter { it.id != id }
        val before = row.lastOrNull { it.start < c.start - EPS && it.end > c.start + EPS }
        if (before != null) return shift(p, c.trackId, c.start, before.end - c.start)
        val next = row.firstOrNull { it.start >= c.start - EPS } ?: return p
        return if (c.end - next.start > EPS) shift(p, c.trackId, next.start, c.end - next.start, except = id) else p
    }

    /** the same footage, faster or slower; keys stay on the same pictures */
    fun setSpeed(p: Project, id: String, speed: Double): Project {
        val c = p.clip(id) ?: return p
        if (!c.runs) return p
        val s = speed.coerceIn(0.25, 4.0)
        val f = c.rate / s
        return change(p, id) { it.copy(speed = s, duration = c.duration * f, keys = Keys.scaled(c.keys, f), zoom = c.zoom?.map { z -> z.copy(t = z.t * f) }) }
    }

    fun shift(p: Project, track: String, from: Double, by: Double, except: String? = null) =
        p.copy(clips = p.clips.map { if (it.trackId == track && it.id != except && it.start >= from - EPS) it.copy(start = it.start + by) else it })

    /** on the main row later clips make way; inside a clip the new one goes after it */
    fun insertOnMain(p: Project, clip: Clip, at: Double): Project {
        val main = p.main.id
        val start = max(0.0, p.clipsOn(main).firstOrNull { it.start < at - EPS && it.end > at + EPS }?.end ?: at)
        val n = shift(p, main, start, clip.duration)
        return n.copy(clips = n.clips + clip.copy(trackId = main, start = start))
    }

    /** the project and the copy's id */
    fun duplicate(p: Project, id: String): Pair<Project, String?> {
        val c = p.clip(id) ?: return p to null
        val copy = c.copy(id = id("clp"), start = c.end, aiNote = null)
        return (if (p.onMain(c)) insertOnMain(p, copy, copy.start) else add(p, copy)) to copy.id
    }

    fun paste(p: Project, clips: List<Clip>, at: Double): Pair<Project, List<String>> {
        val first = clips.minOfOrNull { it.start } ?: return p to emptyList()
        var n = p
        val ids = ArrayList<String>()
        for (src in clips.sortedBy { it.start }) {
            if (src.assetId != null && n.asset(src.assetId) == null) continue
            val c = src.copy(id = id("clp"), start = max(0.0, at + (src.start - first)), aiNote = null)
            val row = n.track(src.trackId)
            n = if (row?.kind == "video" && !row.locked) insertOnMain(n, c, c.start) else add(n, c.copy(trackId = row?.takeIf { !it.locked && it.kind != "video" }?.id.orEmpty()))
            ids += c.id
        }
        return n to ids
    }

    /** cuts away what lies before or after [t] */
    fun cutSide(p: Project, ids: List<String>, t: Double, left: Boolean) = ids.fold(p) { n, id ->
        val c = n.clip(id)
        if (c == null || t <= c.start + 0.03 || t >= c.end - 0.03) n else if (left) trimStart(n, id, t) else trimEnd(n, id, t)
    }

    /** holds one frame: the clip is split at [t] and [still] sits between the halves */
    fun freeze(p: Project, clip: String, t: Double, still: MediaAsset, duration: Double = 3.0): Pair<Project, String?> {
        val c = p.clip(clip)
        if (c == null || !c.isVideo) return p to null
        val at = t.coerceIn(c.start, c.end)
        var n = split(add(p, still), c.id, at).project
        n = shift(n, c.trackId, at, duration)
        val hold = Clip(
            type = "image", transform = Keys.place(c, at - c.start), fit = c.fit, filter = c.look, flipH = c.flipH?.takeIf { it }, flipV = c.flipV?.takeIf { it }, crop = c.crop, blend = c.blend,
            chroma = c.chroma, mask = c.mask, id = id("clp"), trackId = c.trackId, start = at, duration = duration, name = still.name, assetId = still.id,
        )
        return n.copy(clips = n.clips + hold) to hold.id
    }

    /** a clip dropped at [start] on [track] (its own row when null). Returns the project as the finger leaves it */
    fun moveTo(p: Project, id: String, start: Double, track: String? = null, magnet: Boolean = true): Project {
        val c = p.clip(id) ?: return p
        val at = max(0.0, start)
        val row = track?.let { p.track(it) } ?: p.track(c.trackId) ?: return p
        if (row.kind == "video") {
            val n = change(p, id) { it.copy(start = at, trackId = row.id) }
            return if (magnet) pack(n) else settleDrop(n, id)
        }
        val (n, free) = findTrack(p, row.kind, at, at + c.duration, row.id, except = id)
        val moved = change(n, id) { it.copy(start = at, trackId = free) }
        return if (p.onMain(c) && magnet) pack(moved) else moved
    }

    /** without the magnet a clip may not lie on its neighbour: it goes after the one it was dropped on */
    private fun settleDrop(p: Project, id: String): Project {
        val c = p.clip(id) ?: return p
        val under = p.clipsOn(c.trackId).firstOrNull { it.id != id && it.start < c.start - EPS && it.end > c.start + EPS }
        val n = if (under == null) p else change(p, id) { it.copy(start = under.end) }
        val at = n.clip(id)!!
        val next = n.clipsOn(at.trackId).firstOrNull { it.id != id && it.start >= at.start - EPS && it.start < at.end - EPS } ?: return n
        return shift(n, at.trackId, next.start, at.end - next.start, except = id)
    }

    // ---- template slots

    /** The person's footage in place of a card, with the slot's length, look and movement. Short footage is slowed to half speed at most */
    fun fill(p: Project, clipId: String, a: MediaAsset): Project {
        val old = p.clip(clipId)
        if (old == null || !old.isMedia) return p
        val n = add(p, a)
        val next = if (a.isImage) old.copy(assetId = a.id, name = a.name) else {
            val speed = if (a.duration >= old.duration) 1.0 else max(0.5, a.duration / old.duration)
            videoClip(a, old.start, to = min(a.duration, old.duration * speed)).copy(
                trackId = old.trackId, speed = speed, duration = min(old.duration, a.duration / speed), filter = old.look, transition = old.transition, zoom = old.zoom,
            )
        }
        val done = n.copy(clips = n.clips.map { if (it.id == clipId) next else it })
        val gone = old.assetId?.takeIf { id -> p.asset(id)?.isCard == true && done.clips.none { it.assetId == id } }
        return if (gone == null) done else done.copy(assets = done.assets.filter { it.id != gone })
    }

    // ---- markers

    fun addMarker(p: Project, t: Double): Project {
        val now = p.markers.orEmpty()
        return if (now.any { abs(it.t - t) < 0.02 }) p else p.copy(markers = (now + Marker(id("mrk"), max(0.0, t))).sortedBy { it.t })
    }

    fun changeMarker(p: Project, id: String, edit: (Marker) -> Marker) = p.copy(markers = p.markers.orEmpty().map { if (it.id == id) edit(it) else it }.sortedBy { it.t })
    fun removeMarker(p: Project, id: String) = p.copy(markers = p.markers.orEmpty().filter { it.id != id })

    // ---- snapping

    fun snapPoints(p: Project, except: Set<String> = emptySet(), playhead: Double? = null): DoubleArray {
        val out = sortedSetOf(0.0)
        p.markers?.forEach { out += it.t }
        p.clips.forEach { if (it.id !in except) { out += it.start; out += it.end } }
        if (playhead != null) out += playhead
        return out.toDoubleArray()
    }

    /** the point within [reach] seconds of [t], null when there is none */
    fun snap(points: DoubleArray, t: Double, reach: Double): Double? = points.minByOrNull { abs(it - t) }?.takeIf { abs(it - t) <= reach }

    /** where a split side of the zoom starts: used by the tests */
    fun zoomTimes(c: Clip?): List<Double> = c?.zoom.orEmpty().map(ZoomKey::t)
}
