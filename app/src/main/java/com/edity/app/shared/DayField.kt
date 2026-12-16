package com.edity.app.shared

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.thDate
import com.edity.app.core.format.thMonth
import com.edity.app.design.BottomSheet
import com.edity.app.design.ButtonKind
import com.edity.app.design.Corner
import com.edity.app.design.Glyph
import com.edity.app.design.Labelled
import com.edity.app.design.NumberText
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.RoundIconButton
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.press
import com.edity.app.design.semibold
import java.time.LocalDate
import java.time.YearMonth

/** A day as the server writes it, "2026-12-15", picked from a calendar; can be left empty when [clears] */
@Composable
fun DayField(label: String, day: String?, onPick: (String?) -> Unit, modifier: Modifier = Modifier, empty: String = "เลือกวันที่", from: LocalDate? = null, to: LocalDate? = null, clears: Boolean = true, help: String? = null, error: String? = null, enabled: Boolean = true) {
    var open by rememberSaveable { mutableStateOf(false) }
    Labelled(label, modifier, help, error) { FieldFace(thDate(day), { open = true }, label, empty = empty, enabled = enabled) }
    DaySheet(open, { open = false }, label, day, onPick, from, to, clears)
}

/** a month to pick one day from. Days before [from] and after [to] cannot be picked */
@Composable
fun DaySheet(open: Boolean, onClose: () -> Unit, title: String, day: String?, onPick: (String?) -> Unit, from: LocalDate? = null, to: LocalDate? = null, clears: Boolean = true) {
    BottomSheet(open, onClose, title) {
        val picked = remember(day) { day?.let { runCatching { LocalDate.parse(it.take(10)) }.getOrNull() } }
        val today = LocalDate.now()
        var month by rememberSaveable(stateSaver = Saver({ it.toString() }, { YearMonth.parse(it) })) { mutableStateOf(YearMonth.from(picked ?: maxOf(from ?: today, today))) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(thMonth(month.atDay(1)), Modifier.weight(1f), style = Type.Lg.semibold)
            RoundIconButton("เดือนก่อนหน้า", { month = month.minusMonths(1) }, glyph = Glyph.Back, enabled = from == null || month > YearMonth.from(from))
            RoundIconButton("เดือนถัดไป", { month = month.plusMonths(1) }, glyph = Glyph.Next, enabled = to == null || month < YearMonth.from(to))
        }
        WeekdayRow(Modifier.padding(top = 10.dp))
        monthWeeks(month).forEach { week ->
            Row(Modifier.fillMaxWidth()) {
                week.forEach { d ->
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        if (YearMonth.from(d) == month) {
                            val on = d == picked
                            val can = (from == null || d >= from) && (to == null || d <= to)
                            Box(
                                Modifier.size(46.dp)
                                    .then(if (on) Modifier.background(Palette.Ink, Corner.pill) else if (d == today) Modifier.background(Palette.N100, Corner.pill) else Modifier)
                                    .press(Corner.pill, enabled = can, onInk = on) { onClose(); onPick(d.toString()) }
                                    .semantics { contentDescription = longDay(d); selected = on },
                                contentAlignment = Alignment.Center,
                            ) { NumberText("${d.dayOfMonth}", Modifier.clearAndSetSemantics { }, style = if (on || d == today) Type.Base.semibold else Type.Base, color = if (on) Palette.Card else if (can) Palette.Ink else Palette.N400) }
                        } else Spacer(Modifier.size(46.dp))
                    }
                }
            }
        }
        if (clears && day != null) PillButton("ล้างวันที่", { onClose(); onPick(null) }, Modifier.fillMaxWidth().padding(top = 10.dp), kind = ButtonKind.Line)
    }
}

/** Sunday first, as the website's calendar */
@Composable
fun WeekdayRow(modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().clearAndSetSemantics { }) {
        listOf("อา", "จ", "อ", "พ", "พฤ", "ศ", "ส").forEach { Text(it, Modifier.weight(1f), style = Type.Sm, color = Palette.Ink2, align = TextAlign.Center) }
    }
}

/** the weeks a month shows, Sunday first; days of the months beside it fill the first and the last week */
fun monthWeeks(month: YearMonth): List<List<LocalDate>> {
    val first = month.atDay(1)
    val start = first.minusDays((first.dayOfWeek.value % 7).toLong())
    return (0L..5L).map { w -> (0L..6L).map { start.plusDays(w * 7 + it) } }.filter { w -> w.any { YearMonth.from(it) == month } }
}

private val LongDays = listOf("จันทร์", "อังคาร", "พุธ", "พฤหัสบดี", "ศุกร์", "เสาร์", "อาทิตย์")

/** "วันอังคารที่ 15 ธ.ค." */
fun longDay(d: LocalDate) = "วัน${LongDays[d.dayOfWeek.value - 1]}ที่ ${thDate(d.toString())}"
