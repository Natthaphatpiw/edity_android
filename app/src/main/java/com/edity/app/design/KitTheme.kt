package com.edity.app.design

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import java.util.Locale

/** The colours of a creator's public page: one of four grounds, and the accent they picked (src/lib/mediakit/theme.ts) */
@Immutable
data class KitTheme(val ground: Color, val ink: Color, val soft: Color, val line: Color, val fill: Color, val plate: Color, val accent: Color, val onAccent: Color) {
    /** on paper every theme is dark on white */
    fun onPaper() = of("clean", "").copy(accent = accent, onAccent = onAccent)

    companion object {
        val Names = listOf("clean" to "ขาว", "editorial" to "เทาอ่อน", "warm" to "โทนอุ่น", "contrast" to "พื้นเข้ม")
        val Accents = listOf("#1E7FC2", "#16191D", "#2F7D32", "#C2410C", "#BE185D", "#6D4AA8")

        fun of(name: String, accent: String): KitTheme {
            val a = accentOf(accent)
            fun theme(ground: Long, ink: Long, soft: Long, line: Long, fill: Long, plate: Long) =
                KitTheme(Color(ground), Color(ink), Color(soft), Color(line), Color(fill), Color(plate), a, readsOn(a))
            return when (name) {
                "editorial" -> theme(0xFFF0F3F6, 0xFF16191D, 0xFF555F6B, 0xFFE1E7ED, 0xFFFFFFFF, 0xFFEFF2F5)
                "warm" -> theme(0xFFFBF1EA, 0xFF2A1D16, 0xFF6B564A, 0xFFEDDCCF, 0xFFFFFDFB, 0xFFF8ECE3)
                "contrast" -> theme(0xFF16191D, 0xFFFFFFFF, 0xFFB4BEC8, 0xFF3A424B, 0xFF21262B, 0xFF2D333A)
                else -> theme(0xFFFFFFFF, 0xFF16191D, 0xFF555F6B, 0xFFE1E7ED, 0xFFFFFFFF, 0xFFF2F5F8)
            }
        }

        /** "#rrggbb" as the server keeps it; the first accent for anything else */
        fun accentOf(text: String): Color {
            val n = text.takeIf { it.length == 7 && it[0] == '#' }?.drop(1)?.toLongOrNull(16) ?: 0x1E7FC2
            return Color(0xFF000000 or n)
        }

        fun textOf(c: Color) = String.format(Locale.US, "#%06X", c.toArgb() and 0xFFFFFF)

        /** ink or white, whichever reads better on the colour */
        private fun readsOn(c: Color): Color {
            val l = c.luminance()
            return if (1.05f / (l + 0.05f) >= (l + 0.05f) / 0.0595f) Color.White else Palette.Ink
        }
    }
}

val LocalKitTheme = compositionLocalOf { KitTheme.of("clean", "") }
