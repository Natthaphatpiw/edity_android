package com.edity.app.editor.engine

import kotlin.math.max
import kotlin.math.sin

/** the torn edge of กระดาษฉีก: the same tear for the same clip on every device (EDITOR_FORMAT 2.8) */
object Tear {
    fun source(seed: String): (Int) -> Double {
        var h = 2166136261L.toInt()
        for (c in seed) h = (h xor c.code) * 16777619
        val base = (h % 9973) * 0.137
        return { n -> Ease.fract(sin(base + n * 12.9898) * 43758.5453) }
    }

    /** the corners of the path, x and y in turn */
    fun path(left: Double, top: Double, right: Double, bottom: Double, amp: Double, seed: String): DoubleArray {
        val rnd = source(seed)
        val step = max(6.0, amp * 1.6)
        var n = 0
        fun jag() = (rnd(n++) - 0.5) * 2 * amp
        val out = ArrayList<Double>()
        fun to(x: Double, y: Double) { out += x; out += y }
        val x = jag()
        to(left + x, top + jag())
        var v = left
        while (v <= right) { to(v, top + jag()); v += step }
        v = top
        while (v <= bottom) { to(right + jag(), v); v += step }
        v = right
        while (v >= left) { to(v, bottom + jag()); v -= step }
        v = bottom
        while (v >= top) { to(left + jag(), v); v -= step }
        return out.toDoubleArray()
    }
}
