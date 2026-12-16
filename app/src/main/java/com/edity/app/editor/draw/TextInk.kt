package com.edity.app.editor.draw

import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withSave
import com.edity.app.core.generated.Clip
import com.edity.app.editor.engine.Ink
import com.edity.app.editor.engine.Keys
import com.edity.app.editor.engine.Moves
import com.edity.app.editor.engine.TextLines
import com.edity.app.editor.engine.stickerSize
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.log2
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

// Letters as pictures: stroke, fill and shadow are drawn once at the size they appear, kept, and laid on the frame as quads (EDITOR_FORMAT 3.4, 3.5)

/** sizes a quarter of an octave apart, always at least as large as asked: a growing text does not need a new picture for every frame */
private fun stepped(v: Double) = 2.0.pow(ceil(log2(max(0.02, v)) * 4) / 4)

internal fun FrameRenderer.text(c: Clip) {
    val st = c.style ?: return
    val words = c.text ?: return
    val move = Moves.of(c, t, W, H)
    val place = Keys.place(c, t - c.start)
    val lines = lines(words, st, c.highlights.orEmpty(), Math.round(move.tracking * 4) / 4.0)
    val x = place.x * W + move.dx
    val y = place.y * H + move.dy
    val s = place.scale * move.scale
    val m = Affine().move(x, y).turn(place.rotation + move.rot).scale(s * move.scaleX * k, s * move.scaleY * k)
    boxes += LayerBox(c.id, x, y, lines.boxWidth * s * k, lines.boxHeight * s * k, place.rotation)
    val alpha = (place.opacity * move.alpha).coerceIn(0.0, 1.0)
    if (alpha <= 0 || abs(m.area) < 1e-9) return

    val w = lines.width + lines.pad * 2
    val h = lines.height + lines.pad * 2
    val reveal = if (move.wipe < 1) Box(-w / 2, -h / 2, w * move.wipe, h) else if (move.split < 1) Box(-w * move.split / 2, -h / 2, w * move.split, h) else null
    val still = if (Keys.has(c, "scale")) stepped(place.scale) else place.scale
    val pen = TextPen(this, lines, move, m, reveal, alpha, max(0.02, still) * k, if (Keys.has(c, "rotation")) 0.0 else place.rotation)
    val sigma = move.blur * k
    if (sigma > 0.3) {
        val reach = st.strokeWidth + (if (st.shadow) 30 else 0) + 40
        val l = blurred(sigma, m.box(Box.around(w, h).grown(reach, reach + lines.boxHeight))) { pen.draw(it) } ?: return
        sheet.quad(GlKit.Pipe.Layer, l.box, clip = m, shape = Shape(reveal = reveal), tex = l.sheet, soft = false)
        kit.give(l.sheet)
    } else pen.draw(sheet)
}

internal fun FrameRenderer.sticker(c: Clip) {
    val emoji = c.emoji?.ifEmpty { null } ?: return
    val move = Moves.of(c, t, W, H)
    val place = Keys.place(c, t - c.start)
    val size = c.stickerSize * k
    val x = place.x * W + move.dx
    val y = place.y * H + move.dy
    val s = place.scale * move.scale
    boxes += LayerBox(c.id, x, y, size * 1.2 * s, size * 1.2 * s, place.rotation)
    val alpha = (place.opacity * move.alpha).coerceIn(0.0, 1.0)
    if (alpha <= 0 || s < 0.001) return
    val (art, box) = emoji(emoji, size * stepped(place.scale))
    val m = Affine().move(x, y).turn(place.rotation + move.rot).scale(s * size)
    val paint = { p: Painter -> p.quad(GlKit.Pipe.Layer, box, m, shape = Shape(alpha = alpha), tex = art) }
    val sigma = move.blur * k
    if (sigma <= 0.3) return paint(sheet)
    val l = blurred(sigma, m.box(box), paint) ?: return
    sheet.quad(GlKit.Pipe.Layer, l.box, tex = l.sheet, soft = false)
    kit.give(l.sheet)
}

/** the phone's own emoji; the box is in shares of the letter size, around the middle of the line */
private fun FrameRenderer.emoji(text: String, px: Double): Pair<Sheet, Box> {
    val size = ceil(px.coerceIn(16.0, 1024.0))
    val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG or Paint.FILTER_BITMAP_FLAG).apply { textSize = size.toFloat() }
    val width = p.measureText(text)
    val w = ceil(width).toInt() + 8
    val h = ceil(size * 1.5).toInt()
    val box = Box(-w / 2.0 / size, -h / 2.0 / size, w / size, h / size)
    val key = listOf("emoji", text, size)
    return (drawn[key] ?: run {
        val b = createBitmap(w, h)
        val f = p.fontMetrics
        Canvas(b).drawText(text, (w - width) / 2, h / 2f - (f.ascent + f.descent) / 2, p)
        drawn.put(key, Gl.upload(b, levels = true), b.byteCount * 4 / 3).also { b.recycle() }
    }) to box
}

/** one letter with its marks: its place on its line, px at 1080 */
private class Letter(val text: String, val x: Double, val width: Double, val lit: Boolean, val from: Int) {
    val mid get() = x + width / 2
    val isEmoji = text.codePointAt(0).let { it >= 0x1F000 || it in 0x2600..0x27BF || it == 0x2B50 || it == 0x2B55 || text.contains('️') || text.contains('⃣') }
}

/**
 * One text at one moment. [scale]: px of the picture per px at 1080. [turn]: the degrees the clip rests at, since
 * shadows fall straight down in the frame, not along the text.
 */
private class TextPen(val r: FrameRenderer, val lines: TextLines, val move: Moves, val m: Affine, val reveal: Box?, val alpha: Double, val scale: Double, val turn: Double) {
    private enum class Part { All, Stroke, Fill, Mask }
    private class Unit(val line: Int, val from: Int, val to: Int)

    private val st = lines.style
    private val kind = if (move.wave < 1) TextLines.UnitKind.Wave else if (move.letterPop < 1) TextLines.UnitKind.Letter else if (move.wordPop < 1) TextLines.UnitKind.Word else null
    private val progress = when (kind) { TextLines.UnitKind.Wave -> move.wave; TextLines.UnitKind.Letter -> move.letterPop; TextLines.UnitKind.Word -> move.wordPop; null -> 1.0 }
    private val letters: List<List<Letter>> by lazy { lines.lines.map(::letters) }

    private fun letters(l: TextLines.Line): List<Letter> {
        val out = ArrayList<Letter>()
        val paint = VideoFonts.paint(st.font, l.weight, 200.0)
        for (run in l.runs) {
            var at = 0
            var n = 0
            for (g in VideoFonts.letters(run.text)) {
                val a = paint.getRunAdvance(run.text, 0, run.text.length, 0, run.text.length, false, at) * l.size / 200 + n * lines.spacing
                val b = paint.getRunAdvance(run.text, 0, run.text.length, 0, run.text.length, false, at + g.length) * l.size / 200 + (n + 1) * lines.spacing
                out += Letter(g, run.x + a, b - a, run.lit, at)
                at += g.length
                n++
            }
        }
        return out
    }

    fun draw(p: Painter) {
        Ink.of(st.background)?.let { back ->
            if (lines.arc == 0.0) for (l in lines.lines) if (l.text.isNotBlank()) {
                val box = Box(l.x - lines.pad, l.y - l.height / 2 - lines.pad * 0.35, l.width + lines.pad * 2, l.height + lines.pad * 0.7)
                p.quad(GlKit.Pipe.Solid, box, m, shape = Shape(Edge.Round(box, st.backgroundRadius), reveal, alpha, back))
            }
        }
        if (kind != null) units(p) else {
            val shown = if (move.reveal < 1) floor(letters.sumOf { it.size } * move.reveal).toInt() else null
            if (shown != 0) block(p, shown)
        }
        underline(p)
    }

    private fun lay(p: Painter, part: Part, unit: Unit?, shown: Int?, at: Affine, alpha: Double, dx: Double = 0.0, tint: Ink? = null) {
        val (art, box) = art(part, unit, shown) ?: return
        p.quad(GlKit.Pipe.Layer, box.moved(dx, 0.0), at, m, Shape(reveal = reveal, alpha = alpha, colour = tint, fill = tint != null), tex = art, soft = false)
    }

    private fun block(p: Painter, shown: Int?) {
        if (move.glitch > 0.05) {
            lay(p, Part.Mask, null, shown, m, alpha * 0.55, -move.glitch * 10, Ink.of("#00f0ff"))
            lay(p, Part.Mask, null, shown, m, alpha * 0.55, move.glitch * 10, Ink.of("#ff2a85"))
        }
        both(p, null, shown, m, alpha)
    }

    /** see-through letters show their stroke under the fill, so the two are laid apart */
    private fun both(p: Painter, unit: Unit?, shown: Int?, at: Affine, alpha: Double) {
        if (alpha < 0.999 && st.strokeWidth > 0) {
            lay(p, Part.Stroke, unit, shown, at, alpha)
            lay(p, Part.Fill, unit, shown, at, alpha)
        } else lay(p, Part.All, unit, shown, at, alpha)
    }

    /** letter by letter, word by word or in a wave */
    private fun units(p: Painter) {
        val units = ArrayList<Unit>()
        lines.lines.forEachIndexed { i, l ->
            if (kind != TextLines.UnitKind.Word) letters[i].indices.forEach { units += Unit(i, it, it + 1) } else {
                val ends = HashSet<Int>()
                var at = 0
                for (w in VideoFonts.words(l.text)) { at += w.length; ends += at }
                var from = 0
                var passed = 0
                val row = letters[i]
                for (j in row.indices) {
                    passed += row[j].text.length
                    if (passed in ends || j == row.lastIndex || row[j].lit != row[j + 1].lit) { units += Unit(i, from, j + 1); from = j + 1 }
                }
            }
        }
        for ((i, u) in units.withIndex()) {
            val state = TextLines.unit(kind!!, i, units.size, progress)
            if (state.alpha <= 0) continue
            val line = lines.lines[u.line]
            val row = letters[u.line]
            val mid = (row[u.from].x + row[u.to - 1].x + row[u.to - 1].width) / 2
            val at = if (lines.arc != 0.0) bend(line, mid).move(0.0, state.dy) else m.move(line.x + mid, line.y + state.dy)
            both(p, u, null, at.scale(state.scale), alpha * state.alpha)
        }
    }

    /** the place of a letter on the curve, its middle at 0 */
    private fun bend(l: TextLines.Line, mid: Double, from: Affine = m): Affine {
        val rad = Math.toRadians(abs(lines.arc))
        val radius = l.width / rad
        val phi = (mid - l.width / 2) / radius
        val sign = if (lines.arc > 0) 1 else -1
        return from.move(radius * sin(phi), l.y + sign * (radius * (1 - cos(phi)) - lines.sag / 2)).turn(Math.toDegrees(sign * phi))
    }

    private fun underline(p: Painter) {
        if (st.underline != true || lines.arc != 0.0) return
        val last = lines.lines.last()
        val colour = Ink.of(st.color) ?: return
        val grow = min(move.reveal, if (kind == null) 1.0 else min(1.0, progress * 1.15))
        if (grow <= 0.02) return
        val box = Box(last.x, lines.height / 2 - last.height / 2 + last.size * 0.62, last.width * grow, max(1.5, last.size * 0.05))
        if (st.strokeWidth > 0 && Ink.of(st.background) == null) Ink.of(st.strokeColor)?.let { edge ->
            val wide = box.grown(st.strokeWidth / 2)
            p.quad(GlKit.Pipe.Solid, wide, m, shape = Shape(Edge.Rect(wide), reveal, alpha, edge))
        }
        p.quad(GlKit.Pipe.Solid, box, m, shape = Shape(Edge.Rect(box), reveal, alpha, colour))
    }

    // ---- drawing the letters

    /** a picture of some of the letters, around the middle of the block, or of the unit itself when one is given */
    private fun art(part: Part, unit: Unit?, shown: Int?): Pair<Sheet, Box>? {
        val shade = st.shadow && part != Part.Mask
        // shadows keep their px in the frame, whatever the clip's scale
        val reach = st.strokeWidth + 4 + st.size * 0.45 + if (shade) 25 * r.k / scale else 0.0
        val plain = if (unit != null) {
            val row = letters[unit.line]
            val w = row[unit.to - 1].x + row[unit.to - 1].width - row[unit.from].x
            Box.around(w, lines.lines[unit.line].size * 1.8)
        } else Box.around(lines.boxWidth, lines.boxHeight).grown(0.0, if (lines.arc != 0.0) st.size / 2 else 0.0)
        val box = plain.grown(reach)
        val q = min(scale, 4000 / max(box.w, box.h))
        val w = ceil(box.w * q).toInt()
        val h = ceil(box.h * q).toInt()
        if (w <= 0 || h <= 0) return null
        val at = Box(box.x, box.y, w / q, h / q)
        val key = listOf("text", System.identityHashCode(lines), part, unit?.line, unit?.from, unit?.to, shown, (q * 4096).roundToInt(), if (shade) (turn * 8).roundToInt() else 0)
        drawn(key)?.let { return it to at }
        val b = createBitmap(w, h)
        val g = Canvas(b)
        g.scale(q.toFloat(), q.toFloat())
        g.translate(-box.x.toFloat(), -box.y.toFloat())
        write(g, part, unit, shown)
        return r.drawn.put(key, Gl.upload(b), b.byteCount).also { b.recycle() } to at
    }

    private fun drawn(key: Any) = r.drawn[key]

    private fun write(g: Canvas, part: Part, unit: Unit?, shown: Int?) {
        var left = shown ?: Int.MAX_VALUE
        lines.lines.forEachIndexed { i, l ->
            if (unit != null && unit.line != i) return@forEachIndexed
            val row = letters[i]
            var from = unit?.from ?: 0
            val to = min(unit?.to ?: row.size, if (shown == null) row.size else max(0, left))
            if (shown != null) left -= row.size
            // runs of one colour are finished one after another; a bent line letter by letter
            while (from < to) {
                var end = from + 1
                while (end < to && row[end].lit == row[from].lit && lines.arc == 0.0) end++
                g.withSave {
                    val origin = if (unit != null) -(row[unit.from].x + row[unit.to - 1].x + row[unit.to - 1].width) / 2 to 0.0
                    else if (lines.arc != 0.0) {
                        val a = bend(l, row[from].mid, Affine())
                        g.translate(a.tx.toFloat(), a.ty.toFloat())
                        g.rotate(Math.toDegrees(kotlin.math.atan2(a.b, a.a)).toFloat())
                        -row[from].mid to 0.0
                    } else l.x to l.y
                    run(g, l, row.subList(from, end), part, origin.first, origin.second + VideoFonts.drop(st.font) * l.size)
                }
                from = end
            }
        }
    }

    private fun run(g: Canvas, l: TextLines.Line, row: List<Letter>, part: Part, x: Double, y: Double) {
        val paint = VideoFonts.paint(st.font, l.weight, l.size, st.italic)
        val stroke = st.strokeWidth * l.scale
        val edge = Ink.of(st.strokeColor) ?: Ink.Black
        val ink = if (part == Part.Mask) Ink.White else Ink.of(if (row[0].lit) st.highlightColor else st.color) ?: Ink.White
        // whole words keep their kerning; spaced letters and emoji are set one by one
        val apart = lines.spacing != 0.0 || row.any { it.isEmoji }
        fun put(emoji: Boolean) {
            if (!apart) g.drawText(row.joinToString("") { it.text }, (x + row[0].x).toFloat(), y.toFloat(), paint)
            else for (c in row) if (emoji || !c.isEmoji) g.drawText(c.text, (x + c.x).toFloat(), y.toFloat(), paint)
        }
        /** straight down in the frame: turned back by the clip's own angle */
        fun shade(a: Double, sigma: Double) {
            if (!st.shadow || part == Part.Mask) return
            val unit = r.k / scale
            val rad = Math.toRadians(turn)
            g.withSave {
                g.translate((sin(rad) * 4 * unit).toFloat(), (cos(rad) * 4 * unit).toFloat())
                paint.colorFilter = PorterDuffColorFilter(Ink(0f, 0f, 0f, 1f).argb, PorterDuff.Mode.SRC_IN)
                paint.maskFilter = BlurMaskFilter(max(0.05, (sigma * unit - 0.5) / 0.57735).toFloat(), BlurMaskFilter.Blur.NORMAL)
                paint.color = Ink(0f, 0f, 0f, a.toFloat()).argb
                put(emoji = false)
                paint.colorFilter = null
                paint.maskFilter = null
            }
        }
        if (stroke > 0 && (part == Part.All || part == Part.Stroke)) {
            paint.style = Paint.Style.STROKE
            paint.strokeJoin = Paint.Join.ROUND
            paint.strokeWidth = (stroke * 2).toFloat()
            shade(0.48 * edge.a, 6.0)
            paint.color = edge.argb
            put(emoji = false)
        }
        if (part == Part.Stroke) return
        paint.style = Paint.Style.FILL
        if (stroke <= 0) shade(0.58 * ink.a, 7.0)
        paint.color = ink.argb
        put(emoji = true)
    }
}
