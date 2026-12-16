package com.edity.app.core.format

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Locale
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.roundToLong

/** Money, counts and dates the way the website writes them (src/lib/util/format.ts). The API's numbers are all Double */
fun baht(n: Double) = "฿${number(n)}"

/** 12345.0 → "12,345" */
fun number(n: Double): String = String.format(Locale.US, "%,d", n.roundToLong())

/** a whole number from the API: 3.0 → "3" */
val Double.whole get() = roundToLong().toString()

/** 182000 → "182K", 1200000 → "1.2M", as TikTok shows counts */
fun count(n: Double): String {
    fun short(x: Double, plain: Boolean) = String.format(Locale.US, if (plain) "%.0f" else "%.1f", x).removeSuffix(".0")
    return when {
        n >= 1_000_000 -> short(n / 1_000_000, n >= 10_000_000) + "M"
        n >= 1_000 -> short(n / 1_000, n >= 100_000) + "K"
        else -> n.whole
    }
}

/** 12.4 → "12.4 MB" */
fun fileSize(bytes: Double): String = when {
    bytes >= 1024.0 * 1024 * 1024 -> String.format(Locale.US, "%.1f GB", bytes / (1024.0 * 1024 * 1024))
    bytes >= 1024.0 * 1024 -> String.format(Locale.US, if (bytes >= 10 * 1024 * 1024) "%.0f MB" else "%.1f MB", bytes / (1024.0 * 1024))
    else -> "${max(1, (bytes / 1024).roundToLong())} KB"
}

/** 83.4 seconds → "1:23" */
fun clock(seconds: Double): String {
    val s = floor(max(0.0, seconds)).toLong()
    return "${s / 60}:${(s % 60).toString().padStart(2, '0')}"
}

private val Months = listOf("ม.ค.", "ก.พ.", "มี.ค.", "เม.ย.", "พ.ค.", "มิ.ย.", "ก.ค.", "ส.ค.", "ก.ย.", "ต.ค.", "พ.ย.", "ธ.ค.")
private val LongMonths = listOf("มกราคม", "กุมภาพันธ์", "มีนาคม", "เมษายน", "พฤษภาคม", "มิถุนายน", "กรกฎาคม", "สิงหาคม", "กันยายน", "ตุลาคม", "พฤศจิกายน", "ธันวาคม")
private val Days = listOf("จ.", "อ.", "พ.", "พฤ.", "ศ.", "ส.", "อา.")

/** reads "2026-12-15" and "2026-12-15T08:30:00.000Z" in the phone's time zone. Null when it is neither */
fun dateTime(iso: String?): ZonedDateTime? = iso?.takeIf { it.length >= 10 }?.let {
    runCatching {
        if (it.length == 10) LocalDate.parse(it).atStartOfDay(ZoneId.systemDefault())
        else OffsetDateTime.parse(it).atZoneSameInstant(ZoneId.systemDefault())
    }.getOrNull()
}

/** "9 ธ.ค.", and with the Buddhist year when it is not this year: "9 ธ.ค. 2570" */
fun thDate(iso: String?, withTime: Boolean = false): String {
    val d = dateTime(iso) ?: return ""
    val year = if (d.year == LocalDate.now().year) "" else " ${d.year + 543}"
    val time = if (withTime) " ${d.hour.two}:${d.minute.two}" else ""
    return "${d.dayOfMonth} ${Months[d.monthValue - 1]}$year$time"
}

/** "ธันวาคม 2569" */
fun thMonth(d: LocalDate) = "${LongMonths[d.monthValue - 1]} ${d.year + 543}"

/** "อ." for a Tuesday */
fun thDay(d: LocalDate) = Days[d.dayOfWeek.value - 1]

/** "วันนี้", "พรุ่งนี้", "เมื่อวาน", else [thDate] */
fun thDateNear(iso: String?): String {
    val d = dateTime(iso)?.toLocalDate() ?: return ""
    return when (d.toEpochDay() - LocalDate.now().toEpochDay()) {
        0L -> "วันนี้"
        1L -> "พรุ่งนี้"
        -1L -> "เมื่อวาน"
        else -> thDate(iso)
    }
}

/** time until a deadline: "อีก 2 วัน 4 ชม.", "อีก 35 นาที", "ครบกำหนดแล้ว" */
fun timeLeft(iso: String?, now: Instant = Instant.now()): String {
    val left = Duration.between(now, dateTime(iso)?.toInstant() ?: return "")
    val h = left.toHours()
    return when {
        left.isNegative || left.isZero -> "ครบกำหนดแล้ว"
        h >= 24 -> "อีก ${h / 24} วัน" + if (h % 24 > 0) " ${h % 24} ชม." else ""
        h >= 1 -> "อีก $h ชม."
        else -> "อีก ${max(1, left.toMinutes())} นาที"
    }
}

/** how long ago something was written, for chats and comments: "เมื่อครู่", "5 นาที", "3 ชม.", then the date */
fun ago(iso: String?, now: Instant = Instant.now()): String {
    val t = dateTime(iso)?.toInstant() ?: return ""
    val m = Duration.between(t, now).toMinutes()
    return when {
        m < 1 -> "เมื่อครู่"
        m < 60 -> "$m นาที"
        m < 24 * 60 -> "${m / 60} ชม."
        else -> thDate(iso)
    }
}

private val Int.two get() = toString().padStart(2, '0')
