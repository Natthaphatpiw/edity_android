package com.edity.app.design

import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape

/** What a control stands on. A second-rank control (line button, chip, field) is white with a soft shadow on the ground and a grey fill inside a card. The card sets this, nobody picks white or grey by hand */
enum class Ground { Desk, Card, SkyCard }

val LocalGround = compositionLocalOf { Ground.Desk }

/** the fill of a second-rank control, for where it stands */
@Composable
fun Modifier.raised(shape: Shape, fill: Color? = null): Modifier {
    if (LocalGround.current == Ground.Card) return background(fill ?: Palette.N100, shape)
    return raiseShadow(shape).background(fill ?: Palette.Card, shape)
}
