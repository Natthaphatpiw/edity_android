package com.edity.app.editor.media

import com.edity.app.core.generated.Project
import com.edity.app.editor.engine.SoundLevels
import java.nio.ShortBuffer
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

/** Everything that sounds in a project, added up. The player and the export read the same mix */
internal class SoundMix(p: Project) {
    private val levels = SoundLevels(p)
    private class Part(val v: SoundLevels.Voice, val file: PcmFile) { var view: ShortBuffer? = null }
    private val parts = levels.voices.mapNotNull { v -> PcmFiles.get(v.assetId)?.let { Part(v, it) } }
    val silent get() = parts.isEmpty()

    /** waits for every sound to be read; only the export does */
    fun await() = parts.forEach { it.file.await() }

    /** [out] gets [count] pairs from frame [first], 48,000 a second, 1 = full level */
    fun fill(out: FloatArray, first: Int, count: Int) {
        java.util.Arrays.fill(out, 0, count * 2, 0f)
        val rate = PcmFile.RATE.toDouble()
        for (part in parts) {
            val v = part.v
            val a = max(first, (v.start * rate).roundToInt())
            val b = min(first + count, (v.end * rate).roundToInt())
            if (a >= b) continue
            val total = part.file.frames
            if (total < 2) continue
            val s = part.view ?: part.file.reader()?.also { part.view = it } ?: continue
            // a file still being read cannot loop yet: its length is not known
            val loops = v.loops && part.file.done
            val origin = if (loops) (v.from * rate) % total else v.from * rate
            var i = a
            var g0 = levels.level(v, a / rate)
            while (i < b) {
                val n = min(32, b - i)
                val g1 = levels.level(v, (i + n) / rate)
                for (j in 0 until n) {
                    var pos = origin + ((i + j) / rate - v.start) * rate * v.rate
                    if (loops) pos %= total
                    if (pos < 0 || pos >= total) continue
                    val g = (g0 + (g1 - g0) * j / n).toFloat() / 32768f
                    val k = pos.toInt()
                    val f = (pos - k).toFloat()
                    val o = (i + j - first) * 2
                    if (f < 1e-4f) {
                        out[o] += s.get(k * 2) * g
                        out[o + 1] += s.get(k * 2 + 1) * g
                        continue
                    }
                    val k0 = if (k > 0) k - 1 else if (loops) total - 1 else 0
                    val k2 = if (k + 1 < total) k + 1 else if (loops) 0 else total - 1
                    val k3 = if (k + 2 < total) k + 2 else if (loops) (k + 2) % total else total - 1
                    for (c in 0..1) {
                        val y0 = s.get(k0 * 2 + c).toFloat()
                        val y1 = s.get(k * 2 + c).toFloat()
                        val y2 = s.get(k2 * 2 + c).toFloat()
                        val y3 = s.get(k3 * 2 + c).toFloat()
                        val c1 = (y2 - y0) / 2
                        val c2 = y0 - 2.5f * y1 + 2 * y2 - y3 / 2
                        val c3 = (y3 - y0) / 2 + 1.5f * (y1 - y2)
                        out[o + c] += (((c3 * f + c2) * f + c1) * f + y1) * g
                    }
                }
                g0 = g1
                i += n
            }
        }
    }
}

/** Holds the peaks of the whole mix near -1.5 dB, looking 3 ms ahead so nothing slips through (EDITOR_FORMAT 4.2) */
internal class SoundLimiter {
    private var envelope = 0f
    private var room = FloatArray(0)

    /** [out] 16-bit pairs */
    fun run(mix: SoundMix, out: ShortArray, first: Int, count: Int) {
        val n = count + AHEAD
        if (room.size < n * 2) room = FloatArray(n * 2)
        mix.fill(room, first, n)
        for (i in 0 until count) {
            val j = (i + AHEAD) * 2
            val peak = max(abs(room[j]), abs(room[j + 1]))
            // below the knee nothing comes down: skip the logarithm
            val need = if (peak < 0.66f) 0f else {
                val over = 20 * log10(peak) + 1.5f
                if (over <= -2) 0f else if (over < 2) (1 - 1 / 12f) * (over + 2) * (over + 2) / 8 else over * (1 - 1 / 12f)
            }
            envelope = if (need > envelope) RISE * envelope + (1 - RISE) * need else FALL * envelope + (1 - FALL) * need
            val g = if (envelope < 0.01f) 1f else 10f.pow(-envelope / 20)
            out[i * 2] = (room[i * 2] * g * 32767).roundToInt().coerceIn(-32768, 32767).toShort()
            out[i * 2 + 1] = (room[i * 2 + 1] * g * 32767).roundToInt().coerceIn(-32768, 32767).toShort()
        }
    }

    fun reset() { envelope = 0f }

    private companion object {
        const val AHEAD = 144
        val RISE = exp(-1 / (0.003f * PcmFile.RATE))
        val FALL = exp(-1 / (0.08f * PcmFile.RATE))
    }
}
