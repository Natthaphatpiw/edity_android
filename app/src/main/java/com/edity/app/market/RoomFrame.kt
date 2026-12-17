package com.edity.app.market

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.isTraversalGroup // keep
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex // keep
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import com.edity.app.design.Motion
import com.edity.app.design.RefreshBox
import com.edity.app.design.Sky
import com.edity.app.design.Space
import com.edity.app.design.sky
import com.edity.app.design.skyVeil

/**
 * A room where two people work on something: a [head] that stays, what happened in it, and a [foot] to act and
 * write in, above the keyboard. [content] gets the room the head takes as padding and scrolls under it.
 *
 * [beside] is what stands next to the conversation where [fitsTwoColumns]: in front of it when [besideFirst], else after it
 */
@Composable
internal fun RoomFrame(
    head: @Composable ColumnScope.() -> Unit,
    foot: @Composable ColumnScope.() -> Unit,
    atTop: () -> Boolean,
    onRefresh: (suspend () -> Unit)?,
    beside: (@Composable (PaddingValues) -> Unit)? = null,
    besideFirst: Boolean = false,
    content: @Composable (PaddingValues) -> Unit,
) {
    val density = LocalDensity.current
    val top = WindowInsets.statusBars.union(WindowInsets.displayCutout).asPaddingValues().calculateTopPadding()
    val under = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val veil by animateFloatAsState(if (atTop()) 0f else 1f, Motion.quick())
    var headHeight by remember { mutableStateOf(0.dp) }
    Box(Modifier.fillMaxSize().sky(Sky.Short)) {
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.ime).windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))) {
            BoxWithConstraints(Modifier.weight(1f)) {
                val column = if (beside == null) Space.reading else TwoColumns
                val side = ((maxWidth - column) / 2).coerceAtLeast(0.dp) + Space.screen
                if (headHeight > 0.dp) {
                    if (beside == null) RefreshBox(onRefresh, atTop, headHeight) { content(PaddingValues(side, headHeight + 8.dp, side, 20.dp)) }
                    else Row(Modifier.fillMaxSize().padding(horizontal = side), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                        if (besideFirst) Box(Modifier.weight(1f)) { beside(PaddingValues(top = headHeight + 8.dp, bottom = 20.dp)) }
                        Column(if (besideFirst) Modifier.width(400.dp) else Modifier.weight(1f)) {
                            Box(Modifier.weight(1f)) { RefreshBox(onRefresh, atTop, headHeight) { content(PaddingValues(top = headHeight + 8.dp, bottom = 20.dp)) } }
                            Foot(Modifier, foot)
                        }
                        if (!besideFirst) Box(Modifier.width(360.dp)) { beside(PaddingValues(top = headHeight + 8.dp, bottom = under + 20.dp)) }
                    }
                }
                Column(
                    Modifier.fillMaxWidth().skyVeil(Sky.Short) { veil }.onSizeChanged { headHeight = with(density) { it.height.toDp() } }
                        .semantics { isTraversalGroup = true; traversalIndex = -1f }.padding(start = side, end = side, top = top + 6.dp, bottom = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp), content = head,
                )
            }
            if (beside == null) Foot(Modifier.align(Alignment.CenterHorizontally).widthIn(max = Space.reading).padding(horizontal = Space.screen), foot)
        }
    }
}

private val TwoColumns = 1040.dp

@Composable
private fun Foot(modifier: Modifier, content: @Composable ColumnScope.() -> Unit) = Column(
    modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom)).padding(top = 6.dp, bottom = 12.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp), content = content,
)
