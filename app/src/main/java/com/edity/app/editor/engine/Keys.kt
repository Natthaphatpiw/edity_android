package com.edity.app.editor.engine

import com.edity.app.core.generated.Clip
import com.edity.app.core.generated.LayerTransform
import com.edity.app.core.generated.PropKey
import kotlin.math.abs
import kotlin.math.max

typealias KeyLists = Map<String, List<PropKey>>

/**
 * Values that move: one interpolation for the player, the export and the sound, and the edits the tools make.
 * Key times are seconds from the clip's start; keys outside the clip stay, they still shape what is left.
 */
object Keys {
    /** two keys closer than this are the same key */
    const val NEAR = 0.004

    fun limits(prop: String): ClosedFloatingPointRange<Double> = when (prop) {
        "x", "y" -> -2.0..3.0
        "scale" -> 0.01..10.0
        "rotation" -> -3600.0..3600.0
        "volume" -> 0.0..2.0
        else -> 0.0..1.0
    }

    fun value(keys: List<PropKey>?, lt: Double, base: Double): Double {
        if (keys.isNullOrEmpty()) return base
        if (lt <= keys.first().t) return keys.first().v
        if (lt >= keys.last().t) return keys.last().v
        val i = keys.indexOfLast { it.t <= lt }.coerceIn(0, keys.size - 2)
        val a = keys[i]
        val b = keys[i + 1]
        return a.v + (b.v - a.v) * Ease.of(a.ease, clamp01((lt - a.t) / max(1e-4, b.t - a.t)), a.curve)
    }

    fun place(c: Clip, lt: Double): LayerTransform {
        val tr = c.place
        val k = c.keys
        if (k.isNullOrEmpty()) return tr
        // a graph that overshoots (back, bounce, elastic, a curve of one's own) must not flip the picture or pass full opacity
        return LayerTransform(value(k["x"], lt, tr.x), value(k["y"], lt, tr.y), max(0.01, value(k["scale"], lt, tr.scale)), value(k["rotation"], lt, tr.rotation), value(k["opacity"], lt, tr.opacity).coerceIn(0.0, 1.0))
    }

    fun has(c: Clip, prop: String) = !c.keys?.get(prop).isNullOrEmpty()
    fun at(c: Clip, prop: String, lt: Double) = c.keys?.get(prop)?.firstOrNull { abs(it.t - lt) < NEAR }

    private fun base(c: Clip, prop: String): Double? {
        if (prop == "volume") return if (c.runs) c.gain else null
        if (!c.isPlaced) return null
        val tr = c.place
        return when (prop) { "x" -> tr.x; "y" -> tr.y; "scale" -> tr.scale; "rotation" -> tr.rotation; "opacity" -> tr.opacity; else -> null }
    }

    /** what a tool shows for [prop] at [lt]; null when the clip has no such value */
    fun shown(c: Clip, prop: String, lt: Double): Double? = base(c, prop)?.let { value(c.keys?.get(prop), lt, it) }

    /** every key on the part still shown, earliest first */
    fun times(c: Clip, prop: String? = null): List<Double> {
        val out = ArrayList<Double>()
        c.keys?.forEach { (p, list) ->
            if (prop == null || p == prop) for (k in list) if (k.t >= -NEAR && k.t <= c.duration + NEAR && out.none { abs(it - k.t) < NEAR }) out += k.t
        }
        return out.sorted()
    }

    fun easeAt(c: Clip, prop: String, lt: Double): String {
        val list = c.keys?.get(prop)
        if (list.isNullOrEmpty()) return "linear"
        return (list.lastOrNull { it.t <= lt + NEAR } ?: list[0]).ease ?: "linear"
    }

    private fun put(keys: KeyLists?, prop: String, list: List<PropKey>): KeyLists? {
        val next = (keys ?: emptyMap()) - prop
        return (if (list.isEmpty()) next else next + (prop to list.sortedBy { it.t })).ifEmpty { null }
    }

    private fun settle(c: Clip, prop: String, v: Double): Clip {
        if (prop == "volume") return if (c.runs) c.copy(volume = v.coerceIn(limits(prop))) else c
        if (!c.isPlaced) return c
        val tr = c.place
        return c.copy(transform = when (prop) { "x" -> tr.copy(x = v); "y" -> tr.copy(y = v); "scale" -> tr.copy(scale = v); "rotation" -> tr.copy(rotation = v); "opacity" -> tr.copy(opacity = v); else -> tr })
    }

    /** a value that has keys gets one at [lt]; a value without keys changes where it rests */
    fun write(c: Clip, lt: Double, values: Map<String, Double>): Clip = values.entries.fold(c) { n, (prop, v) ->
        if (!v.isFinite() || base(n, prop) == null) n
        else if (has(n, prop)) {
            val list = n.keys!!.getValue(prop)
            val old = list.firstOrNull { abs(it.t - lt) < NEAR }
            n.copy(keys = put(n.keys, prop, list.filter { it !== old } + PropKey(old?.t ?: max(0.0, lt), v.coerceIn(limits(prop)), old?.ease, old?.curve)))
        } else settle(n, prop, v)
    }

    /** The diamond: takes the key at [lt] away, or adds one holding the value shown there. Losing the last key leaves the value where it was */
    fun toggle(c: Clip, prop: String, lt: Double): Clip {
        val now = shown(c, prop, lt) ?: return c
        val list = c.keys?.get(prop).orEmpty()
        val old = at(c, prop, lt) ?: return c.copy(keys = put(c.keys, prop, list + PropKey(max(0.0, lt), now.coerceIn(limits(prop)))))
        val n = c.copy(keys = put(c.keys, prop, list.filter { abs(it.t - lt) >= NEAR }))
        return if (has(n, prop)) n else settle(n, prop, old.v)
    }

    /** the curve belongs to "custom" alone: another graph takes it away */
    fun setEase(c: Clip, prop: String, lt: Double, ease: String): Clip {
        val list = c.keys?.get(prop)
        if (list.isNullOrEmpty()) return c
        val i = list.indexOfLast { it.t <= lt + NEAR }.coerceAtLeast(0)
        return c.copy(keys = put(c.keys, prop, list.mapIndexed { j, k -> if (j == i) k.copy(ease = ease.takeIf { it != "linear" }, curve = k.curve.takeIf { ease == "custom" }) else k }))
    }

    fun clear(c: Clip, prop: String, lt: Double): Clip {
        val now = shown(c, prop, lt)
        if (now == null || !has(c, prop)) return c
        return settle(c.copy(keys = put(c.keys, prop, emptyList())), prop, now)
    }

    /** every key of the clip at [from] goes to [to]: dragging a diamond */
    fun move(c: Clip, from: Double, to: Double): Clip {
        val target = to.coerceIn(0.0, c.duration)
        return c.keys.orEmpty().entries.fold(c) { n, (prop, list) ->
            val k = list.firstOrNull { abs(it.t - from) < NEAR } ?: return@fold n
            n.copy(keys = put(n.keys, prop, list.filter { it !== k && abs(it.t - target) >= NEAR } + k.copy(t = target)))
        }
    }

    fun removeAt(c: Clip, lt: Double): Clip = c.keys.orEmpty().keys.sorted().fold(c) { n, prop -> if (at(n, prop, lt) == null) n else toggle(n, prop, lt) }

    fun shifted(keys: KeyLists?, by: Double): KeyLists? = if (abs(by) < 1e-6) keys else keys?.mapValues { (_, l) -> l.map { it.copy(t = it.t + by) } }
    fun scaled(keys: KeyLists?, by: Double): KeyLists? = if (abs(by - 1) < 1e-6) keys else keys?.mapValues { (_, l) -> l.map { it.copy(t = it.t * by) } }
}
