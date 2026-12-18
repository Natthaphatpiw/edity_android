package com.edity.app.editor.room

import androidx.compose.foundation.focusable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalView
import com.edity.app.editor.engine.TimeScale
import com.edity.app.editor.stage.StageState
import com.edity.app.editor.timeline.TimelineState
import com.edity.app.editor.timeline.showAll

/** The website's keyboard shortcuts, for a phone or tablet with a keyboard. While somebody types in a field they all belong to the field, also the ones it has no use for */
@Composable
internal fun Modifier.editorKeys(model: EditorModel, stage: StageState, timeline: TimelineState, onFull: () -> Unit, onExport: () -> Unit): Modifier {
    val focus = remember { FocusRequester() }
    LaunchedEffect(model.panel) { if (model.panel == EditorPanel.Timeline) runCatching { focus.requestFocus() } }
    val view = LocalView.current
    return onKeyEvent { e -> e.type == KeyEventType.KeyDown && !view.onCheckIsTextEditor() && press(e, model, stage, timeline, onFull, onExport) }.focusRequester(focus).focusable()
}

private fun press(e: KeyEvent, model: EditorModel, stage: StageState, timeline: TimelineState, onFull: () -> Unit, onExport: () -> Unit): Boolean {
    fun go(by: Double) { model.pause(); model.seek(model.time + by) }
    fun look(by: Float) { stage.zoom(stage.zoom * by, Offset(stage.area.width / 2, stage.area.height / 2)); stage.settle() }
    val shift = e.isShiftPressed
    if (e.isCtrlPressed || e.isMetaPressed) when (e.key) {
        Key.B -> model.split()
        Key.D -> model.duplicate()
        Key.A -> model.select(model.project.clips.map { it.id })
        Key.C -> model.copy()
        Key.X -> model.cutOut()
        Key.V -> model.paste()
        Key.Z -> if (shift) model.redo() else model.undo()
        Key.Y -> model.redo()
        Key.Equals -> model.pps = TimeScale.clamp(model.pps * 1.25)
        Key.Minus -> model.pps = TimeScale.clamp(model.pps / 1.25)
        Key.F -> if (shift) onFull() else return false
        Key.E -> if (model.length > 0) onExport()
        else -> return false
    } else when (e.key) {
        Key.Spacebar -> model.toggle()
        Key.DirectionLeft -> if (shift) go(-1.0) else model.step(-1)
        Key.DirectionRight -> if (shift) go(1.0) else model.step(1)
        Key.Comma -> TimeScale.tick(model.pps).let { go(-it.step / it.minor) }
        Key.Period -> TimeScale.tick(model.pps).let { go(it.step / it.minor) }
        Key.DirectionUp -> model.jump(forward = false)
        Key.DirectionDown -> model.jump(forward = true)
        Key.MoveHome -> go(-model.time)
        Key.MoveEnd -> go(model.length)
        Key.S -> model.split()
        Key.Q -> model.cut(left = true)
        Key.W -> model.cut(left = false)
        Key.Delete, Key.Backspace -> if (model.selection.isNotEmpty()) model.delete() else return false
        Key.A -> model.blade = false
        Key.B -> model.blade = true
        Key.M -> model.addMarker()
        Key.Escape -> if (model.blade) model.blade = false else { model.choosing = false; model.select(emptyList()) }
        Key.Z -> if (shift) model.showAll(timeline) else return false
        Key.Equals -> look(1.25f)
        Key.Minus -> look(0.8f)
        Key.Zero -> stage.fit()
        Key.N -> model.snapping = !model.snapping
        Key.P -> model.magnet = !model.magnet
        else -> return false
    }
    return true
}
