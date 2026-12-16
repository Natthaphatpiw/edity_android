package com.edity.app.design

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * One of the 64 two-tone icons of DuoIconData.kt, drawn on their 32 grid. They name a thing or a place.
 * `invert` on ink. Sizes in use: 20 in a row of text, 24 in buttons and menus, 28 to 32 in tool tiles.
 * It says nothing to TalkBack: the words beside it or the button's label do.
 */
@Composable
fun Duo(icon: DuoIcon, modifier: Modifier = Modifier, size: Dp = 24.dp, invert: Boolean = false) {
    val paths = remember(icon) { icon.layers.map { PathParser().parsePathString(it.d).toPath() } }
    Spacer(
        modifier.size(size).drawWithCache {
            val k = this.size.width / 32f
            val strokes = icon.layers.map { l ->
                if (l.stroke == null) null
                else Stroke(l.width, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = l.dash?.let { PathEffect.dashPathEffect(it) })
            }
            onDrawBehind {
                scale(k, k, pivot = androidx.compose.ui.geometry.Offset.Zero) {
                    icon.layers.forEachIndexed { i, l ->
                        l.fill?.let { drawPath(paths[i], it.tone(invert)) }
                        l.stroke?.let { drawPath(paths[i], it.tone(invert), style = strokes[i]!!) }
                    }
                }
            }
        },
    )
}

private fun DuoRole.tone(invert: Boolean): Color = when (this) {
    DuoRole.Main -> if (invert) Color.White else Palette.Ink
    DuoRole.Soft -> if (invert) Palette.DuoSoftOnInk else Palette.DuoSoft
    DuoRole.Cut -> if (invert) Palette.Ink else Color.White
}
