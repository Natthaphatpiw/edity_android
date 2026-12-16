package com.edity.app.hub.planner

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.edity.app.core.Waiting
import com.edity.app.core.format.baht
import com.edity.app.core.generated.PlannerData
import com.edity.app.core.generated.PlannerKinds
import com.edity.app.core.generated.PlannerStatuss
import com.edity.app.design.BottomSheet
import com.edity.app.design.Glyph
import com.edity.app.design.Hairline
import com.edity.app.design.Icon
import com.edity.app.design.LinkButton
import com.edity.app.design.NumberText
import com.edity.app.design.Palette
import com.edity.app.design.SkyCard
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.kept
import com.edity.app.design.medium
import com.edity.app.design.pressRow
import com.edity.app.design.semibold
import com.edity.app.hub.me.waiting
import kotlin.math.abs

/** What a month's planner adds up to. The ฉัน tab, the planner and finance read the same sums, so they never disagree */
class PlannerSums(data: PlannerData, month: String) {
    val paid: List<PlannerEntry>
    val waiting: List<PlannerEntry>
    val due: List<PlannerEntry>
    val late: List<PlannerEntry>
    val noDay: List<PlannerEntry>
    /** what came in last month; null when that month holds no money at all */
    val before: Double?
    val paidTotal get() = paid.sumOf { it.amount }
    val waitingTotal get() = waiting.sumOf { it.amount }

    init {
        val today = Day.today
        val soon = Day.add(today, 7)
        val all = data.entries()
        fun money(m: String) = all.filter { it.hasMoney && it.date?.let(Day::month) == m }
        val (p, w) = money(month).partition { it.paid }
        paid = p
        waiting = w
        due = all.filter { e -> e.date.let { it != null && it in today..soon } && (e.item?.let { it.kind != PlannerKinds.INCOME && it.status != PlannerStatuss.POSTED } ?: e.order!!.open) }
        late = all.filter { it.late }
        noDay = all.filter { it.item?.hasMoney == true && it.date == null }
        before = money(Day.shift(month, -1)).ifEmpty { null }?.filter { it.paid }?.sumOf { it.amount }
    }
}

/** the questions the month answers; each opens exactly the rows that add up to its number */
enum class PlannerDrill(val empty: String, val money: Boolean) {
    Paid("เดือนนี้ยังไม่มีรายการที่ได้รับเงินแล้ว ใส่จำนวนเงินในงานจ้างหรือเพิ่มรายรับ แล้วเลือก “ได้รับแล้ว”", true),
    Waiting("ไม่มีเงินที่ค้างรับในเดือนนี้", true),
    Due("7 วันข้างหน้ายังไม่มีงานที่ต้องส่ง", false),
    Late("ไม่มีอะไรเลยกำหนด", false),
    NoDay("ไม่มีรายการแบบนี้แล้ว", true);

    fun title(month: String) = when (this) {
        Paid -> "ได้รับแล้วใน${Day.monthName(month)}"
        Waiting -> "รอรับเงินของ${Day.monthName(month)}"
        Due -> "งานที่ต้องส่งใน 7 วัน"
        Late -> "เลยกำหนด"
        NoDay -> "ใส่เงินไว้ แต่ยังไม่ลงวัน"
    }
    fun list(s: PlannerSums) = when (this) { Paid -> s.paid; Waiting -> s.waiting; Due -> s.due; Late -> s.late; NoDay -> s.noDay }
}

@Composable
internal fun MonthMoney(month: String, sums: PlannerSums, onDrill: (PlannerDrill) -> Unit) {
    val current = month == Day.thisMonth
    val name = Day.shortMonth(month)
    SkyCard {
        Row(Modifier.fillMaxWidth().pressRow { onDrill(PlannerDrill.Paid) }, verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(if (current) "รายรับเดือนนี้" else "รายรับ $name", style = Type.Sm, color = Palette.N700)
                NumberText(baht(sums.paidTotal), style = Type.Xl3)
                Text(if (sums.paid.isEmpty()) "ยังไม่มีที่ได้รับ" else "ได้รับแล้ว ${sums.paid.size} รายการ", style = Type.Sm, color = Palette.N700)
            }
            Icon(Glyph.Next, size = 18.dp, tint = Palette.N700)
        }
        Spacer(Modifier.height(8.dp))
        MoneyLine("รอรับเงิน", if (sums.waiting.isEmpty()) "ไม่มีที่ค้างรับ" else "ยังไม่เข้า ${sums.waiting.size} รายการ", baht(sums.waitingTotal)) { onDrill(PlannerDrill.Waiting) }
        MoneyLine("งานที่ต้องส่งใน 7 วัน", "นับจากวันนี้", "${sums.due.size} งาน") { onDrill(PlannerDrill.Due) }
        MoneyLine("เลยกำหนด", if (sums.late.isEmpty()) "ไม่มีอะไรค้าง" else "งานที่ยังไม่โพสต์ หรือเงินที่ยังไม่เข้า", "${sums.late.size} รายการ", bad = sums.late.isNotEmpty()) { onDrill(PlannerDrill.Late) }
        sums.before?.let { was ->
            val diff = sums.paidTotal - was
            Text(
                "${Day.shortMonth(Day.shift(month, -1))}ได้รับ ${baht(was)} ${if (current) "เดือนนี้ได้รับแล้ว" else "${name}ได้รับ"} ${baht(sums.paidTotal)}" +
                    (if (diff == 0.0) "" else " ${if (diff > 0) "มากกว่า" else "น้อยกว่า"} ${baht(abs(diff))}") + if (current) " (เดือนนี้ยังไม่จบ)" else "",
                Modifier.padding(top = 10.dp), style = Type.Sm, color = Palette.N700,
            )
        }
        if (sums.noDay.isNotEmpty()) {
            Text("มี ${sums.noDay.size} รายการที่ใส่เงินไว้ ${baht(sums.noDay.sumOf { it.amount })} แต่ยังไม่ลงวัน จึงยังไม่นับในเดือนไหน", Modifier.padding(top = 10.dp), style = Type.Sm, color = Palette.N700)
            LinkButton("ดูรายการ", { onDrill(PlannerDrill.NoDay) }, Modifier.offset(x = (-8).dp))
        }
    }
}

@Composable
private fun MoneyLine(title: String, sub: String, value: String, bad: Boolean = false, onClick: () -> Unit) {
    Spacer(Modifier.fillMaxWidth().height(1.dp).background(Palette.Sky2))
    Row(Modifier.fillMaxWidth().pressRow(onClick = onClick).heightIn(min = 60.dp).padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) { Text(title, style = Type.Base.medium); Text(sub, style = Type.Sm, color = Palette.N700) }
        NumberText(value, style = Type.Lg.semibold, color = if (bad) Palette.Bad else Palette.Ink)
        Icon(Glyph.Next, size = 18.dp, tint = Palette.N700)
    }
}

/** the rows behind one of the month's numbers */
@Composable
internal fun DrillSheet(drill: PlannerDrill?, month: String, sums: PlannerSums, onClose: () -> Unit) {
    val d = kept(drill) ?: return
    val list = d.list(sums)
    val opener = LocalEntryOpener.current
    BottomSheet(drill != null, onClose, d.title(month), help = if (list.isEmpty()) null else (if (d.money) "รวม ${baht(list.sumOf { it.amount })} จาก " else "") + "${list.size} รายการ") {
        if (list.isEmpty()) Text(d.empty, Modifier.padding(vertical = 12.dp), color = Palette.Ink2)
        CompositionLocalProvider(LocalEntryOpener provides remember(opener) { EntryOpener({ onClose(); opener.open(it) }, { onClose(); opener.more(it) }) }) {
            list.forEachIndexed { i, e -> if (i > 0) Hairline(); EntryRow(e, showDate = true, explainLate = !d.money) }
        }
    }
}
