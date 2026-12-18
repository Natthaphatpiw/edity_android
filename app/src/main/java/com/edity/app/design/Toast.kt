package com.edity.app.design

import android.content.Context
import android.os.Build
import android.view.accessibility.AccessibilityManager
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/**
 * One short line about something that just happened ("บันทึกแล้ว"), from a screen or from a model. Errors that need an
 * answer belong next to the control, not here. For something taken away that can come back use [Undo].
 */
object Toasts {
    /** [onGone] runs when it goes without its [action] having been taken: the time is up, or another one came */
    internal class Message(val text: String, val action: String?, val onAction: () -> Unit, val onGone: () -> Unit)

    internal var current by mutableStateOf<Message?>(null)
        private set

    fun show(text: String, action: String? = null, onAction: () -> Unit = {}) = put(Message(text, action, onAction, onGone = {}))

    internal fun put(next: Message) {
        val old = current
        current = next
        old?.onGone?.invoke()
    }

    /** takes [m] away when it is still the one that shows */
    internal fun leave(m: Message, acted: Boolean = false) {
        if (current !== m) return
        current = null
        if (acted) m.onAction() else m.onGone()
    }
}

/** how long a toast stays; one with a button longer, and longer still for somebody who asked their phone for more time */
private fun Context.timeFor(m: Toasts.Message): Long {
    val time = if (m.action == null) 2800 else 5000
    val access = getSystemService(AccessibilityManager::class.java)
    return if (Build.VERSION.SDK_INT < 29 || m.action == null || access == null) time.toLong()
    else access.getRecommendedTimeoutMillis(time, AccessibilityManager.FLAG_CONTENT_CONTROLS or AccessibilityManager.FLAG_CONTENT_TEXT).toLong()
}

@Composable
internal fun BoxScope.ToastHost() {
    val now = Toasts.current
    val last = remember { arrayOfNulls<Toasts.Message>(1) }
    if (now != null) last[0] = now
    val context = LocalContext.current
    val still = standsStill()
    // what is left of its time, 1 to 0: the thin line. Real time, not an animation, so it never says more than there is
    var left by remember { mutableFloatStateOf(1f) }
    LaunchedEffect(now) {
        if (now == null) return@LaunchedEffect
        val time = context.timeFor(now)
        left = 1f
        if (now.action == null) delay(time) else {
            val from = withFrameMillis { it }
            while (left > 0f) withFrameMillis { left = (1f - (it - from).toFloat() / time).coerceAtLeast(0f) }
        }
        Toasts.leave(now)
    }
    AnimatedVisibility(
        now != null,
        Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime)).padding(horizontal = Space.screen).padding(bottom = 96.dp),
        enter = fadeIn(Motion.quick()) + slideInVertically(Motion.normal()) { it / 2 },
        exit = fadeOut(Motion.quick()) + slideOutVertically(Motion.quick()) { it / 2 },
    ) {
        val m = last[0] ?: return@AnimatedVisibility
        Row(
            Modifier.widthIn(max = 480.dp).floatShadow(Corner.inner).clip(Corner.inner).background(Palette.Ink)
                .drawWithContent {
                    drawContent()
                    val high = 3.dp.toPx()
                    if (m.action != null && !still) drawRect(Palette.Sky2, Offset(0f, size.height - high), Size(size.width * left, high))
                }
                .heightIn(min = 48.dp).padding(start = 18.dp, end = if (m.action == null) 18.dp else 6.dp).semantics { liveRegion = LiveRegionMode.Polite },
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(m.text, Modifier.weight(1f, fill = false).padding(vertical = 10.dp), style = Type.Sm.medium, color = Color.White)
            if (m.action != null) Box(
                Modifier.press(Corner.pill, onInk = true) { Toasts.leave(m, acted = true) }.heightIn(min = 48.dp).padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
            ) { Text(m.action, style = Type.Sm.semibold, color = Palette.Sky2) }
        }
    }
}
