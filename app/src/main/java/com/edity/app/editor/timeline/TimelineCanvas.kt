package com.edity.app.editor.timeline

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.edity.app.core.generated.Clip
import com.edity.app.design.DuoIcon
import com.edity.app.design.Palette
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.design.tabular
import com.edity.app.editor.engine.Keys
import com.edity.app.editor.engine.TimeScale
import com.edity.app.editor.engine.asset
import com.edity.app.editor.engine.clipsOn
import com.edity.app.editor.engine.end
import com.edity.app.editor.engine.from
import com.edity.app.editor.engine.isAudio
import com.edity.app.editor.engine.isCaption
import com.edity.app.editor.engine.isImage
import com.edity.app.editor.engine.isMedia
import com.edity.app.editor.engine.isSticker
import com.edity.app.editor.engine.isText
import com.edity.app.editor.engine.isVideo
import com.edity.app.editor.engine.rate
import com.edity.app.editor.engine.runs
import com.edity.app.editor.room.EditorModel
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

internal const val GRIP = 16f

/** Draws the rows around the playhead. Everything is placed relative to the playhead, so a tick of a microsecond is as sharp as one of two minutes */
@Composable
internal fun TimelineCanvas(model: EditorModel, state: TimelineState, modifier: Modifier = Modifier) {
    // small, fixed writing: it belongs to the drawing and its rows do not grow with the phone's text size
    val density = Density(LocalDensity.current.density)
    val measurer = rememberTextMeasurer(cacheSize = 160)
    val ink = remember(density) { TimelineInk(density, measurer) }
    Canvas(modifier) {
        model.film.news
        with(ink) { draw(model, state) }
    }
}

private class TimelineInk(private val fixed: Density, private val measurer: TextMeasurer) {
    private val art = DuoArt()
    private val dp = fixed.density
    private val path = Path()
    private lateinit var model: EditorModel
    private lateinit var state: TimelineState
    private lateinit var plan: TimelinePlan
    private var now = 0.0
    private var pps = 1.0
    private val small = Type.Xs.tabular
    private val bold = Type.Xs.medium.tabular

    private fun write(text: String, style: TextStyle, most: Float = Float.POSITIVE_INFINITY): TextLayoutResult = measurer.measure(
        text, style, overflow = TextOverflow.Clip, softWrap = false, maxLines = 1, density = fixed,
        constraints = if (most.isInfinite()) Constraints() else Constraints(maxWidth = max(1, most.toInt())),
    )

    private fun DrawScope.x(t: Double) = (size.width / 2 + (t - now) * pps).toFloat()
    private fun DrawScope.inside(t: Double, slack: Float = 20 * dp): Boolean { val at = size.width / 2 + (t - now) * pps; return at > -slack && at < size.width + slack }

    fun DrawScope.draw(m: EditorModel, s: TimelineState) {
        model = m
        state = s
        now = m.time
        pps = m.pps * dp
        plan = TimelinePlan(m.project, dp)
        val p = m.project
        val picked = m.selection.toSet()
        clipRect(top = plan.ruler) {
            translate(top = plan.ruler - s.lift) {
                plan.rows.forEach { lane(it) }
                for (r in plan.rows) {
                    for (c in p.clips) if (c.trackId == r.id && c.id !in picked) clip(c, r, false)
                    if (r.isMain) joints(r)
                }
                for (c in p.clips) if (c.id in picked) plan.row(c.trackId)?.let { clip(c, it, true) }
            }
            s.guide?.let { if (inside(it)) drawRect(Palette.SkyDeep, Offset(x(it) - 0.75f * dp, plan.ruler), Size(1.5f * dp, size.height)) }
        }
        ruler()
    }

    private fun DrawScope.box(colour: Color, r: Rect, radius: Float, style: androidx.compose.ui.graphics.drawscope.DrawStyle = androidx.compose.ui.graphics.drawscope.Fill) =
        drawRoundRect(colour, r.topLeft, r.size, CornerRadius(radius), style)

    private fun DrawScope.icon(d: DuoIcon, at: Offset, size: Float, onInk: Boolean) = with(art) { draw(d, at, size * dp, onInk) }

    // ---- the ruler

    private fun DrawScope.ruler() {
        val tick = TimeScale.tick(model.pps)
        val unit = tick.step / tick.minor
        val first = max(0.0, floor((now - size.width / 2 / pps) / unit)).toLong()
        val last = ceil((now + size.width / 2 / pps) / unit).toLong()
        if (last < first || last - first > 2000) return
        for (i in first..last) {
            val at = x(i * unit)
            if (i % tick.minor == 0L) {
                drawRect(Palette.N400, Offset(at - dp / 2, 22 * dp), Size(dp, 8 * dp))
                val w = write(TimeScale.clock(i * unit, tick.decimals), small)
                drawText(w, Palette.Muted, Offset(at - w.size.width / 2f, 11 * dp - w.size.height / 2f))
            } else drawRect(Palette.N300, Offset(at - dp / 2, 26 * dp), Size(dp, 4 * dp))
        }
        for (m in model.project.markers.orEmpty()) if (inside(m.t)) {
            val at = x(m.t)
            path.rewind()
            path.moveTo(at, 30 * dp); path.lineTo(at, 13 * dp); path.lineTo(at + 12 * dp, 18 * dp); path.lineTo(at, 23 * dp)
            drawPath(path, Palette.SkyDeep)
            drawLine(Palette.SkyDeep, Offset(at, 13 * dp), Offset(at, 30 * dp), 1.5f * dp, StrokeCap.Round)
        }
    }

    // ---- rows

    private fun DrawScope.lane(r: TimelinePlan.Row) {
        val from = max(-20 * dp, x(0.0))
        if (from < size.width) box(if (r.track.locked) Palette.N200 else if (r.isMain) Palette.N100 else Palette.N50, Rect(from, r.y, size.width + 20 * dp, r.y + r.height), 12 * dp)
        if (r.isEmpty) {
            val w = write(if (r.isMain) "กด + เพื่อเพิ่มคลิป" else "แถวว่าง", small)
            drawText(w, Palette.Muted, Offset(max(from, plan.heads) + (if (r.isMain) 64 else 12) * dp, r.y + (r.height - w.size.height) / 2))
        }
        if (!r.isMain) return
        val at = x(model.project.clipsOn(r.id).lastOrNull()?.end ?: 0.0)
        if (at >= size.width) return
        val b = Rect(Offset(at + 8 * dp, r.y + (r.height - 44 * dp) / 2), Size(44 * dp, 44 * dp))
        box(Palette.Ink, b, 14 * dp)
        val s = 7 * dp
        drawLine(Color.White, b.center - Offset(s, 0f), b.center + Offset(s, 0f), 2.2f * dp, StrokeCap.Round)
        drawLine(Color.White, b.center - Offset(0f, s), b.center + Offset(0f, s), 2.2f * dp, StrokeCap.Round)
    }

    /** the little squares between two clips of the main row: what happens at the cut */
    private fun DrawScope.joints(r: TimelinePlan.Row) = model.project.clipsOn(r.id).zipWithNext { a, b ->
        if (!jointShows(a, b, model.pps) || !inside(b.start)) return@zipWithNext
        val on = (b.transition?.type ?: "none") != "none"
        val c = Offset(x(b.start), r.y + r.height / 2)
        box(Palette.Ink.copy(alpha = 0.25f), Rect(c, 12.5f * dp), 8 * dp)
        box(if (on) Palette.Ink else Color.White, Rect(c, 11 * dp), 7 * dp)
        icon(DuoIcon.Transition, c, 14f, on)
    }

    // ---- clips

    private fun ground(c: Clip) = when {
        c.isVideo -> Palette.N800
        c.isImage -> Palette.N700
        c.isCaption -> Palette.TrackCaption
        c.isText -> Palette.TrackText
        c.isAudio -> Palette.TrackSound
        c.isSticker -> Palette.TrackSticker
        else -> Palette.TrackEffect
    }

    private fun DrawScope.clip(c: Clip, r: TimelinePlan.Row, picked: Boolean) {
        val mid = size.width / 2.0
        val left = mid + (c.start - now) * pps
        val right = max(left + 4 * dp, mid + (c.end - now) * pps)
        if (right < -40 * dp || left > size.width + 40 * dp) return
        // a clip can be billions of points long: only what shows is drawn
        val b = Rect(max(left, -30.0 * dp).toFloat(), r.y, min(right, size.width + 30.0 * dp).toFloat(), r.y + r.height)
        val radius = min(10 * dp, b.width / 2)
        val faint = if (r.track.hidden || r.track.locked) 0.5f else 1f
        if (state.held == c.id) box(Palette.Ink.copy(alpha = 0.18f), b.inflate(3 * dp).translate(0f, 3 * dp), radius + 3 * dp)
        box(ground(c), b, radius)
        val shape = Path().apply { addRoundRect(RoundRect(b, CornerRadius(radius))) }
        clipPath(shape) {
            if (c.isMedia) frames(c, left, b)
            if (c.runs) wave(c, left, b)
            label(c, left, right, b, r, picked)
        }
        if (faint < 1) box(Color.White.copy(alpha = 1 - faint), b, radius)
        if (picked) frame(c, left, right, b, r.track.locked)
        keys(c, b, picked)
    }

    private fun DrawScope.frames(c: Clip, left: Double, b: Rect) {
        val a = model.project.asset(c.assetId) ?: return
        val wide = ((a.width ?: 9.0) / (a.height ?: 16.0)).takeIf { it.isFinite() && it > 0 } ?: 0.5625
        val w = (b.height * wide).coerceIn(24.0 * dp, b.height * 2.0)
        val one = if (a.isImage) model.film.still(a) ?: return else null
        var k = floor((b.left - left) / w)
        while (left + k * w < b.right) {
            val span = w / pps * c.rate
            (one ?: model.film.frame(a, c.from + (k + 0.5) * span, span))?.let { tile(it, (left + k * w).toFloat(), b.top, w.toFloat() + 0.5f, b.height) }
            k++
        }
    }

    /** fills the tile, cut to it */
    private fun DrawScope.tile(i: ImageBitmap, x: Float, y: Float, w: Float, h: Float) {
        val s = max(w / i.width, h / i.height)
        val sw = min(i.width, (w / s).toInt())
        val sh = min(i.height, (h / s).toInt())
        drawImage(i, IntOffset((i.width - sw) / 2, (i.height - sh) / 2), IntSize(sw, sh), IntOffset(x.toInt(), y.toInt()), IntSize(ceil(w).toInt() + 1, ceil(h).toInt()), filterQuality = FilterQuality.Low)
    }

    private fun DrawScope.wave(c: Clip, left: Double, b: Rect) {
        val peaks = model.sounds[c.assetId]?.peaks ?: return
        if (peaks.isEmpty()) return
        val gap = 3.0 * dp
        val over = c.isVideo
        val high = b.height * if (over) 0.34f else 0.8f
        val per = gap / pps * c.rate * 50
        val loops = c.isAudio && c.loop == true
        val colour = if (c.muted == true) { if (over) Color.White.copy(alpha = 0.25f) else Palette.N400 } else if (over) Color.White.copy(alpha = 0.8f) else Palette.SkyDeep.copy(alpha = 0.45f)
        path.rewind()
        var i = floor((max(b.left, 0f) - left) / gap)
        while (true) {
            val at = left + i * gap
            if (at > min(b.right, size.width + 3 * dp)) break
            var n = (c.from + (at - left) / pps * c.rate) * 50
            if (loops) n %= peaks.size
            val from = n.toInt()
            val to = min(peaks.size, max(from + 1, ceil(n + per).toInt()))
            if (from in 0 until to) {
                var top = 0
                for (k in from until to) top = max(top, peaks[k].toInt() and 255)
                val h = max(1.5f * dp, sqrt(top / 255f) * high)
                val y = if (over) b.bottom - h else b.center.y - h / 2
                path.addRect(Rect(at.toFloat(), y, at.toFloat() + 1.8f * dp, y + h))
            }
            i++
        }
        drawPath(path, colour)
    }

    private fun DrawScope.label(c: Clip, left: Double, right: Double, b: Rect, r: TimelinePlan.Row, picked: Boolean) {
        if (right - left < 26 * dp) return
        // the name stays beside the row's button while the clip runs under it
        val at = min(max(left, plan.heads.toDouble()) + 8 * dp, right - 24 * dp).toFloat()
        val dark = c.isMedia
        val time = if (picked && right - left >= 72 * dp) write(seconds(c.duration), bold) else null
        val end = min(right, size.width.toDouble()).toFloat() - 8 * dp
        val room = if (time != null) end - time.size.width - 14 * dp - at - 20 * dp else (min(right, size.width + 400.0 * dp) - at - 30 * dp).toFloat()
        val words = if (room > 12 * dp) write(c.title(model.project).replace('\n', ' ').take(80), bold, room) else null
        val w = words?.size?.width?.toFloat() ?: 0f
        val mid = if (dark) b.top + 13 * dp else b.center.y
        if (dark) box(Palette.Ink.copy(alpha = 0.7f), Rect(at - 4 * dp, b.top + 3 * dp, at + 20 * dp + if (w > 0) w + 4 * dp else 0f, b.top + 23 * dp), 6 * dp)
        if (r.track.locked) lock(Offset(at + 8 * dp, mid), if (dark) Color.White else Palette.Ink) else icon(c.duo, Offset(at + 8 * dp, mid), 16f, dark)
        if (words != null) drawText(words, if (dark) Color.White else Palette.Ink, Offset(at + 20 * dp, mid - words.size.height / 2f))
        if (time != null) {
            box(Palette.Ink, Rect(end - time.size.width - 8 * dp, mid - 10 * dp, end, mid + 10 * dp), 6 * dp)
            drawText(time, Color.White, Offset(end - time.size.width - 4 * dp, mid - time.size.height / 2f))
        }
        if (c.aiNote != null) drawCircle(if (dark) Palette.Sky else Palette.SkyDeep, 3 * dp, Offset(min(at + 27 * dp + w, right.toFloat() - 6 * dp), mid))
    }

    private fun DrawScope.lock(at: Offset, colour: Color) {
        box(colour, Rect(at.x - 5 * dp, at.y - 1 * dp, at.x + 5 * dp, at.y + 6 * dp), 2 * dp)
        drawArc(colour, 180f, 180f, false, Offset(at.x - 3 * dp, at.y - 6 * dp), Size(6 * dp, 9 * dp), style = Stroke(1.6f * dp))
    }

    /** the line around the picked clip and the two grips that pull its ends */
    private fun DrawScope.frame(c: Clip, left: Double, right: Double, b: Rect, locked: Boolean) {
        box(Palette.Lime, b.deflate(dp), 9 * dp, Stroke(2.5f * dp))
        if (!locked && !model.choosing && model.selection.size == 1) {
            val w = GRIP * dp
            for (isLeft in listOf(true, false)) {
                val at = (if (isLeft) left - w else right).toFloat()
                if (at < -w || at > size.width) continue
                val g = if (isLeft) Rect(at, b.top, at + w + 2 * dp, b.bottom) else Rect(at - 2 * dp, b.top, at + w, b.bottom)
                val round = CornerRadius(10 * dp)
                path.rewind()
                path.addRoundRect(RoundRect(g, if (isLeft) round else CornerRadius.Zero, if (isLeft) CornerRadius.Zero else round, if (isLeft) CornerRadius.Zero else round, if (isLeft) round else CornerRadius.Zero))
                drawPath(path, Palette.Lime)
                box(Palette.Ink.copy(alpha = 0.7f), Rect(g.center.x - 1.25f * dp, b.center.y - 8 * dp, g.center.x + 1.25f * dp, b.center.y + 8 * dp), 1.25f * dp)
            }
        }
    }

    private fun DrawScope.keys(c: Clip, b: Rect, picked: Boolean) {
        if (c.keys.isNullOrEmpty()) return
        val lt = now - c.start
        val r = (if (picked) 6.5f else 4.5f) * dp
        for (t in Keys.times(c)) {
            if (!inside(c.start + t)) continue
            val on = picked && abs(t - lt) < Keys.NEAR
            val at = Offset(x(c.start + t), b.bottom - r - 3 * dp)
            path.rewind()
            path.moveTo(at.x, at.y - r); path.lineTo(at.x + r, at.y); path.lineTo(at.x, at.y + r); path.lineTo(at.x - r, at.y); path.close()
            drawPath(path, if (on) Palette.SkyDeep else Color.White)
            drawPath(path, if (on) Color.White else Palette.Ink, style = Stroke(1.5f * dp))
        }
    }
}

/** there is room for the little square between two clips that touch */
internal fun jointShows(a: Clip, b: Clip, pps: Double) = a.duration * pps > 44 && b.duration * pps > 44 && b.start - a.end < 0.01
