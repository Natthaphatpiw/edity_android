package com.edity.app.design

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import kotlin.math.roundToInt

/** The current app window, including split screen and window resizing. */
internal val windowHeightDp: Int
    @Composable get() = (LocalWindowInfo.current.containerSize.height / LocalDensity.current.density).roundToInt()

internal val windowWidthDp: Int
    @Composable get() = (LocalWindowInfo.current.containerSize.width / LocalDensity.current.density).roundToInt()

/** From here on the tabs stand at the left, lists are grids and two things stand side by side. Only the window counts, not the device */
internal const val WIDE = 840

/** A tablet on its side, a large fold, a phone held sideways: a room of two parts shows both at once, as the web does */
internal val fitsTwoColumns: Boolean
    @Composable get() = windowWidthDp >= WIDE
