package com.edity.app.nav

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.edity.app.core.state.LocalScreenStore
import com.edity.app.design.Motion
import com.edity.app.design.Palette
import com.edity.app.design.PredictiveBack
import com.edity.app.design.Undo
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/**
 * Draws the screen in front, and while it changes the one beside it. Deeper screens slide in from the right, tabs
 * fade, and both follow the finger of a back gesture. A screen keeps its scroll places and fields while others are in front.
 */
@Composable
fun NavHost(nav: Nav, screen: @Composable (Entry) -> Unit) {
    val holder = rememberSaveableStateHolder()
    val stage = remember { Stage(nav.top) }
    val scope = rememberCoroutineScope()
    val top = nav.top

    PredictiveBack(nav.behind != null) { events ->
        val under = nav.behind ?: return@PredictiveBack
        try {
            events.collect { stage.pull(under, top, it.progress) }
            nav.back()
        } catch (e: CancellationException) {
            scope.launch { stage.show(top) }
            throw e
        }
    }
    LaunchedEffect(top.id) {
        Undo.at(top.id)
        stage.show(top)
        nav.sweep().forEach(holder::removeState)
    }

    Box(Modifier.fillMaxSize()) {
        stage.layers.forEachIndexed { i, entry ->
            key(entry.id) {
                Box(with(stage) { Modifier.fillMaxSize().look(isOver = i == 1) }) {
                    holder.SaveableStateProvider(entry.id) {
                        CompositionLocalProvider(LocalScreenStore provides remember { nav.storeOf(entry) }) { screen(entry) }
                    }
                }
            }
        }
    }
}

/** One or two screens, the second over the first, and how far the upper one has gone */
private class Stage(first: Entry) {
    var layers by mutableStateOf(listOf(first))
    private var slides by mutableStateOf(true)
    /** 0: the upper screen covers the lower one. 1: it is gone */
    private val away = Animatable(0f)
    private var front = first

    suspend fun pull(under: Entry, over: Entry, progress: Float) {
        if (layers != listOf(under, over)) lay(under, over)
        away.snapTo(progress * if (slides) 0.4f else 0.6f)
    }

    /** goes to [next] from whatever is on stage now */
    suspend fun show(next: Entry) {
        val leaving = front
        front = next
        if (layers == listOf(next)) return
        if (layers.size == 1 || next !in layers) {
            val opens = next.tab != leaving.tab && next.depth >= leaving.depth || next.depth >= leaving.depth
            if (opens) lay(leaving, next) else lay(next, leaving)
            away.snapTo(if (opens) 1f else 0f)
            // the first frame of a new screen is the slow one: the move starts after it
            repeat(2) { withFrameNanos { } }
        }
        away.animateTo(if (layers.last() == next) 0f else 1f, if (slides) tween(Motion.PAGE, easing = Motion.settle) else tween(Motion.QUICK))
        layers = listOf(next)
        away.snapTo(0f)
    }

    private fun lay(under: Entry, over: Entry) {
        slides = under.tab == over.tab && under.depth != over.depth
        layers = listOf(under, over)
    }

    fun Modifier.look(isOver: Boolean): Modifier = when {
        layers.size == 1 -> this
        !slides -> if (isOver) this.graphicsLayer { alpha = 1f - away.value } else this
        isOver -> this.graphicsLayer {
            translationX = size.width * away.value
            shape = RoundedCornerShape(28.dp)
            clip = away.value > 0f
        }
        else -> this
            .graphicsLayer { translationX = -0.25f * size.width * (1f - away.value) }
            .drawWithContent {
                drawContent()
                drawRect(Palette.Ink, alpha = 0.10f * (1f - away.value))
            }
    }
}
