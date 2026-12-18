package com.edity.app.hub.channel

import com.edity.app.core.generated.ChannelClip
import com.edity.app.core.generated.ChannelDay
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.round

/** the three numbers on a TikTok profile */
internal enum class ChannelNumber(val label: String, val unit: String, val of: (ChannelDay) -> Double?) {
    Followers("ผู้ติดตาม", "คน", { it.followers }),
    Likes("ถูกใจทั้งหมด", "ครั้ง", { it.likes }),
    Videos("จำนวนคลิป", "คลิป", { it.videos }),
}

/** one number on the day it was really given */
internal data class DayPoint(val day: LocalDate, val value: Double)

/** the days that have [n], oldest first. Nothing is filled in between */
internal fun List<ChannelDay>.points(n: ChannelNumber) = mapNotNull { d -> n.of(d)?.let { v -> runCatching { DayPoint(LocalDate.parse(d.day), v) }.getOrNull() } }

internal data class Change(val by: Double, val days: Int)

/** from the oldest number of the last 30 days to the newest one; null while there is only one */
internal fun List<DayPoint>.month(): Change? {
    val last = lastOrNull() ?: return null
    val first = first { ChronoUnit.DAYS.between(it.day, last.day) <= 30 }
    return if (first == last) null else Change(last.value - first.value, ChronoUnit.DAYS.between(first.day, last.day).toInt())
}

/** round numbers around the line. Not from zero: a channel of 12,000 that grew by 80 would look flat */
internal fun ticksFor(values: List<Double>): List<Double> {
    val lo = values.min()
    val hi = values.max()
    val raw = (if (hi > lo) hi - lo else max(2.0, round(hi * 0.1))) / 3
    val p = 10.0.pow(floor(log10(raw)))
    val step = max(1.0, listOf(1, 2, 5, 10).map { it * p }.first { it >= raw })
    val ticks = arrayListOf(max(0.0, floor((if (hi == lo) lo - step else lo) / step) * step))
    while (ticks.last() < hi || ticks.size < 3) ticks += ticks.last() + step
    return ticks
}

/** which days get their name under the line: the last one, then every one with room before it. [at] is where each stands */
internal fun namedDays(at: List<Float>, room: Float): List<Int> = buildList {
    var edge = Float.POSITIVE_INFINITY
    for (i in at.indices.reversed()) if (at[i] <= edge - room) { add(i); edge = at[i] }
}

internal enum class ClipOrder(val label: String) { New("ล่าสุด"), Views("ยอดดู"), Engagement("มีส่วนร่วม") }

/** the clips come newest first */
internal fun List<ChannelClip>.by(order: ClipOrder) = when (order) {
    ClipOrder.New -> this
    ClipOrder.Views -> sortedByDescending { it.views }
    ClipOrder.Engagement -> sortedByDescending { it.engagementPct ?: 0.0 }
}

/** what [clips] got on average, and how many of every hundred views did something. Null until two have been seen */
internal fun averageOf(clips: List<ChannelClip>): Pair<Double, Double>? {
    val seen = clips.filter { it.views > 0 }
    if (seen.size < 2) return null
    val views = seen.sumOf { it.views }
    return views / seen.size to seen.sumOf { it.likes + it.comments + it.shares } / views * 100
}
