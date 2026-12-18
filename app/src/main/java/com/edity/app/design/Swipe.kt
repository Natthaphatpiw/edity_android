package com.edity.app.design

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemGestures
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.abs

/** the numbers of a swipe, apart from the finger and the screen so that they can be tested. All in pixels, left is negative */
internal object SwipeRules {
    /** Whose movement it is: true for the row, false for the list, null while it is too short to tell. A list is scrolled far more often, so a slanted line is the list's */
    fun sideways(dx: Float, dy: Float, slop: Float): Boolean? {
        val x = abs(dx)
        val y = abs(dy)
        return if (x < slop && y < slop) null else x > y * 1.7f && x >= slop
    }

    /** a finger that comes down where the system's back gesture begins belongs to the system */
    fun isFree(x: Float, width: Float, left: Float, right: Float) = x >= left && x <= width - right

    /** where the row is for a finger that is [at]: never to the right, and past its actions it only gives a little */
    fun place(at: Float, room: Float) = when {
        at >= 0f -> 0f
        at >= -room -> at
        else -> -room + (at + room) * 0.2f
    }

    /** open or shut once the finger is gone: a flick decides, else the half */
    fun opens(at: Float, speed: Float, room: Float, flick: Float) = when {
        speed <= -flick -> true
        speed >= flick -> false
        else -> at < -room / 2
    }
}

/**
 * One command behind a row. With [onHeld] it takes a file away for good: the finger holds it until its ring is full,
 * and [onClick] opens the question for everybody who cannot hold. [label] is what it is called in full ("ลบคลิปนี้").
 */
class SwipeAction(val text: String, val glyph: Glyph, val label: String = text, val danger: Boolean = false, val onHeld: (() -> Unit)? = null, val onClick: () -> Unit)

/** the same commands for TalkBack's menu: put it on the part of the row that has the focus */
internal fun Modifier.offers(actions: List<SwipeAction>) =
    if (actions.isEmpty()) this else semantics { customActions = actions.map { a -> CustomAccessibilityAction(a.label) { a.onClick(); true } } }

/** one row in the whole app stands open */
private var openRow by mutableStateOf<Any?>(null)

/**
 * A row that is pulled to the left to show its [actions]. Everything behind a row is in its menu of three dots too;
 * pass the modifier that [content] gets on to the part of the row that is pressed, so a screen reader finds them.
 * [stacked] puts them one over the other, for a tile of a grid that is high and not wide.
 */
@Composable
fun SwipeRow(actions: List<SwipeAction>, modifier: Modifier = Modifier, stacked: Boolean = false, content: @Composable (Modifier) -> Unit) {
    if (actions.isEmpty()) return Box(modifier) { content(Modifier) }
    val density = LocalDensity.current
    // the tiles grow a little with the reader's text, so their words are not cut
    val wide = ActionWidth * density.fontScale.coerceIn(1f, 1.4f)
    val room = with(density) { ((wide + ActionGap) * if (stacked) 1 else actions.size).toPx() }
    val me = remember { Any() }
    val at = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val open = openRow === me
    val moved by remember { derivedStateOf { at.value != 0f } }
    LaunchedEffect(open, room) { at.animateTo(if (open) -room else 0f, Motion.normal()) }
    DisposableEffect(me) { onDispose { if (openRow === me) openRow = null } }
    val edges = WindowInsets.systemGestures
    val window = LocalWindowInfo.current
    val side = LocalLayoutDirection.current
    val left = remember { floatArrayOf(0f) }

    Box(
        modifier.onPlaced { left[0] = it.positionInWindow().x }.pointerInput(room, edges) {
            val flick = 400.dp.toPx()
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val free = SwipeRules.isFree(left[0] + down.position.x, window.containerSize.width.toFloat(), edges.getLeft(this, side).toFloat(), edges.getRight(this, side).toFloat())
                if (!free) return@awaitEachGesture
                val from = at.value
                var place = from
                var mine = false
                val speed = VelocityTracker().apply { addPointerInputChange(down) }
                while (true) {
                    val e = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                    speed.addPointerInputChange(e)
                    val by = e.position - down.position
                    if (!mine) {
                        if (e.isConsumed || !e.pressed) break
                        val sideways = SwipeRules.sideways(by.x, by.y, viewConfiguration.touchSlop) ?: continue
                        // a shut row has nothing to show at its left
                        if (!sideways || from == 0f && by.x > 0f) break
                        mine = true
                    }
                    e.consume()
                    if (!e.pressed) break
                    place = SwipeRules.place(from + by.x, room)
                    scope.launch { at.snapTo(place) }
                }
                if (!mine) return@awaitEachGesture
                val opens = SwipeRules.opens(place, speed.calculateVelocity().x, room, flick)
                if (opens) openRow = me else if (openRow === me) openRow = null
                scope.launch { at.animateTo(if (opens) -room else 0f, Motion.normal()) }
            }
        },
    ) {
        if (moved) ActionTiles(actions, wide, stacked, Modifier.matchParentSize().drawWithContent { clipRect(left = size.width + at.value) { this@drawWithContent.drawContent() } }) { openRow = null }
        // what slides out at the left fades away inside the card
        Box(
            Modifier.graphicsLayer { compositingStrategy = if (at.value == 0f) CompositingStrategy.Auto else CompositingStrategy.Offscreen }.drawWithContent {
                drawContent()
                val fade = minOf(-at.value, FadeOut.toPx())
                if (fade > 0f) drawRect(Brush.horizontalGradient(listOf(Color.Transparent, Color.Black), endX = fade), size = Size(fade, size.height), blendMode = BlendMode.DstIn)
            },
        ) {
            Box(Modifier.graphicsLayer { translationX = at.value }) {
                content(Modifier.offers(actions))
                // a tap on a row that stands open shuts it and does nothing else
                if (open) Spacer(Modifier.matchParentSize().pointerInput(Unit) { detectTapGestures { openRow = null } })
            }
        }
    }
}

@Composable
private fun ActionTiles(actions: List<SwipeAction>, wide: Dp, stacked: Boolean, modifier: Modifier, onShut: () -> Unit) {
    // a screen reader has them as actions of the row itself
    Box(modifier.clearAndSetSemantics { }, contentAlignment = Alignment.CenterEnd) {
        if (stacked) Column(Modifier.width(wide).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(ActionGap)) { actions.forEach { ActionTile(it, Modifier.weight(1f).fillMaxWidth(), onShut) } }
        else Row(Modifier.fillMaxHeight(), horizontalArrangement = Arrangement.spacedBy(ActionGap)) { actions.forEach { ActionTile(it, Modifier.width(wide).fillMaxHeight(), onShut) } }
    }
}

@Composable
private fun ActionTile(a: SwipeAction, modifier: Modifier, onShut: () -> Unit) {
    val tint = if (a.danger) Palette.Bad else Palette.Ink
    val holding = rememberHolding()
    Column(
        modifier
            .background(if (a.danger) Palette.BadTint else Palette.N100, Corner.field)
            .then(
                if (a.onHeld != null) Modifier.holds(holding, Corner.field, a.label, onAsk = { onShut(); a.onClick() }) { onShut(); a.onHeld.invoke() }
                else Modifier.press(Corner.field) { onShut(); a.onClick() },
            )
            .padding(horizontal = 4.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically), horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (a.onHeld != null) HoldMark(holding, a.glyph, tint, 26.dp) else Icon(a.glyph, size = 20.dp, tint = tint)
        Text(a.text, style = Type.Xs.medium, color = tint, align = TextAlign.Center, maxLines = 2)
    }
}

private val ActionWidth = 76.dp
private val ActionGap = 6.dp
private val FadeOut = 24.dp
