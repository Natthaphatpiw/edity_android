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

/** A tablet on its side, a large fold, a phone held sideways: a room of two parts shows both at once, as the web does */
internal val fitsTwoColumns: Boolean
    @Composable get() = windowWidthDp >= 840
