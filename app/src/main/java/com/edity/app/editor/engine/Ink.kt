package com.edity.app.editor.engine

import kotlin.math.roundToInt

/** a colour as the project writes it: `#rgb`, `#rrggbb`, `#rrggbbaa`, `rgb()`, `rgba()`. Parts are 0…1 */
data class Ink(val r: Float, val g: Float, val b: Float, val a: Float = 1f) {
    val argb get() = (part(a) shl 24) or (part(r) shl 16) or (part(g) shl 8) or part(b)
    fun faded(by: Double) = copy(a = (a * by).toFloat().coerceIn(0f, 1f))
    val hex get() = "#%02x%02x%02x".format(part(r), part(g), part(b))
    private fun part(v: Float) = (v * 255).roundToInt().coerceIn(0, 255)

    companion object {
        val Black = Ink(0f, 0f, 0f)
        val White = Ink(1f, 1f, 1f)

        /** null for null, "transparent" and anything that is not a colour */
        fun of(css: String?): Ink? {
            val s = css?.trim()?.lowercase() ?: return null
            if (s.startsWith("#")) {
                val h = s.drop(1).let { if (it.length == 3 || it.length == 4) it.map { c -> "$c$c" }.joinToString("") else it }
                val v = h.toLongOrNull(16) ?: return null
                fun at(shift: Int) = ((v shr shift) and 255) / 255f
                return when (h.length) {
                    6 -> Ink(at(16), at(8), at(0))
                    8 -> Ink(at(24), at(16), at(8), at(0))
                    else -> null
                }
            }
            if (s.startsWith("rgb")) {
                val n = s.substringAfter('(').substringBefore(')').split(',', ' ', '/').filter { it.isNotBlank() }.map { it.trim() }
                if (n.size < 3) return null
                fun part(x: String) = if (x.endsWith("%")) x.dropLast(1).toFloatOrNull()?.div(100) else x.toFloatOrNull()?.div(255)
                val a = n.getOrNull(3)?.let { if (it.endsWith("%")) it.dropLast(1).toFloatOrNull()?.div(100) else it.toFloatOrNull() } ?: 1f
                return Ink((part(n[0]) ?: return null).coerceIn(0f, 1f), (part(n[1]) ?: return null).coerceIn(0f, 1f), (part(n[2]) ?: return null).coerceIn(0f, 1f), a.coerceIn(0f, 1f))
            }
            return when (s) { "white" -> White; "black" -> Black; else -> null }
        }
    }
}
