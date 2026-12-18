package com.edity.app.design

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/** Pull down at the top to load again. [Page] uses it, and a [BottomSheet] that loads; TalkBack gets the same thing as an action ("โหลดใหม่") */
@Composable
internal fun RefreshBox(onRefresh: (suspend () -> Unit)?, atTop: () -> Boolean, below: Dp, modifier: Modifier = Modifier.fillMaxSize(), content: @Composable () -> Unit) {
    if (onRefresh == null) return Box(modifier) { content() }
    val refresh by rememberUpdatedState(onRefresh)
    val top by rememberUpdatedState(atTop)
    val scope = rememberCoroutineScope()
    val view = LocalView.current
    val pull = remember { Animatable(0f) }
    val felt = remember { booleanArrayOf(false) }
    var busy by remember { mutableStateOf(false) }
    val full = with(LocalDensity.current) { 72.dp.toPx() }

    fun run() = scope.launch {
        if (busy) return@launch
        busy = true
        try {
            launch { pull.animateTo(full * 0.8f, Motion.normal()) }
            refresh()
        } finally {
            busy = false
            pull.animateTo(0f, Motion.normal())
        }
    }
    val nested = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (busy || available.y >= 0 || pull.value <= 0f) return Offset.Zero
                val take = available.y.coerceAtLeast(-pull.value)
                if (pull.value + take < full) felt[0] = false
                scope.launch { pull.snapTo(pull.value + take) }
                return Offset(0f, take)
            }
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (busy || available.y <= 0 || source != NestedScrollSource.UserInput || !top()) return Offset.Zero
                // the further it is pulled, the harder it gets
                val next = (pull.value + available.y * 0.5f * (1f - pull.value / (full * 2.2f))).coerceAtMost(full * 1.6f)
                // the finger feels where it may let go, each time it gets there
                if (next >= full != felt[0]) { felt[0] = next >= full; if (felt[0]) view.feelReady() }
                scope.launch { pull.snapTo(next) }
                return Offset(0f, available.y)
            }
            override suspend fun onPreFling(available: Velocity): Velocity {
                felt[0] = false
                if (busy || pull.value <= 0f) return Velocity.Zero
                if (pull.value >= full) run() else scope.launch { pull.animateTo(0f, Motion.normal()) }
                return available
            }
        }
    }
    Box(modifier.nestedScroll(nested).semantics { customActions = listOf(CustomAccessibilityAction("โหลดใหม่") { run(); true }) }) {
        content()
        val part = (pull.value / full).coerceIn(0f, 1f)
        if (part > 0f) Box(
            Modifier.align(Alignment.TopCenter).offset(y = below - 36.dp)
                .graphicsLayer { translationY = pull.value; alpha = (part * 2f).coerceAtMost(1f) }
                .raiseShadow(Corner.pill).background(Palette.Card, Corner.pill).size(40.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (busy) Spinner(size = 20.dp)
            else Box(
                Modifier.size(20.dp).drawBehind {
                    val w = 2.5.dp.toPx()
                    drawArc(Palette.Ink, -90f, 330f * part, false, Offset(w / 2, w / 2), Size(size.width - w, size.height - w), style = Stroke(w, cap = StrokeCap.Round))
                },
            )
        }
    }
}
