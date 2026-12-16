package com.edity.app.editor.engine

import java.util.Locale
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.min
import kotlin.math.pow

/** The timeline's zoom, from a whole long clip on one screen down to a microsecond a tick, and the clock that follows it */
object TimeScale {
    const val SMALLEST = 1e-6
    /** px (dp) per second */
    const val LEAST = 0.45
    const val MOST = 1.3e8
    private val steps: List<Double> = (-6..-1).flatMap { e -> listOf(1, 2, 5).map { "${it}e$e".toDouble() } } + listOf(1.0, 2.0, 5.0, 10.0, 15.0, 30.0, 60.0, 120.0)

    /** [step] seconds between two labels, [minor] marks between them */
    data class Tick(val step: Double, val minor: Int, val decimals: Int)

    fun decimals(step: Double) = if (step >= 1) 0 else min(6, ceil(-log10(step) - 1e-9).toInt())
    private fun room(decimals: Int) = 54 + if (decimals > 0) 6 + decimals * 7.5 else 0.0

    fun tick(pps: Double): Tick {
        val step = steps.firstOrNull { it * pps >= room(decimals(it)) } ?: steps.last()
        val lead = if (step >= 1) step else Math.round(step / 10.0.pow(floor(log10(step) + 1e-9))).toDouble()
        var minor = when (step) { 10.0 -> 5; 15.0, 30.0 -> 3; 60.0 -> 6; 120.0 -> 4; else -> if (lead == 2.0) 4 else 5 }
        if (step / minor < SMALLEST * 0.99) minor = 1
        return Tick(step, minor, decimals(step))
    }

    fun clamp(pps: Double) = pps.coerceIn(LEAST, MOST)

    /** times set by hand sit on whole microseconds */
    fun round(t: Double) = Math.round(t * 1e6) / 1e6

    /** 00:04, 00:04.25, 00:04.123456. Digits are cut, not rounded: the clock never shows a moment still ahead */
    fun clock(t: Double, decimals: Int = 0): String {
        val unit = 10.0.pow(decimals).toLong()
        val ticks = floor((if (t.isFinite()) t.coerceAtLeast(0.0) else 0.0) * unit + 1e-4).toLong()
        val whole = ticks / unit
        val base = String.format(Locale.US, "%02d:%02d", whole / 60, whole % 60)
        return if (decimals > 0) base + "." + String.format(Locale.US, "%0${decimals}d", ticks % unit) else base
    }

    /** "4", "4.25", "1:02.5", "00:01:02.123456"; null when it is not a time */
    fun parse(text: String): Double? {
        val parts = text.trim().replace(',', '.').split(':')
        if (parts.size !in 1..3) return null
        var sum = 0.0
        for (p in parts) {
            if (p.isEmpty() || p == "." || p.any { it !in '0'..'9' && it != '.' } || p.count { it == '.' } > 1) return null
            sum = sum * 60 + (p.toDoubleOrNull() ?: return null)
        }
        return round(sum)
    }

    fun label(step: Double) = if (step >= 60) "${(step / 60).toInt()} นาที" else if (step >= 1) "${step.toInt()} วิ" else String.format(Locale.US, "%.${decimals(step)}f วิ", step)
}
