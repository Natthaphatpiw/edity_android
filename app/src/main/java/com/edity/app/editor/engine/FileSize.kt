package com.edity.app.editor.engine

import com.edity.app.core.generated.Project
import kotlin.math.pow
import kotlin.math.roundToInt

/** Bits a second of an exported file. The website asks its encoder for a quality, not a size; phone footage at that quality needs about 1.6 times the figure the website falls back to */
object FileSize {
    fun picture(w: Int, h: Int, fps: Int, small: Boolean): Int = (3_000_000 * (w * h / 2_073_600.0).pow(0.95) * (if (small) 1.0757 else 2.0368 * 1.6) * if (fps > 30) 1.5 else 1.0).roundToInt()
    fun sound(small: Boolean) = if (small) 128_000 else 192_000

    /** about how many bytes the file will have */
    fun bytes(p: Project, height: Int, fps: Int, small: Boolean): Double {
        val (w, h) = sizeOf(p.aspectRatio, height)
        return (picture(w, h, fps, small) + if (SoundLevels.sounding(p).isEmpty()) 0 else sound(small)) * p.length / 8
    }
}
