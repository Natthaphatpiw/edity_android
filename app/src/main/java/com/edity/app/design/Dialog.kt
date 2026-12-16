package com.edity.app.design

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.NonSkippableComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/**
 * A question that must be answered before going on: deleting, leaving without saving. For anything longer use
 * a [BottomSheet]. [confirm] says what happens ("ลบคลิป"), never just "ตกลง".
 */
@NonSkippableComposable
@Composable
fun AskDialog(
    open: Boolean,
    onClose: () -> Unit,
    title: String,
    confirm: String,
    onConfirm: () -> Unit,
    text: String? = null,
    kind: ButtonKind = ButtonKind.Ink,
    cancel: String? = "ยกเลิก",
    busy: Boolean = false,
    content: (@Composable ColumnScope.() -> Unit)? = null,
) {
    InOverlay(open) { gone ->
        val shown = remember { Animatable(0f) }
        LaunchedEffect(open) {
            shown.animateTo(if (open) 1f else 0f, Motion.normal())
            if (!open) gone()
        }
        BackHandler(open) { if (!busy) onClose() }
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Scrim({ shown.value }, open) { if (!busy) onClose() }
            Column(
                Modifier
                    .safeDrawingPadding()
                    .padding(24.dp)
                    .widthIn(max = 380.dp)
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = shown.value
                        val k = 0.96f + 0.04f * shown.value
                        scaleX = k
                        scaleY = k
                    }
                    .background(Palette.Card, Corner.card)
                    .clickable(interactionSource = null, indication = null) { }
                    .semantics { paneTitle = title }
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp),
            ) {
                CompositionLocalProvider(LocalGround provides Ground.Card, LocalTint provides Palette.Ink) {
                    Heading(title, Modifier.fillMaxWidth(), align = TextAlign.Center)
                    if (text != null) Text(text, Modifier.fillMaxWidth().padding(top = 6.dp), color = Palette.Ink2, align = TextAlign.Center)
                    if (content != null) Column(Modifier.padding(top = 14.dp), content = content)
                    Column(Modifier.padding(top = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        PillButton(confirm, onConfirm, Modifier.fillMaxWidth(), kind = kind, busy = busy)
                        if (cancel != null) PillButton(cancel, onClose, Modifier.fillMaxWidth(), kind = ButtonKind.Line, enabled = !busy)
                    }
                }
            }
        }
    }
}
