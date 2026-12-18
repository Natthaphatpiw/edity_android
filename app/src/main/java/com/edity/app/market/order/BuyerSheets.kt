package com.edity.app.market.order

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import com.edity.app.core.format.whole
import com.edity.app.core.generated.Labels
import com.edity.app.core.generated.Order
import com.edity.app.core.upload.text
import com.edity.app.design.ButtonKind
import com.edity.app.design.ChipFlow
import com.edity.app.design.EdityTextField
import com.edity.app.design.PillButton
import com.edity.app.design.TextArea
import com.edity.app.design.Toasts
import com.edity.app.market.StarPicker
import com.edity.app.nav.LocalNav
import com.edity.app.safety.tip

/** ready-made requests: polite, and specific enough to act on */
private val QuickChanges = listOf(
    "เปิดคลิปให้ไวขึ้น" to "รบกวนปรับช่วง 3 วินาทีแรกให้เข้าเรื่องเร็วขึ้น",
    "เห็นสินค้าชัดขึ้น" to "รบกวนเพิ่มช็อตที่เห็นสินค้าและฉลากชัด ๆ",
    "แก้คำพูดหรือซับ" to "รบกวนแก้คำพูดหรือซับช่วงนี้ให้ตรงกับข้อมูลสินค้า",
    "เสียงเบาไป" to "รบกวนเพิ่มเสียงพูดให้ดังกว่าเพลง",
    "กระชับขึ้น" to "รบกวนตัดช่วงที่ซ้ำออกให้คลิปกระชับขึ้น",
    "ชวนซื้อชัดขึ้น" to "รบกวนเพิ่มประโยคชวนกดตะกร้าหรือทักร้านตอนท้าย",
)

@Composable
internal fun ReviseSheet(desk: OrderDesk, d: OrderView) {
    val nav = LocalNav.current
    val context = LocalContext.current
    var note by rememberSaveable { mutableStateOf("") }
    StepSheet(
        desk, OrderSheet.Revise, "ขอแก้ร่าง", "ครั้งนี้นับเป็น 1 จากที่เหลือ ${d.order.revisionsLeft.whole} ครั้ง รวมทุกจุดไว้ในครั้งเดียวจะคุ้มที่สุด",
        "ส่งให้ครีเอเตอร์", note.trim().length >= 5, { desk.act("request_revision", "note" to note.trim()); note = "" },
    ) {
        d.order.draft?.takeIf { it.reviewToken != null }?.let { x -> PillButton("ปักความเห็นบนคลิปแทน", { desk.close(); desk.show(x, nav, context) }, kind = ButtonKind.Line) }
        ChipFlow(QuickChanges.map { it.second to it.first }, { it in note }, { line ->
            note = if (line in note) note.replace(line, "").replace("\n\n", "\n").trim() else (note.trim() + (if (note.isBlank()) "" else "\n") + line).take(1000)
        })
        TextArea(note, { note = it }, label = "อยากให้แก้อะไร", help = "บอกนาทีของคลิปด้วยจะแก้ตรงจุดกว่า เช่น 0:12 ราคาผิด", minLines = 4, maxLength = 1000)
    }
}

private val Carriers = listOf("ไปรษณีย์ไทย", "Flash Express", "J&T Express", "KEX Express", "SPX Express", "DHL eCommerce", "NIM Express")

@Composable
internal fun TrackingSheet(desk: OrderDesk, o: Order) {
    var no by rememberSaveable(o.trackingNo) { mutableStateOf(o.trackingNo.orEmpty()) }
    var carrier by rememberSaveable(o.carrier) { mutableStateOf(o.carrier.orEmpty()) }
    StepSheet(
        desk, OrderSheet.Tracking, "เลขพัสดุ", "ครีเอเตอร์จะเห็นทันทีในหน้านี้ และกดยืนยันเมื่อของถึง",
        Labels.actionLabel["set_tracking"].orEmpty(), no.isNotBlank(), { desk.act("set_tracking", "trackingNo" to no.trim(), "carrier" to carrier.trim()) },
    ) {
        EdityTextField(no, { no = it.uppercase() }, label = "เลขพัสดุ", maxLength = 60)
        EdityTextField(carrier, { carrier = it }, label = "ขนส่ง (ไม่บังคับ)", placeholder = "เช่น ไปรษณีย์ไทย", maxLength = 40, ime = ImeAction.Done)
        ChipFlow(Carriers.map { it to it }, { it == carrier }, { carrier = if (carrier == it) "" else it })
    }
}

private val Scores = listOf("response" to "ตอบไว", "service" to "บริการ", "skill" to "ฝีมือ", "value" to "คุ้มราคา")

/** no stars are filled in for the buyer: a score they did not choose is not a review */
@Composable
internal fun RateSheet(desk: OrderDesk, name: String) {
    var scores by rememberSaveable { mutableStateOf(listOf(0, 0, 0, 0)) }
    var text by rememberSaveable { mutableStateOf("") }
    StepSheet(
        desk, OrderSheet.Rate, "ให้คะแนน $name", null, "ส่งรีวิว", scores.all { it > 0 } && text.trim().length >= 5,
        { desk.rate(Scores.mapIndexed { i, s -> s.first to scores[i] }.toMap(), text.trim()); Toasts.show("ส่งรีวิวแล้ว") },
    ) {
        Column { Scores.forEachIndexed { i, (_, label) -> StarPicker(label, scores[i], { n -> scores = scores.toMutableList().also { it[i] = n } }) } }
        TextArea(text, { text = it }, label = "เล่าสั้น ๆ ว่าทำงานด้วยแล้วเป็นยังไง", help = "แบรนด์อื่นจะเห็นในหน้าโปรไฟล์ของครีเอเตอร์", maxLength = 600)
    }
}

@Composable
internal fun DisputeSheet(desk: OrderDesk, d: OrderView) {
    var note by rememberSaveable { mutableStateOf("") }
    StepSheet(
        desk, OrderSheet.Dispute, "แจ้งปัญหากับทีม Edity",
        if (d.actingAsDemoCreator) "งานนี้เป็นงานซ้อมกับครีเอเตอร์ตัวอย่าง จะไม่มีทีมงานมาตัดสิน" else "เงินจะพักไว้จนกว่าจะตัดสิน และระบบจะหยุดอนุมัติอัตโนมัติ" + d.order.tip(" ถ้ายังไม่ได้คุยกัน ลองทักในแชตก่อนมักจบเร็วกว่า"),
        Labels.actionLabel["dispute"].orEmpty(), note.trim().length >= 10, { desk.act("dispute", "note" to note.trim()) }, ButtonKind.Delete,
    ) { TextArea(note, { note = it }, label = "เกิดอะไรขึ้น", help = "บอกว่าอะไรไม่ตรงกับข้อตกลง และอยากให้จบแบบไหน", minLines = 4, maxLength = 1000) }
}
