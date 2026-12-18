package com.edity.app.design

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.edity.app.core.media.activity

/** The clock and the buttons of the phone are dark on this app's light ground. Put this in what covers the whole screen with ink: they are white until it closes */
@Composable
fun WhiteBarMarks() {
    val view = LocalView.current
    val window = LocalContext.current.activity.window
    DisposableEffect(view) {
        val bars = WindowCompat.getInsetsController(window, view)
        fun dark(on: Boolean) { bars.isAppearanceLightStatusBars = on; bars.isAppearanceLightNavigationBars = on }
        dark(false)
        onDispose { dark(true) }
    }
}
