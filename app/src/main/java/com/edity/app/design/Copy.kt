package com.edity.app.design

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** puts words on the clipboard. The button that did it says so ([CopyButton]); from Android 13 the system adds its own note */
internal fun Context.toClipboard(text: String) =
    getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("Edity", text))

/** true for the moment after copying */
@Stable
internal class Copied(private val scope: CoroutineScope, private val context: Context) {
    var now by mutableStateOf(false)
        private set
    private var fading: Job? = null

    fun copy(text: String) {
        context.toClipboard(text)
        now = true
        fading?.cancel()
        fading = scope.launch { delay(SHOWS); now = false }
    }

    companion object {
        const val SHOWS = 1500L
        const val SAID = "คัดลอกแล้ว"
    }
}

@Composable
internal fun rememberCopied(): Copied {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    return remember(context) { Copied(scope, context) }
}

/** Copies [copies]. For a moment it is a tick and "คัดลอกแล้ว"; it keeps its width, so nothing beside it jumps. [label] when the words alone do not say what is copied */
@Composable
fun CopyButton(
    text: String, copies: () -> String, modifier: Modifier = Modifier, kind: ButtonKind = ButtonKind.Line, size: ButtonSize = ButtonSize.Medium,
    label: String? = null, enabled: Boolean = true,
) {
    val copied = rememberCopied()
    Pill(
        text, modifier, kind, size, enabled, busy = false,
        press = Modifier.press(Corner.pill, enabled = enabled, onInk = kind.dark) { copied.copy(copies()) }.semantics {
            if (copied.now) { contentDescription = Copied.SAID; liveRegion = LiveRegionMode.Polite } else if (label != null) contentDescription = label
        },
        mark = { Icon(if (copied.now) Glyph.Check else Glyph.Copy, size = if (size == ButtonSize.Small) 18.dp else 20.dp, weight = if (copied.now) 2.6f else 2f) },
        instead = Copied.SAID, swapped = copied.now,
    )
}

/** the round one, beside a name or a number. [label] says what is copied ("คัดลอกลิงก์") */
@Composable
fun CopyIconButton(label: String, copies: () -> String, modifier: Modifier = Modifier, size: Dp = 48.dp) {
    val copied = rememberCopied()
    RoundIconButton(
        if (copied.now) Copied.SAID else label, { copied.copy(copies()) }, modifier.then(if (copied.now) Modifier.semantics { liveRegion = LiveRegionMode.Polite } else Modifier),
        glyph = if (copied.now) Glyph.Check else Glyph.Copy, size = size,
    )
}
