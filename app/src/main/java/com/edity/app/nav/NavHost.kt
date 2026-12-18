package com.edity.app.nav

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidthIn
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.edity.app.core.session.Session
import com.edity.app.core.state.LocalScreenStore
import com.edity.app.design.LocalPane
import com.edity.app.design.Motion
import com.edity.app.design.Palette
import com.edity.app.design.PredictiveBack
import com.edity.app.design.Sky
import com.edity.app.design.SkyBackground
import com.edity.app.design.Space
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.Undo
import com.edity.app.design.windowWidthDp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/**
 * Draws the screen in front, and while it changes the one beside it. Deeper screens slide in from the right, tabs
 * fade, and both follow the finger of a back gesture. A screen keeps its scroll places and fields while others are in front.
 */
@Composable
fun NavHost(nav: Nav, screen: @Composable (Entry) -> Unit) {
    val holder = rememberSaveableStateHolder()
    val front = nav.front
    val stage = remember { Stage(front) }
    val scope = rememberCoroutineScope()
    val top = nav.top
    val draw by rememberUpdatedState(screen)
    // a screen that changes its place (a chat that was all there is and now stands beside the list) stays the same one
    val pages = remember { HashMap<Long, @Composable () -> Unit>() }
    fun page(entry: Entry) = pages.getOrPut(entry.id) {
        movableContentOf {
            holder.SaveableStateProvider(entry.id) {
                CompositionLocalProvider(LocalScreenStore provides remember { nav.storeOf(entry) }) { draw(entry) }
            }
        }
    }
    // the window was pulled over the line: nothing slides, the same screens are only laid out in the other way
    remember(nav.wide) { stage.jump(front) }

    PredictiveBack(nav.behind != null) { events ->
        val under = nav.behind ?: return@PredictiveBack
        try {
            events.collect { stage.pull(under, front, it.progress) }
            nav.leave()
        } catch (e: CancellationException) {
            scope.launch { stage.show(front) }
            throw e
        }
    }
    LaunchedEffect(top.id) { Undo.at(top.id) }
    LaunchedEffect(front.id, top.id) {
        stage.show(front)
        nav.sweep().forEach { holder.removeState(it); pages.remove(it) }
    }

    Box(Modifier.fillMaxSize()) {
        stage.layers.forEachIndexed { i, entry ->
            key(entry.id) {
                Box(with(stage) { Modifier.fillMaxSize().look(isOver = i == 1) }) {
                    val chats = nav.wide && entry.route == MarketRoute.Chats && Session.signedIn && (nav.chatsToChoose || nav.room != null)
                    TwoPanes(if (chats) RailSpace + ListWide else null, { page(entry)() }) {
                        val room = nav.room
                        if (room == null) NoChat() else key(room.id) { page(room)() }
                    }
                }
            }
        }
    }
}

/** the room of the list of chats, beside the tabs */
private val ListWide = 340.dp

/** [first] alone, or so wide with [second] at its right. Nothing here may measure before it composes (BoxWithConstraints): a screen that changes its place has to stay in one composition */
@Composable
private fun TwoPanes(width: Dp?, first: @Composable () -> Unit, second: @Composable () -> Unit) {
    val edges = WindowInsets.safeDrawing
    val way = LocalLayoutDirection.current
    val edge = if (width == null) 0.dp else edges.asPaddingValues().calculateStartPadding(way)
    Row(Modifier.fillMaxSize()) {
        Box((if (width == null) Modifier.weight(1f) else Modifier.width(edge + width).consumeWindowInsets(edges.only(WindowInsetsSides.End))).fillMaxHeight()) { first() }
        // a window that closes to a phone is measured once before anything here hears of it: the pane is never without width
        if (width != null) Box(Modifier.weight(1f).requiredWidthIn(min = 320.dp).fillMaxSize().consumeWindowInsets(edges.only(WindowInsetsSides.Start))) {
            CompositionLocalProvider(LocalPane provides windowWidthDp.dp - edge - width, content = second)
        }
    }
}

/** beside the list before one is chosen */
@Composable
private fun NoChat() = SkyBackground(Sky.Short) {
    Text("เลือกแชททางซ้ายเพื่ออ่านและตอบ", Modifier.align(Alignment.Center).padding(Space.text), color = Palette.Ink2, align = TextAlign.Center)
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

    /** [next] stands there at once */
    fun jump(next: Entry) {
        front = next
        if (layers != listOf(next)) layers = listOf(next)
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
