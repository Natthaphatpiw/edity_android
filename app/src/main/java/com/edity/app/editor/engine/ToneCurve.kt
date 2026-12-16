package com.edity.app.editor.engine

import com.edity.app.core.generated.CurvePoint
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** A smooth line through a few points, input level to output level. It never overshoots between two points (Fritsch and Carlson) */
object ToneCurve {
    val straight = listOf(CurvePoint(0.0, 0.0), CurvePoint(1.0, 1.0))

    /** the shapes under the curve in the panel */
    val shapes = listOf(
        "คอนทราสต์" to listOf(CurvePoint(0.0, 0.0), CurvePoint(0.25, 0.18), CurvePoint(0.75, 0.82), CurvePoint(1.0, 1.0)),
        "สว่างขึ้น" to listOf(CurvePoint(0.0, 0.0), CurvePoint(0.5, 0.62), CurvePoint(1.0, 1.0)),
        "มืดลง" to listOf(CurvePoint(0.0, 0.0), CurvePoint(0.5, 0.38), CurvePoint(1.0, 1.0)),
        "ซีดแบบฟิล์ม" to listOf(CurvePoint(0.0, 0.08), CurvePoint(0.5, 0.5), CurvePoint(1.0, 0.94)),
    )

    fun tidy(points: List<CurvePoint>?): List<CurvePoint> {
        val out = ArrayList<CurvePoint>()
        for (p in (points?.takeIf { it.size >= 2 } ?: straight).sortedBy { it.x }) {
            val q = CurvePoint(clamp01(p.x), clamp01(p.y))
            if (out.isEmpty() || q.x - out.last().x >= 0.004) out += q
        }
        return if (out.size >= 2) out else straight
    }

    fun isStraight(points: List<CurvePoint>?) = points == null || points.size < 2 || points.all { abs(it.x - it.y) < 0.004 }

    fun line(points: List<CurvePoint>?): (Double) -> Double {
        val p = tidy(points)
        val n = p.size
        val dx = DoubleArray(n - 1) { p[it + 1].x - p[it].x }
        val d = DoubleArray(n - 1) { (p[it + 1].y - p[it].y) / dx[it] }
        val m = DoubleArray(n)
        m[0] = d[0]
        m[n - 1] = d[n - 2]
        for (i in 1 until n - 1) m[i] = if (d[i - 1] * d[i] <= 0) 0.0 else (d[i - 1] + d[i]) / 2
        for (i in 0 until n - 1) {
            if (d[i] == 0.0) { m[i] = 0.0; m[i + 1] = 0.0; continue }
            val a = m[i] / d[i]
            val b = m[i + 1] / d[i]
            val s = a * a + b * b
            if (s > 9) {
                val t = 3 / sqrt(s)
                m[i] = t * a * d[i]
                m[i + 1] = t * b * d[i]
            }
        }
        return { x ->
            if (x <= p[0].x) p[0].y else if (x >= p[n - 1].x) p[n - 1].y else {
                var i = 0
                while (i < n - 2 && x > p[i + 1].x) i++
                val h = dx[i]
                val t = (x - p[i].x) / h
                val t2 = t * t
                val t3 = t2 * t
                clamp01((2 * t3 - 3 * t2 + 1) * p[i].y + (t3 - 2 * t2 + t) * h * m[i] + (-2 * t3 + 3 * t2) * p[i + 1].y + (t3 - t2) * h * m[i + 1])
            }
        }
    }

    /** 256 output levels, one per input level */
    fun table(points: List<CurvePoint>?): ByteArray {
        val f = line(points)
        return ByteArray(256) { (f(it / 255.0) * 255).roundToInt().toByte() }
    }
}
