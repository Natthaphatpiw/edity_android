package com.edity.app.design

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import kotlin.math.roundToInt

/** The current app window, including split screen and window resizing. */
internal val windowHeightDp: Int
    @Composable get() = (LocalWindowInfo.current.containerSize.height / LocalDensity.current.density).roundToInt()

internal val windowWidthDp: Int
    @Composable get() = (LocalWindowInfo.current.containerSize.width / LocalDensity.current.density).roundToInt()

/** From here on the tabs stand at the left, lists are grids and two things stand side by side. Only the window counts, not the device */
internal const val WIDE = 840

/** the width of a screen that stands beside another one; null: it has the window to itself */
internal val LocalPane = compositionLocalOf<Dp?> { null }

/** A tablet on its side, a large fold, a phone held sideways: a room of two parts shows both at once, as the web does */
internal val fitsTwoColumns: Boolean
    @Composable get() = (LocalPane.current?.value?.roundToInt() ?: windowWidthDp) >= WIDE
