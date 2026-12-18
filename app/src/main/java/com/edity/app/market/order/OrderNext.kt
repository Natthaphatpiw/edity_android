package com.edity.app.market.order

import com.edity.app.core.format.thDate
import com.edity.app.core.generated.Labels
import com.edity.app.core.generated.Order
import com.edity.app.core.upload.text
import com.edity.app.safety.stuck
import com.edity.app.safety.stuckText

/** Whose move it is in an order, in one sentence, for a list. [mine] it waits for this person */
class OrderNext(val text: String, val mine: Boolean = false, val done: Boolean = false)

/** for the employer. A parcel, an ad-only clip or a finished review changes who moves next */
val Order.employerNext: OrderNext
    get() = when {
        stuck -> OrderNext(stuckText.orEmpty())
        status in listOf("in_progress", "revision_requested") && waitsForParcel ->
            if (trackingNo.isNullOrEmpty()) OrderNext("คุณต้องส่งสินค้าแล้วใส่เลขพัสดุ กำหนดส่งงานเริ่มนับตอนของถึง", mine = true)
            else OrderNext("สินค้ากำลังเดินทาง รอครีเอเตอร์กดว่าได้รับของ")
        status == "draft_submitted" && needsPost == false -> OrderNext("คุณต้องตรวจร่าง อนุมัติแล้วงานจบและ Safe Pay ปล่อยเงิน", mine = true)
        status == "in_progress" && !dueAt.isNullOrEmpty() -> OrderNext("รอครีเอเตอร์ส่งร่าง กำหนดวันที่ ${thDate(dueAt)}")
        status == "completed" && review != null -> OrderNext("งานจบแล้ว และคุณรีวิวแล้ว", done = true)
        else -> when (status) {
            "awaiting_payment" -> OrderNext("คุณต้องชำระเข้า Safe Pay ครีเอเตอร์จึงเริ่มงาน", mine = true)
            "in_progress" -> OrderNext("รอครีเอเตอร์ส่งร่าง คุณยังไม่ต้องทำอะไร")
            "draft_submitted" -> OrderNext("คุณต้องตรวจร่าง แล้วอนุมัติหรือขอแก้", mine = true)
            "revision_requested" -> OrderNext("รอครีเอเตอร์แก้ร่างตามที่คุณขอ")
            "draft_approved" -> OrderNext("รอครีเอเตอร์ลงโพสต์จริงและแนบลิงก์")
            "posted" -> OrderNext("คุณต้องเปิดดูโพสต์แล้วยืนยัน Safe Pay จึงปล่อยเงินให้ครีเอเตอร์", mine = true)
            "completed" -> OrderNext("งานจบแล้ว เอาคลิปไปใช้ต่อและรีวิวครีเอเตอร์ได้ในออเดอร์", done = true)
            "cancelled" -> OrderNext("ออเดอร์นี้ถูกยกเลิก", done = true)
            "disputed" -> OrderNext("แจ้งปัญหาไว้แล้ว รอทีม Edity ตรวจสอบ")
            "refunded" -> OrderNext("คืนเงินให้คุณแล้ว", done = true)
            else -> OrderNext(Labels.orderStatus[status].orEmpty())
        }
    }

val Order.creatorNext: OrderNext
    get() = if (stuck) OrderNext(stuckText.orEmpty()) else when (status) {
        "awaiting_payment" -> OrderNext("รอแบรนด์ชำระเงิน ยังไม่ต้องเริ่มทำ")
        "in_progress" -> when {
            hasTerms && creatorAgreedAt.isNullOrEmpty() -> OrderNext("อ่านข้อตกลงแล้วกดตกลงก่อนเริ่มงาน", mine = true)
            waitsForParcel -> if (trackingNo.isNullOrEmpty()) OrderNext("รอแบรนด์ส่งสินค้า") else OrderNext("ได้รับสินค้าแล้วกดยืนยัน กำหนดส่งจะเริ่มนับ", mine = true)
            else -> OrderNext("ทำคลิปแล้วส่งให้ตรวจ" + if (dueAt.isNullOrEmpty()) "" else " ภายใน ${thDate(dueAt)}", mine = true)
        }
        "revision_requested" -> OrderNext("แบรนด์ขอแก้ แก้แล้วส่งใหม่", mine = true)
        "draft_submitted" -> OrderNext("ส่งร่างแล้ว รอแบรนด์ตรวจ")
        "draft_approved" -> OrderNext("ร่างผ่านแล้ว ลงโพสต์แล้วส่งลิงก์", mine = true)
        "posted" -> if (missesSpark) OrderNext("ส่งรหัสโฆษณา TikTok ให้แบรนด์", mine = true) else OrderNext("รอแบรนด์ยืนยันโพสต์ แล้วเงินจะถูกปล่อย")
        "completed" -> when {
            missesSpark -> OrderNext("งานจบแล้ว เหลือส่งรหัสโฆษณาให้แบรนด์", mine = true)
            missesProject -> OrderNext("งานจบแล้ว เหลือแนบไฟล์โปรเจกต์", mine = true)
            else -> OrderNext("งานจบแล้ว", done = true)
        }
        else -> OrderNext(Labels.orderStatusHint[status].orEmpty().ifEmpty { Labels.orderStatus[status].orEmpty() }, done = !isLive)
    }
