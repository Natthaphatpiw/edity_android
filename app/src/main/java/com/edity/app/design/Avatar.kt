package com.edity.app.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** a person or a brand: their picture, or the first letter of the name on a tint that stays theirs. The name must stand beside it: TalkBack hears nothing here */
@Composable
fun Avatar(name: String, image: String?, modifier: Modifier = Modifier, size: Dp = 48.dp) {
    val clean = name.trim()
    val first = initialOf(clean)
    // the same sum as on the web, so a person has the same colour in both places
    val tint = Palette.AvatarTints[clean.codePoints().sum().mod(Palette.AvatarTints.size)]
    Box(modifier.size(size).background(tint, Corner.pill).clearAndSetSemantics { }, contentAlignment = Alignment.Center) {
        // the letter belongs to the circle, so it does not grow with the system's text size
        val letter = with(LocalDensity.current) { (size * 0.4f).toSp() }
        Text(first, style = Type.Base.medium.copy(fontSize = letter))
        if (!image.isNullOrBlank()) NetImage(image, Modifier.size(size), shape = Corner.pill, fill = androidx.compose.ui.graphics.Color.Transparent)
    }
}

/** the letter that stands for a name: "แพรว" goes by พ, because the vowel written in front of it says nothing alone */
internal fun initialOf(name: String): String {
    val points = name.trim().codePoints().toArray()
    val letter = points.firstOrNull { Character.isLetterOrDigit(it) && it !in 0x0E40..0x0E44 } ?: points.firstOrNull() ?: return "?"
    return String(Character.toChars(letter)).uppercase()
}

/** a name with the shield of an account Edity has checked */
@Composable
fun VerifiedName(name: String, verified: Boolean, modifier: Modifier = Modifier, style: androidx.compose.ui.text.TextStyle = Type.Base.medium) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(name, Modifier.weight(1f, fill = false), style = style, maxLines = if (LocalDensity.current.fontScale > 1.4f) 2 else 1)
        if (verified) Duo(DuoIcon.Shield, Modifier.semantics { contentDescription = "ยืนยันตัวตนแล้ว" }, size = 16.dp)
    }
}
