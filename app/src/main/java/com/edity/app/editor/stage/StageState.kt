package com.edity.app.editor.stage

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import com.edity.app.core.generated.Clip
import com.edity.app.core.generated.ClipMask
import com.edity.app.editor.draw.LayerBox
import com.edity.app.editor.engine.frameOf
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/** How the picture lies in the player, and what is under the fingers there. Everything in px of the player */
@Stable
internal class StageState {
    var area by mutableStateOf(Size.Zero)
    /** 1 = the whole picture fits */
    var zoom by mutableFloatStateOf(1f)
        private set
    private var shift by mutableStateOf(Offset.Zero)
    /** layers on the frame that shows, lowest first, in shares of the frame */
    var boxes by mutableStateOf(emptyList<LayerBox>())
    var guideX by mutableStateOf(false)
    var guideY by mutableStateOf(false)
    /** the picture asked for is still being read */
    var waiting by mutableStateOf(false)

    val fits get() = zoom == 1f && shift == Offset.Zero
    val label get() = if (fits) "พอดีจอ" else "${(zoom * 100).roundToInt()}%"

    fun frame(shape: String): Rect {
        val (w, h) = frameOf(shape)
        if (area.width <= 0 || area.height <= 0) return Rect.Zero
        val s = min(area.width / w, area.height / h) * zoom
        return Rect(Offset((area.width - w * s) / 2 + shift.x, (area.height - h * s) / 2 + shift.y), Size(w * s, h * s))
    }

    /** zooms around a point that stays under the fingers */
    fun zoom(to: Float, around: Offset) {
        val next = to.coerceIn(0.25f, 16f)
        val f = next / zoom
        val mid = Offset(area.width / 2, area.height / 2)
        zoom = next
        shift = (mid + shift - around) * f + around - mid
        hold()
    }

    fun move(by: Offset) { shift += by; hold() }

    /** some of the picture always stays in sight */
    private fun hold() {
        val x = area.width * max(0.5f, zoom * 0.6f)
        val y = area.height * max(0.5f, zoom * 0.6f)
        shift = Offset(shift.x.coerceIn(-x, x), shift.y.coerceIn(-y, y))
    }

    /** close to the whole picture means the whole picture */
    fun settle() { if (abs(zoom - 1) < 0.04f) fit() }
    fun fit() { zoom = 1f; shift = Offset.Zero }
}

/** a layer's box on a picture that lies at [frame], px */
internal fun LayerBox.on(frame: Rect) = LayerBox(id, frame.left + x * frame.width, frame.top + y * frame.height, w * frame.width, h * frame.width, rotation)

/** a point given in the box's own directions from its middle */
internal fun LayerBox.point(dx: Double, dy: Double): Offset {
    val r = rotation * PI / 180
    return Offset((x + dx * cos(r) - dy * sin(r)).toFloat(), (y + dx * sin(r) + dy * cos(r)).toFloat())
}

internal val LayerBox.mid get() = Offset(x.toFloat(), y.toFloat())
internal fun LayerBox.holds(p: Offset, slack: Float = 0f) = holds(p.x.toDouble(), p.y.toDouble(), slack.toDouble())
internal fun LayerBox.inner(p: Offset) = inner(p.x.toDouble(), p.y.toDouble())

/** the two handles of a picked layer: just outside its lower corners, so a small text stays readable, but never off the player */
internal class StageHandles(box: LayerBox, area: Size, edge: Float) {
    private fun held(p: Offset, a: Size, e: Float) = Offset(p.x.coerceIn(e, max(e, a.width - e)), p.y.coerceIn(e, max(e, a.height - e)))
    val scale = held(box.point(box.w / 2 + edge, box.h / 2 + edge), area, edge)
    val turn = held(box.point(-box.w / 2 - edge, box.h / 2 + edge), area, edge)
}

/** the mask of a clip on the picture: its box, and the corner that sizes it */
internal class MaskOnStage(m: ClipMask, c: Clip, on: LayerBox) {
    private val at = on.point(((if (c.flipH == true) 1 - m.x else m.x) - 0.5) * on.w, ((if (c.flipV == true) 1 - m.y else m.y) - 0.5) * on.h)
    val box = LayerBox(c.id, at.x.toDouble(), at.y.toDouble(), m.w * on.w, m.h * on.h, on.rotation)
    val isOval = m.shape == "ellipse"
    val corner get() = box.point(box.w / 2, box.h / 2)
}
