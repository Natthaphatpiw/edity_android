package com.edity.app.design

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalContext
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.NonSkippableComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.currentCompositionLocalContext
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics

/**
 * Sheets and dialogs are written inside the screen that opens them and drawn here, above the tab bar.
 * While one is open TalkBack cannot reach what lies underneath.
 */
@Stable
class Overlays {
    internal val entries = mutableStateListOf<Entry>()

    internal class Entry(context: CompositionLocalContext, content: @Composable () -> Unit) {
        var context by mutableStateOf(context)
        var content by mutableStateOf(content)
        var turn by mutableIntStateOf(0)
    }
}

/**
 * Compose can lose the update of a lambda that is drawn in another place than where it was written. A changed
 * static local recomposes everything below it, so what a sheet shows always follows the screen that wrote it.
 */
private val LocalTurn = staticCompositionLocalOf { 0 }

val LocalOverlays = staticCompositionLocalOf<Overlays> { error("OverlayHost is missing") }

@Composable
fun OverlayHost(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val overlays = remember { Overlays() }
    CompositionLocalProvider(LocalOverlays provides overlays) {
        Box(modifier.fillMaxSize()) {
            Box(if (overlays.entries.isEmpty()) Modifier else Modifier.clearAndSetSemantics { }) { content() }
            overlays.entries.forEachIndexed { i, e ->
                key(e) {
                    Box(if (i == overlays.entries.lastIndex) Modifier else Modifier.clearAndSetSemantics { }) {
                        CompositionLocalProvider(e.context) {
                            CompositionLocalProvider(LocalTurn provides e.turn) { e.content() }
                        }
                    }
                }
            }
            ToastHost()
        }
    }
}

/** draws [content] above everything for as long as this is composed */
@NonSkippableComposable
@Composable
fun InOverlay(content: @Composable () -> Unit) {
    val overlays = LocalOverlays.current
    val context = currentCompositionLocalContext
    val entry = remember { Overlays.Entry(context, content) }
    SideEffect {
        entry.context = context
        entry.content = content
        entry.turn++
    }
    DisposableEffect(overlays) {
        overlays.entries += entry
        onDispose { overlays.entries -= entry }
    }
}

/** the same for something that slides or fades away: it stays until it calls `gone` after [open] turned false */
@NonSkippableComposable
@Composable
internal fun InOverlay(open: Boolean, content: @Composable (gone: () -> Unit) -> Unit) {
    var there by remember { mutableStateOf(false) }
    if (!open && !there) return
    InOverlay {
        LaunchedEffect(open) { if (open) there = true }
        content { there = false }
    }
}

/**
 * [value], or the last one there was. A sheet about one thing goes on showing it while it slides away:
 * `val clip = kept(picked); BottomSheet(picked != null, …) { if (clip != null) … }`
 */
@Composable
fun <T : Any> kept(value: T?): T? {
    val last = remember { arrayOfNulls<Any>(1) }
    if (value != null) last[0] = value
    @Suppress("UNCHECKED_CAST")
    return last[0] as T?
}
