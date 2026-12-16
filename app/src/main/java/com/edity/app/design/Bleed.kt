package com.edity.app.design

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** how far the content is from the side of the page, sheet or card that holds it */
val LocalSide = compositionLocalOf { 0.dp }

/** lets a row that scrolls sideways reach the sides of its page, over the page's own padding */
fun Modifier.bleed() = composed {
    val side = LocalSide.current
    layout { measurable, constraints ->
        val extra = side.roundToPx() * 2
        val wide = constraints.maxWidth + extra
        val p = measurable.measure(constraints.copy(minWidth = wide, maxWidth = wide))
        layout(constraints.maxWidth, p.height) { p.place(-extra / 2, 0) }
    }
}

/** cards or pictures side by side that scroll sideways, edge to edge */
@Composable
fun SideScroll(modifier: Modifier = Modifier, gap: Dp = 12.dp, content: LazyListScope.() -> Unit) {
    LazyRow(
        modifier
            .layout { measurable, constraints ->
                // a row cuts what is outside it: it is drawn taller than it counts, so the cards keep their shadows
                val p = measurable.measure(constraints)
                val top = ShadowTop.roundToPx()
                layout(p.width, p.height - top - ShadowBottom.roundToPx()) { p.place(0, -top) }
            }
            .bleed(),
        contentPadding = PaddingValues(start = LocalSide.current, end = LocalSide.current, top = ShadowTop, bottom = ShadowBottom),
        horizontalArrangement = Arrangement.spacedBy(gap),
        content = content,
    )
}

private val ShadowTop = 8.dp
private val ShadowBottom = 30.dp
