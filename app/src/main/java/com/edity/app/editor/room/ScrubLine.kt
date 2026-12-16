package com.edity.app.editor.room

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.edity.app.design.Palette
import com.edity.app.editor.engine.TimeScale

/** A line to slide through the whole clip while a tool covers the timeline */
@Composable
internal fun ScrubLine(model: EditorModel, modifier: Modifier = Modifier) = Spacer(
    modifier.fillMaxWidth().height(32.dp)
        .semantics {
            contentDescription = "ตำแหน่งในคลิป"
            stateDescription = TimeScale.clock(model.time, 1)
            progressBarRangeInfo = ProgressBarRangeInfo(model.time.toFloat(), 0f..model.length.toFloat().coerceAtLeast(0.01f))
            setProgress { model.pause(); model.seek(it.toDouble()); true }
        }
        .pointerInput(model) {
            awaitEachGesture {
                val down = awaitFirstDown()
                fun to(x: Float, coarse: Boolean) = model.seek(model.length * (x / size.width).coerceIn(0f, 1f), coarse)
                model.pause()
                to(down.position.x, true)
                drag(down.id) { it.consume(); to(it.position.x, true) }
                // the finger is up: now the exact picture
                model.seek(model.time)
            }
        }
        .drawBehind {
            val part = if (model.length > 0) (model.time / model.length).toFloat().coerceIn(0f, 1f) else 0f
            val (thick, knob) = 4.dp.toPx() to 7.dp.toPx()
            val x = knob + (size.width - knob * 2) * part
            drawRoundRect(Palette.N300, Offset(0f, center.y - thick / 2), Size(size.width, thick), CornerRadius(thick))
            drawRoundRect(Palette.Ink, Offset(0f, center.y - thick / 2), Size(x, thick), CornerRadius(thick))
            drawCircle(Palette.Ink, knob, Offset(x, center.y))
        },
)
