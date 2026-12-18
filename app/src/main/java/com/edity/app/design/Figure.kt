package com.edity.app.design

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.layer.CompositingStrategy
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.IntSize
import kotlin.math.ceil

/**
 * How the parts of น้อง Edity stand in one moment: the website's `Pose`, as far as walking and standing need it.
 * Degrees and picture px; a swing is positive towards the right, up is negative. It is written over again for every
 * picture, so nothing is made anew sixty times a second.
 */
internal class FigurePose {
    var legL = 0f
    var legR = 0f
    var liftL = 0f
    var liftR = 0f
    var bodyY = 0f
    var bodyRot = 0f
    /** 0 open, 1 shut */
    var blink = 0f
    /** where the pupils point, -1 to 1 */
    var lookX = 0f
    var lookY = 0f
    /** the two lime dashes: 1 as drawn, above 1 they pop */
    var sparks = 1f
    /** 1 looks to the right, -1 to the left, between them it is turning */
    var turn = 1f
}

/** The figure in numbers. Its own origin is the ground between its feet, which stands in the middle of the box's lower edge */
internal object Figure {
    private const val FOOT_X = 225f
    private const val FOOT_Y = 508f
    /** as much on both sides of the feet, so it can turn around in its box */
    private const val HALF = 267f
    private const val HIGH = 510f
    const val RATIO = 2 * HALF / HIGH
    /** picture px across the box: what one dp of the figure is worth */
    const val WIDE = 2 * HALF

    private val Ink = Palette.Ink
    private fun path(d: String) = PathParser().parsePathString(d).toPath()
    private val body = path(FigureData.BODY)
    private val legL = path(FigureData.LEG_L)
    private val legR = path(FigureData.LEG_R)
    private val smile = path(FigureData.SMILE)
    private val smileLight = path(FigureData.SMILE_LIGHT)

    private val bodyFill = Brush.linearGradient(0f to Color(0xFF4ABBFF), 0.55f to Color(0xFF2FB6FD), 1f to Color(0xFF0CCBFC), start = Offset(250f, 0f), end = Offset(216f, 467f))
    private val legFill = Brush.verticalGradient(0f to Color(0xFF1795E4), 0.45f to Color(0xFF2CB3FB), 1f to Color(0xFF12BEF8), startY = 404f, endY = 509f)

    /** light and shade of the brand picture as soft spots on the flat body */
    private class Spot(val x: Float, val y: Float, val rx: Float, val ry: Float, color: Long, strength: Float) {
        val fill = Color(color).let { c -> Brush.radialGradient(0f to c.copy(alpha = strength), 0.5f to c.copy(alpha = strength / 2), 1f to c.copy(alpha = 0f), center = Offset(x, y), radius = rx) }
    }
    private val spots = listOf(
        Spot(122f, 66f, 98f, 122f, 0xFFE9F8FF, 0.46f), Spot(6f, 226f, 118f, 88f, 0xFFD6F6FF, 0.6f), Spot(70f, 418f, 84f, 74f, 0xFF7CF3FF, 0.6f),
        Spot(346f, 404f, 88f, 76f, 0xFF38E4FF, 0.4f), Spot(372f, 70f, 78f, 92f, 0xFFFFFFFF, 0.14f), Spot(424f, 112f, 100f, 128f, 0xFF0077DB, 0.62f),
        Spot(486f, 268f, 96f, 106f, 0xFF0A86E4, 0.5f), Spot(428f, 356f, 78f, 78f, 0xFF0090E6, 0.34f), Spot(296f, 70f, 76f, 56f, 0xFF0A86E4, 0.22f),
        Spot(224f, 426f, 112f, 44f, 0xFF0093DE, 0.34f),
    )

    /** an eye as measured: the white, the pupil and its light. [wide] and [high] are how far the pupil goes */
    private class Eye(val x: Float, val y: Float, val rx: Float, val ry: Float, val pupil: Offset, val prx: Float, val pry: Float, val light: Offset, val wide: Float, val high: Float) {
        val white = oval(Offset(x, y), rx, ry)
        val edge = Path().apply {
            addOval(white)
            transform(Matrix().apply { translate(x, y); rotateZ(TURN); translate(-x, -y) })
        }
        val fill = Brush.linearGradient(0.45f to Color.White, 1f to Color(0xFFD9E1E9), start = Offset(white.left + white.width * 0.25f, white.top), end = Offset(white.left + white.width * 0.8f, white.bottom))
    }
    private const val TURN = 3f
    private val near = Eye(189.4f, 228.3f, 41.6f, 67f, Offset(199.2f, 227.2f), 25.5f, 47.3f, Offset(186.8f, 205f), 11f, 14f)
    private val far = Eye(262.2f, 237.6f, 38f, 63.4f, Offset(266f, 237.1f), 25.3f, 46.2f, Offset(255.4f, 216f), 10f, 13f)

    /** a lime dash beside the head, turned about its middle */
    private class Dash(val x: Float, val y: Float, val high: Float, val turn: Float) {
        val middle = Offset(x + 17.1f, y + high / 2)
        val fill = Brush.linearGradient(0f to Color(0xFFD3F53F), 1f to Color(0xFFACDF12), start = Offset(x, y), end = Offset(x + 34.2f * 0.6f, y + high))
    }
    private val dashes = listOf(Dash(31.9f, 23.6f, 77.4f, -28.7f), Dash(-10f, 75.6f, 75.4f, -55.3f))

    private fun oval(c: Offset, rx: Float, ry: Float) = Rect(c.x - rx, c.y - ry, c.x + rx, c.y + ry)
    private fun DrawScope.ellipse(fill: Color, c: Offset, rx: Float, ry: Float, turn: Float, alpha: Float = 1f) =
        rotate(turn, c) { drawOval(fill, Offset(c.x - rx, c.y - ry), Size(rx * 2, ry * 2), alpha) }

    /** from the box to the drawing's own px */
    private inline fun DrawScope.inPicture(k: Float, crossinline draw: DrawScope.() -> Unit) =
        withTransform({ scale(k, k, Offset.Zero); translate(HALF - FOOT_X, HIGH - FOOT_Y) }) { draw() }

    /** the body with its light and its smile: what never changes inside, whatever the figure does */
    private fun DrawScope.skin() {
        drawPath(body, bodyFill)
        clipPath(body) { spots.forEach { s -> scale(1f, s.ry / s.rx, Offset(s.x, s.y)) { drawCircle(s.fill, s.rx, Offset(s.x, s.y)) } } }
        drawPath(smile, Ink, style = Stroke(23f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(smileLight, Color.White, 0.16f, Stroke(3.4f, cap = StrokeCap.Round))
    }

    private fun DrawScope.leg(shape: Path, lift: Float, swing: Float, hip: Float) =
        withTransform({ translate(0f, -lift); rotate(-swing, Offset(hip, 398f)) }) { drawPath(shape, legFill) }

    private fun DrawScope.eye(e: Eye, p: FigurePose) = scale(1f, 1 - p.blink * 0.93f, Offset(0f, e.y)) {
        rotate(TURN, Offset(e.x, e.y)) {
            drawOval(Shade, Offset(e.x + 2 - e.rx - 2, e.y + 4 - e.ry - 2), Size(2 * e.rx + 4, 2 * e.ry + 4))
            drawOval(e.fill, e.white.topLeft, e.white.size)
        }
        clipPath(e.edge) {
            translate(p.lookX * e.wide, p.lookY * e.high) {
                ellipse(Ink, e.pupil, e.prx, e.pry, TURN)
                ellipse(Color.White, e.light, 6.3f, 12.4f, 10f)
            }
        }
    }
    private val Shade = Color(0xFF0668B8).copy(alpha = 0.28f)

    private fun DrawScope.sparks(s: Float) = scale(0.55f + 0.45f * s, Offset(64f, 104f)) {
        dashes.forEach { d -> rotate(d.turn, d.middle) { drawRoundRect(d.fill, Offset(d.x, d.y), Size(34.2f, d.high), CornerRadius(17.1f)) } }
    }

    /** Draws the figure into a box of [RATIO], standing on its lower edge. [pose] is read while drawing, so a new one costs a new picture and nothing else */
    fun Modifier.figure(pose: () -> FigurePose) = drawWithCache {
        val k = size.width / WIDE
        val box = IntSize(ceil(size.width).toInt(), ceil(size.height).toInt())
        // painted once and kept as a picture: ten soft spots cut to an outline are too much to paint sixty times a second
        val skin = obtainGraphicsLayer().apply {
            compositingStrategy = CompositingStrategy.Offscreen
            record(size = box) { inPicture(k) { skin() } }
        }
        val hip = Offset((232f + HALF - FOOT_X) * k, (430f + HIGH - FOOT_Y) * k)
        onDrawBehind {
            val p = pose()
            scale(p.turn, 1f, Offset(HALF * k, 0f)) {
                inPicture(k) { leg(legL, p.liftL, p.legL, 203f); leg(legR, p.liftR, p.legR, 250f) }
                withTransform({ translate(0f, p.bodyY * k); rotate(p.bodyRot, hip) }) {
                    drawLayer(skin)
                    inPicture(k) { eye(far, p); eye(near, p) }
                }
                inPicture(k) { withTransform({ translate(0f, p.bodyY); rotate(p.bodyRot, Offset(232f, 430f)) }) { sparks(p.sparks) } }
            }
        }
    }
}
