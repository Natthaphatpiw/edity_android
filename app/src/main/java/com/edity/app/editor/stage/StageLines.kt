package com.edity.app.editor.stage

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import com.edity.app.design.Palette
import com.edity.app.design.Type
import com.edity.app.editor.EditorCatalog
import com.edity.app.editor.draw.LayerBox
import com.edity.app.editor.engine.isLocked
import com.edity.app.editor.room.ClipTab
import com.edity.app.editor.room.EditorModel
import com.edity.app.editor.room.EditorPanel
import kotlin.math.max

/** What lies over the picture while editing: the line and handles of the picked layer, its mask, the centre guides and the safe zones */
@Composable
internal fun StageLines(model: EditorModel, stage: StageState, modifier: Modifier = Modifier) {
    val fixed = Density(LocalDensity.current.density)
    val measurer = rememberTextMeasurer()
    Canvas(modifier) {
        val frame = stage.frame(model.project.aspectRatio)
        if (frame.width < 2) return@Canvas
        val dp = density
        model.safeView?.let { if (model.project.aspectRatio == "9:16") safeZones(it.area, frame, measurer, fixed) }
        if (stage.guideX) drawRect(Palette.Sky, Offset(frame.center.x - 0.75f * dp, frame.top), Size(1.5f * dp, frame.height))
        if (stage.guideY) drawRect(Palette.Sky, Offset(frame.left, frame.center.y - 0.75f * dp), Size(frame.width, 1.5f * dp))
        if (model.playing || model.picking) return@Canvas
        for (b in stage.boxes) {
            if (b.id !in model.selection) continue
            val box = b.on(frame)
            outline(box, false, Color.White.copy(alpha = 0.8f), 4 * dp)
            outline(box, false, Palette.Sky, 2 * dp)
            val c = model.clip ?: continue
            if (model.project.isLocked(c)) continue
            val h = StageHandles(box, size, HANDLE_EDGE * dp)
            knob(h.scale) { at, s -> // two arrows apart
                drawLine(Palette.Ink, at - Offset(s, s), at + Offset(s, s), 1.8f * dp, StrokeCap.Round)
                for (k in listOf(-1f, 1f)) { drawLine(Palette.Ink, at + Offset(s * k, s * k), at + Offset(s * k, 0f), 1.8f * dp, StrokeCap.Round); drawLine(Palette.Ink, at + Offset(s * k, s * k), at + Offset(0f, s * k), 1.8f * dp, StrokeCap.Round) }
            }
            knob(h.turn) { at, s ->
                val r = s * 1.15f
                drawArc(Palette.Ink, -30f, 285f, false, at - Offset(r, r), Size(r * 2, r * 2), style = Stroke(1.8f * dp, cap = StrokeCap.Round))
                val tip = at + Offset(r * 0.87f, -r * 0.5f)
                drawLine(Palette.Ink, tip, tip + Offset(0.5f * dp, -4 * dp), 1.8f * dp, StrokeCap.Round)
                drawLine(Palette.Ink, tip, tip + Offset(-4 * dp, 0f), 1.8f * dp, StrokeCap.Round)
            }
            val m = c.mask
            if (m != null && model.panel == EditorPanel.Clip && model.tab == ClipTab.Adjust) {
                val shape = MaskOnStage(m, c, box)
                outline(shape.box, shape.isOval, Palette.Ink.copy(alpha = 0.6f), 4 * dp)
                outline(shape.box, shape.isOval, Color.White, 2 * dp, dashed = true)
                drawCircle(Palette.Ink, 12 * dp, shape.corner)
                drawCircle(Color.White, 10 * dp, shape.corner)
            }
        }
    }
}

private fun DrawScope.outline(b: LayerBox, oval: Boolean, colour: Color, width: Float, dashed: Boolean = false) = rotate(b.rotation.toFloat(), b.mid) {
    val at = Offset((b.x - b.w / 2).toFloat(), (b.y - b.h / 2).toFloat())
    val size = Size(b.w.toFloat(), b.h.toFloat())
    val style = Stroke(width, pathEffect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(6 * density, 4 * density)) else null)
    if (oval) drawOval(colour, at, size, style = style) else drawRect(colour, at, size, style = style)
}

private fun DrawScope.knob(at: Offset, sign: DrawScope.(Offset, Float) -> Unit) {
    drawCircle(Palette.Sky, 15 * density, at)
    drawCircle(Color.White, 13.5f * density, at)
    sign(at, 4.5f * density)
}

/** the parts of a 9:16 clip that an app's own buttons and captions cover, and the 3:4 a profile grid shows */
private fun DrawScope.safeZones(a: EditorCatalog.SafeArea, f: Rect, measurer: TextMeasurer, fixed: Density) {
    val dash = Stroke(density, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4 * density, 3 * density)))
    fun band(x: Double, y: Double, w: Double, h: Double) {
        if (w <= 0 || h <= 0) return
        val at = f.topLeft + Offset((x * f.width).toFloat(), (y * f.height).toFloat())
        val s = Size((w * f.width).toFloat(), (h * f.height).toFloat())
        drawRect(Palette.Bad.copy(alpha = 0.15f), at, s)
        drawRect(Palette.Bad.copy(alpha = 0.8f), at, s, style = dash)
    }
    val low = 1 - a.bottom
    val from = max(a.top, a.rightFrom)
    band(0.0, 0.0, 1.0, a.top)
    band(0.0, low, 1.0, a.bottom)
    band(0.0, a.top, a.left, low - a.top)
    band(1 - a.right, from, a.right, low - from)
    a.corner?.let { (x, y) -> band(0.0, a.top, x, y - a.top) }
    drawRect(Color.White.copy(alpha = 0.8f), f.topLeft + Offset(0f, f.height * 0.125f), Size(f.width, f.height * 0.75f), style = dash)
    val words = measurer.measure("กรอบปกโปรไฟล์", Type.Xs, density = fixed)
    val at = f.topLeft + Offset(4 * density, f.height * 0.875f + 2 * density)
    drawRoundRect(Palette.Ink.copy(alpha = 0.7f), at, Size(words.size.width + 8 * density, words.size.height + 2 * density), CornerRadius(4 * density))
    drawText(words, Color.White, at + Offset(4 * density, density))
}
