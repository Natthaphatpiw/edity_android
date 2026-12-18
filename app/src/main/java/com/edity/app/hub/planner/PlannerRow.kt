package com.edity.app.hub.planner

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.baht
import com.edity.app.core.format.thDate
import com.edity.app.core.generated.Labels
import com.edity.app.core.generated.PlannerItem
import com.edity.app.design.Corner
import com.edity.app.design.Duo
import com.edity.app.design.DuoIcon
import com.edity.app.design.Glyph
import com.edity.app.design.Icon
import com.edity.app.design.InkPress
import com.edity.app.design.NumberText
import com.edity.app.design.Palette
import com.edity.app.design.SwipeAction
import com.edity.app.design.SwipeRow
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.nav.HubRoute
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MarketRoute
import com.edity.app.shared.PlatformMarks

/** the square at the start of a row: the kind by icon and tint, red when its day has passed, a tick when nothing is left to do */
@Composable
fun EntryTile(entry: PlannerEntry, modifier: Modifier = Modifier) {
    Box(modifier.size(44.dp).background(if (entry.late) Palette.BadTint else entry.kind.tint, Corner.tile).semantics { contentDescription = entry.kind.label }, contentAlignment = Alignment.Center) {
        Duo(entry.kind.icon, size = 22.dp)
        if (entry.done) Box(Modifier.align(Alignment.BottomEnd).offset(5.dp, 5.dp).size(20.dp).background(Palette.Card, Corner.pill).padding(2.dp).background(Palette.Good, Corner.pill), contentAlignment = Alignment.Center) {
            Icon(Glyph.Check, size = 11.dp, tint = Palette.Card, weight = 3.4f)
        }
    }
}

/** one entry as a row: what kind it is, its name, where it stands, and the money. A long press offers what else can be done */
@Composable
fun EntryRow(entry: PlannerEntry, modifier: Modifier = Modifier, showDate: Boolean = false, explainLate: Boolean = false) {
    val open = LocalEntryOpener.current
    val new = entry.item?.isNew == true
    SwipeRow(open.swipes(entry), modifier) { offers -> Row(
        offers.fillMaxWidth().alpha(if (new) 0.6f else 1f).pressEntry(entry, open, enabled = !new).heightIn(min = 60.dp).padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        EntryTile(entry)
        Column(Modifier.weight(1f)) {
            Text(entry.title, style = Type.Base.medium, maxLines = 2)
            val (state, tone) = entry.state
            val facts = listOfNotNull("กำลังเพิ่ม".takeIf { new }, entry.kind.label.takeIf { entry.order != null }, entry.brand.ifBlank { null }, entry.date?.takeIf { showDate }?.let { thDate(it) }, entry.item?.time)
            Text(buildAnnotatedString { withStyle(SpanStyle(color = tone)) { append(state) }; facts.forEach { append("   $it") } }, style = Type.Sm, color = Palette.Ink2)
            if (explainLate) entry.lateText?.let { Text(it, style = Type.Sm, color = Palette.Bad) }
            entry.item?.let { i ->
                val at = Reminders.of(i.id)
                if (at != null && Reminders.moment(i, at) != null) Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                    Duo(DuoIcon.Bell, size = 15.dp)
                    Text("เตือน${at.label(i.time != null)}", style = Type.Sm, color = Palette.Ink2)
                }
            }
        }
        if (entry.hasMoney) Column(horizontalAlignment = Alignment.End) {
            NumberText(baht(entry.amount))
            Text(Labels.payStatus.getValue(if (entry.paid) "paid" else "waiting"), style = Type.Sm, color = if (entry.paid) Palette.Good else if (entry.late) Palette.Bad else Palette.Ink2)
        } else PlatformMarks(entry.item?.platforms.orEmpty(), Modifier.padding(top = 4.dp))
    } }
}

/** Opens an entry, the item's form or the order's room, and shows what a long press offers. [behind]: what stands behind its row */
class EntryOpener(val open: (PlannerEntry) -> Unit, val more: (PlannerItem) -> Unit, private val behind: (PlannerItem) -> List<SwipeAction> = { emptyList() }) {
    /** nothing behind an order, which has its own room, nor behind what is still being added */
    fun swipes(e: PlannerEntry) = e.item?.takeIf { !it.isNew }?.let(behind).orEmpty()
}

val LocalEntryOpener = staticCompositionLocalOf<EntryOpener> { error("no EntryOpener here") }

@Composable
private fun Modifier.pressEntry(entry: PlannerEntry, opener: EntryOpener, enabled: Boolean): Modifier {
    val item = entry.item?.takeIf { !it.isNew }
    return pressRowLong(enabled, "เปิด", onLong = item?.let { { opener.more(it) } }) { opener.open(entry) }
}

/** a row that also answers a long press */
@Composable
fun Modifier.pressRowLong(enabled: Boolean, label: String, onLong: (() -> Unit)?, onClick: () -> Unit): Modifier {
    val out = 10.dp
    return layout { measurable, constraints ->
        val wide = constraints.maxWidth + 2 * out.roundToPx()
        val p = measurable.measure(constraints.copy(minWidth = wide, maxWidth = wide))
        layout(constraints.maxWidth, p.height) { p.place(-out.roundToPx(), 0) }
    }.clip(Corner.field).combinedClickable(interactionSource = null, indication = InkPress.OnLight, enabled = enabled, role = Role.Button, onClickLabel = label, onLongClickLabel = if (onLong != null) "ตัวเลือกอื่น" else null, onLongClick = onLong, onClick = onClick).padding(horizontal = out)
}

/** makes rows open what they stand for, and holds the sheet of a long press */
@Composable
fun WithEntries(content: @Composable () -> Unit) {
    val nav = LocalNav.current
    var more by rememberSaveable { mutableStateOf<String?>(null) }
    val opener = remember(nav) {
        EntryOpener({ e -> if (e.order != null) nav.open(MarketRoute.OrderRoom(e.order.id)) else nav.open(HubRoute.PlannerItem(e.id)) }, { more = it.id }) { i ->
            listOfNotNull(
                i.finishing?.let { SwipeAction("${it}แล้ว", Glyph.Check) { PlannerStore.finish(nav, i) } },
                SwipeAction("ลบ", Glyph.Trash, label = "ลบรายการนี้", danger = true) { PlannerStore.remove(nav, listOf(i.id)) },
            )
        }
    }
    CompositionLocalProvider(LocalEntryOpener provides opener, content = content)
    EntrySheet(more) { more = null }
}
