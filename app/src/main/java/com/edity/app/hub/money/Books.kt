package com.edity.app.hub.money

import androidx.compose.ui.unit.coerceAtLeast
import com.edity.app.core.format.dateTime
import com.edity.app.core.format.number
import com.edity.app.core.format.thMonth
import com.edity.app.core.generated.CreatorTaxInfo
import com.edity.app.core.generated.PayStatuss
import com.edity.app.core.generated.Payout
import com.edity.app.core.generated.PlannerItem
import com.edity.app.hub.planner.day
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.roundToLong
import kotlinx.coroutines.flow.drop

/** days, words and numbers of the finance screens, the same as the website's. Days count in Thailand, wherever the phone is */
object Books {
    private val Thai = ZoneId.of("Asia/Bangkok")
    private val Digits = listOf("", "หนึ่ง", "สอง", "สาม", "สี่", "ห้า", "หก", "เจ็ด", "แปด", "เก้า")
    private val Places = listOf("", "สิบ", "ร้อย", "พัน", "หมื่น", "แสน")

    val today get() = LocalDate.now(Thai).toString()
    val thisYear get() = year(today)

    /** "2026-12-15" of a moment or a day */
    fun day(iso: String?): String = if (iso == null || iso.length <= 10) iso.orEmpty() else dateTime(iso)?.withZoneSameInstant(Thai)?.toLocalDate()?.toString().orEmpty()
    fun year(day: String) = day.take(4).toIntOrNull() ?: 0
    /** the Buddhist year */
    fun be(year: Int) = "${year + 543}"
    /** "13 ธันวาคม 2569" */
    fun longDate(day: String) = runCatching { LocalDate.parse(day) }.getOrNull()?.let { "${it.dayOfMonth} ${thMonth(it)}" } ?: day
    /** "13,164.00", for documents */
    fun money(n: Double): String = String.format(Locale.US, "%,.2f", n)
    /** tax the client takes off, to the baht, rounded the same way as the year's totals */
    fun withheld(amount: Double, pct: Double?) = (amount * (pct ?: 0.0) / 100).roundToLong().toDouble()

    /** an amount in Thai words, as documents carry it */
    fun inWords(n: Double) = if (n > 0) words(n.roundToLong()) + "บาทถ้วน" else "ศูนย์บาทถ้วน"

    private fun words(n: Long, after: Boolean = false): String {
        if (n >= 1_000_000) return words(n / 1_000_000) + "ล้าน" + if (n % 1_000_000 > 0) words(n % 1_000_000, after = true) else ""
        val s = n.toString()
        return buildString {
            s.forEachIndexed { i, c ->
                val d = c.digitToInt()
                val place = s.length - 1 - i
                if (d > 0) append(
                    when {
                        place == 1 -> if (d == 1) "สิบ" else if (d == 2) "ยี่สิบ" else Digits[d] + "สิบ"
                        place == 0 && d == 1 && (after || s.length > 1) -> "เอ็ด"
                        else -> Digits[d] + Places[place]
                    },
                )
            }
        }
    }

    /** the message asking for late money. [end] is ค่ะ or ครับ */
    fun reminder(i: PlannerItem, end: String, tax: CreatorTaxInfo): String {
        val ask = if (end == "ค่ะ") "คะ" else "ครับ"
        val days = i.daysUnpaid
        val net = number(i.amount - i.withheld)
        val pay = listOfNotNull(tax.promptPayId.takeIf { it.isNotEmpty() }?.let { "พร้อมเพย์ $it" }, tax.account.takeIf { tax.bankAccount.isNotEmpty() }).joinToString(" หรือ ")
        return buildList {
            if (days >= 30) {
                add("สวัสดี$end ขออนุญาตติดตามค่าจ้างงาน \"${i.title}\" ยอด $net บาท ซึ่งลงคลิปไปแล้ว $days วัน$end")
                add("รบกวนแจ้งวันที่จะโอนให้ทราบได้ไหม$ask หากติดเอกสารส่วนไหน ส่งให้ใหม่ได้ทันที$end")
            } else {
                add("สวัสดี$end ขอสอบถามเรื่องค่าจ้างงาน \"${i.title}\" ยอด $net บาท ที่ลงคลิปไปเมื่อ $days วันก่อน$end")
                add("ไม่แน่ใจว่ารอบโอนเป็นวันไหน$ask หากต้องการใบแจ้งหนี้หรือเอกสารเพิ่ม แจ้งได้เลย$end")
            }
            if (pay.isNotEmpty()) add("ช่องทางรับเงิน: $pay" + if (tax.fullName.isEmpty()) "" else " ชื่อ ${tax.fullName}")
            add("ขอบคุณมาก$end")
        }.joinToString("\n")
    }

    /** The text inside a PromptPay QR, by the rules of EMVCo; null when the id is not a mobile number (10 digits), a tax or national id (13) or an e-wallet (15) */
    fun promptPay(id: String, amount: Double): String? {
        fun part(tag: String, v: String) = tag + v.length.toString().padStart(2, '0') + v
        val d = id.filter { it in '0'..'9' }
        val (tag, to) = when {
            d.length == 10 && d[0] == '0' -> "01" to "0066" + d.drop(1)
            d.length == 13 -> "02" to d
            d.length == 15 -> "03" to d
            else -> return null
        }
        if (amount <= 0) return null
        val body = part("00", "01") + part("01", "12") + part("29", part("00", "A000000677010111") + part(tag, to)) + part("53", "764") + part("54", String.format(Locale.US, "%.2f", amount)) + part("58", "TH") + "6304"
        var crc = 0xffff
        for (b in body.toByteArray()) {
            crc = crc xor (b.toInt() shl 8)
            repeat(8) { crc = (if (crc and 0x8000 != 0) (crc shl 1) xor 0x1021 else crc shl 1) and 0xffff }
        }
        return body + String.format(Locale.US, "%04X", crc)
    }
}

/** the day a job's money counts on: the day it came in, or the day it is planned for */
val PlannerItem.moneyDay get() = if (pay == PayStatuss.PAID && !paidAt.isNullOrEmpty()) Books.day(paidAt) else date ?: Books.day(createdAt)
val PlannerItem.withheld get() = Books.withheld(amount, whtPct)
/** days since the clip went up, for work that is still unpaid */
val PlannerItem.daysUnpaid get() = (dateTime(postedAt) ?: dateTime(date) ?: dateTime(updatedAt))?.let { ChronoUnit.DAYS.between(it, ZonedDateTime.now()).toInt().coerceAtLeast(0) } ?: 0
val PlannerItem.hasTaxDoc get() = !taxDocUrl.isNullOrEmpty()

/** one number per job, shared by its three papers; the creator may type their own */
val PlannerItem.paperNumber: String
    get() = invoiceNo?.ifEmpty { null } ?: Books.day(createdAt).let { d -> "${Books.be(Books.year(d)).takeLast(2)}${d.drop(5).take(2)}-${id.filter { it in 'a'..'z' || it in 'A'..'Z' || it in '0'..'9' }.takeLast(5).uppercase()}" }

/** "กสิกรไทย 123-4-56789-0" */
val CreatorTaxInfo.account get() = "$bankName $bankAccount".trim()
val CreatorTaxInfo.canBePaid get() = promptPayId.isNotEmpty() || bankAccount.isNotEmpty()

/** the year the money arrived, null while it has not */
val Payout.year get() = if (status == "paid" && !paidAt.isNullOrEmpty()) Books.year(Books.day(paidAt)) else null
val Payout.toAccount get() = netThb - whtThb
