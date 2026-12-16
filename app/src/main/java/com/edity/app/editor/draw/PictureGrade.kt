package com.edity.app.editor.draw

import com.edity.app.core.generated.Clip
import com.edity.app.core.generated.FilterSettings
import com.edity.app.editor.engine.FirstKey
import com.edity.app.editor.engine.Ink
import com.edity.app.editor.engine.ToneCurve
import com.edity.app.editor.engine.look
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.min

/** The colour settings, the green screen and the mask of a clip as numbers for the picture pass (EDITOR_FORMAT 2.7 and 2.10) */
internal object PictureGrade {
    private fun on(v: Double?) = abs(v ?: 0.0) >= 0.005

    /** the tools the website works out per pixel: with one of them a frame and the blurred ground take the finished colours too */
    fun isStaged(c: Clip): Boolean {
        val f = c.look
        return c.chroma != null || c.mask != null || on(f.highlights) || on(f.shadows) || on(f.sharpen) || on(f.grain) || !ToneCurve.isStraight(f.curve) || hasFamilies(f)
    }

    fun hasFamilies(f: FilterSettings) = f.hsl?.values?.any { on(it.hue) || on(it.sat) || on(it.lum) } ?: false

    val families = listOf("red", "yellow", "green", "cyan", "blue", "magenta")

    /** [framed] pictures never take warmth, tint, fade or the dark edge. [w] and [h]: the size the website works at */
    fun apply(c: Clip, framed: Boolean, t: Double, w: Double, h: Double, p: PictureNumbers) {
        val f = c.look
        p.basic = Vec(f.brightness, f.contrast, f.saturation, Math.toRadians(f.hue ?: 0.0))
        p.size = Vec(w.toFloat(), h.toFloat(), p.size.z, p.size.w)
        if (!framed) {
            val fade = f.fade ?: 0.0
            val tint = f.tint ?: 0.0
            p.tone = Vec(if (abs(f.temperature) > 0.01) f.temperature else 0.0, if (abs(tint) > 0.01) tint else 0.0, if (fade > 0.01) Math.round(min(1.0, fade) * 0.34 * 255) / 255.0 else 0.0, if (f.vignette > 0.01) f.vignette else 0.0)
        }
        if (!isStaged(c)) return
        fun used(v: Double?) = if (on(v)) v!! else 0.0
        p.detail = Vec(used(f.highlights), used(f.shadows), used(f.sharpen) * 1.5, used(f.grain))
        val shifts = hasFamilies(f)
        if (shifts) p.hsl = FloatArray(24).also { a -> families.forEachIndexed { i, n -> f.hsl?.get(n)?.let { a[i * 4] = it.hue.toFloat(); a[i * 4 + 1] = it.sat.toFloat(); a[i * 4 + 2] = it.lum.toFloat() } } }
        p.flags = Vec(if (ToneCurve.isStraight(f.curve)) 0.0 else 1.0, if (shifts) 1.0 else 0.0, floor(t * 24) % 97 * 1.37, 0.0)
        c.chroma?.let { key ->
            val ink = Ink.of(key.color) ?: Ink.of(FirstKey.color)!!
            p.key = Vec(ink.r, ink.g, ink.b, 0f)
            p.keyOpt = Vec(1.0, 0.02 + key.tolerance * 0.5, 0.005 + key.softness * 0.3, key.spill)
        }
        c.mask?.let {
            p.mask = Vec(it.x, it.y, it.w, it.h)
            p.maskOpt = Vec(if (it.shape == "rect") 1.0 else 2.0, it.feather, if (it.invert == true) 1.0 else 0.0, 0.0)
        }
    }

    /** changes when the finished colours do */
    fun stamp(c: Clip, t: Double) = listOf(c.filter, c.chroma, c.mask, if (on(c.look.grain)) floor(t * 24) else null)
}
