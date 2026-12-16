package com.edity.app.editor.timeline

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.toSize
import com.edity.app.design.Palette
import com.edity.app.editor.engine.TimeScale
import com.edity.app.editor.engine.track
import com.edity.app.editor.room.EditorModel

/** The rows with the playhead standing in the middle */
@Composable
internal fun TimelineBox(model: EditorModel, state: TimelineState, modifier: Modifier = Modifier) {
    val dp = LocalDensity.current.density
    fun plan() = TimelinePlan(model.project, dp)
    LaunchedEffect(model.selection) { if (state.held == null) model.clip?.let { state.show(it.trackId, plan()) } }
    LaunchedEffect(model.project.tracks.size) { state.scroll(state.lift, plan()) }
    Box(modifier.clipToBounds().onSizeChanged {
        state.size = it.toSize(); state.dp = dp
        plan().let { p -> state.scroll(state.lift, p); p.main?.let { m -> state.show(m.id, p) } }
    }) {
        TimelineCanvas(model, state, Modifier.fillMaxSize().timelineTouch(model, state).reading(model))
        Canvas(Modifier.fillMaxSize()) {
            val x = size.width / 2
            drawRoundRect(Palette.Ink, Offset(x - dp, 20 * dp), Size(2 * dp, size.height - 22 * dp), CornerRadius(dp))
            drawRoundRect(Palette.Ink, Offset(x - 5 * dp, 20 * dp), Size(10 * dp, 13 * dp), CornerRadius(3.5f * dp))
        }
        RowHeads(model, state)
    }
}

/** For TalkBack the timeline is one slider through time, and the clips are its actions */
private fun Modifier.reading(model: EditorModel) = semantics {
    val here = model.project.clips.filter { it.start <= model.time && model.time < it.start + it.duration }
    contentDescription = "ไทม์ไลน์ อยู่ที่ ${TimeScale.clock(model.time, 1)} จาก ${TimeScale.clock(model.length, 1)}" + (model.clip?.let { " เลือกอยู่ ${it.title(model.project)}" } ?: "")
    progressBarRangeInfo = ProgressBarRangeInfo(model.time.toFloat(), 0f..model.length.toFloat().coerceAtLeast(0.01f))
    setProgress { model.pause(); model.seek(it.toDouble()); true }
    customActions = here.take(12).map { c -> CustomAccessibilityAction("เลือก ${model.project.track(c.trackId)?.name.orEmpty()} ${c.title(model.project)}") { model.select(listOf(c.id)); true } }
}
