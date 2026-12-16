package com.edity.app.design

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.progressSemantics
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * A slider with an ink track. A tap jumps, a sideways drag moves, and an up-or-down drag still scrolls the page.
 * [step] 0 moves freely; [valueText] is shown at the right and read by TalkBack. [onDone] fires when the finger lifts.
 */
@Composable
fun Slider(
    value: Float,
    onChange: (Float) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    range: ClosedFloatingPointRange<Float> = 0f..100f,
    step: Float = 1f,
    valueText: String = value.roundToInt().toString(),
    enabled: Boolean = true,
    showLabel: Boolean = true,
    onDone: () -> Unit = {},
) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
        if (showLabel) Text(label, Modifier.widthIn(min = 64.dp, max = 120.dp), style = Type.Sm, color = Palette.N700, maxLines = 1)
        val change by rememberUpdatedState(onChange)
        val done by rememberUpdatedState(onDone)
        val span = range.endInclusive - range.start
        fun snap(v: Float) = (if (step <= 0f) v else range.start + ((v - range.start) / step).roundToInt() * step).coerceIn(range.start, range.endInclusive)
        val part = if (span <= 0f) 0f else ((value - range.start) / span).coerceIn(0f, 1f)
        Box(
            Modifier
                .weight(1f)
                .height(44.dp)
                .semantics {
                    contentDescription = label
                    stateDescription = valueText
                    setProgress { change(snap(it)); done(); true }
                }
                .progressSemantics(value, range)
                .focusable(enabled)
                .pointerInput(enabled, range, step) {
                    if (!enabled) return@pointerInput
                    val knob = 11.dp.toPx()
                    fun at(x: Float) = change(snap(range.start + ((x - knob) / (size.width - knob * 2)).coerceIn(0f, 1f) * span))
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        val drag = awaitHorizontalTouchSlopOrCancellation(down.id) { c, _ -> c.consume(); at(c.position.x) }
                        if (drag != null) {
                            horizontalDrag(drag.id) { it.consume(); at(it.position.x) }
                            done()
                        } else if (currentEvent.changes.any { it.id == down.id && !it.pressed && !it.isConsumed }) {
                            at(down.position.x)
                            done()
                        }
                    }
                },
        ) {
            val ink = if (enabled) Palette.Ink else Palette.N400
            Spacer(
                Modifier.fillMaxWidth().height(44.dp).drawBehind {
                    val knob = 11.dp.toPx()
                    val thick = 6.dp.toPx()
                    val x = knob + part * (size.width - knob * 2)
                    drawRoundRect(Palette.N200, Offset(0f, center.y - thick / 2), Size(size.width, thick), CornerRadius(thick))
                    drawRoundRect(ink, Offset(0f, center.y - thick / 2), Size(x, thick), CornerRadius(thick))
                    drawCircle(Color.White, knob + 2.dp.toPx(), Offset(x, center.y))
                    drawCircle(ink, knob, Offset(x, center.y))
                },
            )
        }
        NumberText(valueText, Modifier.widthIn(min = 40.dp), style = Type.Sm.medium, align = TextAlign.End)
    }
}
