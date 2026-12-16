package com.edity.app.editor.engine

import kotlin.math.PI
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

    /** of a key or of `null`, which is steady */
    fun of(name: String?, p: Double) = when (name) {
        "in" -> p * p * p
        "out" -> out(p)
        "in-out" -> inOut(p)
        else -> p
    }
}

fun clamp01(v: Double) = v.coerceIn(0.0, 1.0)
