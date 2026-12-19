package com.edity.app.editor.engine

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.sin

/** the curves every movement is made of (EDITOR_FORMAT 2.4, 2.6) */
object Ease {
    fun out(p: Double) = 1 - (1 - p).pow(3)
    fun inOut(p: Double) = if (p < 0.5) 4 * p * p * p else 1 - (-2 * p + 2).pow(3) / 2
    fun outBack(p: Double) = 1 + 2.70158 * (p - 1).pow(3) + 1.70158 * (p - 1).pow(2)

    fun outBounce(p: Double): Double {
        val n = 7.5625
        val d = 2.75
        return when {
            p < 1 / d -> n * p * p
            p < 2 / d -> n * (p - 1.5 / d).pow(2) + 0.75
            p < 2.5 / d -> n * (p - 2.25 / d).pow(2) + 0.9375
            else -> n * (p - 2.625 / d).pow(2) + 0.984375
        }
    }

    fun elastic(p: Double) = if (p <= 0) 0.0 else if (p >= 1) 1.0 else 2.0.pow(-9 * p) * sin((10 * p - 0.75) * 2 * PI / 3) + 1

    fun fract(v: Double) = v - floor(v)
    /** -1…1, the same jumps for the same number */
    fun noise(x: Double) = 2 * fract(sin(127.1 * x) * 43758.5453) - 1

    private const val B1 = 1.70158
    private const val B2 = B1 * 1.525
    private const val B3 = B1 + 1

    /**
     * The graph between two keys by its name (EDITOR_FORMAT 2.4). 0 gives 0 and 1 gives 1; back, bounce and elastic leave 0…1 on the way.
     * A name this app does not know is a straight line, and so is "custom" without a [curve] that can be read: the website draws those the same way.
     */
    fun of(name: String?, p: Double, curve: List<Double>? = null): Double = when (name) {
        "in" -> p * p * p
        "out" -> out(p)
        "in-out" -> inOut(p)
        "sine-in" -> 1 - cos(p * PI / 2)
        "sine-out" -> sin(p * PI / 2)
        "sine-in-out" -> -(cos(PI * p) - 1) / 2
        "quad-in" -> p * p
        "quad-out" -> 1 - (1 - p) * (1 - p)
        "quad-in-out" -> if (p < 0.5) 2 * p * p else 1 - (-2 * p + 2).pow(2) / 2
        "expo-in" -> if (p <= 0) 0.0 else 2.0.pow(10 * p - 10)
        "expo-out" -> if (p >= 1) 1.0 else 1 - 2.0.pow(-10 * p)
        "expo-in-out" -> if (p <= 0) 0.0 else if (p >= 1) 1.0 else if (p < 0.5) 2.0.pow(20 * p - 10) / 2 else (2 - 2.0.pow(-20 * p + 10)) / 2
        "back-in" -> B3 * p * p * p - B1 * p * p
        "back-out" -> outBack(p)
        "back-in-out" -> if (p < 0.5) (2 * p).pow(2) * ((B2 + 1) * 2 * p - B2) / 2 else ((2 * p - 2).pow(2) * ((B2 + 1) * (p * 2 - 2) + B2) + 2) / 2
        "bounce-out" -> outBounce(p)
        "elastic-out" -> if (p <= 0) 0.0 else if (p >= 1) 1.0 else 2.0.pow(-10 * p) * sin((p * 10 - 0.75) * 2 * PI / 3) + 1
        "custom" -> curve?.let { bezier(it, p) } ?: p
        else -> p
    }

    /** y of a CSS-style cubic bezier `[x1, y1, x2, y2]` at [x]; null when the curve is not four finite numbers */
    fun bezier(c: List<Double>, x: Double): Double? {
        if (c.size != 4 || c.any { !it.isFinite() }) return null
        if (x <= 0) return 0.0
        if (x >= 1) return 1.0
        val x1 = c[0].coerceIn(0.0, 1.0)
        val x2 = c[2].coerceIn(0.0, 1.0)
        fun at(a: Double, b: Double, t: Double) = 3 * (1 - t) * (1 - t) * t * a + 3 * (1 - t) * t * t * b + t * t * t
        // x(t) never goes backwards while x1 and x2 stay inside 0…1, so halving finds the one t
        var lo = 0.0
        var hi = 1.0
        var t = x
        for (i in 0 until 24) {
            val v = at(x1, x2, t)
            if (abs(v - x) < 1e-6) break
            if (v < x) lo = t else hi = t
            t = (lo + hi) / 2
        }
        return at(c[1], c[3], t)
    }

    /** a curve that is safe to store: x inside 0…1, y inside -1…2, three decimals */
    fun clean(c: List<Double>?): List<Double>? {
        if (c == null || c.size != 4 || c.any { !it.isFinite() }) return null
        fun r(v: Double) = Math.round(v * 1000) / 1000.0
        return listOf(r(c[0].coerceIn(0.0, 1.0)), r(c[1].coerceIn(-1.0, 2.0)), r(c[2].coerceIn(0.0, 1.0)), r(c[3].coerceIn(-1.0, 2.0)))
    }
}

fun clamp01(v: Double) = v.coerceIn(0.0, 1.0)
