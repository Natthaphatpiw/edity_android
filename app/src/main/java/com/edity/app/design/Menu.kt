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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties

class MenuItem(val text: String, val icon: DuoIcon? = null, val glyph: Glyph? = null, val danger: Boolean = false, val onClick: () -> Unit)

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
                items.forEach { item ->
                    Row(
                        Modifier.fillMaxWidth().press(Corner.field) { onClose(); item.onClick() }.heightIn(min = 48.dp).padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val tint = if (item.danger) Palette.Bad else Palette.Ink
                        if (item.icon != null) Duo(item.icon, size = 22.dp)
                        if (item.glyph != null) Icon(item.glyph, size = 20.dp, tint = tint)
                        Text(item.text, color = tint)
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
