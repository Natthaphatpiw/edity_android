package com.edity.app.shared

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.unit.dp
import com.edity.app.design.Corner
import com.edity.app.design.Motion
import com.edity.app.design.Palette
import com.edity.app.design.Text
import com.edity.app.design.Type

/**
 * How hard a password is to guess, 0 (empty) to 4. The website counts the same way (the sign-in kit's
 * `password-strength.ts`), so one password gets one answer everywhere.
 */
internal fun passwordStrength(password: String): Int {
    if (password.isEmpty()) return 0
    val kinds = listOf<(Char) -> Boolean>({ it in 'a'..'z' }, { it in 'A'..'Z' }, { it in '0'..'9' }, { it !in 'a'..'z' && it !in 'A'..'Z' && it !in '0'..'9' }).count { password.any(it) }
    var score = listOf(8, 12, 16).count { password.length >= it }
    if (kinds >= 3) score++
    if (kinds == 4) score++
    if (password.toSet().size <= 2) score -= 2
    if (hasRun(password.lowercase())) score--
    return if (password.length < 8) 1 else score.coerceIn(1, 4)
}

/** four keys in a row, forwards or backwards: "abcd", "4321", "qwer" */
private fun hasRun(p: String) = Rows.any { row -> row.windowed(4).any { it in p || it.reversed() in p } }
private val Rows = listOf("abcdefghijklmnopqrstuvwxyz", "0123456789", "qwertyuiop")

private val Words = listOf("", "เดาง่าย", "พอใช้", "ดี", "แข็งแรง")
private val Colours = listOf(Palette.N100, Palette.Alert, Palette.Star, Palette.Sky, Palette.Good)

/** Four bars and a word under a field for a new password. Advice only: the server decides what it takes */
@Composable
internal fun PasswordMeter(password: String, modifier: Modifier = Modifier) {
    val level = passwordStrength(password)
    if (level == 0) return
    Column(modifier.clearAndSetSemantics { contentDescription = "ความแข็งแรงของรหัสผ่าน ${Words[level]}"; liveRegion = LiveRegionMode.Polite }, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            for (i in 1..4) {
                val fill by animateColorAsState(if (i <= level) Colours[level] else Palette.N100, Motion.quick())
                Spacer(Modifier.weight(1f).height(4.dp).background(fill, Corner.pill))
            }
        }
        Text("ความแข็งแรงของรหัสผ่าน ${Words[level]}", style = Type.Xs, color = Palette.Ink2)
    }
}
