package com.edity.app.design

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/** One short line about something that just happened ("บันทึกแล้ว"), from a screen or from a model. Errors that need an answer belong next to the control, not here */
object Toasts {
    internal class Message(val text: String, val action: String?, val onAction: () -> Unit)

    internal var current by mutableStateOf<Message?>(null)

    fun show(text: String, action: String? = null, onAction: () -> Unit = {}) {
        current = Message(text, action, onAction)
    }
}

@Composable
internal fun BoxScope.ToastHost() {
    val now = Toasts.current
    val last = remember { arrayOfNulls<Toasts.Message>(1) }
    if (now != null) last[0] = now
    LaunchedEffect(now) {
        if (now == null) return@LaunchedEffect
        delay(if (now.action == null) 2800 else 5000)
        if (Toasts.current === now) Toasts.current = null
    }
    AnimatedVisibility(
        now != null,
        Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime)).padding(horizontal = Space.screen).padding(bottom = 96.dp),
        enter = fadeIn(Motion.quick()) + slideInVertically(Motion.normal()) { it / 2 },
        exit = fadeOut(Motion.quick()) + slideOutVertically(Motion.quick()) { it / 2 },
    ) {
        val m = last[0] ?: return@AnimatedVisibility
        Row(
            Modifier.widthIn(max = 480.dp).floatShadow(Corner.inner).background(Palette.Ink, Corner.inner).heightIn(min = 48.dp).padding(start = 18.dp, end = if (m.action == null) 18.dp else 6.dp).semantics { liveRegion = LiveRegionMode.Polite },
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(m.text, Modifier.weight(1f, fill = false).padding(vertical = 10.dp), style = Type.Sm.medium, color = Color.White)
            if (m.action != null) Box(
                Modifier.press(Corner.pill, onInk = true) { Toasts.current = null; m.onAction() }.heightIn(min = 44.dp).padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
            ) { Text(m.action, style = Type.Sm.semibold, color = Palette.Sky2) }
        }
    }
}
