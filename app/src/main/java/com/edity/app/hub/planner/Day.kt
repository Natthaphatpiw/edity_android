package com.edity.app.hub.planner

import com.edity.app.core.format.thDate
import com.edity.app.core.format.thDay
import com.edity.app.core.format.thMonth
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

/** Days as the creator typed them, "2026-12-15", and months as "2026-12": never moved by a time zone */
object Day {
    val today: String get() = LocalDate.now().toString()
    val thisMonth: String get() = month(today)

    fun of(s: String): LocalDate = runCatching { LocalDate.parse(s.take(10)) }.getOrElse { LocalDate.now() }
    fun add(s: String, days: Int): String = of(s).plusDays(days.toLong()).toString()
    /** whole days from [a] to [b], positive when b is later */
    fun between(a: String, b: String): Int = ChronoUnit.DAYS.between(of(a), of(b)).toInt()
    fun month(s: String) = s.take(7)
    fun shift(month: String, by: Int): String = YearMonth.parse(month).plusMonths(by.toLong()).toString()
    /** "ธันวาคม 2569" */
    fun monthName(month: String) = thMonth(YearMonth.parse(month).atDay(1))
    /** "ธันวาคม" */
    fun shortMonth(month: String) = monthName(month).substringBefore(' ')

    /** "วันนี้", "พรุ่งนี้", "ศ. 18 ธ.ค." */
    fun heading(s: String) = when (between(today, s)) {
        0 -> "วันนี้"
        1 -> "พรุ่งนี้"
        else -> "${thDay(of(s))} ${thDate(s)}"
    }
}
