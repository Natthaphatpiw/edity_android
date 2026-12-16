package com.edity.app.editor.draw

import android.graphics.Paint
import android.graphics.Typeface
import android.icu.text.BreakIterator
import android.icu.util.ULocale
import android.text.TextPaint
import android.util.LruCache
import com.edity.app.R
import com.edity.app.core.Core
import com.edity.app.editor.engine.TextRuler
import java.util.concurrent.ConcurrentHashMap

/** The eight typefaces a video can use, with the weights that exist. A weight that is missing is replaced the way a browser does it (EDITOR_FORMAT 3.2) */
internal object VideoFonts : TextRuler {
    /** [up] and [down]: the font's own ascent and descent (its OS/2 table), which place "middle" the way a browser does */
    private class Family(val files: Map<Int, Int>, up: Double, down: Double) { val drop = (up - down) / (up + down) / 2 }

    private val noto = Family(mapOf(400 to R.font.notosansthai_regular, 500 to R.font.notosansthai_medium, 600 to R.font.notosansthai_semibold, 700 to R.font.notosansthai_bold, 800 to R.font.notosansthai_extrabold), 1061.0, 450.0)
    private val families = mapOf(
        "noto-sans-thai" to noto,
        "kanit" to Family(mapOf(400 to R.font.kanit_regular, 500 to R.font.kanit_medium, 600 to R.font.kanit_semibold, 700 to R.font.kanit_bold, 800 to R.font.kanit_extrabold), 1100.0, 395.0),
        "prompt" to Family(mapOf(400 to R.font.prompt_regular, 500 to R.font.prompt_medium, 600 to R.font.prompt_semibold, 700 to R.font.prompt_bold, 800 to R.font.prompt_extrabold), 750.0, 250.0),
        "mitr" to Family(mapOf(400 to R.font.mitr_regular, 600 to R.font.mitr_semibold), 750.0, 250.0),
        "itim" to Family(mapOf(400 to R.font.itim_regular), 750.0, 250.0),
        "sriracha" to Family(mapOf(400 to R.font.sriracha_regular), 750.0, 250.0),
        "chakra-petch" to Family(mapOf(400 to R.font.chakrapetch_regular, 600 to R.font.chakrapetch_semibold, 700 to R.font.chakrapetch_bold), 992.0, 308.0),
        "pridi" to Family(mapOf(400 to R.font.pridi_regular, 500 to R.font.pridi_medium, 600 to R.font.pridi_semibold, 700 to R.font.pridi_bold), 750.0, 250.0),
    )
    private val faces = ConcurrentHashMap<Int, Typeface>()

    fun weights(font: String) = (families[font] ?: noto).files.keys.toList()
    /** how far the baseline lies under the middle of a line, per px of letter size */
    fun drop(font: String) = (families[font] ?: noto).drop

    /** CSS font matching */
    fun closest(wanted: Int, have: Collection<Int>): Int {
        if (wanted in have) return wanted
        val up = have.filter { it > wanted }.sorted()
        val down = have.filter { it < wanted }.sortedDescending()
        if (wanted in 400..500) return up.firstOrNull { it <= 500 } ?: down.firstOrNull() ?: up.firstOrNull() ?: 400
        return (if (wanted < 400) down.firstOrNull() ?: up.firstOrNull() else up.firstOrNull() ?: down.firstOrNull()) ?: 400
    }

    fun face(font: String, weight: Int): Typeface {
        val files = (families[font] ?: noto).files
        val id = files.getValue(closest(weight, files.keys))
        return faces.getOrPut(id) { Core.context.resources.getFont(id) }
    }

    fun paint(font: String, weight: Int, size: Double, italic: Boolean = false) = TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG or Paint.LINEAR_TEXT_FLAG).apply {
        typeface = face(font, weight)
        textSize = size.toFloat()
        hinting = Paint.HINTING_OFF
        // no bold file: a browser thickens the letters
        isFakeBoldText = weight >= 600 && closest(weight, weights(font)) < 600
        if (italic) textSkewX = -0.25f
    }

    private val paints = object : ThreadLocal<HashMap<Pair<String, Int>, TextPaint>>() { override fun initialValue() = HashMap<Pair<String, Int>, TextPaint>() }

    override fun width(text: String, font: String, weight: Int, size: Double): Double {
        val p = paints.get()!!.getOrPut(font to weight) { paint(font, weight, 200.0) }
        return p.measureText(text) * size / 200
    }

    private val cut = LruCache<String, List<String>>(400)

    override fun words(text: String): List<String> = cut["w$text"] ?: pieces(BreakIterator.getWordInstance(ULocale("th")), text).also { cut.put("w$text", it) }
    override fun letters(text: String): List<String> = cut["l$text"] ?: pieces(BreakIterator.getCharacterInstance(ULocale("th")), text).also { cut.put("l$text", it) }

    private fun pieces(b: BreakIterator, text: String): List<String> {
        b.setText(text)
        val out = ArrayList<String>()
        var from = b.first()
        while (true) {
            val to = b.next()
            if (to == BreakIterator.DONE) return out
            out += text.substring(from, to)
            from = to
        }
    }
}
