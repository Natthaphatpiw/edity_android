package com.edity.app.editor.engine

import com.edity.app.core.generated.Clip
import com.edity.app.core.generated.ZoomKey
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/** How a clip stands in one moment beside its own place: the way in, the way out, the movement in between and the transition (EDITOR_FORMAT 2.6) */
class Moves {
    var alpha = 1.0; var rot = 0.0; var dx = 0.0; var dy = 0.0
    var scale = 1.0; var scaleX = 1.0; var scaleY = 1.0
    /** px at 1080 */
    var blur = 0.0
    var wipe = 1.0; var split = 1.0
    var flash = 0.0; var dark = 0.0
    // text only
    var reveal = 1.0; var letterPop = 1.0; var wordPop = 1.0; var wave = 1.0
    var tracking = 0.0; var glitch = 0.0

    val isStill get() = alpha == 1.0 && rot == 0.0 && dx == 0.0 && dy == 0.0 && scale == 1.0 && scaleX == 1.0 && scaleY == 1.0 && blur == 0.0

    companion object {
        /** [t] on the timeline, [w] and [h] the output frame */
        fun of(c: Clip, t: Double, w: Double, h: Double): Moves {
            val m = Moves()
            val lt = t - c.start
            c.animationIn?.let { if (it.duration > 0) { val p = lt / it.duration; if (p < 1) m.animate(it.type, clamp01(p), true, w, h) } }
            c.animationOut?.let { if (it.duration > 0) { val p = (c.duration - lt) / it.duration; if (p < 1) m.animate(it.type, clamp01(p), false, w, h) } }
            c.motion?.let { m.sway(it.type, it.amount, it.speed, lt, w, h) }
            c.transition?.let { if (it.duration > 0) { val p = lt / it.duration; if (p >= 0 && p < 1) m.arrive(it.type, p, w, h) } }
            return m
        }

        /** null when nothing is zoomed */
        fun zoom(keys: List<ZoomKey>?, lt: Double): ZoomKey? {
            if (keys.isNullOrEmpty()) return null
            val z = when {
                lt <= keys.first().t -> keys.first()
                lt >= keys.last().t -> keys.last()
                else -> {
                    val i = keys.indexOfLast { it.t <= lt }.coerceIn(0, keys.size - 2)
                    val a = keys[i]
                    val b = keys[i + 1]
                    val e = Ease.inOut(clamp01((lt - a.t) / max(0.001, b.t - a.t)))
                    ZoomKey(lt, a.scale + (b.scale - a.scale) * e, a.x + (b.x - a.x) * e, a.y + (b.y - a.y) * e)
                }
            }
            return z.takeIf { it.scale != 1.0 }
        }
    }

    internal fun animate(type: String, p: Double, entering: Boolean, w: Double, h: Double) {
        val e = Ease.out(p)
        val s = if (entering) 1 else -1
        when (type) {
            "none", "" -> {}
            "pop" -> {
                scale *= if (entering) max(0.01, 0.3 + 0.7 * Ease.outBack(p)) else 0.5 + 0.5 * e
                alpha *= min(1.0, 3 * p)
            }
            "elastic" -> {
                scale *= if (entering) max(0.05, 0.2 + 0.8 * Ease.elastic(p)) else 0.4 + 0.6 * e
                alpha *= min(1.0, 4 * p)
            }
            "scale-bounce" -> if (entering) {
                val q = sin(2 * PI * p) * (1 - p) * 0.16
                scale *= max(0.05, 0.2 + 0.8 * Ease.outBounce(p))
                scaleX *= 1 + q
                scaleY *= 1 - 0.7 * q
                alpha *= min(1.0, 4 * p)
            } else {
                scale *= 0.4 + 0.6 * e
                alpha *= e
            }
            "bounce" -> {
                scale *= 1 + sin(2.5 * PI * p) * (1 - p) * 0.3
                alpha *= min(1.0, 4 * p)
            }
            "stamp" -> if (entering) {
                val hit = min(1.0, p / 0.55)
                val r = if (p > 0.55) sin(PI * (p - 0.55) / 0.45) * 0.08 else 0.0
                scale *= 2.15 - 1.15 * Ease.out(hit) - r
                alpha *= min(1.0, 5 * p)
                blur += 10 * (1 - Ease.out(hit))
            } else {
                scale *= 1 + 0.5 * (1 - e)
                alpha *= e
            }
            "letter-pop" -> if (entering) letterPop = p else alpha *= e
            "word-pop" -> if (entering) wordPop = p else alpha *= e
            "wave" -> if (entering) wave = p else alpha *= e
            "typewriter" -> if (entering) reveal = p else alpha *= e
            "tracking-in" -> {
                tracking += (if (entering) 34 else 18) * (1 - e)
                alpha *= if (entering) min(1.0, 1.25 * e) else e
            }
            "rise-blur" -> {
                dy += s * 0.065 * h * (1 - e)
                blur += 14 * (1 - e)
                alpha *= min(1.0, 1.3 * e)
            }
            "blur-in" -> {
                blur += 22 * (1 - e)
                alpha *= min(1.0, 1.4 * e)
                if (entering) scale *= 1.08 - 0.08 * e
            }
            "slide-up" -> { dy += s * 0.12 * h * (1 - e); alpha *= e }
            "slide-down" -> { dy -= s * 0.12 * h * (1 - e); alpha *= e }
            "slide-left" -> { dx += s * 0.25 * w * (1 - e); alpha *= e }
            "slide-right" -> { dx -= s * 0.25 * w * (1 - e); alpha *= e }
            "zoom-in" -> { scale *= 0.6 + 0.4 * e; alpha *= e }
            "zoom-out" -> { scale *= 1.4 - 0.4 * e; alpha *= e }
            "wipe" -> wipe = e
            "split-in" -> { split = e; alpha *= min(1.0, 1.4 * e) }
            "flip-in" -> {
                scaleY *= max(0.02, e)
                dy += s * 0.03 * h * (1 - e)
                alpha *= min(1.0, 2.4 * p)
            }
            "swing" -> if (entering) {
                rot -= 22 * cos(2.6 * PI * p) * (1 - p).pow(1.6)
                scale *= 0.86 + 0.14 * e
                alpha *= min(1.0, 4 * p)
            } else {
                rot += 14 * (1 - e)
                alpha *= e
            }
            "drop" -> if (entering) {
                dy -= 0.16 * h * (1 - Ease.outBounce(p))
                alpha *= min(1.0, 5 * p)
            } else {
                dy += 0.08 * h * (1 - e)
                alpha *= e
            }
            "glitch-in" -> if (entering) {
                glitch = 1 - p
                dx += 0.022 * w * sin(48 * p) * (1 - p)
                dy += 0.008 * h * cos(37 * p) * (1 - p)
                alpha *= if (p < 0.12) 0.35 else if (p < 0.22) 1.0 else if (p < 0.3) 0.55 else 1.0
            } else {
                dx += 0.018 * w * sin(36 * p) * (1 - p)
                alpha *= e
            }
            "shake-in" -> {
                dx += 0.026 * w * sin(5 * PI * p) * (1 - p)
                rot += 4.5 * sin(5 * PI * p) * (1 - p)
                alpha *= min(1.0, 4.5 * p)
            }
            else -> alpha *= e // "fade", and a kind this version does not know
        }
    }

    internal fun sway(type: String, amount: Double, speed: Double, lt: Double, w: Double, h: Double) {
        val a = min(1.0, amount)
        val turn = 2 * PI * max(0.02, speed) * lt
        val ramp = min(1.0, lt / 0.4)
        when (type) {
            "float" -> dy += sin(turn) * a * 0.014 * h * ramp
            "sway" -> rot += sin(turn) * a * 9 * ramp
            "pulse" -> scale *= 1 + a * 0.07 * (0.5 - 0.5 * cos(turn)) * ramp
            "heartbeat" -> {
                val c = Ease.fract(speed * lt)
                val one = if (c < 0.18) sin(PI * c / 0.18) else 0.0
                val two = if (c >= 0.24 && c < 0.42) 0.72 * sin(PI * (c - 0.24) / 0.18) else 0.0
                scale *= 1 + a * 0.11 * max(one, two) * ramp
            }
            "wiggle" -> {
                rot += sin(turn) * a * 6 * ramp
                dx += sin(1.37 * turn + 1) * a * 0.005 * w * ramp
            }
            "jitter" -> {
                val n = floor(lt * max(1.0, 2 * speed))
                fun r(m: Double, o: Double) = 2 * Ease.fract(sin(n * m + o) * 43758.5453) - 1
                dx += r(12.9898, 0.0) * a * 0.004 * w * ramp
                dy += r(78.233, 1.7) * a * 0.004 * h * ramp
                rot += r(39.425, 3.1) * a * 2.8 * ramp
            }
            "spin" -> rot += (360 * max(0.02, speed) * lt * max(0.3, a)) % 360
        }
    }

    /** a transition belongs to the clip that comes in; the one before it is gone already */
    internal fun arrive(type: String, p: Double, w: Double, h: Double) {
        val e = Ease.inOut(p)
        val o = Ease.out(p)
        when (type) {
            "fade" -> alpha *= e
            "flash" -> flash = (1 - p) * (1 - p)
            "zoom" -> { scale *= 1 + 0.35 * (1 - o); blur += 14 * (1 - p) }
            "slide-left" -> dx += (1 - o) * w
            "slide-up" -> dy += (1 - o) * h
            "whip" -> { dx += (1 - o) * 0.5 * w; blur += 26 * (1 - p) }
            "blur" -> blur += 30 * (1 - p)
            "dip-black" -> dark = 1 - e
        }
    }
}
