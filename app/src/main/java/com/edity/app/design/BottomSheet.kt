package com.edity.app.design

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.NonSkippableComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.dismiss
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/**
 * A sheet from the bottom. Write it in the screen that opens it, next to the state that says whether it is
 * [open]. It closes by a drag down, a tap beside it, or back, and then calls [onClose].
 *
 * [bottom] stays in place under the scrolling [content]: the sheet's one ink button.
 * [scroll] false when the content is a list that scrolls by itself.
 * [onRefresh] for a sheet of things from the server: pulling its content down loads again, and it closes by its upper edge.
 */
@NonSkippableComposable
@Composable
fun BottomSheet(
    open: Boolean,
    onClose: () -> Unit,
    title: String? = null,
    help: String? = null,
    scroll: Boolean = true,
    bottom: (@Composable ColumnScope.() -> Unit)? = null,
    onRefresh: (suspend () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    InOverlay(open) { gone -> SheetBody(open, onClose, gone, title, help, scroll, bottom, onRefresh, content) }
}

@Composable
private fun SheetBody(
    open: Boolean,
    onClose: () -> Unit,
    onGone: () -> Unit,
    title: String?,
    help: String?,
    scroll: Boolean,
    bottom: (@Composable ColumnScope.() -> Unit)?,
    onRefresh: (suspend () -> Unit)?,
    content: @Composable ColumnScope.() -> Unit,
) {
    val close by rememberUpdatedState(onClose)
    val hidden = remember { Animatable(1f) } // 1 below the screen, 0 in place
    val drag = remember { Animatable(0f) }
    var height by remember { mutableIntStateOf(0) }
    var back by remember { mutableFloatStateOf(0f) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(open) {
        if (open) hidden.animateTo(0f, tween(Motion.PAGE, easing = Motion.settle))
        else {
            hidden.animateTo(1f, tween(Motion.NORMAL))
            onGone()
        }
    }
    PredictiveBack(open) { events ->
        try {
            events.collect { back = it.progress }
            close()
        } catch (e: CancellationException) {
            back = 0f
            throw e
        }
    }
    suspend fun settle(speed: Float) {
        if (drag.value > height * 0.35f || speed > 1400f) close()
        else drag.animateTo(0f, Motion.normal())
    }
    fun pull(by: Float) = scope.launch { drag.snapTo((drag.value + by).coerceAtLeast(0f)) }
    val nested = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y >= 0 || drag.value <= 0f) return Offset.Zero
                val take = available.y.coerceAtLeast(-drag.value)
                pull(take)
                return Offset(0f, take)
            }
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (available.y <= 0 || source != NestedScrollSource.UserInput) return Offset.Zero
                pull(available.y)
                return Offset(0f, available.y)
            }
            override suspend fun onPreFling(available: Velocity): Velocity {
                if (drag.value <= 0f) return Velocity.Zero
                settle(available.y)
                return available
            }
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        Scrim({ (1f - hidden.value) * (1f - 0.3f * back) }, open, close)
        Column(
            Modifier
                .statusBarsPadding()
                .padding(top = 12.dp)
                .widthIn(max = Space.reading)
                .fillMaxWidth()
                .heightIn(max = maxHeight)
                .graphicsLayer {
                    translationY = hidden.value * height + drag.value + back * 56.dp.toPx()
                    val k = 1f - 0.04f * back
                    scaleX = k
                    scaleY = k
                }
                .onSizeChanged { height = it.height }
                .clip(Corner.sheet)
                .background(Palette.Card)
                .nestedScroll(nested)
                .draggable(rememberDraggableState { pull(it) }, Orientation.Vertical, onDragStopped = { settle(it) })
                .semantics {
                    paneTitle = title ?: "แผ่นด้านล่าง"
                    dismiss { close(); true }
                }
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime)),
        ) {
            CompositionLocalProvider(LocalGround provides Ground.Card, LocalSide provides Space.text, LocalTint provides Palette.Ink) {
                Box(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 6.dp).clearAndSetSemantics { }, contentAlignment = Alignment.Center) {
                    Spacer(Modifier.size(40.dp, 4.dp).background(Palette.N300, Corner.pill))
                }
                if (title != null) Row(Modifier.padding(start = Space.text, end = 12.dp, top = 4.dp, bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.weight(1f).padding(top = 6.dp)) {
                        Heading(title)
                        if (help != null) Text(help, style = Type.Sm, color = Palette.Ink2)
                    }
                    RoundIconButton("ปิด", { close() }, glyph = Glyph.Close, size = 44.dp)
                }
                val inside = rememberScrollState()
                RefreshBox(onRefresh, { inside.value == 0 }, 0.dp, Modifier.weight(1f, fill = false).fillMaxWidth()) {
                    Column(
                        (if (scroll) Modifier.verticalScroll(inside) else Modifier).padding(horizontal = Space.text).padding(top = 6.dp, bottom = if (bottom == null) 20.dp else 8.dp),
                        content = content,
                    )
                }
                if (bottom != null) Column(Modifier.fillMaxWidth().padding(horizontal = Space.text).padding(top = 8.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = bottom)
            }
        }
    }
}

@Composable
internal fun Scrim(shown: () -> Float, open: Boolean, onTap: () -> Unit) {
    Spacer(
        Modifier
            .fillMaxSize()
            .drawBehind { drawRect(Palette.Scrim, alpha = shown()) }
            .clickable(interactionSource = null, indication = null, enabled = open, onClick = onTap)
            .clearAndSetSemantics { },
    )
}
