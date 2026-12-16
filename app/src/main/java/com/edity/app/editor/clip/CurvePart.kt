package com.edity.app.editor.clip

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.edity.app.core.generated.Clip
import com.edity.app.core.generated.CurvePoint
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.Chip
import com.edity.app.design.Corner
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.editor.engine.ToneCurve
import com.edity.app.editor.engine.look
import com.edity.app.editor.panels.ChipWrap
import com.edity.app.editor.panels.PanelHint
import com.edity.app.editor.panels.PanelPart
import com.edity.app.editor.room.EditorModel
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt

private fun line(vararg p: Pair<Double, Double>) = p.map { (x, y) -> CurvePoint(x, y) }
private val shapes = listOf(
    "คอนทราสต์" to line(0.0 to 0.0, 0.25 to 0.18, 0.75 to 0.82, 1.0 to 1.0),
    "สว่างขึ้น" to line(0.0 to 0.0, 0.5 to 0.62, 1.0 to 1.0),
    "มืดลง" to line(0.0 to 0.0, 0.5 to 0.38, 1.0 to 1.0),
    "ซีดแบบฟิล์ม" to line(0.0 to 0.08, 0.5 to 0.5, 1.0 to 0.94),
)
private val Side = 240.dp

/** The tone curve: dark at the left, light at the right. A point is dragged, a touch on an empty spot makes a new one */
@Composable
internal fun CurvePart(model: EditorModel, clip: Clip) {
    val pts = ToneCurve.tidy(clip.look.curve)
    fun write(list: List<CurvePoint>, live: Boolean) {
        val tidy = if (list.isEmpty()) emptyList() else ToneCurve.tidy(list)
        val edit = { c: Clip -> c.copy(filter = c.look.copy(curve = tidy.takeUnless { it.isEmpty() || it.size == 2 && ToneCurve.isStraight(it) }, preset = "custom")) }
        if (live) model.changeLive(clip.id, edit) else model.change(clip.id, edit)
    }
    PanelPart("เส้นโค้งโทน", action = if (clip.look.curve == null) null else "คืนเส้นตรง", onAction = { write(emptyList(), live = false) }) {
        ChipWrap { shapes.forEach { (name, shape) -> Chip(name, pts == shape, { write(shape, live = false) }) } }
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { CurveBox(model, pts) { write(it, live = true) } }
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            PanelHint("ซ้ายคือส่วนมืด ขวาคือส่วนสว่าง ดึงเส้นขึ้นให้สว่าง ดึงลงให้มืด", Modifier.weight(1f))
            PillButton("เพิ่มจุด", {
                // in the middle of the widest gap, on the line as it is now
                val i = (0 until pts.size - 1).maxBy { pts[it + 1].x - pts[it].x }
                val x = (pts[i].x + pts[i + 1].x) / 2
                write(pts + CurvePoint(x, ToneCurve.line(pts)(x)), live = false)
            }, kind = ButtonKind.Line, size = ButtonSize.Small, enabled = pts.size < 8)
        }
    }
}

@Composable
private fun CurveBox(model: EditorModel, pts: List<CurvePoint>, onChange: (List<CurvePoint>) -> Unit) {
    val points by rememberUpdatedState(pts)
    val change by rememberUpdatedState(onChange)
    val said = pts.joinToString(" ") { "ความสว่างเดิม ${(it.x * 100).roundToInt()} กลายเป็น ${(it.y * 100).roundToInt()}" }
    Canvas(
        Modifier.size(Side).background(Palette.N100, Corner.field).semantics { contentDescription = "เส้นโค้งโทน"; stateDescription = said }.pointerInput(Unit) {
            val s = size.width.toDouble()
            awaitEachGesture {
                val down = awaitFirstDown()
                down.consume()
                model.beginGesture()
                fun far(p: CurvePoint, x: Double, y: Double) = hypot(p.x - x, p.y - y)
                val x0 = down.position.x / s
                val y0 = (1 - down.position.y / s).coerceIn(0.0, 1.0)
                var held = points.indices.minBy { far(points[it], x0, y0) }
                if (far(points[held], x0, y0) * s >= 26.dp.toPx()) {
                    val at = x0.coerceIn(0.02, 0.98)
                    val more = ToneCurve.tidy(points + CurvePoint(at, y0))
                    held = more.indexOfFirst { abs(it.x - at) < 0.004 }
                    if (held >= 0) { model.buzz(); change(more) }
                }
                drag(down.id) { c ->
                    c.consume()
                    val now = points
                    if (held !in now.indices) return@drag
                    val y = (1 - c.position.y / s).coerceIn(0.0, 1.0)
                    // the two ends only go up and down; pulled out of the box a point is gone
                    val end = held == 0 || held == now.lastIndex
                    if (!end && (c.position.y < -44.dp.toPx() || c.position.y > s + 44.dp.toPx())) {
                        change(now.filterIndexed { i, _ -> i != held })
                        held = -1
                        model.buzz()
                    } else {
                        val x = if (end) now[held].x else (c.position.x / s).coerceIn(now[held - 1].x + 0.02, max(now[held - 1].x + 0.02, now[held + 1].x - 0.02))
                        change(now.mapIndexed { i, p -> if (i == held) CurvePoint(x, y) else p })
                    }
                }
                model.endGesture()
            }
        },
    ) {
        val s = size.width
        for (i in 1..3) {
            val at = s * i / 4
            drawLine(Palette.N200, Offset(at, 0f), Offset(at, s), 1.dp.toPx())
            drawLine(Palette.N200, Offset(0f, at), Offset(s, at), 1.dp.toPx())
        }
        drawLine(Palette.N300, Offset(0f, s), Offset(s, 0f), 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx())))
        val curve = ToneCurve.line(pts)
        val path = Path()
        for (i in 0..64) {
            val x = i / 64.0
            val y = ((1 - curve(x)) * s).toFloat()
            if (i == 0) path.moveTo(0f, y) else path.lineTo((x * s).toFloat(), y)
        }
        drawPath(path, Palette.Ink, style = Stroke(2.5.dp.toPx()))
        pts.forEach { q ->
            val at = Offset((q.x * s).toFloat(), ((1 - q.y) * s).toFloat())
            drawCircle(Palette.Card, 7.dp.toPx(), at)
            drawCircle(Palette.Ink, 7.dp.toPx(), at, style = Stroke(2.5.dp.toPx()))
        }
    }
}
