package com.edity.app.editor.stage

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import com.edity.app.core.generated.Clip
import com.edity.app.editor.Editor
import com.edity.app.editor.draw.LayerBox
import com.edity.app.editor.engine.FirstKey
import com.edity.app.editor.engine.Keys
import com.edity.app.editor.engine.TimelineOps
import com.edity.app.editor.engine.clip
import com.edity.app.editor.engine.inner
import com.edity.app.editor.engine.isLocked
import com.edity.app.editor.engine.isPlaced
import com.edity.app.editor.engine.isText
import com.edity.app.editor.engine.main
import com.edity.app.editor.room.ClipTab
import com.edity.app.editor.room.EditorModel
import com.edity.app.editor.room.EditorPanel
import com.edity.app.editor.room.open
import com.edity.app.editor.room.tap
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.max
import kotlin.math.round
import kotlin.math.roundToInt

/** One finger moves what is picked or pulls its handles, two fingers zoom and move the picture itself, a tap picks a layer */
internal fun Modifier.stageTouch(model: EditorModel, stage: StageState) = pointerInput(model, stage) { StageTouch(this, model, stage).listen() }

private class StageTouch(private val input: PointerInputScope, private val model: EditorModel, private val stage: StageState) {
    private sealed interface Grab {
        data object None : Grab
        class Move(val clip: Clip, val lt: Double) : Grab
        class Scale(val clip: Clip, val lt: Double, val from: Double) : Grab
        class Turn(val clip: Clip, val lt: Double, val from: Double) : Grab
        class Mask(val clip: Clip) : Grab
        class MaskSize(val clip: Clip) : Grab
    }

    private val dp = input.density
    private var grab: Grab = Grab.None
    private var from = Offset.Zero
    private var tappedAt = 0L

    private val place get() = stage.frame(model.project.aspectRatio)
    private val picked: LayerBox? get() = model.clip?.let { c -> stage.boxes.firstOrNull { it.id == c.id } }?.on(place)

    private fun layer(at: Offset, wanted: (Clip) -> Boolean = { true }): Clip? {
        val f = place
        return stage.boxes.asReversed().firstNotNullOfOrNull { b -> if (b.on(f).holds(at, 6 * dp)) model.project.clip(b.id)?.takeIf(wanted) else null }
    }

    suspend fun listen() = input.awaitEachGesture {
        val down = awaitFirstDown()
        from = down.position
        grab = Grab.None
        var began = false
        var two = false
        var wide = 0f
        var mid = Offset.Zero
        while (true) {
            val e = awaitPointerEvent()
            val on = e.changes.filter { it.pressed }
            if (on.size >= 2) {
                val (a, b) = on
                val d = max((a.position - b.position).getDistance(), 10 * dp)
                val m = (a.position + b.position) / 2f
                if (!two) {
                    two = true
                    release(cancelled = true)
                } else {
                    stage.move(m - mid)
                    stage.zoom(stage.zoom * d / wide, m)
                }
                wide = d
                mid = m
                e.changes.forEach { it.consume() }
                continue
            }
            if (on.isEmpty()) {
                if (two) stage.settle() else if (began) release() else tapped(from, down.uptimeMillis)
                break
            }
            if (two) continue
            val p = on.first().position
            if (!began) {
                if ((p - from).getDistance() < viewConfiguration.touchSlop) continue
                began = true
                grab = begin(from)
                if (grab != Grab.None) {
                    // the moment a value is written to must stand still
                    if (!model.clip?.keys.isNullOrEmpty()) model.pause()
                    model.beginGesture()
                }
            }
            on.first().consume()
            drag(p)
        }
    }

    private fun release(cancelled: Boolean = false) {
        if (grab != Grab.None) if (cancelled) model.cancelGesture() else model.endGesture()
        grab = Grab.None
        stage.guideX = false
        stage.guideY = false
    }

    private fun tapped(at: Offset, time: Long) {
        if (model.picking) return pickColour(at)
        val twice = time - tappedAt < 320
        tappedAt = time
        val hit = layer(at) ?: return model.select(emptyList())
        if (twice && hit.isText) {
            model.select(listOf(hit.id))
            return model.open(ClipTab.Text)
        }
        if (model.choosing || model.selection != listOf(hit.id)) model.tap(hit.id) else model.select(emptyList())
    }

    private fun near(a: Offset, b: Offset) = (a - b).getDistance() < 28 * dp
    private fun angle(p: Offset, b: LayerBox) = atan2(p.y - b.y, p.x - b.x)

    private fun begin(p: Offset): Grab {
        val c = model.clip
        val box = picked
        if (c != null && box != null && !model.project.isLocked(c)) {
            val lt = c.inner(model.time)
            val m = c.mask
            if (m != null && model.panel == EditorPanel.Clip && model.tab == ClipTab.Adjust) {
                val r = MaskOnStage(m, c, box)
                if (near(p, r.corner)) return Grab.MaskSize(c)
                if (r.box.holds(p)) return Grab.Mask(c)
            }
            if (c.isPlaced) {
                val h = StageHandles(box, stage.area, HANDLE_EDGE * dp)
                if (near(p, h.scale)) return Grab.Scale(c, lt, max(8.0, (p - box.mid).getDistance().toDouble()))
                if (near(p, h.turn)) return Grab.Turn(c, lt, angle(p, box))
                if (box.holds(p, 10 * dp)) return Grab.Move(c, lt)
            }
        }
        val main = model.project.main.id
        val hit = layer(p) { it.trackId != main && it.isPlaced } ?: return Grab.None
        if (model.project.isLocked(hit)) return Grab.None
        model.select(listOf(hit.id))
        return Grab.Move(hit, hit.inner(model.time))
    }

    private fun drag(p: Offset) {
        val f = place
        when (val g = grab) {
            Grab.None -> {}
            is Grab.Move -> {
                val was = Keys.place(g.clip, g.lt)
                var x = was.x + (p.x - from.x) / f.width
                var y = was.y + (p.y - from.y) / f.height
                val gx = abs(x - 0.5) < 0.012
                val gy = abs(y - 0.5) < 0.012
                if (gx) x = 0.5
                if (gy) y = 0.5
                if (gx && !stage.guideX || gy && !stage.guideY) model.buzz()
                stage.guideX = gx
                stage.guideY = gy
                write(g.clip, g.lt, mapOf("x" to x, "y" to y))
            }
            is Grab.Scale -> picked?.let { box ->
                write(g.clip, g.lt, mapOf("scale" to (Keys.place(g.clip, g.lt).scale * (p - box.mid).getDistance() / g.from).coerceIn(0.1, 6.0)))
            }
            is Grab.Turn -> picked?.let { box ->
                var deg = Math.IEEEremainder(Keys.place(g.clip, g.lt).rotation + (angle(p, box) - g.from) * 180 / PI, 360.0)
                val quarter = round(deg / 90) * 90
                if (abs(deg - quarter) < 3) {
                    if (model.project.clip(g.clip.id)?.let { Keys.shown(it, "rotation", g.lt) } != quarter) model.buzz()
                    deg = quarter
                }
                write(g.clip, g.lt, mapOf("rotation" to round(deg)))
            }
            is Grab.Mask -> picked?.let { box ->
                val (ax, ay) = box.inner(from)
                val (bx, by) = box.inner(p)
                val was = g.clip.mask ?: return
                val dx = (bx - ax) / box.w * if (g.clip.flipH == true) -1 else 1
                val dy = (by - ay) / box.h * if (g.clip.flipV == true) -1 else 1
                model.changeLive(g.clip.id) { c -> c.copy(mask = c.mask?.copy(x = (was.x + dx).coerceIn(0.0, 1.0), y = (was.y + dy).coerceIn(0.0, 1.0))) }
            }
            is Grab.MaskSize -> picked?.let { box ->
                val r = MaskOnStage(g.clip.mask ?: return, g.clip, box)
                val (qx, qy) = box.inner(p)
                val (mx, my) = box.inner(r.box.mid)
                model.changeLive(g.clip.id) { c -> c.copy(mask = c.mask?.copy(w = (abs(qx - mx) * 2 / box.w).coerceIn(0.02, 1.5), h = (abs(qy - my) * 2 / box.h).coerceIn(0.02, 1.5))) }
            }
        }
    }

    private fun write(c: Clip, lt: Double, values: Map<String, Double>) = model.changeLive(c.id) { Keys.write(it, lt, values) }

    /** the colour under the finger, from the frame as it is without the key */
    private fun pickColour(at: Offset) {
        val c = model.clip ?: return
        val f = place
        if (!f.contains(at)) return
        model.picking = false
        val bare = TimelineOps.change(model.project, c.id) { it.copy(chroma = null) }
        model.scope.launch {
            val b = runCatching { Editor.picture(bare, model.time, 960) }.getOrNull() ?: return@launch model.say("อ่านสีจากภาพไม่ได้")
            val x = ((at.x - f.left) / f.width * b.width).roundToInt().coerceIn(1, b.width - 2)
            val y = ((at.y - f.top) / f.height * b.height).roundToInt().coerceIn(1, b.height - 2)
            val px = IntArray(9).also { b.getPixels(it, 0, 3, x - 1, y - 1, 3, 3) }
            val colour = "#" + listOf(16, 8, 0).joinToString("") { s -> "%02x".format(px.sumOf { it shr s and 255 } / 9) }
            model.buzz()
            model.change(c.id) { it.copy(chroma = (it.chroma ?: FirstKey).copy(color = colour)) }
            model.say("ลบสี $colour แล้ว ถ้ายังเหลือขอบให้เพิ่ม “ช่วงสีที่ลบ”")
        }
    }
}

/** the handles' middle stays this far inside the player, dp */
internal const val HANDLE_EDGE = 18f
