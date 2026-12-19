package com.edity.app.editor.engine

import com.edity.app.core.generated.Clip
import com.edity.app.core.generated.Project
import com.edity.app.core.generated.PropKey
import kotlin.math.max
import kotlin.math.min

/** Who sounds in a project and how loud at each moment: volume, keys, fades and the music going down under speech (EDITOR_FORMAT 4) */
class SoundLevels(p: Project) {
    /** one sounding clip */
    class Voice(val assetId: String, val start: Double, val end: Double, val from: Double, val rate: Double, val loops: Boolean, val gain: Double, val keys: List<PropKey>?, val fadeIn: Double, val fadeOut: Double, val ducks: Boolean)

    val voices: List<Voice>
    /** when somebody speaks, close ones joined */
    val speech: List<ClosedFloatingPointRange<Double>>

    init {
        val sounding = sounding(p)
        voices = sounding.mapNotNull { c ->
            var fi = max(0.0, c.fadeIn ?: 0.0)
            var fo = max(0.0, c.fadeOut ?: 0.0)
            if (c.isVideo) {
                // a cut in the middle of a sound clicks without this
                val soft = min(0.012, c.duration * 0.1)
                fi = max(fi, soft)
                fo = max(fo, soft)
            }
            if (fi + fo > c.duration && fi + fo > 0) { val f = c.duration / (fi + fo); fi *= f; fo *= f }
            Voice(c.assetId ?: return@mapNotNull null, c.start, c.end, c.from, c.rate, c.isAudio && c.loop == true, min(2.0, c.gain), c.keys?.get("volume")?.ifEmpty { null }, fi, fo, c.isAudio && c.duck == true && c.role != "voice")
        }
        val joined = ArrayList<ClosedFloatingPointRange<Double>>()
        if (voices.any { it.ducks }) {
            // somebody speaks in every sounding video clip, and in a voice clip (a recording, or sound taken out of a video)
            for (c in sounding.filter { it.isVideo && p.asset(it.assetId)?.hasAudio == true || it.isAudio && it.role == "voice" }.sortedBy { it.start }) {
                val last = joined.lastOrNull()
                if (last != null && c.start - last.endInclusive < GAP) joined[joined.lastIndex] = last.start..max(last.endInclusive, c.end) else joined += c.start..c.end
            }
        }
        speech = joined
    }

    /** linear gain of [v] at [t] on the timeline */
    fun level(v: Voice, t: Double): Double {
        val lt = t - v.start
        val left = v.end - t
        var g = v.keys?.let { Keys.value(it, lt, 1.0).coerceIn(0.0, 2.0) } ?: v.gain
        if (v.fadeIn > 0 && lt < v.fadeIn) g *= max(0.0, lt / v.fadeIn)
        if (v.fadeOut > 0 && left < v.fadeOut) g *= max(0.0, left / v.fadeOut)
        if (v.ducks) g *= 1 - (1 - LOW) * down(t)
        return g
    }

    /** 1 while somebody speaks, 0 when nobody does, a ramp in between */
    private fun down(t: Double): Double {
        var d = 0.0
        for (s in speech) {
            if (t <= s.start - RAMP) break
            if (t < s.endInclusive + RAMP) d = max(d, if (t < s.start) 1 - (s.start - t) / RAMP else if (t > s.endInclusive) 1 - (t - s.endInclusive) / RAMP else 1.0)
        }
        return d
    }

    companion object {
        private const val LOW = 0.32
        private const val RAMP = 0.15
        private const val GAP = 0.45

        fun sounding(p: Project): List<Clip> {
            val silent = p.tracks.filter { it.muted }.mapTo(HashSet()) { it.id }
            return p.clips.filter { c ->
                c.runs && c.muted != true && c.trackId !in silent && p.asset(c.assetId).let { it != null && it.hasAudio != false } &&
                    (c.keys?.get("volume")?.ifEmpty { null }?.any { it.v > 0 } ?: (c.gain > 0))
            }
        }
    }
}
