package com.edity.app.design

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp

/** one light from above, tinted with the sky. These four are all the shadows there are */

/** a card on the ground */
fun Modifier.cardShadow(shape: Shape) = shade(shape, 2.dp, 1.dp, 0.05f).shade(shape, 30.dp, 14.dp, 0.20f, spread = (-12).dp)

/** a white control on the ground: chip, round button, field */
fun Modifier.raiseShadow(shape: Shape) = shade(shape, 4.dp, 1.dp, 0.09f)

/** the picked part of a segmented control, the knob of a switch */
fun Modifier.knobShadow(shape: Shape) = shade(shape, 6.dp, 2.dp, 0.14f)

/** menus, the tab bar, a dialog: things that float over the page */
fun Modifier.floatShadow(shape: Shape) = shade(shape, 6.dp, 2.dp, 0.06f).shade(shape, 44.dp, 20.dp, 0.34f, spread = (-14).dp)

private fun Modifier.shade(shape: Shape, radius: Dp, down: Dp, alpha: Float, spread: Dp = 0.dp) =
    dropShadow(shape, Shadow(radius = radius, color = Palette.Shade, spread = spread, offset = DpOffset(0.dp, down), alpha = alpha))
