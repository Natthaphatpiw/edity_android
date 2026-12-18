package com.edity.app.design

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import kotlinx.coroutines.delay

/**
 * [said] is for an item whose work is done at once and cannot be seen, copying: it turns into a tick and these words,
 * and the menu closes a moment later. [onHeld] is for what is lost for good: the finger holds the item until its ring
 * is full ("กดค้างเพื่อลบคลิปนี้"), while [onClick] opens the question for everybody who cannot hold; [label] is its name there.
 */
class MenuItem(
    val text: String, val icon: DuoIcon? = null, val glyph: Glyph? = null, val danger: Boolean = false,
    val said: String? = null, val label: String? = null, val onHeld: (() -> Unit)? = null, val onClick: () -> Unit,
) {
    companion object {
        /** puts words on the clipboard and says so in its own place */
        @Composable
        fun copy(text: String, copies: () -> String): MenuItem {
            val context = LocalContext.current
            return MenuItem(text, glyph = Glyph.Copy, said = Copied.SAID) { context.toClipboard(copies()) }
        }
    }
}

/** A small menu under the control it is written next to: put both in one Box. Picking an item closes it */
@Composable
fun Menu(open: Boolean, onClose: () -> Unit, items: List<MenuItem>) {
    if (!open) return
    val edge = with(LocalDensity.current) { MenuEdge.roundToPx() }
    Popup(MenuPlace(edge), onDismissRequest = onClose, properties = PopupProperties(focusable = true)) {
        val shown = remember { Animatable(0f) }
        LaunchedEffect(Unit) { shown.animateTo(1f, Motion.quick()) }
        CompositionLocalProvider(LocalGround provides Ground.Card, LocalTint provides Palette.Ink) {
            Column(
                Modifier
                    .padding(MenuEdge)
                    .graphicsLayer {
                        alpha = shown.value
                        val k = 0.96f + 0.04f * shown.value
                        scaleX = k
                        scaleY = k
                        transformOrigin = TransformOrigin(1f, 0f)
                    }
                    .floatShadow(Corner.card)
                    .background(Palette.Card, Corner.card)
                    .border(1.5.dp, Color.White, Corner.card)
                    .widthIn(min = 200.dp, max = 300.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(8.dp),
            ) {
                // counted, because the menu is written anew while it is open
                var told by remember { mutableIntStateOf(-1) }
                LaunchedEffect(told) { if (told >= 0) { delay(Copied.SHOWS); onClose() } }
                items.forEachIndexed { i, item ->
                    val said = item.said.takeIf { told == i }
                    val holding = rememberHolding()
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .then(
                                if (item.onHeld != null) Modifier.holds(holding, Corner.field, item.label ?: item.text, onAsk = { onClose(); item.onClick() }) { onClose(); item.onHeld.invoke() }
                                else Modifier.press(Corner.field, enabled = told < 0) { if (item.said == null) onClose() else told = i; item.onClick() },
                            )
                            .then(if (said != null) Modifier.semantics { liveRegion = LiveRegionMode.Polite } else Modifier)
                            .heightIn(min = 48.dp)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val tint = if (item.danger) Palette.Bad else Palette.Ink
                        if (item.icon != null) Duo(item.icon, size = 22.dp)
                        if (item.glyph != null) {
                            if (item.onHeld != null) HoldMark(holding, item.glyph, tint, 26.dp)
                            else Icon(if (said != null) Glyph.Check else item.glyph, size = 20.dp, tint = tint, weight = if (said != null) 2.6f else 2f)
                        }
                        Text(said ?: item.text, color = tint)
                    }
                }
            }
        }
    }
}

/** room around the menu, so its shadow is not cut by the popup's window */
private val MenuEdge = 20.dp

private class MenuPlace(private val edge: Int) : PopupPositionProvider {
    override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize): IntOffset {
        val x = (anchorBounds.right - popupContentSize.width + edge).coerceIn(0, (windowSize.width - popupContentSize.width).coerceAtLeast(0))
        val below = anchorBounds.bottom - edge * 3 / 4
        val y = if (below + popupContentSize.height <= windowSize.height) below else (anchorBounds.top - popupContentSize.height + edge * 3 / 4).coerceAtLeast(0)
        return IntOffset(x, y)
    }
}
