package com.edity.app.hub.planner

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.baht
import com.edity.app.core.format.thDate
import com.edity.app.core.generated.Labels
import com.edity.app.core.generated.PayStatuss
import com.edity.app.core.generated.PlannerData
import com.edity.app.core.generated.PlannerKinds
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.EdityCard
import com.edity.app.design.Glyph
import com.edity.app.design.Hairline
import com.edity.app.design.NumberText
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.Segmented
import com.edity.app.design.SwipeRow
import com.edity.app.design.Tag
import com.edity.app.design.TagTone
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.design.tabular
import com.edity.app.shared.PickPill
import com.edity.app.shared.PlatformMarks
import kotlinx.coroutines.flow.drop

/** Everything in rows: this month or all of it, by date either way. Step and payment change right in the row */
@Composable
internal fun PlannerTable(d: PlannerData, month: String) {
    var all by rememberSaveable { mutableStateOf(false) }
    var newestFirst by rememberSaveable { mutableStateOf(false) }
    val rows = remember(d, month, all, newestFirst) {
        val shown = d.entries().filter { all || it.item != null && it.date == null || it.date?.let(Day::month) == month }
        val (dated, open) = shown.partition { it.date != null }
        // rows with no day sit at the end, whichever way the dates run
        (if (newestFirst) dated.reversed() else dated) + open
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Segmented(listOf(false to Day.monthName(month), true to "ทุกเดือน"), all, { all = it })
        Row(Modifier.fillMaxWidth().padding(start = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("${rows.size} รายการ", Modifier.weight(1f), style = Type.Sm.tabular, color = Palette.N700)
            PillButton(if (newestFirst) "ใหม่ไปเก่า" else "เก่าไปใหม่", { newestFirst = !newestFirst }, kind = ButtonKind.Quiet, glyph = if (newestFirst) Glyph.Down else Glyph.Up, size = ButtonSize.Small)
        }
        EdityCard(padding = PaddingValues(horizontal = 18.dp, vertical = 6.dp)) {
            if (rows.isEmpty()) Text("ยังไม่มีรายการใน${if (all) "แพลนเนอร์" else Day.monthName(month)}", Modifier.fillMaxWidth().padding(vertical = 28.dp), color = Palette.Ink2, align = TextAlign.Center)
            rows.forEachIndexed { i, e -> if (i > 0) Hairline(); TableRow(e) }
        }
    }
}

@Composable
private fun TableRow(e: PlannerEntry) {
    val opener = LocalEntryOpener.current
    val i = e.item
    val new = i?.isNew == true
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        SwipeRow(opener.swipes(e)) { offers -> Column(offers.fillMaxWidth().pressRowLong(!new, "เปิด", i?.takeIf { !new }?.let { { opener.more(it) } }) { opener.open(e) }.padding(vertical = 6.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(e.title, Modifier.weight(1f), style = Type.Base.medium)
                if (e.order != null || e.hasMoney) NumberText(baht(e.amount))
            }
            val late = e.lateText != null
            val day = e.date?.let { thDate(it) + if (late) " เลย ${Day.between(it, Day.today)} วัน" else "" } ?: "ยังไม่ลงวัน"
            Text(buildAnnotatedString {
                append(listOf(e.kind.label, e.brand).filter { it.isNotBlank() }.joinToString("   ") + "   ")
                if (late) withStyle(SpanStyle(color = Palette.Bad)) { append(day) } else append(day)
            }, style = Type.Sm, color = Palette.Ink2)
        } }
        FlowRow(Modifier.padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp), itemVerticalAlignment = Alignment.CenterVertically) {
            when {
                new -> Text("กำลังเพิ่ม", style = Type.Sm, color = Palette.Ink2)
                i != null -> {
                    if (i.kind != PlannerKinds.INCOME) PickPill("สถานะของ “${i.title}”", Labels.plannerStatus.toList(), i.status, { PlannerStore.change(i.id, "status" to it) })
                    if (i.hasMoney) PickPill("การรับเงินของ “${i.title}”", Labels.payStatus.toList().drop(1), i.pay, { PlannerStore.change(i.id, "pay" to it) }, tone = if (i.pay == PayStatuss.PAID) Palette.Good else Palette.Ink)
                    PlatformMarks(i.platforms, size = 17.dp)
                }
                e.order != null -> {
                    Tag(Labels.orderStatus[e.order.status].orEmpty(), tone = if (e.done) TagTone.Good else TagTone.Plain)
                    Tag(Labels.payStatus.getValue(if (e.paid) "paid" else "waiting"), tone = if (e.paid) TagTone.Good else TagTone.Plain)
                }
            }
        }
    }
}
