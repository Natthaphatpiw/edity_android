package com.edity.app.editor.engine

import com.edity.app.core.generated.Clip
import com.edity.app.core.generated.Project
import com.edity.app.editor.draw.Box
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/**
 * Where one picture clip ends exactly where the next one on its row starts. A transition belongs to the clip that comes in; the clip going
 * out stays on screen while it runs, its footage simply going on (EDITOR_FORMAT 2.6). Nothing on the timeline moves or gets shorter.
 */
class Cuts(p: Project) {
    /** incoming clip id -> the clip going out */
    val out = HashMap<String, Clip>()
    /** outgoing clip id -> the moment it finally leaves the screen */
    private val tails = HashMap<String, Double>()

    init {
        for (row in p.clips.filter { it.isMedia }.groupBy { it.trackId }.values) {
            val sorted = row.sortedBy { it.start }
            for (i in 1 until sorted.size) {
                val a = sorted[i - 1]
                val b = sorted[i]
                if (abs(a.end - b.start) > NEAR) continue
                out[b.id] = a
                val span = span(b)
                if (span > 0) tails[a.id] = b.start + span
            }
        }
    }

    /** when a clip finally leaves the screen: its end, or the end of the transition into the clip after it */
    fun shownUntil(c: Clip) = tails[c.id] ?: c.end

    companion object {
        /** two clips meet when one ends within this many seconds of the other's start */
        const val NEAR = 1e-3

        /** how long the transition into a clip is on screen: its length, but never past the clip itself */
        fun span(b: Clip): Double {
            val tr = b.transition
            if (!b.isMedia || tr == null || tr.type == "none" || tr.type.isEmpty() || tr.duration <= 0) return 0.0
            return min(tr.duration, b.duration)
        }

        /** The transition [c] is inside at [t], as progress 0 until 1. A type this app does not know is a straight cut */
        fun progress(c: Clip, t: Double): Double? {
            val tr = c.transition
            if (!c.isMedia || tr == null || tr.duration <= 0 || tr.type !in CutMix.types || t < c.start || t - c.start >= tr.duration) return null
            return (t - c.start) / tr.duration
        }
    }
}

/** the videos that have a picture on screen at [t]: the ones playing, and one going out under the transition into the next clip */
fun Project.videosAt(t: Double): Set<String> {
    val cuts = Cuts(this)
    return clips.filter { it.isVideo && it.start <= t && t < cuts.shownUntil(it) }.mapTo(HashSet()) { it.id }
}

/** How the two full-frame layers of a cut are put down at one moment: A is the clip going out, B the one coming in */
object CutMix {
    val types = setOf(
        "fade", "blur", "dip-black", "dip-white", "slide-left", "slide-right", "slide-up", "slide-down", "whip", "zoom", "zoom-out", "spin",
        "wipe-left", "wipe-right", "wipe-up", "wipe-down", "circle", "flash", "shake",
    )

    /** [blur] is px at 1080; scaling and turning happen around the pivot */
    data class Place(val alpha: Double = 1.0, val dx: Double = 0.0, val dy: Double = 0.0, val scale: Double = 1.0, val rot: Double = 0.0, val blur: Double = 0.0)

    /** the part of the frame a layer shows: a box, or a circle */
    sealed interface Reveal {
        data class Rect(val box: Box) : Reveal
        data class Circle(val x: Double, val y: Double, val r: Double) : Reveal
    }

    sealed interface Step {
        data class A(val place: Place) : Step
        /** with [only], just the part of the layer inside that shape of the frame */
        data class B(val place: Place, val only: Reveal? = null) : Step
        /** the whole frame in black or white */
        data class Fill(val white: Boolean, val alpha: Double) : Step
    }

    /**
     * In the order they are drawn. [hasA] false: nothing goes out (the first clip of a row, a gap before it, or its picture is not there),
     * and the clip comes in over what is drawn already.
     */
    fun steps(type: String, p: Double, hasA: Boolean, w: Double, h: Double, px: Double, py: Double): List<Step> {
        val e = Ease.inOut(p)
        val o = Ease.out(p)
        val i = p * p * p
        val hump = sin(PI * clamp01(p))
        fun both(a: Place, b: Place) = if (hasA) listOf(Step.A(a), Step.B(b)) else listOf(Step.B(b))
        fun reveal(shape: Reveal) = if (hasA) listOf(Step.A(Place()), Step.B(Place(), shape)) else listOf(Step.B(Place(), shape))
        fun dip(q: Double, half: Double, white: Boolean, down: (Double) -> Double, up: (Double) -> Double): List<Step> =
            if (q < half) (if (hasA) listOf(Step.A(Place())) else emptyList()) + Step.Fill(white, down(q)) else listOf(Step.B(Place()), Step.Fill(white, up(q)))
        return when (type) {
            "fade" -> both(Place(), Place(alpha = e))
            // with nothing going out there is no first half: the clip rises out of the colour
            "dip-black", "dip-white" -> dip(if (hasA) p else 0.5 + p / 2, 0.5, type == "dip-white", { Ease.inOut(it * 2) }, { 1 - Ease.inOut((it - 0.5) * 2) })
            "flash" -> dip(if (hasA) p else 0.3 + 0.7 * p, 0.3, true, { (it / 0.3).pow(2) }, { (1 - (it - 0.3) / 0.7).pow(2) })
            "slide-left" -> both(Place(dx = -o * w), Place(dx = (1 - o) * w))
            "slide-right" -> both(Place(dx = o * w), Place(dx = -(1 - o) * w))
            "slide-up" -> both(Place(dy = -o * h), Place(dy = (1 - o) * h))
            "slide-down" -> both(Place(dy = o * h), Place(dy = -(1 - o) * h))
            "whip" -> if (hasA) listOf(Step.A(Place(dx = -e * w, blur = 26 * hump)), Step.B(Place(dx = (1 - e) * w, blur = 26 * hump))) else listOf(Step.B(Place(dx = (1 - o) * w * 0.5, blur = 26 * (1 - p))))
            "zoom" -> if (hasA) listOf(Step.A(Place(scale = 1 + 1.2 * i, blur = 14 * hump)), Step.B(Place(alpha = (p - 0.1) / 0.4, scale = 0.5 + 0.5 * o, blur = 14 * hump)))
            else listOf(Step.B(Place(scale = 1 + 0.35 * (1 - o), blur = 14 * (1 - p))))
            "zoom-out" -> if (hasA) listOf(Step.B(Place(scale = 1 + 1.2 * (1 - o), blur = 14 * hump)), Step.A(Place(alpha = 1 - (p - 0.45) / 0.4, scale = 1 - 0.5 * i, blur = 14 * hump)))
            else listOf(Step.B(Place(alpha = e, scale = 0.7 + 0.3 * o)))
            "spin" -> both(Place(scale = 1 + 0.8 * i, rot = 90 * i, blur = 12 * hump), Place(alpha = if (hasA) (p - 0.2) / 0.4 else e, scale = 1 + 0.8 * (1 - o), rot = -90 * (1 - o), blur = 12 * hump))
            "blur" -> both(Place(blur = 30 * p), Place(alpha = if (hasA) e else 1.0, blur = 30 * (1 - p)))
            "wipe-right" -> reveal(Reveal.Rect(Box(0.0, 0.0, w * e, h)))
            "wipe-left" -> reveal(Reveal.Rect(Box(w * (1 - e), 0.0, w * e, h)))
            "wipe-down" -> reveal(Reveal.Rect(Box(0.0, 0.0, w, h * e)))
            "wipe-up" -> reveal(Reveal.Rect(Box(0.0, h * (1 - e), w, h * e)))
            "circle" -> reveal(Reveal.Circle(px, py, max(0.5, e * hypot(max(px, w - px), max(py, h - py)))))
            "shake" -> Place(dx = sin(p * 38) * 0.035 * w * hump, dy = cos(p * 31) * 0.02 * h * hump, scale = 1 + 0.08 * hump, blur = 10 * hump).let { listOf(if (hasA && p < 0.5) Step.A(it) else Step.B(it)) }
            else -> listOf(Step.B(Place()))
        }
    }
}
