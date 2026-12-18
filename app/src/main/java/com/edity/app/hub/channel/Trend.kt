package com.edity.app.hub.channel

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.count
import com.edity.app.core.format.number
import com.edity.app.core.format.thDate
import com.edity.app.design.Corner
import com.edity.app.design.NumberText
import com.edity.app.design.Palette
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.focusEdge
import com.edity.app.design.semibold
import com.edity.app.design.tabular
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * One number over time. The line joins the days that have a number and fills in nothing between them. Above it stands
 * the day that is being read: the newest one until a finger, an arrow key or TalkBack's up and down goes to another.
 * The same numbers are in the list under it.
 */
@Composable
internal fun Trend(points: List<DayPoint>, of: ChannelNumber, modifier: Modifier = Modifier) {
    var picked by remember(points) { mutableIntStateOf(points.lastIndex) }
    val on = points[picked]
    val say = "${thDate("${on.day}")} ${number(on.value)} ${of.unit}"
    val source = remember { MutableInteractionSource() }
    val measure = rememberTextMeasurer()
    val density = LocalDensity.current
    val ticks = remember(points) { ticksFor(points.map { it.value }) }
    val small = Type.Xs.tabular.copy(color = Palette.Ink2)
    // the numbers at the left decide how far the line may go
    val sides = remember(ticks, density) { ticks.map { measure.measure(if (ticks.last() - ticks.first() < 1000 && ticks.last() >= 1000) number(it) else count(it), small) } }
    val names = remember(points, density) { points.map { measure.measure(thDate("${it.day}"), small) } }
    val left = with(density) { sides.maxOf { it.size.width } + 10.dp.toPx() }
    val right = with(density) { 8.dp.toPx() }
    val first = points.first().day.toEpochDay()
    val span = (points.last().day.toEpochDay() - first).coerceAtLeast(1)
    fun xOf(i: Int, width: Float) = left + (points[i].day.toEpochDay() - first).toFloat() / span * (width - left - right)
    fun go(to: Int): Boolean { picked = to.coerceIn(points.indices); return true }

    Column(modifier) {
        Column(Modifier.clearAndSetSemantics { }) {
            Text(thDate("${on.day}"), style = Type.Sm, color = Palette.Ink2)
            NumberText("${number(on.value)} ${of.unit}", style = Type.Xl.semibold)
        }
        Canvas(
            Modifier.fillMaxWidth().padding(top = 12.dp).height(with(density) { 174.dp + names.first().size.height.toDp() })
                .focusEdge(source, Corner.inner)
                .clearAndSetSemantics {
                    contentDescription = "กราฟ${of.label} ${thDate("${points.first().day}")} ถึง ${thDate("${points.last().day}")}"
                    stateDescription = say
                    progressBarRangeInfo = ProgressBarRangeInfo(picked.toFloat(), 0f..points.lastIndex.toFloat(), (points.size - 2).coerceAtLeast(0))
                    // with two days TalkBack asks for a part of a step
                    setProgress { v -> go(if (v > picked) maxOf(picked + 1, v.roundToInt()) else if (v < picked) minOf(picked - 1, v.roundToInt()) else picked) }
                }
                .onKeyEvent {
                    if (it.type != KeyEventType.KeyDown) false else when (it.key) {
                        Key.DirectionLeft -> go(picked - 1)
                        Key.DirectionRight -> go(picked + 1)
                        Key.MoveHome -> go(0)
                        Key.MoveEnd -> go(points.lastIndex)
                        else -> false
                    }
                }
                .focusable(interactionSource = source)
                .pointerInput(points) {
                    fun at(x: Float) { picked = points.indices.minBy { abs(xOf(it, size.width.toFloat()) - x) } }
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        val drag = awaitHorizontalTouchSlopOrCancellation(down.id) { c, _ -> c.consume(); at(c.position.x) }
                        if (drag != null) horizontalDrag(drag.id) { it.consume(); at(it.position.x) }
                        else if (currentEvent.changes.any { it.id == down.id && !it.pressed && !it.isConsumed }) at(down.position.x)
                    }
                },
        ) {
            val top = sides.first().size.height / 2f
            val under = size.height - names.first().size.height - 8.dp.toPx()
            val low = ticks.first()
            fun y(v: Double) = (under - (v - low) / (ticks.last() - low) * (under - top)).toFloat()
            ticks.forEachIndexed { i, t ->
                drawLine(Palette.Line, Offset(left, y(t)), Offset(size.width, y(t)), 1.dp.toPx())
                drawText(sides[i], topLeft = Offset(left - 10.dp.toPx() - sides[i].size.width, y(t) - sides[i].size.height / 2f))
            }
            val at = points.mapIndexed { i, p -> Offset(xOf(i, size.width), y(p.value)) }
            at[picked].let { drawLine(Palette.N300, Offset(it.x, top), Offset(it.x, under), 1.dp.toPx()) }
            drawPath(Path().apply { at.forEachIndexed { i, o -> if (i == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y) } }, Palette.SkyDeep, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            at.forEachIndexed { i, o ->
                // with many days only the one that is being read is marked
                if (points.size > 31 && i != picked) return@forEachIndexed
                val r = (if (i == picked) 6.dp else 4.dp).toPx()
                drawCircle(Color.White, r + 2.dp.toPx(), o)
                drawCircle(Palette.SkyDeep, r, o)
            }
            // a name at either end moves in, so it stays inside the card
            val starts = at.mapIndexed { i, o -> names[i].size.width.let { w -> (o.x - w / 2f).coerceIn(left, maxOf(left, size.width - w)) } }
            namedDays(starts.mapIndexed { i, x -> x + names[i].size.width / 2f }, names.maxOf { it.size.width } + 12.dp.toPx()).forEach { i ->
                drawText(names[i], topLeft = Offset(starts[i], size.height - names[i].size.height))
            }
        }
    }
}
