package com.edity.app.editor.media

import com.edity.app.editor.SoundSignals
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/** Pauses and loudness, measured on the phone the way the website does (EDITOR_FORMAT 4.7) */
internal object SoundCheck {
    private const val WINDOW = 960 // 20 ms
    private fun db(v: Double) = if (v > 1e-7) 20 * log10(v) else -120.0

    fun of(id: String): SoundSignals {
        val f = PcmFiles.whole(id)
        val s = f?.reader() ?: return SoundSignals(emptyList(), -120.0, -120.0, -120.0, "no-audio")
        val n = f.frames / WINDOW
        if (n == 0) return SoundSignals(emptyList(), -120.0, -120.0, -120.0, "no-audio")
        var peak = 0.0
        val rms = DoubleArray(n) { w ->
            var sum = 0.0
            for (i in w * WINDOW until (w + 1) * WINDOW) {
                val v = (s.get(i * 2) + s.get(i * 2 + 1)) / 65536.0
                sum += v * v
                peak = max(peak, Math.abs(v))
            }
            db(sqrt(sum / WINDOW))
        }
        val sorted = rms.sortedArray()
        val floor = sorted[(n * 0.15).toInt().coerceAtMost(n - 1)]
        val speech = sorted[(n * 0.7).toInt().coerceAtMost(n - 1)]
        val limit = min(floor + 10, speech - 14).coerceIn(-52.0, -28.0)
        val quiet = ArrayList<ClosedFloatingPointRange<Double>>()
        var from = -1
        for (i in 0..n) {
            val low = i < n && rms[i] < limit
            if (low && from < 0) from = i
            if (!low && from >= 0) {
                if ((i - from) * 0.02 >= 0.25) quiet += from * 0.02..i * 0.02
                from = -1
            }
        }
        val top = db(peak)
        return SoundSignals(quiet, speech, floor, top, if (top < -55) "no-audio" else if (top < -26 || speech < -36) "too-quiet" else null)
    }
}
