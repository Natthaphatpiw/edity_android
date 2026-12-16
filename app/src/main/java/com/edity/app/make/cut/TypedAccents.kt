package com.edity.app.make.cut

import java.text.Normalizer

/**
 * A Thai keyboard has no é: people type "senae'" for "senaé". Finds those spots, so one press can put the mark on its
 * letter. English contractions and quoted words are left alone. The same rules as the website's `lib/editor/accents.ts`.
 */
object TypedAccents {
    class Fix(val text: String, val pairs: List<Pair<String, String>>)

    private class Mark(val combining: Char, val takes: String)
    private val Acute = Mark('́', "aeiouyAEIOUY")
    private val Marks = mapOf('\'' to Acute, '’' to Acute, '`' to Mark('̀', "aeiouAEIOU"), '^' to Mark('̂', "aeiouAEIOU"), '~' to Mark('̃', "anoANO"))
    private val Contraction = Regex("""^(?:re|ll|d|ve|s|m|t)(?!\p{L})""", RegexOption.IGNORE_CASE)

    fun fix(text: String): Fix {
        val out = StringBuilder()
        val pairs = ArrayList<Pair<String, String>>()
        var i = 0
        while (i < text.length) {
            val c = text[i]
            val m = text.getOrNull(i + 1)?.let(Marks::get)
            val letter = if (m == null || c !in m.takes || m === Acute && Contraction.containsMatchIn(text.drop(i + 2)) || quoted(text, i)) null
            else Normalizer.normalize("$c${m.combining}", Normalizer.Form.NFC).takeIf { it.length == 1 }
            if (letter == null) { out.append(c); i++; continue }
            pairs += "$c${text[i + 1]}" to letter
            out.append(letter)
            i += 2
        }
        return Fix(out.toString(), pairs)
    }

    private fun quoted(text: String, at: Int): Boolean {
        var s = at
        while (s > 0 && text[s - 1].isLetter()) s--
        return s > 0 && text[s - 1] in "'‘`" && text.getOrNull(at + 2)?.isLetter() != true
    }

    /** "e' เป็น é", at most three */
    fun label(pairs: List<Pair<String, String>>): String {
        val parts = pairs.distinctBy { it.first }.map { "${it.first} เป็น ${it.second}" }
        return parts.take(3).joinToString(", ") + if (parts.size > 3) " และอื่น ๆ" else ""
    }
}
