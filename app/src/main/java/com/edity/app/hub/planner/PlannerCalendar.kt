package com.edity.app.hub.planner

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.edity.app.core.generated.PlannerItem
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.CardHead
import com.edity.app.design.Corner
import com.edity.app.design.Duo
import com.edity.app.design.EdityCard
import com.edity.app.design.Glyph
import com.edity.app.design.Hairline
import com.edity.app.design.Heading
import com.edity.app.design.InkPress
import com.edity.app.design.NumberText
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.RoundIconButton
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.design.press
import com.edity.app.design.raised
import com.edity.app.design.semibold
import com.edity.app.shared.WeekdayRow
import com.edity.app.shared.longDay
import com.edity.app.shared.monthWeeks
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.abs

/** which month everything below is about, and the way to another one */
@Composable
internal fun MonthBar(month: String, onMonth: (String) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(start = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Heading(Day.monthName(month), Modifier.weight(1f), style = Type.Xl2)
        if (month != Day.thisMonth) PillButton("วันนี้", { onMonth(Day.thisMonth) }, kind = ButtonKind.Line)
        RoundIconButton("เดือนก่อนหน้า", { onMonth(Day.shift(month, -1)) }, glyph = Glyph.Back)
        RoundIconButton("เดือนถัดไป", { onMonth(Day.shift(month, 1)) }, glyph = Glyph.Next)
    }
}

/** The month on the ground, a dot for each entry. A press picks the day, a swipe turns the page */
@Composable
internal fun MonthGrid(month: String, day: String, entries: Map<String, List<PlannerEntry>>, onMonth: (String) -> Unit, onDay: (String) -> Unit) {
    val turn by rememberUpdatedState(onMonth)
    var pulled by remember { mutableFloatStateOf(0f) }
    Column(
        Modifier.fillMaxWidth().pointerInput(month) {
            detectHorizontalDragGestures(onDragStart = { pulled = 0f }, onDragEnd = { if (abs(pulled) > 56.dp.toPx()) turn(Day.shift(month, if (pulled < 0) 1 else -1)) }) { change, by -> change.consume(); pulled += by }
        },
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        WeekdayRow(Modifier.padding(bottom = 4.dp))
        monthWeeks(YearMonth.parse(month)).forEach { week -> Row(Modifier.fillMaxWidth()) { week.forEach { DayCell(it, day, month, entries[it.toString()].orEmpty(), onDay) } } }
    }
}

@Composable
private fun RowScope.DayCell(d: LocalDate, picked: String, month: String, entries: List<PlannerEntry>, onDay: (String) -> Unit) {
    val key = d.toString()
    val on = key == picked
    val today = key == Day.today
    val inside = Day.month(key) == month
    Column(
        Modifier.weight(1f).padding(horizontal = 2.dp)
            .then(if (on) Modifier.background(Palette.Ink, Corner.field) else if (today) Modifier.raised(Corner.field) else Modifier)
            .press(Corner.field, onInk = on) { onDay(key) }
            .semantics(mergeDescendants = true) { contentDescription = "${longDay(d)}${if (today) " วันนี้" else ""} ${if (entries.isEmpty()) "ไม่มีรายการ" else "${entries.size} รายการ"}"; selected = on }
            .heightIn(min = 52.dp).padding(top = 6.dp, bottom = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        NumberText("${d.dayOfMonth}", Modifier.clearAndSetSemantics { }, style = if (on || today) Type.Lg.semibold else Type.Lg, color = if (on) Palette.Card else if (inside) Palette.Ink else Palette.N400)
        Row(Modifier.height(7.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            entries.take(3).forEach { e -> Dot(if (e.late) Palette.Alert else if (on && e.kind == EntryKind.Order) Palette.Card else e.kind.mark, 7.dp) }
        }
    }
}

@Composable
private fun Dot(color: Color, size: Dp) = Spacer(Modifier.size(size).background(color, Corner.pill))

/** what the dots stand for */
@Composable
internal fun MonthKey() {
    FlowRow(Modifier.padding(start = 4.dp).clearAndSetSemantics { }, horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        (EntryKind.entries.map { it.label to it.mark } + ("เลยกำหนด" to Palette.Alert)).forEach { (name, color) ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) { Dot(color, 9.dp); Text(name, style = Type.Sm, color = Palette.N700) }
        }
    }
}

/** the picked day's list under the month */
@Composable
internal fun DayCard(day: String, entries: List<PlannerEntry>, onAdd: () -> Unit) {
    EdityCard {
        CardHead(longDay(Day.of(day)), sub = if (day == Day.today) "วันนี้" else null) { PillButton("เพิ่ม", onAdd, kind = ButtonKind.Line, size = ButtonSize.Small, glyph = Glyph.Plus) }
        if (entries.isEmpty()) Text("ยังไม่มีรายการ", Modifier.padding(top = 8.dp), color = Palette.Ink2)
        else Column(Modifier.padding(top = 6.dp)) { entries.forEachIndexed { i, e -> if (i > 0) Hairline(); EntryRow(e) } }
    }
}

/** items without a day wait here until they get one */
@Composable
internal fun NoDayCard(items: List<PlannerItem>) {
    val opener = LocalEntryOpener.current
    EdityCard {
        CardHead("ยังไม่ลงวัน", sub = if (items.isEmpty()) "ไอเดียที่ยังไม่รู้ว่าจะทำวันไหน จะมารออยู่ตรงนี้" else "กดค้างเพื่อเลือกวัน หรือเปิดแล้วใส่วันที่")
        if (items.isEmpty()) return@EdityCard
        FlowRow(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items.forEach { i ->
                val e = PlannerEntry(i)
                Row(
                    Modifier.alpha(if (i.isNew) 0.6f else 1f).raised(Corner.pill).clip(Corner.pill)
                        .combinedClickable(null, InkPress.OnLight, enabled = !i.isNew, role = Role.Button, onLongClickLabel = "ตัวเลือกอื่น", onLongClick = { opener.more(i) }) { opener.open(e) }
                        .heightIn(min = 48.dp).padding(horizontal = 14.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Duo(e.kind.icon, size = 18.dp)
                    Text(i.title, Modifier.weight(1f, fill = false), style = Type.Sm.medium, maxLines = 1)
                    Text(if (i.isNew) "กำลังเพิ่ม" else e.state.first, style = Type.Sm, color = Palette.Ink2, maxLines = 1)
                }
            }
        }
    }
}
