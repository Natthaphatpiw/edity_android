package com.edity.app.editor.timeline

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import com.edity.app.core.generated.Clip
import com.edity.app.editor.engine.Keys
import com.edity.app.editor.engine.TimeScale
import com.edity.app.editor.engine.TimelineOps
import com.edity.app.editor.engine.clipsOn
import com.edity.app.editor.engine.end
import com.edity.app.editor.engine.inner
import com.edity.app.editor.engine.isLocked
import com.edity.app.editor.room.EditorModel
import com.edity.app.editor.room.EditorPanel
import com.edity.app.editor.room.Pull
import com.edity.app.editor.room.letGo
import com.edity.app.editor.room.split
import com.edity.app.editor.room.tap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min

/** Fingers on the timeline. Sideways moves through time, up and down through the rows; a grip trims; a long press lifts a clip; two fingers zoom */
internal fun Modifier.timelineTouch(model: EditorModel, state: TimelineState) = pointerInput(model, state) {
    coroutineScope { TimelineTouch(this, this@pointerInput, model, state).listen() }
}

private class TimelineTouch(private val scope: CoroutineScope, private val input: PointerInputScope, private val model: EditorModel, private val state: TimelineState) {
    private sealed interface Spot {
        class Grip(val clip: Clip, val pull: Pull) : Spot
        class Key(val clip: Clip, val t: Double) : Spot
        class Joint(val clip: Clip) : Spot
        class On(val clip: Clip) : Spot
        class Flag(val t: Double) : Spot
        data object Add : Spot
        data object Ruler : Spot
        data object Lane : Spot
    }

    private sealed interface Grab {
        data object None : Grab
        class Scrub(val from: Double) : Grab
        class Rows(val from: Float) : Grab
        class Drag(val clip: Clip, val pull: Pull, val others: List<Clip>, val snaps: DoubleArray, val off: Double) : Grab
        class Key(val clip: Clip, val t: Double) : Grab
        class Zoom(val from: Double) : Grab
    }

    private val dp = input.density
    private var grab: Grab = Grab.None
    private var finger = Offset.Zero
    private var snapped: Double? = null
    private var moving: Job? = null

    private val plan get() = TimelinePlan(model.project, dp)
    private val pps get() = model.pps * dp
    private fun time(x: Float) = model.time + (x - state.size.width / 2) / pps
    private fun x(t: Double) = state.size.width / 2 + (t - model.time) * pps

    private fun spot(at: Offset): Spot {
        val plan = plan
        if (at.y < plan.ruler + 4 * dp) {
            val near = model.project.markers.orEmpty().minByOrNull { abs(x(it.t) - at.x) }
            return if (near != null && abs(x(near.t) - at.x) < 20 * dp) Spot.Flag(near.t) else Spot.Ruler
        }
        val y = at.y - plan.ruler + state.lift
        val r = plan.at(y) ?: return Spot.Lane
        val here = model.project.clipsOn(r.id)
        val c = model.clip
        if (c != null && c.trackId == r.id && !r.track.locked && !model.choosing) {
            val a = x(c.start)
            val b = max(a + 4 * dp, x(c.end))
            val inner = min(12.0 * dp, (b - a) / 3)
            if (at.x > a - 32 * dp && at.x < a + inner) return Spot.Grip(c, Pull.Start)
            if (at.x > b - inner && at.x < b + 32 * dp) return Spot.Grip(c, Pull.End)
            if (y > r.y + r.height / 2) Keys.times(c).minByOrNull { abs(x(c.start + it) - at.x) }?.let { if (abs(x(c.start + it) - at.x) < 16 * dp) return Spot.Key(c, it) }
        }
        if (r.isMain) {
            here.zipWithNext { a, b -> if (jointShows(a, b, model.pps) && abs(x(b.start) - at.x) < 18 * dp) return Spot.Joint(b) }
            val end = x(here.lastOrNull()?.end ?: 0.0)
            if (at.x > end + 2 * dp && at.x < end + 60 * dp) return Spot.Add
        }
        return here.lastOrNull { x(it.start) - 2 * dp <= at.x && max(x(it.start) + 8 * dp, x(it.end)) >= at.x }?.let { Spot.On(it) } ?: Spot.Lane
    }

    suspend fun listen() = input.awaitEachGesture {
        val down = awaitFirstDown()
        // a finger on the glass stops what still rolls
        moving?.cancel()
        val start = down.position
        finger = start
        grab = Grab.None
        val speed = VelocityTracker().apply { addPointerInputChange(down) }
        val slop = viewConfiguration.touchSlop
        var began = false
        var pressed = false
        var spread = 0f
        val due = down.uptimeMillis + 300
        var last = down.uptimeMillis

        while (true) {
            val e: PointerEvent? = if (began || pressed) awaitPointerEvent() else withTimeoutOrNull(max(1L, due - last)) { awaitPointerEvent() }
            if (e == null) {
                pressed = true
                began = lift(start)
                continue
            }
            last = e.changes.maxOf { it.uptimeMillis }
            val on = e.changes.filter { it.pressed }
            if (on.size >= 2) {
                val (a, b) = on
                val wide = (a.position - b.position).getDistance()
                val g = grab
                if (g !is Grab.Zoom) {
                    drop(cancelled = true)
                    model.pause()
                    grab = Grab.Zoom(model.pps)
                    spread = max(wide, 40 * dp)
                } else model.pps = TimeScale.clamp(g.from * max(wide, 8 * dp) / spread)
                began = true
                e.changes.forEach { it.consume() }
                continue
            }
            if (on.isEmpty()) {
                e.changes.forEach { it.consume() }
                if (!began && !pressed) tapped(start) else if (grab is Grab.Scrub) roll(-speed.calculateVelocity().x) else drop()
                break
            }
            // one finger left after a zoom does nothing more
            if (grab is Grab.Zoom) continue
            val c = on.first()
            speed.addPointerInputChange(c)
            finger = c.position
            val moved = c.position - start
            if (!began) {
                if (pressed || moved.getDistance() < slop) continue
                began = true
                begin(start, moved)
            }
            c.consume()
            when (val g = grab) {
                is Grab.Scrub -> model.seek(g.from - moved.x / pps, coarse = true)
                is Grab.Rows -> state.scroll(g.from - moved.y, plan)
                else -> follow()
            }
        }
    }

    // ---- taps

    private fun tapped(at: Offset) {
        when (val s = spot(at)) {
            Spot.Ruler -> { model.pause(); model.seek(time(at.x)) }
            is Spot.Flag -> { model.pause(); model.seek(s.t); model.buzz() }
            Spot.Add -> model.panel = EditorPanel.Media
            is Spot.Joint -> {
                model.buzz()
                model.select(listOf(s.clip.id), reveal = true)
                model.panel = EditorPanel.Transitions
            }
            is Spot.Key -> { model.pause(); model.seek(s.clip.start + s.t) }
            is Spot.On -> touch(s.clip, at)
            is Spot.Grip -> touch(s.clip, at)
            Spot.Lane -> model.select(emptyList())
        }
    }

    private fun touch(c: Clip, at: Offset) = if (model.blade) model.split(c.id, time(at.x)) else { model.buzz(); model.tap(c.id) }

    // ---- dragging

    private fun begin(from: Offset, moved: Offset) {
        model.pause()
        when (val s = spot(from)) {
            is Spot.Grip -> take(s.clip, s.pull, from.x)
            is Spot.Key -> { grab = Grab.Key(s.clip, s.t); model.beginGesture() }
            else -> grab = if (abs(moved.x) >= abs(moved.y)) Grab.Scrub(model.time) else Grab.Rows(state.lift)
        }
    }

    /** a long press: true when there was a clip to lift */
    private fun lift(at: Offset): Boolean {
        val c = (spot(at) as? Spot.On)?.clip ?: return false
        if (model.project.isLocked(c)) {
            model.select(listOf(c.id))
            return false
        }
        model.pause()
        if (c.id !in model.selection) model.select(listOf(c.id))
        model.buzz()
        take(c, Pull.Move, at.x)
        return true
    }

    private fun take(c: Clip, pull: Pull, px: Float) {
        model.beginGesture()
        // several picked clips move together and stay on their rows
        val others = if (pull == Pull.Move) model.picked.filter { it.id != c.id && !model.project.isLocked(it) } else emptyList()
        grab = Grab.Drag(c, pull, others, TimelineOps.snapPoints(model.project, others.mapTo(hashSetOf(c.id)) { it.id }), (if (pull == Pull.End) c.end else c.start) - time(px))
        if (pull == Pull.Move) state.held = c.id
        snapped = null
        pullAlong()
    }

    /** the dragged thing goes where the finger is now */
    private fun follow() {
        when (val g = grab) {
            is Grab.Key -> {
                val want = (time(finger.x) - g.clip.start).coerceIn(0.0, g.clip.duration)
                val head = g.clip.inner(model.time)
                val to = if (model.snapping && abs(want - head) * model.pps < 6) head else want
                val base = model.gestureBase
                model.live { TimelineOps.change(base, g.clip.id) { Keys.move(it, g.t, TimeScale.round(to)) } }
            }
            is Grab.Drag -> drag(g)
            else -> {}
        }
    }

    private fun drag(g: Grab.Drag) {
        val base = model.gestureBase
        val c = g.clip
        val want = TimeScale.round(time(finger.x) + g.off)
        fun near(t: Double) = if (model.snapping) TimelineOps.snap(g.snaps + model.time, t, 8 / model.pps) else null
        if (g.pull != Pull.Move) {
            val s = near(want)
            show(s)
            model.live { if (g.pull == Pull.Start) TimelineOps.trimStart(base, c.id, s ?: want) else TimelineOps.trimEnd(base, c.id, s ?: want) }
            return
        }
        var start = max(0.0, want)
        val head = near(start)
        val tail = if (head == null) near(start + c.duration) else null
        if (head != null) start = head else if (tail != null) start = max(0.0, tail - c.duration)
        show(head ?: tail)
        val by = max(start - c.start, -(g.others.minOfOrNull { it.start }?.let { min(it, c.start) } ?: c.start))
        val over = if (g.others.isEmpty()) plan.at(finger.y - plan.ruler + state.lift)?.track else null
        val row = if (over != null && !over.locked && TimelineOps.takes(over.kind, c)) over.id else c.trackId
        val ids = g.others.mapTo(HashSet()) { it.id }
        model.live { base.copy(clips = base.clips.map { if (it.id == c.id) it.copy(start = it.start + by, trackId = row) else if (it.id in ids) it.copy(start = it.start + by) else it }) }
    }

    private fun show(t: Double?) {
        if (t != null && t != snapped) model.buzz()
        snapped = t
        state.guide = t
    }

    private fun drop(cancelled: Boolean = false) {
        moving?.cancel()
        when (val g = grab) {
            is Grab.Drag -> if (cancelled) model.cancelGesture() else model.letGo(listOf(g.clip.id) + g.others.map { it.id }, g.pull, g.clip.trackId)
            is Grab.Key -> if (cancelled) model.cancelGesture() else model.endGesture()
            else -> {}
        }
        grab = Grab.None
        state.held = null
        state.guide = null
        snapped = null
        state.scroll(state.lift, plan)
        // the exact picture of where it came to rest
        model.seek(model.time)
    }

    // ---- rolling on, and pulling the timeline along at the edges

    private suspend fun frames(step: (Double) -> Boolean) {
        var last = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            if (!step(min(0.05, (now - last) / 1e9))) return
            last = now
        }
    }

    private fun roll(from: Float) {
        grab = Grab.None
        moving = scope.launch {
            var v = from.toDouble()
            try {
                if (abs(v) > 60 * dp) frames { dt ->
                    val was = model.time
                    model.seek(was + v * dt / pps, coarse = true)
                    v *= exp(-dt * 3.4)
                    abs(v) > 24 * dp && model.time != was && !model.playing
                }
            } finally { if (!model.playing) model.seek(model.time) }
        }
    }

    private fun pullAlong() {
        moving = scope.launch {
            frames { dt ->
                val edge = 46 * dp
                val w = state.size.width
                val push = if (finger.x < edge) finger.x - edge else if (finger.x > w - edge) finger.x - (w - edge) else 0f
                // up and down too, when there are more rows than fit
                val down = if (state.held == null) 0 else if (finger.y > state.size.height - 24 * dp) 1 else if (finger.y < plan.ruler + 14 * dp) -1 else 0
                if (down != 0) state.scroll(state.lift + down * 160 * dp * dt.toFloat(), plan)
                if (push != 0f) model.seek(model.time + push * 9 * dt / pps, coarse = true)
                if (push != 0f || down != 0) follow()
                true
            }
        }
    }
}
