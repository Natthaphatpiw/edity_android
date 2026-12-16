package com.edity.app.editor.draw

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import com.edity.app.editor.engine.Ink
import com.edity.app.editor.engine.Tear
import com.edity.app.editor.engine.isVideo
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

// กรอบภาพ: the plate, its shadow and the picture inside (EDITOR_FORMAT 2.8). Sizes are px at 1080 measured in the clip's own space ([u]), so a border
// keeps its width on screen whatever the clip's scale. The shadow's blur and drop are output px on purpose: the website's canvas does not scale them.

internal fun FrameRenderer.framed(s: FrameRenderer.Shot, frame: String, u: Double): List<FrameRenderer.Step> {
    val r = s.rect
    val m = min(r.w, r.h)
    return when (frame) {
        "rounded" -> plate(s, min(m * 0.08, 36 * u), max(2.0, 5 * u), Ink(1f, 1f, 1f, 0.96f), u)
        "outline" -> if (s.clip.isVideo) plate(s, min(m * 0.05, 22 * u), max(3.0, 9 * u), Ink.White, u) else cutOut(s, max(3.0, 9 * u), u)
        "shadow" -> listOf(shadow(s, u, r) { p, at -> p.quad(GlKit.Pipe.Picture, r, at, shape = Shape(Edge.Rect(r)), picture = s.numbers, tex = s.tex) }, picture(s, Edge.Rect(r)))
        "circle" -> {
            val disc = m / 2 + max(3.0, 8 * u)
            val box = Box.around(disc * 2, disc * 2)
            solid(s, box, Edge.Circle(box, disc), Ink.White, u) + picture(s, Edge.Circle(r, m / 2))
        }
        "polaroid" -> {
            val p = m * 0.06
            val box = Box(r.x - p, r.y - p, r.w + p * 2, r.h + p * 4.2)
            solid(s, box, Edge.Rect(box), Ink.of("#fbfbf8")!!, u) + picture(s, Edge.Rect(r))
        }
        "torn" -> {
            val p = m * 0.05
            val amp = max(2.0, m * 0.012)
            val outer = torn(r.grown(p), amp, s.clip.id)
            solid(s, outer.box, outer, Ink.of("#f7f4ee")!!, u) + picture(s, torn(r, amp * 0.7, s.clip.id + "i"))
        }
        else -> listOf(picture(s, Edge.Rect(r)))
    }
}

private fun FrameRenderer.plate(s: FrameRenderer.Shot, radius: Double, border: Double, colour: Ink, u: Double): List<FrameRenderer.Step> {
    val box = s.rect.grown(border)
    return solid(s, box, Edge.Round(box, radius + border), colour, u) + picture(s, Edge.Round(s.rect, radius))
}

/** a plate of one colour over its own shadow */
private fun FrameRenderer.solid(s: FrameRenderer.Shot, box: Box, edge: Edge, colour: Ink, u: Double): List<FrameRenderer.Step> = listOf(
    shadow(s, u, box) { p, at -> p.quad(GlKit.Pipe.Solid, box, at, shape = Shape(edge, colour = Ink(0f, 0f, 0f, colour.a))) },
    FrameRenderer.Step { p, a -> p.quad(GlKit.Pipe.Solid, box, s.m, shape = Shape(edge, s.reveal, a, colour)) },
)

/** rgba(0,0,0,.32), blur 22, 9 down, straight down whatever the turn */
private fun FrameRenderer.shadow(s: FrameRenderer.Shot, u: Double, around: Box, paint: (Painter, Affine) -> Unit): FrameRenderer.Step {
    val l = blurred(11 * u, s.m.box(around)) { paint(it, s.m) } ?: return FrameRenderer.Step { _, _ -> }
    return FrameRenderer.Step(l.sheet) { p, a -> p.quad(GlKit.Pipe.Layer, l.box.moved(0.0, 9 * u), clip = s.m, shape = Shape(reveal = s.reveal, alpha = a, colour = Ink(0f, 0f, 0f, 0.32f), fill = true), tex = l.sheet, soft = false) }
}

/** The picture with a white border that follows its outline: stamped 24 times round a circle, then once on top */
private fun FrameRenderer.cutOut(s: FrameRenderer.Shot, border: Double, u: Double): List<FrameRenderer.Step> {
    val r = s.rect
    val box = r.grown(ceil(border + 2))
    val q = listOf(0.25, 0.5, 1.0).firstOrNull { it >= s.m.across * 1.1 } ?: 1.0
    val full = min(1.0, 2048 / (max(box.w, box.h) * q)) * q
    val key = listOf("cut", s.source.stamp, s.clip.crop, s.clip.flipH, s.clip.flipV, r.w.roundToInt(), r.h.roundToInt(), border.roundToInt(), full, if (s.staged) PictureGrade.stamp(s.clip, t) else null)
    val plain = s.numbers.copy()
    if (!s.staged) { plain.basic = Vec(1f, 1f, 1f, 0f); plain.tone = Vec() }
    val made = drawn[key] ?: run {
        val sheet = kit.sheet(ceil(box.w * full).toInt(), ceil(box.h * full).toInt())
        val p = Painter(kit, sheet, full, -box.x, -box.y).clear()
        for (i in 0 until 24) {
            val a = i / 24.0 * 2 * PI
            p.quad(GlKit.Pipe.Picture, r.moved(cos(a) * border, sin(a) * border), shape = Shape(colour = Ink.White, fill = true), picture = plain, tex = s.tex, soft = false)
        }
        p.quad(GlKit.Pipe.Picture, r, picture = plain, tex = s.tex, soft = false)
        drawn.put(key, sheet, sheet.bytes)
    }
    // without the per-pixel tools the colours lie over the white border too, as on the website
    val numbers = PictureNumbers().also { if (!s.staged) it.basic = s.numbers.basic }
    return listOf(shadow(s, u, box) { p, at -> p.quad(GlKit.Pipe.Layer, box, at, tex = made) }, picture(s.with(box, numbers, made), Edge.None))
}

private fun FrameRenderer.torn(r: Box, amp: Double, seed: String): Edge.Cut {
    val box = r.grown(amp + 2)
    val key = listOf("torn", seed, (r.w * 4).roundToInt(), (r.h * 4).roundToInt(), (amp * 4).roundToInt())
    val mask = drawn[key] ?: run {
        val q = min(1.0, 1600 / max(box.w, box.h))
        val b = Bitmap.createBitmap(ceil(box.w * q).toInt(), ceil(box.h * q).toInt(), Bitmap.Config.ARGB_8888)
        val g = Canvas(b)
        g.scale(q.toFloat(), q.toFloat())
        g.translate(-box.x.toFloat(), -box.y.toFloat())
        val path = Path()
        val at = Tear.path(r.x, r.y, r.right, r.bottom, amp, seed)
        path.moveTo(at[0].toFloat(), at[1].toFloat())
        for (i in 2 until at.size step 2) path.lineTo(at[i].toFloat(), at[i + 1].toFloat())
        path.close()
        g.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = -1 })
        drawn.put(key, Gl.upload(b), b.byteCount).also { b.recycle() }
    }
    return Edge.Cut(box, mask)
}
