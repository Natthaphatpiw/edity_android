package com.edity.app.market.order

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.baht
import com.edity.app.core.format.thDate
import com.edity.app.core.generated.Labels
import com.edity.app.core.generated.Order
import com.edity.app.design.Corner
import com.edity.app.design.Duo
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityCard
import com.edity.app.design.NumberText
import com.edity.app.design.PairRow
import com.edity.app.design.Palette
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.market.Fees

@Composable
internal fun OrderMoneyCard(d: OrderView) {
    val o = d.order
    EdityCard {
        MoneyLines(d)
        Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Duo(DuoIcon.Shield, size = 22.dp)
            Column {
                Text(if (d.freePay) "รายการนี้ไม่มีการเก็บเงินจริง" else if (o.status == "completed") "ปล่อยเงินให้ครีเอเตอร์แล้ว" else "Safe Pay พักเงินไว้จนงานเสร็จตามข้อตกลง", style = Type.Sm, color = Palette.N700)
                o.taxInvoiceNo?.takeIf { it.isNotEmpty() }?.let { Text("ใบกำกับภาษีเลขที่ $it", style = Type.Sm, color = Palette.N700) }
            }
        }
    }
}

/** the sum of this side and what it is made of */
@Composable
internal fun MoneyLines(d: OrderView) {
    val o = d.order
    val f = Fees.now
    Column {
        Text(if (d.isBuyer) "ยอดที่คุณจ่าย" else "ยอดที่คุณจะได้รับ", style = Type.Sm.medium, color = Palette.N700)
        NumberText(baht(if (d.isBuyer) d.payable else d.creatorNet), Modifier.padding(bottom = 6.dp), style = Type.Xl3)
        PairRow("ราคางาน", baht(o.price))
        if (o.editableHandoff == true) PairRow("ไฟล์โปรเจกต์ Edity", "+" + baht(if (d.isBuyer) f.editableHandoffThb else f.editableHandoffCreatorThb))
        if (d.isBuyer) PairRow("ค่าบริการ Safe Pay", if (o.buyerFee > 0) "+" + baht(o.buyerFee) else "ไม่มี")
        else PairRow(if (o.isByoc == true) "ค่าบริการ ลูกค้าที่คุณพามา" else "ค่าบริการ Edity", "−" + baht(o.creatorFee))
    }
}

/** each step from payment to the end, with the day it was reached */
@Composable
internal fun OrderPath(o: Order, modifier: Modifier = Modifier) {
    val path = o.path
    val at = o.stage ?: -1
    Column(modifier) {
        path.forEachIndexed { i, status ->
            val done = i < at || o.status == "completed"
            val here = i == at && !done
            Row(Modifier.height(IntrinsicSize.Min).semantics(mergeDescendants = true) { stateDescription = if (done) "ผ่านแล้ว" else if (here) "ขั้นนี้" else "" }, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Spacer(Modifier.padding(vertical = 5.dp).size(14.dp).background(if (done) Palette.Ink else if (here) Palette.Sky else Palette.N300, Corner.pill))
                    if (i < path.lastIndex) Spacer(Modifier.width(2.dp).weight(1f).background(if (done) Palette.Ink else Palette.N200))
                }
                Text(Labels.orderStatus[status].orEmpty(), Modifier.weight(1f).padding(bottom = if (i < path.lastIndex) 14.dp else 0.dp), style = if (here) Type.Base.medium else Type.Base, color = if (done || here) Palette.Ink else Palette.Ink2)
                // a step is over when the next one began
                val over = o.events.lastOrNull { it.status == path.getOrElse(i + 1) { status } }?.at
                if (done && over != null) NumberText(thDate(over), style = Type.Sm, color = Palette.Ink2)
            }
        }
    }
}
