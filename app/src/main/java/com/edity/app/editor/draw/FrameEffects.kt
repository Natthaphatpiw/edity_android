package com.edity.app.editor.draw

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import com.edity.app.core.generated.Clip
import com.edity.app.editor.engine.Ease
import com.edity.app.editor.engine.Ink
import com.edity.app.editor.engine.clamp01
import com.edity.app.editor.engine.strength
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.round
import kotlin.math.sin

// Effect rows change the finished frame under them, text included (EDITOR_FORMAT 2.11). The watermark lies over everything (6.4).

internal fun FrameRenderer.effect(c: Clip) {
    val p = clamp01((t - c.start) / max(0.01, c.duration))
    val i = c.strength
    when (c.effect) {
        "flash" -> sheet.fill(Ink.White, clamp01(i * (1 - p).pow(1.5)))
        "vignette" -> sheet.full(GlKit.Pipe.Edge, Vec(min(W, H) * 0.25, max(W, H) * 0.72, 0.85 * i, 0.0), Vec(W, H, 0.0, 0.0))
        "shake" -> {
            val amp = 0.025 * W * i
            redraw(Affine().move(Ease.noise(t * 31) * amp, Ease.noise(t * 37 + 3) * amp).about(W / 2, H / 2, 1.06))
        }
        "zoom-pulse" -> redraw(Affine().about(W / 2, H / 2, 1 + 0.15 * i * sin(PI * p)))
        "black-white" -> redraw(GlKit.Pipe.Grey, Vec(i, 0.0, 0.0, 0.0))
        "blur" -> softened(24 * i * k)?.let { l ->
            val next = kit.take(current.width, current.height)
            Painter(kit, next).clear(Ink.Black).quad(GlKit.Pipe.Layer, l.box, tex = l.sheet, soft = false)
            kit.give(l.sheet)
            swap(next)
        }
        "glow" -> softened(18 * k)?.let { l ->
            val layer = kit.take(current.width, current.height)
            Painter(kit, layer).clear().quad(GlKit.Pipe.Layer, l.box, tex = l.sheet, soft = false)
            kit.give(l.sheet)
            redraw(GlKit.Pipe.Blend, Vec(1.0, 0.55 * i, 1.1, 0.0), layer)
            kit.give(layer)
        }
    }
}

/** the frame itself, blurred, fading out at its edges */
private fun FrameRenderer.softened(sigma: Double): FrameRenderer.Layer? {
    if (sigma <= 0.05) return null
    val now = current
    return blurred(max(0.3, sigma), frame) { it.quad(GlKit.Pipe.Layer, frame, tex = now, soft = false) }
}

/** Rows of the same words, turned and drifting slowly, so no cut or crop takes them out */
internal fun FrameRenderer.watermark(words: String) {
    val size = max(14.0, round(min(W, H) * 0.04))
    val paint = VideoFonts.paint("noto-sans-thai", 700, size)
    val width = paint.measureText(words).toDouble()
    val edge = max(1.5, 0.09 * size)
    val box = Box(-edge, -size, ceil(width + edge * 2), ceil(size * 2))
    fun art(stroke: Boolean): Sheet {
        val key = listOf("mark", words, size, stroke)
        return drawn[key] ?: run {
            val b = Bitmap.createBitmap(box.w.toInt(), box.h.toInt(), Bitmap.Config.ARGB_8888)
            if (stroke) {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = edge.toFloat()
                paint.strokeJoin = Paint.Join.ROUND
                paint.color = Ink(0f, 0f, 0f, 0.6f).argb
            } else {
                paint.style = Paint.Style.FILL
                paint.color = -1
            }
            Canvas(b).drawText(words, -box.x.toFloat(), (-box.y + VideoFonts.drop("noto-sans-thai") * size).toFloat(), paint)
            drawn.put(key, Gl.upload(b), b.byteCount).also { b.recycle() }
        }
    }
    val arts = listOf(art(true), art(false))
    val stepX = width + 3.2 * size
    val stepY = 5.6 * size
    val far = hypot(W, H) / 2 + stepX
    val drift = (t * size * 0.7) % stepX
    val m = Affine().move(W / 2, H / 2).turn(Math.toDegrees(-0.42))
    var y = -ceil(far / stepY) * stepY
    var n = 0
    val pen = sheet
    while (y <= far) {
        var x = -ceil(far / stepX) * stepX - drift + if (n % 2 == 1) stepX / 2 else 0.0
        while (x <= far) {
            for (a in arts) pen.quad(GlKit.Pipe.Layer, box.moved(x, y), m, shape = Shape(alpha = 0.26), tex = a, soft = false)
            x += stepX
        }
        y += stepY
        n++
    }
}
