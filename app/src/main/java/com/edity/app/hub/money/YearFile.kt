package com.edity.app.hub.money

import com.edity.app.core.generated.FinanceSummary
import com.edity.app.core.generated.PayStatuss
import com.edity.app.core.generated.Payout
import com.edity.app.hub.PlainDigits
import com.edity.app.hub.csvFile
import com.edity.app.hub.planner.day
import com.edity.app.market.pct
import java.io.File
import java.text.Collator
import java.util.Locale
import kotlin.math.roundToLong

private class YearLine(val day: String, val payer: String, val taxId: String, val what: String, val gross: Double, val pct: Double, val wht: Double, val doc: String)

/** the year as a spreadsheet: a summary per payer, then every line. [payouts] are all of the year, not only the page that came with [f] */
fun yearFile(f: FinanceSummary, payouts: List<Payout>): File {
    val year = f.year.toInt()
    val own = f.items.filter { it.pay == PayStatuss.PAID }.map {
        YearLine(it.moneyDay, it.brand.ifEmpty { "ไม่ระบุผู้จ่าย" }, it.clientTaxId.orEmpty(), it.title, it.amount, it.whtPct ?: 0.0, it.withheld, if (it.hasTaxDoc) "มีแล้ว" else if ((it.whtPct ?: 0.0) > 0) "ยังไม่มี" else "")
    }
    val edity = payouts.filter { it.year == year }.map {
        YearLine(Books.day(it.paidAt), "Edity", "", it.label, it.netThb, if (it.whtThb > 0 && it.netThb > 0) (it.whtThb / it.netThb * 100).roundToLong().toDouble() else 0.0, it.whtThb, if (it.whtThb > 0) "ขอจาก Edity" else "")
    }
    val thai = Collator.getInstance(Locale.forLanguageTag("th-TH"))
    val lines = (own + edity).sortedWith(compareBy<YearLine, String>(thai::compare) { it.payer }.thenBy { it.day })
    fun id(v: String) = PlainDigits(if (v.isNotEmpty() && v.all { it.isDigit() || it == ' ' || it == '-' }) v.filter(Char::isDigit) else v)
    val gross = lines.sumOf { it.gross }
    val wht = lines.sumOf { it.wht }
    return csvFile("edity-รายได้-${Books.be(year)}.csv", buildList {
        add(listOf("สรุปรายได้ปีภาษี ${Books.be(year)} จาก Edity"))
        add(listOf("เป็นสรุปจากรายการที่คุณบันทึก นับตามวันที่ได้รับเงิน ใช้ประกอบการยื่น ภ.ง.ด.90 ตรวจประเภทเงินได้และค่าใช้จ่ายกับนักบัญชีก่อนยื่น"))
        add(emptyList())
        add(listOf("สรุปตามผู้จ่าย"))
        add(listOf("ผู้จ่าย", "เลขประจำตัวผู้เสียภาษี", "จำนวนงาน", "รายได้ก่อนหักภาษี", "ภาษีถูกหัก ณ ที่จ่าย", "รับสุทธิ", "ใบ 50 ทวิ ที่ยังขาด"))
        lines.groupBy { it.payer }.forEach { (payer, l) ->
            val g = l.sumOf { it.gross }
            val w = l.sumOf { it.wht }
            add(listOf(payer, id(l.firstOrNull { it.taxId.isNotEmpty() }?.taxId.orEmpty()), l.size, g, w, g - w, l.count { it.wht > 0 && it.doc != "มีแล้ว" }))
        }
        add(listOf("รวม", "", lines.size, gross, wht, gross - wht, ""))
        add(emptyList())
        add(listOf("รายการทั้งหมด"))
        add(listOf("วันที่ได้รับเงิน", "ผู้จ่าย", "เลขประจำตัวผู้เสียภาษี", "งาน", "รายได้ก่อนหักภาษี", "หัก ณ ที่จ่าย (%)", "ภาษีถูกหัก", "รับสุทธิ", "ใบ 50 ทวิ"))
        lines.forEach { add(listOf(it.day, it.payer, id(it.taxId), it.what, it.gross, it.pct, it.wht, it.gross - it.wht, it.doc)) }
    })
}
