package com.edity.app.hub.money

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.baht
import com.edity.app.core.format.count
import com.edity.app.core.format.thDate
import com.edity.app.core.format.thMonth
import com.edity.app.core.generated.FinanceSummaryByBrand
import com.edity.app.core.generated.FinanceSummaryByMonth
import com.edity.app.design.CardHead
import com.edity.app.design.Corner
import com.edity.app.design.EdityCard
import com.edity.app.design.Hairline
import com.edity.app.design.NumberText
import com.edity.app.design.Palette
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.design.semibold
import com.edity.app.design.tabular
import com.edity.app.hub.me.waiting
import com.edity.app.shared.Facts
import java.time.LocalDate

private val ChartOne = Palette.SkyDeep
private val ChartTwo = Palette.N400

@Composable
private fun ChartKey(one: String, two: String) = Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
    listOf(one to ChartOne, two to ChartTwo).forEach { (name, color) ->
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Spacer(Modifier.size(10.dp).background(color, Corner.pill))
            Text(name, style = Type.Sm, color = Palette.Ink2)
        }
    }
}

/** received money month by month: what reached the account and what was taken off for tax */
@Composable
internal fun MonthsCard(months: List<FinanceSummaryByMonth>) = EdityCard {
    CardHead("เงินที่ได้รับรายเดือน")
    if (months.size > 1) {
        ChartKey("รับสุทธิ", "ถูกหัก")
        val top = months.maxOf { it.net + it.wht }.coerceAtLeast(1.0)
        // the list under it says every number
        Column(Modifier.padding(top = 14.dp, bottom = 10.dp).clearAndSetSemantics { }) {
            NumberText(count(top), style = Type.Xs, color = Palette.Ink2)
            Row(
                Modifier.fillMaxWidth().height(150.dp).drawBehind { for (i in 0..3) (size.height * i / 3).let { drawLine(Palette.Line, Offset(0f, it), Offset(size.width, it), 1.dp.toPx()) } },
                verticalAlignment = Alignment.Bottom,
            ) {
                months.forEach { m ->
                    Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.Bottom, horizontalAlignment = Alignment.CenterHorizontally) {
                        if (m.wht > 0) Spacer(Modifier.padding(bottom = 2.dp).width(18.dp).fillMaxHeight((m.wht / top).toFloat()).background(ChartTwo, Corner.tag))
                        // the share of the height that is left under the part above
                        Spacer(Modifier.width(18.dp).height((148 * m.net / top).dp).background(ChartOne, RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp)))
                    }
                }
            }
            Row(Modifier.padding(top = 6.dp)) { months.forEach { Text(thDate(it.month + "-01").split(' ').getOrElse(1) { "" }, Modifier.weight(1f), style = Type.Xs, color = Palette.Ink2, align = TextAlign.Center, maxLines = 1) } }
        }
    }
    months.forEachIndexed { i, m ->
        if (i > 0 || months.size > 1) Hairline()
        Row(Modifier.padding(vertical = 10.dp).semantics(mergeDescendants = true) { }, verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(runCatching { thMonth(LocalDate.parse(m.month + "-01")).substringBefore(' ') }.getOrDefault(m.month), style = Type.Base.medium)
                if (m.wht > 0) Facts("ก่อนหัก ${baht(m.gross)}", "ถูกหัก ${baht(m.wht)}")
            }
            NumberText(baht(m.net), style = Type.Lg.semibold)
        }
    }
}

/** who pays, how much is still out, and how fast */
@Composable
internal fun ClientsCard(clients: List<FinanceSummaryByBrand>) = EdityCard {
    CardHead("แยกตามลูกค้า", sub = "จ่ายภายใน นับเฉลี่ยจากวันที่ลงคลิปถึงวันที่ได้รับเงิน")
    val top = clients.maxOf { it.paid + it.waiting }.coerceAtLeast(1.0)
    if (clients.size > 1) ChartKey("จ่ายแล้ว", "ค้างอยู่")
    clients.forEachIndexed { i, b ->
        if (i > 0) Hairline()
        Column(Modifier.padding(vertical = 12.dp).semantics(mergeDescendants = true) { }, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(b.brand.ifEmpty { "ไม่ระบุชื่อ" }, Modifier.weight(1f).alignByBaseline(), style = Type.Base.medium)
                Text("จ่ายแล้ว ${baht(b.paid)}", Modifier.alignByBaseline(), style = Type.Row.semibold.tabular)
            }
            if (clients.size > 1) Row(Modifier.fillMaxWidth().height(10.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                if (b.paid > 0) Spacer(Modifier.fillMaxHeight().weight((b.paid / top).toFloat()).background(ChartOne, Corner.pill))
                if (b.waiting > 0) Spacer(Modifier.fillMaxHeight().weight((b.waiting / top).toFloat()).background(ChartTwo, Corner.pill))
                (1 - (b.paid + b.waiting) / top).toFloat().let { if (it > 0.001f) Spacer(Modifier.weight(it)) }
            }
            Facts("${b.deals.toInt()} งาน", if (b.waiting > 0) "ค้างอยู่ ${baht(b.waiting)}" else null, b.avgPayDays?.let { if (it == 0.0) "จ่ายภายในวันเดียวกัน" else "จ่ายภายใน ${it.toInt()} วัน" })
        }
    }
}
