package com.edity.app.design

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Tall on the home page and where a clip is cut, Short everywhere else */
enum class Sky(internal val height: Dp) { Tall(440.dp), Short(320.dp) }

/** the ground with the sky over its top. [Page] draws it already; only a screen without a Page needs it */
@Composable
fun SkyBackground(sky: Sky = Sky.Short, modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    Box(modifier.fillMaxSize().sky(sky), content = content)
}

fun Modifier.sky(sky: Sky) = drawBehind {
    drawRect(Palette.Desk)
    val h = sky.height.toPx()
    val brush = if (sky == Sky.Tall) Brush.verticalGradient(0f to Palette.Sky, TURN to Palette.Sky2, 1f to Palette.Desk, startY = 0f, endY = h)
    else Brush.verticalGradient(listOf(Palette.Sky2, Palette.Desk), startY = 0f, endY = h)
    drawRect(brush, size = Size(size.width, h))
}

/**
 * The same sky again, laid over a page's scrolling content behind a fixed bar, with a soft lower edge:
 * what scrolls up seems to go into the sky. [strength] 0 to 1.
 */
internal fun Modifier.skyVeil(sky: Sky, strength: () -> Float) = drawBehind {
    val a = strength()
    if (a <= 0f) return@drawBehind
    val soft = (size.height - 18.dp.toPx()).coerceAtLeast(0f)
    val end = sky.at(size.height.toDp())
    drawRect(Brush.verticalGradient(0f to sky.at(0.dp), soft / size.height to sky.at(soft.toDp()), 1f to end.copy(alpha = 0f)), alpha = a)
}

private fun Sky.at(y: Dp): Color {
    val f = (y / height).coerceIn(0f, 1f)
    if (this == Sky.Short) return lerp(Palette.Sky2, Palette.Desk, f)
    return if (f < TURN) lerp(Palette.Sky, Palette.Sky2, f / TURN) else lerp(Palette.Sky2, Palette.Desk, (f - TURN) / (1 - TURN))
}

private const val TURN = 0.42f
