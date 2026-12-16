package com.edity.app.hub.planner

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.thDate
import com.edity.app.core.generated.PlannerData
import com.edity.app.design.CardHead
import com.edity.app.design.CountMark
import com.edity.app.design.EdityCard
import com.edity.app.design.Hairline
import com.edity.app.design.Heading
import com.edity.app.design.Palette
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.semibold

/** what needs attention: everything already late, then the next 14 days, day by day */
@Composable
internal fun PlannerUpcoming(d: PlannerData) {
    val all = remember(d) { d.entries() }
    val today = Day.today
    val end = Day.add(today, 13)
    val late = all.filter { it.late }
    val days = all.filter { e -> e.date.let { it != null && it in today..end } && (e.item?.let { !it.done } ?: e.order!!.open) }.groupBy { it.date!! }.toSortedMap()
    EdityCard {
        CardHead("ที่จะถึง", sub = "ที่เลยกำหนดมาแล้ว และ 14 วันข้างหน้า")
        if (late.isEmpty() && days.isEmpty()) Text("14 วันข้างหน้ายังไม่มีอะไรลงไว้ และไม่มีอะไรเลยกำหนด", Modifier.padding(top = 10.dp), color = Palette.Ink2)
        if (late.isNotEmpty()) {
            Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("เลยกำหนด", style = Type.Base.semibold, color = Palette.Bad)
                CountMark(late.size)
            }
            late.forEachIndexed { i, e -> if (i > 0) Hairline(); EntryRow(e, showDate = true, explainLate = true) }
        }
        days.forEach { (day, entries) ->
            Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Heading(Day.heading(day), Modifier.alignByBaseline(), style = Type.Base.semibold)
                if (day <= Day.add(today, 1)) Text(thDate(day), Modifier.alignByBaseline(), style = Type.Sm, color = Palette.Ink2)
            }
            entries.forEachIndexed { i, e -> if (i > 0) Hairline(); EntryRow(e) }
        }
    }
}
