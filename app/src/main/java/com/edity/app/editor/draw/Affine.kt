package com.edity.app.editor.draw

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** x' = a x + c y + tx, y' = b x + d y + ty. Each step is put before the ones already there, as a canvas does */
data class Affine(val a: Double = 1.0, val b: Double = 0.0, val c: Double = 0.0, val d: Double = 1.0, val tx: Double = 0.0, val ty: Double = 0.0) {
    fun move(x: Double, y: Double) = copy(tx = a * x + c * y + tx, ty = b * x + d * y + ty)
    fun scale(x: Double, y: Double = x) = Affine(a * x, b * x, c * y, d * y, tx, ty)
    fun turn(degrees: Double): Affine {
        if (degrees == 0.0) return this
        val r = Math.toRadians(degrees)
        val cs = cos(r)
        val sn = sin(r)
        return Affine(a * cs + c * sn, b * cs + d * sn, c * cs - a * sn, d * cs - b * sn, tx, ty)
    }
    fun about(x: Double, y: Double, s: Double) = move(x, y).scale(s).move(-x, -y)

    val area get() = a * d - b * c
    /** output px per unit, across and down */
    val across get() = hypot(a, b)
    val down get() = hypot(c, d)

    fun inverse(): Affine {
        val k = area.let { if (abs(it) < 1e-12) 1e-12 else it }
        return Affine(d / k, -b / k, -c / k, a / k, (c * ty - d * tx) / k, (b * tx - a * ty) / k)
    }

    fun x(px: Double, py: Double) = a * px + c * py + tx
    fun y(px: Double, py: Double) = b * px + d * py + ty

    /** the smallest upright box around a turned one */
    fun box(r: Box): Box {
        val xs = doubleArrayOf(x(r.x, r.y), x(r.right, r.y), x(r.x, r.bottom), x(r.right, r.bottom))
        val ys = doubleArrayOf(y(r.x, r.y), y(r.right, r.y), y(r.x, r.bottom), y(r.right, r.bottom))
        val l = xs.min()
        val t = ys.min()
        return Box(l, t, xs.max() - l, ys.max() - t)
    }
}

data class Box(val x: Double, val y: Double, val w: Double, val h: Double) {
    val right get() = x + w
    val bottom get() = y + h
    fun grown(dx: Double, dy: Double = dx) = Box(x - dx, y - dy, w + dx * 2, h + dy * 2)
    fun moved(dx: Double, dy: Double) = Box(x + dx, y + dy, w, h)
    /** null when they do not meet */
    fun meet(o: Box): Box? {
        val l = max(x, o.x)
        val t = max(y, o.y)
        val r = min(right, o.right)
        val b = min(bottom, o.bottom)
        return if (r > l && b > t) Box(l, t, r - l, b - t) else null
    }

    companion object {
        fun around(w: Double, h: Double) = Box(-w / 2, -h / 2, w, h)
    }
}

/** Where a clip sits in the frame, px of the canvas: for picking it with a finger and the line around it. Later ones lie on top */
data class LayerBox(val id: String, val x: Double, val y: Double, val w: Double, val h: Double, val rotation: Double) {
    /** how far a point lies from the middle in the box's own directions */
    fun inner(px: Double, py: Double): Pair<Double, Double> {
        val r = Math.toRadians(-rotation)
        val dx = px - x
        val dy = py - y
        return dx * cos(r) - dy * sin(r) to dx * sin(r) + dy * cos(r)
    }

    fun holds(px: Double, py: Double, slack: Double = 0.0) = inner(px, py).let { (a, b) -> abs(a) <= w / 2 + slack && abs(b) <= h / 2 + slack }
}
