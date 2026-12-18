package com.edity.app.design

import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.ceil

/**
 * Things in a line that goes on in the next one, for what may stand in a card of [cards]. `FlowRow` does the same, but
 * asked beforehand how tall it will be it says too little, and cards as tall as each other have to ask.
 */
@Composable
internal fun Wrap(gap: Dp, modifier: Modifier = Modifier, lineGap: Dp = 0.dp, middle: Boolean = false, content: @Composable () -> Unit) =
    Layout(content, modifier, WrapPolicy(gap, lineGap, middle))

/** where the lines break: the first of each line, for things [widths] wide in [room] */
internal fun lineStarts(widths: List<Int>, gap: Int, room: Int): List<Int> {
    val starts = mutableListOf<Int>()
    var used = 0
    widths.forEachIndexed { i, w ->
        if (i == 0 || used + gap + w > room) { starts += i; used = w } else used += gap + w
    }
    return starts
}

private data class WrapPolicy(val gap: Dp, val lineGap: Dp, val middle: Boolean) : MeasurePolicy {
    /** what a gap takes of the room: up to the next pixel, as `FlowRow` counts it, so that lines break where they broke */
    private fun Density.room(gap: Dp) = ceil(gap.toPx()).toInt()

    override fun MeasureScope.measure(measurables: List<Measurable>, constraints: Constraints): MeasureResult {
        val things = measurables.map { it.measure(Constraints(maxWidth = constraints.maxWidth)) }
        val lines = lineStarts(things.map { it.width }, room(gap), constraints.maxWidth).let { s -> s.mapIndexed { i, from -> things.subList(from, s.getOrElse(i + 1) { things.size }) } }
        val tall = lines.map { l -> l.maxOf { it.height } }
        val width = lines.maxOfOrNull { l -> l.sumOf { it.width } + room(gap) * (l.size - 1) } ?: 0
        val height = tall.sum() + room(lineGap) * (lines.size - 1).coerceAtLeast(0)
        return layout(width.coerceIn(constraints.minWidth, constraints.maxWidth), height.coerceIn(constraints.minHeight, constraints.maxHeight)) {
            var y = 0
            lines.forEachIndexed { i, l ->
                var x = 0
                l.forEach { it.placeRelative(x, y + if (middle) Alignment.CenterVertically.align(it.height, tall[i]) else 0); x += it.width + gap.roundToPx() }
                y += tall[i] + lineGap.roundToPx()
            }
        }
    }

    private fun IntrinsicMeasureScope.height(things: List<IntrinsicMeasurable>, room: Int): Int {
        val widths = things.map { it.maxIntrinsicWidth(Constraints.Infinity).coerceAtMost(room) }
        val s = lineStarts(widths, room(gap), room)
        return s.mapIndexed { i, from -> (from until s.getOrElse(i + 1) { things.size }).maxOf { things[it].maxIntrinsicHeight(widths[it]) } }.sum() + room(lineGap) * (s.size - 1).coerceAtLeast(0)
    }

    override fun IntrinsicMeasureScope.minIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int) = height(measurables, width)
    override fun IntrinsicMeasureScope.maxIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int) = height(measurables, width)
    override fun IntrinsicMeasureScope.minIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int) = measurables.maxOfOrNull { it.minIntrinsicWidth(height) } ?: 0
    override fun IntrinsicMeasureScope.maxIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int) = measurables.sumOf { it.maxIntrinsicWidth(height) } + room(gap) * (measurables.size - 1).coerceAtLeast(0)
}
