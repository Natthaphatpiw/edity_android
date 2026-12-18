package com.edity.app.editor.engine

import com.edity.app.core.generated.ChromaKey
import com.edity.app.core.generated.Clip
import com.edity.app.core.generated.ClipMask
import com.edity.app.core.generated.FilterSettings
import com.edity.app.core.generated.LayerTransform
import com.edity.app.core.generated.MediaAsset
import com.edity.app.core.generated.Project
import com.edity.app.core.generated.TimelineTrack

// The project as docs/EDITOR_FORMAT.md describes it, read with the defaults the website uses for a missing field.

val PlainPlace = LayerTransform(x = 0.5, y = 0.5, scale = 1.0, rotation = 0.0, opacity = 1.0)
val PlainLook = FilterSettings(preset = "none", brightness = 1.0, contrast = 1.0, saturation = 1.0)
val FirstKey = ChromaKey("#00b140", 0.35, 0.2, 0.5)
fun firstMask(shape: String) = ClipMask(shape, 0.5, 0.5, 0.7, 0.7, 0.1)

val Clip.end get() = start + duration
val Clip.isVideo get() = type == "video"
val Clip.isImage get() = type == "image"
val Clip.isAudio get() = type == "audio"
val Clip.isText get() = type == "text"
val Clip.isSticker get() = type == "sticker"
val Clip.isEffect get() = type == "effect"
/** a picture: video or still */
val Clip.isMedia get() = isVideo || isImage
/** sits somewhere in the frame and can be dragged there */
val Clip.isPlaced get() = !isAudio && !isEffect
val Clip.isCaption get() = isText && role == "caption"
/** has a file that runs: speed, trim, sound */
val Clip.runs get() = isVideo || isAudio

val Clip.place get() = transform ?: PlainPlace
/** a filter without its first fields would decode to black */
val Clip.look: FilterSettings get() = filter?.takeIf { it.brightness != 0.0 || it.contrast != 0.0 } ?: PlainLook
val Clip.rate get() = speed?.takeIf { it > 0 } ?: 1.0
val Clip.gain get() = volume ?: 1.0
val Clip.from get() = trimStart ?: 0.0
val Clip.covers get() = fit != "contain"
val Clip.stickerSize get() = size ?: 160.0
val Clip.strength get() = intensity ?: 0.8

/** seconds in the source file for a moment of the timeline */
fun Clip.sourceTime(t: Double) = from + (t - start) * rate
/** a moment of the timeline as seconds from the clip's start, held inside the clip */
fun Clip.inner(t: Double) = (t - start).coerceIn(0.0, duration.coerceAtLeast(0.0))

val MediaAsset.isVideo get() = kind == "video"
val MediaAsset.isImage get() = kind == "image"
val MediaAsset.isAudio get() = kind == "audio"
/** an empty slot of a template */
val MediaAsset.isCard get() = source == "placeholder"

/** the end of the last clip, sound included */
val Project.length get() = clips.maxOfOrNull { it.end } ?: 0.0
val Project.main: TimelineTrack get() = tracks.firstOrNull { it.kind == "video" } ?: tracks.firstOrNull() ?: TimelineTrack(id = "", kind = "video")
val Project.rate get() = if (fps > 0) fps else 30.0
fun Project.clip(id: String?) = clips.firstOrNull { it.id == id }
/** is every one of [files] still part of it? */
fun Project.hasAll(files: List<MediaAsset>) = files.all { asset(it.id) != null }
fun Project.asset(id: String?) = if (id == null) null else assets.firstOrNull { it.id == id }
fun Project.track(id: String) = tracks.firstOrNull { it.id == id }
/** the videos on screen at [t] */
fun Project.videosAt(t: Double): Set<String> = clips.filter { it.isVideo && it.start <= t && t < it.end }.mapTo(HashSet()) { it.id }
fun Project.clipsOn(track: String) = clips.filter { it.trackId == track }.sortedBy { it.start }
fun Project.isLocked(c: Clip) = track(c.trackId)?.locked == true
fun Project.onMain(c: Clip) = c.trackId == main.id

/** slots of a template still waiting for footage */
val Project.cards: List<MediaAsset> get() {
    val used = clips.mapNotNullTo(HashSet()) { it.assetId }
    return assets.filter { it.isCard && it.id in used }.sortedBy { it.slot?.index ?: 0.0 }
}

/** the frame at 1080p */
fun frameOf(shape: String): Pair<Int, Int> = when (shape) {
    "3:4" -> 1080 to 1440
    "1:1" -> 1080 to 1080
    "4:5" -> 1080 to 1350
    "16:9" -> 1920 to 1080
    else -> 1080 to 1920
}

/** 720 counts on the shorter side: two thirds, each side even */
fun sizeOf(shape: String, height: Int): Pair<Int, Int> {
    val (w, h) = frameOf(shape)
    if (height >= 1080) return w to h
    fun even(v: Double) = (Math.round(v / 2) * 2).toInt()
    val k = height / 1080.0
    return even(w * k) to even(h * k)
}

/** the shape nearest to a picture's own, compared as ratios */
fun shapeNear(w: Double, h: Double): String {
    if (w <= 0 || h <= 0) return "9:16"
    val r = Math.log(w / h)
    return listOf("9:16", "3:4", "1:1", "4:5", "16:9").minBy { val (a, b) = frameOf(it); Math.abs(Math.log(a.toDouble() / b) - r) }
}
