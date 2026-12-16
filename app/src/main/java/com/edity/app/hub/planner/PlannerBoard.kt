package com.edity.app.hub.planner

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.baht
import com.edity.app.core.format.thDate
import com.edity.app.core.generated.CrmStages
import com.edity.app.core.generated.Labels
import com.edity.app.core.generated.PlannerData
import com.edity.app.core.generated.PlannerItem
import com.edity.app.core.generated.PlannerKinds
import com.edity.app.design.Corner
import com.edity.app.design.EdityCard
import com.edity.app.design.Heading
import com.edity.app.design.InkPress
import com.edity.app.design.LocalSide
import com.edity.app.design.NumberText
import com.edity.app.design.Palette
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.bleed
import com.edity.app.design.medium
import com.edity.app.design.semibold
import com.edity.app.design.tabular
import com.edity.app.shared.PickPill
import com.edity.app.shared.PlatformMarks
import kotlinx.coroutines.Job

/** one step of a board and what stands on it */
internal class Lane(val key: String, val title: String, val entries: List<PlannerEntry>) {
    val sum = entries.sumOf { it.amount }
}

/** the steps of making a clip. Income has none, so it is not on the board */
internal fun workLanes(items: List<PlannerItem>, month: String): List<Lane> {
    val work = items.filter { it.kind != PlannerKinds.INCOME && (it.day == null || Day.month(it.day!!) == month) }.map { PlannerEntry(it) }.sortedWith(PlannerEntry.inOrder)
    return Labels.plannerStatus.map { (key, name) -> Lane(key, name, work.filter { it.item?.status == key }) }
}

/** paid work from the first message to the money: open deals of any month, finished ones of this month only */
internal fun dealLanes(d: PlannerData, month: String): List<Lane> {
    fun keep(stage: String, day: String?) = stage != CrmStages.DONE || day == null || Day.month(day) == month
    val mine = d.items.filter { it.kind == PlannerKinds.JOB && keep(it.stage, it.paidAt ?: it.day) }.map { PlannerEntry(it) }.sortedWith(PlannerEntry.inOrder)
    val theirs = d.orders.filter { o -> o.stage?.let { keep(it, o.date) } == true }.map { PlannerEntry(it) }
    return Labels.crmStages.map { (key, name) -> Lane(key, name, theirs.filter { it.order?.stage == key } + mine.filter { it.item?.stage == key }) }
}

/** the same items as a pipeline, one column a step. The pill on a card moves it on */
@Composable
internal fun PlannerBoard(lanes: List<Lane>, deals: Boolean, onMove: (PlannerItem, String) -> Unit) {
    val state = rememberSaveable(deals, saver = LazyListState.Saver) { LazyListState(lanes.indexOfFirst { it.entries.isNotEmpty() }.coerceAtLeast(0)) }
    LazyRow(
        Modifier.fillMaxWidth().bleed(), state, PaddingValues(start = LocalSide.current, end = LocalSide.current, bottom = 28.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp), flingBehavior = rememberSnapFlingBehavior(state, SnapPosition.Start),
    ) {
        items(lanes, key = { it.key }) { lane ->
            Column(Modifier.width(290.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Heading(lane.title, style = Type.Lg.semibold)
                    NumberText("${lane.entries.size}", style = Type.Base, color = Palette.Ink2)
                    Spacer(Modifier.weight(1f))
                    if (deals && lane.sum > 0) NumberText(baht(lane.sum), style = Type.Row.medium)
                }
                if (lane.entries.isEmpty()) Text(if (deals) "ยังไม่มี" else "ยังไม่มีใน “${lane.title}”", Modifier.padding(horizontal = 4.dp, vertical = 8.dp), style = Type.Sm, color = Palette.Ink2)
                lane.entries.forEach { BoardCard(it, lane.key, deals, onMove) }
            }
        }
    }
}

@Composable
private fun BoardCard(entry: PlannerEntry, step: String, deal: Boolean, onMove: (PlannerItem, String) -> Unit) {
    val opener = LocalEntryOpener.current
    val i = entry.item
    val new = i?.isNew == true
    val name = if (deal) entry.brand.ifBlank { entry.title } else entry.title
    val line = when {
        entry.order != null -> "งานบน Edity ${entry.state.first}"
        deal -> if (entry.brand.isBlank()) "" else entry.title
        else -> listOf(if (entry.kind == EntryKind.Job) entry.kind.label else "", entry.brand).filter { it.isNotBlank() }.joinToString(" ")
    }
    val late = i?.workLate ?: entry.late
    EdityCard(Modifier.alpha(if (new) 0.6f else 1f), padding = PaddingValues(0.dp)) {
        Column(
            Modifier.fillMaxWidth().clip(Corner.card).combinedClickable(null, InkPress.OnLight, enabled = !new, role = Role.Button, onLongClickLabel = "ตัวเลือกอื่น", onLongClick = { i?.let(opener.more) }) { opener.open(entry) }
                .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = if (i == null) 14.dp else 8.dp),
        ) {
            Text(name, style = Type.Base.medium, maxLines = 3)
            if (line.isNotBlank()) Text(line, style = Type.Sm, color = Palette.Ink2, maxLines = 2)
            if (i != null) Text(entry.date?.let { listOfNotNull(thDate(it), i.time, "เลยกำหนด".takeIf { late }).joinToString(" ") } ?: "ยังไม่ลงวัน", style = Type.Sm.tabular, color = if (late) Palette.Bad else Palette.Ink2)
            if (!deal && i != null && i.checklist.isNotEmpty()) Text("ทำแล้ว ${i.checklist.count { it.done }}/${i.checklist.size}", style = Type.Sm.tabular, color = Palette.Ink2)
            if (entry.hasMoney || deal && entry.amount > 0) Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                NumberText(baht(entry.amount), style = if (deal) Type.Lg.semibold else Type.Base.semibold)
                if (!deal) Text(Labels.payStatus.getValue(if (entry.paid) "paid" else "waiting"), style = Type.Sm, color = if (entry.paid) Palette.Good else Palette.Ink2)
            }
        }
        if (i != null) Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (new) Text("กำลังเพิ่ม", style = Type.Sm, color = Palette.Ink2)
            else PickPill("ย้าย “$name” ไปขั้น", (if (deal) Labels.crmStages else Labels.plannerStatus).toList(), step, { onMove(i, it) })
            Spacer(Modifier.weight(1f))
            if (!deal) PlatformMarks(i.platforms, size = 17.dp)
        }
    }
}
