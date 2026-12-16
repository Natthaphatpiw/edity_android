package com.edity.app.hub.planner

import com.edity.app.core.generated.Labels
import com.edity.app.core.generated.PlannerData
import com.edity.app.core.generated.PlannerKinds
import com.edity.app.hub.csvFile
import java.io.File

/** a month of the planner for a spreadsheet; null when nothing is dated in that month */
internal fun plannerCsv(d: PlannerData, month: String): File? {
    val rows = d.entries().filter { it.item != null && it.date?.let(Day::month) == month }.map { it.item!! }.map { i ->
        listOf(
            i.day, i.time, Labels.plannerKind[i.kind], i.title, if (i.kind == PlannerKinds.INCOME) null else Labels.plannerStatus[i.status], i.brand, i.platforms.joinToString(" / ") { Labels.platforms[it] ?: it },
            i.dealType?.let { Labels.dealTypes[it] }, if (i.hasMoney) i.amount else null, if (i.hasMoney) Labels.payStatus[i.pay] else null, i.postUrl, i.views, i.notes,
        )
    } + d.orders.filter { Day.month(it.date) == month }.map { o ->
        listOf(o.date, null, "ออเดอร์ Edity", o.title, Labels.orderStatus[o.status], o.brand, null, null, o.net, Labels.payStatus[if (o.paid) "paid" else "waiting"], null, null, null)
    }
    if (rows.isEmpty()) return null
    return csvFile("edity-planner-$month.csv", listOf("วันที่", "เวลา", "ประเภท", "ชื่อ", "สถานะ", "แบรนด์หรือนายจ้าง", "แพลตฟอร์ม", "รูปแบบค่าตอบแทน", "จำนวนเงิน (บาท)", "การรับเงิน", "ลิงก์โพสต์", "ยอดวิว", "โน้ต"), rows)
}
