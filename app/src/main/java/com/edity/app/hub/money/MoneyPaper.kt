package com.edity.app.hub.money

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.edity.app.core.generated.CreatorTaxInfo
import com.edity.app.core.upload.address
import com.edity.app.design.Hairline
import com.edity.app.design.Palette
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.design.semibold
import com.edity.app.design.tabular
import com.edity.app.market.pct
import com.edity.app.shared.QrPicture

/** the three papers of a job */
enum class PaperKind(val title: String, val english: String, val prefix: String, val short: String) {
    Quotation("ใบเสนอราคา", "Quotation", "QT", "เสนอราคา"), Invoice("ใบแจ้งหนี้", "Invoice", "IV", "แจ้งหนี้"), Receipt("ใบเสร็จรับเงิน", "Receipt", "RC", "ใบเสร็จ")
}

/** [until]: a quotation is valid until it, an invoice is to be paid by it. [pct] 0 leaves the withheld tax out */
class PaperText(
    val kind: PaperKind, val number: String, val date: String, val until: String?, val from: CreatorTaxInfo, val client: String, val clientTaxId: String, val clientAddress: String,
    val title: String, val detail: String, val amount: Double, val pct: Double,
) {
    val wht = Books.withheld(amount, pct)
    val net = amount - wht
    val fileName get() = "${kind.title} $number.pdf"
}

/** One A4 paper. On the screen its sides stand one above the other; [printed] lays them out as on paper */
@Composable
fun MoneyPaper(d: PaperText, printed: Boolean = false) {
    val receipt = d.kind == PaperKind.Receipt
    val qr = if (d.kind == PaperKind.Invoice) Books.promptPay(d.from.promptPayId, d.net) else null
    Column(if (printed) Modifier.heightIn(min = 776.dp) else Modifier, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Sides(printed, { m ->
            Column(m) { Text(d.kind.title, style = Type.Xl); Text(d.kind.english, style = Type.Sm, color = Palette.Ink2) }
        }, { m ->
            Column(m, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                PaperFact("เลขที่", d.number, Type.Sm.semibold)
                PaperFact("วันที่", Books.longDate(d.date))
                d.until?.let { PaperFact(if (d.kind == PaperKind.Quotation) "ยืนราคาถึง" else "กำหนดชำระ", Books.longDate(it)) }
            }
        })
        Spacer(Modifier.fillMaxWidth().height(2.dp).background(Palette.Ink))
        Sides(printed, { Person(it, if (receipt) "ผู้รับเงิน" else "ผู้รับจ้าง", d.from.fullName, d.from.address, d.from.taxId) }, { Person(it, if (receipt) "ได้รับเงินจาก" else "ลูกค้า", d.client, d.clientAddress, d.clientTaxId) })
        PaperItems(d, printed)
        if (d.kind == PaperKind.Invoice && (qr != null || d.from.bankAccount.isNotEmpty())) {
            Hairline()
            Row(horizontalArrangement = Arrangement.spacedBy(18.dp), verticalAlignment = Alignment.CenterVertically) {
                if (qr != null) QrPicture(qr, Modifier.size(124.dp).border(1.dp, Palette.N200).padding(8.dp), label = "คิวอาร์พร้อมเพย์")
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("ช่องทางชำระเงิน", style = Type.Sm.semibold)
                    if (qr != null) Text("สแกน QR พร้อมเพย์ ${d.from.promptPayId} ยอด ${Books.money(d.net)} บาท", style = Type.Sm.tabular)
                    if (d.from.bankAccount.isNotEmpty()) Text(d.from.account, style = Type.Sm.tabular)
                    Text("ชื่อบัญชี ${d.from.fullName}", style = Type.Sm)
                }
            }
        }
        Row(Modifier.padding(top = if (printed) 56.dp else 32.dp), horizontalArrangement = Arrangement.spacedBy(28.dp)) {
            when (d.kind) { PaperKind.Quotation -> listOf("ผู้เสนอราคา", "ผู้อนุมัติ"); PaperKind.Invoice -> listOf("ผู้วางบิล", "ผู้รับเอกสาร"); PaperKind.Receipt -> listOf("ผู้จ่ายเงิน", "ผู้รับเงิน") }.forEach {
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    PaperLine()
                    Text(it, style = Type.Sm)
                    Text(if (printed) "วันที่ ____ / ____ / ______" else "วันที่ __ / __ / ____", style = Type.Xs, color = Palette.Ink2, maxLines = 1)
                }
            }
        }
        Text("เอกสารนี้ไม่ใช่ใบกำกับภาษี", Modifier.padding(top = 8.dp), style = Type.Xs, color = Palette.Ink2)
    }
}

@Composable
private fun Sides(printed: Boolean, one: @Composable (Modifier) -> Unit, two: @Composable (Modifier) -> Unit) =
    if (printed) Row(horizontalArrangement = Arrangement.spacedBy(32.dp)) { one(Modifier.weight(1f)); two(Modifier.weight(1f)) }
    else Column(verticalArrangement = Arrangement.spacedBy(14.dp)) { one(Modifier); two(Modifier) }

@Composable
private fun PaperLine() = Spacer(Modifier.fillMaxWidth().height(1.dp).background(Palette.N400))

@Composable
private fun PaperFact(name: String, value: String, style: TextStyle = Type.Sm) = Row {
    Text(name, Modifier.width(92.dp), style = Type.Sm, color = Palette.Ink2)
    Text(value, Modifier.weight(1f), style = style.tabular)
}

@Composable
private fun Person(modifier: Modifier, role: String, name: String, address: String, taxId: String) = Column(modifier) {
    Text(role, style = Type.Sm, color = Palette.Ink2)
    Text(name, style = Type.Sm.semibold)
    if (address.isNotEmpty()) Text(address, style = Type.Sm)
    if (taxId.isNotEmpty()) Text("เลขประจำตัวผู้เสียภาษี $taxId", style = Type.Sm.tabular)
}

@Composable
private fun PaperItems(d: PaperText, printed: Boolean) = Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    PaperLine()
    PaperSum("รายการ", "จำนวนเงิน (บาท)", Type.Sm.semibold)
    PaperLine()
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Column(Modifier.weight(1f)) {
            Text(d.title, style = Type.Sm.medium)
            if (d.detail.isNotEmpty()) Text(d.detail, style = Type.Sm, color = Palette.Ink2)
        }
        Text(Books.money(d.amount), style = Type.Sm.tabular)
    }
    Hairline()
    Column(if (printed) Modifier.width(320.dp).align(Alignment.End) else Modifier, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        if (d.pct > 0) {
            PaperSum("ค่าจ้าง", Books.money(d.amount))
            PaperSum("หักภาษี ณ ที่จ่าย ${pct(d.pct)}", "-" + Books.money(d.wht))
        }
        PaperLine()
        PaperSum(if (d.kind == PaperKind.Receipt) "รับเงินสุทธิ" else "ยอดที่ต้องชำระ", Books.money(d.net), Type.Base.semibold)
        Text("(${Books.inWords(d.net)})", Modifier.fillMaxWidth(), style = Type.Sm, color = Palette.Ink2, align = TextAlign.End)
    }
}

@Composable
private fun PaperSum(name: String, value: String, style: TextStyle = Type.Sm) = Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
    Text(name, Modifier.weight(1f), style = style)
    Text(value, style = style.tabular)
}
