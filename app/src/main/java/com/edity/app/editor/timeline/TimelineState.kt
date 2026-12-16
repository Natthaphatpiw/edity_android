package com.edity.app.editor.timeline

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Size
import com.edity.app.core.generated.Project
import com.edity.app.core.generated.TimelineTrack
import com.edity.app.editor.engine.TimeScale
import com.edity.app.editor.room.EditorModel

/** How far the rows are scrolled and what a finger is doing on the timeline. The playhead stays in the middle: time is the sideways scroll */
@Stable
internal class TimelineState {
    /** px */
    var size by mutableStateOf(Size.Zero)
    /** px in one dp */
    var dp = 1f
    var lift by mutableFloatStateOf(0f)
        private set
    /** where a dragged edge snapped to */
    var guide by mutableStateOf<Double?>(null)
    /** the clip that hangs on the finger */
    var held by mutableStateOf<String?>(null)

    fun scroll(to: Float, plan: TimelinePlan) { lift = to.coerceIn(0f, maxOf(0f, plan.height + plan.gap * 2 - room(plan))) }
    private fun room(plan: TimelinePlan) = size.height - plan.ruler

    /** a row comes into view */
    fun show(track: String, plan: TimelinePlan) {
        val r = plan.row(track) ?: return
        if (size.height <= 0) return
        if (r.y < lift) scroll(r.y - plan.gap, plan) else if (r.y + r.height > lift + room(plan)) scroll(r.y + r.height + plan.gap * 2 - room(plan), plan)
    }
}

/** Which row lies where, px from the top of the rows. The main row is the tall one, the way phone editors show it */
internal class TimelinePlan(p: Project, val dp: Float) {
    class Row(val track: TimelineTrack, val y: Float, val height: Float, val isEmpty: Boolean) {
        val id get() = track.id
        val isMain get() = track.kind == "video"
    }

    val ruler = RULER * dp
    val gap = GAP * dp
    val heads = HEADS * dp
    val rows: List<Row>
    val height: Float

    init {
        val used = p.clips.mapTo(HashSet()) { it.trackId }
        var y = gap
        rows = p.tracks.map { t -> Row(t, y, (when (t.kind) { "video" -> 60; "overlay" -> 46; else -> 40 }) * dp, t.id !in used).also { y += it.height + gap } }
        height = y
    }

    fun row(track: String) = rows.firstOrNull { it.id == track }
    val main get() = rows.firstOrNull { it.isMain }
    /** [y] from the top of the rows */
    fun at(y: Float) = rows.firstOrNull { y >= it.y - gap / 2 && y < it.y + it.height + gap / 2 }

    companion object {
        const val RULER = 30f
        const val GAP = 4f
        const val HEADS = 48f
    }
}

/** the whole clip across the screen */
internal fun EditorModel.showAll(state: TimelineState) {
    pause()
    pps = TimeScale.clamp((state.size.width / state.dp - TimelinePlan.HEADS * 2 - 24.0) / length.coerceAtLeast(0.1))
    seek(length / 2)
}
