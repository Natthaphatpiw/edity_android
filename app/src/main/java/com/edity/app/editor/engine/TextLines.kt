package com.edity.app.editor.engine

import com.edity.app.core.generated.TextStyle
import java.text.Normalizer
import kotlin.math.max
import kotlin.math.min

/** what the layout has to ask the system: how wide a text is in a font, where words and letters end */
interface TextRuler {
    /** px at 1080, letter spacing not counted */
    fun width(text: String, font: String, weight: Int, size: Double): Double
    /** every piece of the text, spaces and marks included, cut where a Thai dictionary finds a word's edge */
    fun words(text: String): List<String>
    /** letters with their vowels and tone marks */
    fun letters(text: String): List<String>
}

/** A text clip laid out in px at 1080, before the clip's scale. The same numbers serve every output size (EDITOR_FORMAT 3.3) */
class TextLines(text: String, val style: TextStyle, highlights: List<String>, frame: Double, ruler: TextRuler, tracking: Double = 0.0) {
    /** a stretch of one colour */
    class Run(val text: String, val lit: Boolean, val x: Double, val width: Double)

    /** [y] the middle of the line from the middle of the block, [x] its left edge */
    class Line(val text: String, val size: Double, val weight: Int, val scale: Double, val height: Double, val width: Double, val runs: List<Run>) {
        var x = 0.0; internal set
        var y = 0.0; internal set
    }

    val spacing = style.letterSpacing + tracking
    val lines: List<Line>
    val width: Double
    val height: Double
    val pad = if (Ink.of(style.background) != null) style.backgroundPadding else 0.0
    /** degrees; 0 = straight. Only one line can bend */
    val arc: Double

    init {
        val second = style.secondLineScale?.takeIf { it > 0 && it < 1 } ?: 1.0
        val third = style.thirdLineScale?.takeIf { it > 0 && it < 1 } ?: second
        val limit = style.maxWidth * frame
        val found = highlights.filter { it.isNotEmpty() }.sortedByDescending { it.length }
        fun wide(s: String, w: Int, size: Double) = if (s.isEmpty()) 0.0 else ruler.width(s, style.font, w, size) + if (spacing == 0.0) 0.0 else spacing * ruler.letters(s).size

        lines = Normalizer.normalize(text, Normalizer.Form.NFC).split('\n').flatMapIndexed { i, para ->
            val scale = if (i == 0) 1.0 else if (i == 1) second else third
            val size = style.size * scale
            val weight = (if (i == 0 || scale == 1.0) style.weight else max(400.0, style.weight - 200)).toInt()
            wrap(para, ruler) { wide(it, weight, size) <= limit }.map { row ->
                var x = 0.0
                val runs = lit(row, found).map { (s, on) -> Run(s, on, x, wide(s, weight, size)).also { x += it.width } }
                Line(row, size, weight, scale, size * style.lineHeight, if (runs.size == 1) runs[0].width else x, runs)
            }
        }
        width = lines.maxOf { it.width }.coerceAtLeast(1.0)
        height = lines.sumOf { it.height }
        var y = -height / 2
        for (l in lines) {
            l.y = y + l.height / 2
            y += l.height
            l.x = when (style.align) { "left" -> -width / 2; "right" -> width / 2 - l.width; else -> -l.width / 2 }
        }
        arc = style.arc?.takeIf { lines.size == 1 && Math.abs(it) >= 3 }?.coerceIn(-300.0, 300.0) ?: 0.0
    }

    /** how far the middle of an arched line lies from its ends */
    val sag: Double get() {
        val r = Math.toRadians(Math.abs(arc))
        return if (arc == 0.0) 0.0 else width / r * (1 - Math.cos(r / 2))
    }

    /** the block as it is picked and framed */
    val boxWidth get() = width + pad * 2
    val boxHeight get() = height + pad + sag

    companion object {
        /** A word wider than the limit is not broken; it runs past it. An empty paragraph keeps its line */
        internal fun wrap(para: String, ruler: TextRuler, fits: (String) -> Boolean): List<String> {
            val out = ArrayList<String>()
            var line = ""
            for (w in ruler.words(para)) {
                if (line.isNotEmpty() && !fits(line + w)) { out += line.trimEnd(); line = w.trimStart() } else line += w
            }
            return out + line.trimEnd()
        }

        /** which parts are highlighted: from the left, the longest match wins */
        internal fun lit(text: String, found: List<String>): List<Pair<String, Boolean>> {
            if (found.isEmpty() || text.isEmpty()) return listOf(text to false)
            val out = ArrayList<Pair<String, Boolean>>()
            var plain = 0
            var i = 0
            while (i < text.length) {
                val hit = found.firstOrNull { text.startsWith(it, i) }
                if (hit == null) { i++; continue }
                if (i > plain) out += text.substring(plain, i) to false
                out += hit to true
                i += hit.length
                plain = i
            }
            if (plain < text.length) out += text.substring(plain) to false
            return out
        }

        /** Unit [i] of [n] on its way in at progress [p] (EDITOR_FORMAT 3.5) */
        fun unit(kind: UnitKind, i: Int, n: Int, p: Double): UnitState {
            val stagger = when (kind) { UnitKind.Letter -> 0.62; UnitKind.Word -> 0.55; UnitKind.Wave -> 0.52 }
            val from = if (n > 1) i / (n - 1.0) * stagger else 0.0
            val lp = clamp01((p - from) / max(0.08, 1 - stagger))
            if (lp <= 0.01) return UnitState(0.0, 0.0, 0.0)
            return if (kind == UnitKind.Wave) UnitState(0.72 + 0.28 * Ease.out(lp), min(1.0, 2.8 * lp), (1 - Ease.out(lp)) * 18 - Math.sin(Math.PI * lp) * 26)
            else UnitState(max(0.05, 0.25 + 0.75 * Ease.outBack(lp)), min(1.0, 2.6 * lp), 0.0)
        }
    }

    enum class UnitKind { Letter, Word, Wave }
    /** [dy] px at 1080 */
    class UnitState(val scale: Double, val alpha: Double, val dy: Double)
}
