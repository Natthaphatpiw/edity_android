package com.edity.app.market.order

import com.edity.app.core.AppConfig
import com.edity.app.core.format.baht
import com.edity.app.core.format.thDate
import com.edity.app.core.format.timeLeft
import com.edity.app.core.format.whole
import com.edity.app.core.generated.Labels
import com.edity.app.core.generated.Order
import com.edity.app.core.generated.OrderDelivery
import com.edity.app.core.generated.OrderReview
import com.edity.app.core.generated.PaymentOrder
import com.edity.app.core.state.action
import com.edity.app.core.upload.text
import com.edity.app.safety.removed
import com.edity.app.safety.stuck
import com.edity.app.safety.tip
import java.util.Locale

/** what a button of the order room does */
internal sealed interface OrderAct {
    data object Look : OrderAct
    data object Pay : OrderAct
    data object Terms : OrderAct
    data object Received : OrderAct
    data object SkipParcel : OrderAct
    data object Finance : OrderAct
    data class Open(val sheet: OrderSheet) : OrderAct
    data class Room(val token: String) : OrderAct
    data class Show(val sent: OrderDelivery) : OrderAct
}

internal class OrderButton(val title: String, val act: OrderAct, val off: Boolean = false)

/** The one thing to do next in an order, for whoever is looking at it */
internal class OrderStep(
    val title: String,
    val text: String? = null,
    /** what the brand asked to change */
    val quote: String? = null,
    /** what is quoted was taken down by the Edity team: a key of [Labels.removedNotes] */
    val removed: String? = null,
    /** the agreement is read here, right above the button that accepts it */
    val terms: String? = null,
    val warning: String? = null,
    /** always in sight at the foot of the screen */
    val main: OrderButton? = null,
    val beside: OrderButton? = null,
    /** smaller ways on, in the card itself */
    val links: List<OrderButton> = emptyList(),
    /** the main button is not urgent: white instead of ink */
    val quiet: Boolean = false,
)

private fun open(title: String, sheet: OrderSheet, off: Boolean = false) = OrderButton(title, OrderAct.Open(sheet), off)
private fun label(action: String) = Labels.actionLabel[action].orEmpty()

/** [checking] a slip a person is looking at, [skipsParcel] the creator has the product already */
internal fun stepOf(d: OrderView, checking: PaymentOrder?, skipsParcel: Boolean): OrderStep {
    val o = d.order
    val auto = o.autoAt?.takeIf { it.isNotEmpty() }?.let { timeLeft(it) }
    val spark = (o.sparkAdsDays ?: 0.0) > 0
    if (o.stuck) return OrderStep(
        "ออเดอร์นี้ไปต่อไม่ได้",
        if (o.sourceRemoved == true) "ทีม Edity นำ${if (o.serviceId.isNullOrEmpty()) "ประกาศงาน" else "บริการ"}ของออเดอร์นี้ออกก่อนจ่ายเงิน จึงจ่ายและเริ่มงานไม่ได้ ยกเลิกได้โดยไม่มีค่าใช้จ่าย"
        else if (o.blockId != null) "คุณบล็อกอีกฝ่ายไว้ก่อนจ่ายเงิน เลิกบล็อกเพื่อทำต่อ หรือยกเลิกออเดอร์" else "แชตปิดก่อนจ่ายเงิน จึงจ่ายและเริ่มงานไม่ได้ ยกเลิกได้โดยไม่มีค่าใช้จ่าย",
        links = listOf(open(label("cancel"), OrderSheet.Cancel)),
    )
    return when (o.status) {
        "awaiting_payment" -> if (d.isBuyer) toPay(d, checking) else waitForPayment(o)
        "in_progress", "revision_requested" -> when {
            // a sample creator's parcel and draft are the buyer's to play, after their own part
            d.isBuyer && o.waitsForParcel && o.trackingNo.isNullOrEmpty() -> OrderStep(
                "ส่งสินค้าให้ครีเอเตอร์ แล้วใส่เลขพัสดุ", "กำหนดส่งร่าง ${o.days.whole} วันจะเริ่มนับตอนครีเอเตอร์กดว่าได้รับของ" + o.tip(" ที่อยู่จัดส่งคุยกันในแชตของออเดอร์นี้"),
                main = open("ใส่เลขพัสดุ", OrderSheet.Tracking),
            )
            d.canCreator -> toMake(o, skipsParcel)
            else -> OrderStep(
                if (o.status == "revision_requested") "ครีเอเตอร์กำลังแก้ตามที่คุณขอ" else "ครีเอเตอร์กำลังทำคลิป",
                if (o.waitsForParcel) "สินค้ากำลังเดินทาง ครีเอเตอร์จะกดยืนยันเมื่อของถึง"
                else "ร่างจะมาให้ตรวจที่หน้านี้" + (if (o.status == "in_progress" && !o.dueAt.isNullOrEmpty()) " กำหนดส่งวันที่ ${thDate(o.dueAt)}" else "") + " ตอนนี้คุณยังไม่ต้องทำอะไร",
            )
        }
        "draft_submitted" -> if (d.isBuyer) toReview(o, auto) else OrderStep("ส่งร่างแล้ว รอแบรนด์ตรวจ", if (auto != null) "ถ้าแบรนด์ไม่ตอบ ระบบจะอนุมัติให้เอง $auto" else "แบรนด์จะอนุมัติหรือบอกจุดที่อยากให้แก้ในหน้านี้")
        "draft_approved" ->
            if (!d.canCreator) OrderStep("อนุมัติร่างแล้ว รอครีเอเตอร์ลงโพสต์", "ลิงก์โพสต์จริงจะมาที่หน้านี้ให้คุณยืนยัน")
            else OrderStep("ร่างผ่านแล้ว ลงโพสต์จริงได้เลย", "ลงตามร่างที่อนุมัติ แล้ววางลิงก์โพสต์ที่นี่" + if (spark) " ขั้นต่อไปคือส่งรหัสโฆษณาให้แบรนด์" else "", main = open("ส่งลิงก์โพสต์", OrderSheet.Post))
        "posted" -> when {
            d.isBuyer -> OrderStep(
                "เปิดดูโพสต์ แล้วยืนยัน", "ยืนยันแล้ว Safe Pay จะปล่อยเงินให้ครีเอเตอร์" + if (auto != null) " ถ้าไม่ตอบ ระบบจะยืนยันให้เอง $auto" else "",
                warning = o.owed.takeIf { it.isNotEmpty() }?.let { "ครีเอเตอร์ยังไม่ได้ส่ง$it" + o.tip(" ทักขอในแชตก่อนยืนยันได้") },
                main = open("โพสต์ถูกต้อง ปล่อยเงิน", OrderSheet.Release), beside = o.post?.let { OrderButton("เปิดโพสต์", OrderAct.Show(it)) },
            )
            o.missesSpark && d.canCreator -> OrderStep("ส่งรหัสโฆษณาให้แบรนด์", "งานนี้รวมสิทธิ์ยิงแอด ${o.sparkAdsDays?.whole} วัน แบรนด์ต้องใช้รหัสจาก TikTok ของคุณ", main = open("ใส่รหัสโฆษณา", OrderSheet.Spark))
            else -> OrderStep("ลงโพสต์แล้ว รอแบรนด์ยืนยัน", if (auto != null) "ถ้าแบรนด์ไม่ตอบ ระบบจะยืนยันให้เองและปล่อยเงิน $auto" else "แบรนด์ยืนยันแล้ว เงินจะถูกปล่อยให้คุณ")
        }
        "completed" -> if (d.isBuyer) doneForBuyer(o) else doneForCreator(d)
        "disputed" -> OrderStep("ทีม Edity กำลังดูเรื่องนี้", if (d.actingAsDemoCreator) "นี่คืองานซ้อมกับครีเอเตอร์ตัวอย่าง จึงไม่มีทีมงานมาตัดสิน" else "เงินยังพักไว้จนกว่าจะตัดสิน" + o.tip(" ส่งหลักฐานหรือเล่าเพิ่มในแชตของออเดอร์นี้ได้"))
        else -> OrderStep(Labels.orderStatus[o.status].orEmpty(), o.events.lastOrNull()?.note)
    }
}

private fun toPay(d: OrderView, checking: PaymentOrder?): OrderStep {
    val o = d.order
    if (checking != null) return OrderStep("ส่งสลิปแล้ว กำลังตรวจ", "ยอด ${baht(checking.amountThb)} ตรวจผ่านแล้วงานจะเริ่มเอง ไม่ต้องโอนซ้ำ", main = OrderButton("ดูสถานะล่าสุด", OrderAct.Look), quiet = true)
    val first = if (o.hasTerms && o.buyerAgreedAt.isNullOrEmpty()) "ตกลงตามนี้ และ" else ""
    val pays = d.freePay || AppConfig.now.features.payments
    return OrderStep(
        if (d.freePay) "ซ้อมจ่าย แล้วเริ่มงาน" else "ชำระ ${baht(d.payable)} เพื่อเริ่มงาน",
        if (d.freePay) "รายการนี้ไม่มีการเก็บเงินจริง ใช้ลองดูว่างานเดินยังไง"
        else if (!pays) "ตอนนี้ยังเปิดรับชำระเงินไม่ได้ ออเดอร์นี้จะรออยู่ที่นี่"
        else "เงินพักไว้ที่ Safe Pay ครีเอเตอร์ได้รับเมื่องานเสร็จตามข้อตกลงนี้",
        terms = o.termsText, main = if (pays) OrderButton(first + if (d.freePay) "ซ้อมจ่าย" else "ชำระเงิน", OrderAct.Pay) else null,
        links = listOf(open(label("cancel"), OrderSheet.Cancel)),
    )
}

private fun waitForPayment(o: Order): OrderStep {
    val agree = o.hasTerms && o.creatorAgreedAt.isNullOrEmpty()
    return OrderStep(
        if (agree) "อ่านข้อตกลง แล้วกดตกลงไว้ก่อน" else "รอแบรนด์ชำระเงิน", "ยังไม่ต้องเริ่มทำงาน เงินเข้า Safe Pay แล้วหน้านี้จะบอกให้เริ่ม",
        terms = o.termsText.takeIf { agree }, main = if (agree) OrderButton(label("accept_terms"), OrderAct.Terms) else null, links = listOf(open("ไม่รับงานนี้", OrderSheet.Cancel)),
    )
}

private fun toMake(o: Order, skipsParcel: Boolean): OrderStep {
    val again = o.status == "revision_requested"
    if (o.hasTerms && o.creatorAgreedAt.isNullOrEmpty()) return OrderStep("ตกลงเงื่อนไขก่อนเริ่มงาน", "แบรนด์ชำระเงินเข้า Safe Pay แล้ว อ่านข้อตกลงให้ครบก่อนกด", terms = o.termsText, main = OrderButton(label("accept_terms"), OrderAct.Terms))
    if (o.waitsForParcel && !again && !skipsParcel) {
        val tracked = !o.trackingNo.isNullOrEmpty()
        return OrderStep(
            if (tracked) "ได้ของแล้วกดยืนยัน" else "รอแบรนด์ส่งสินค้า", "กำหนดส่งร่าง ${o.days.whole} วัน เริ่มนับตอนคุณกดว่าได้รับของ ระหว่างรอ วางสคริปต์ไว้ก่อนได้",
            main = OrderButton("ได้รับของแล้ว", OrderAct.Received), links = listOf(OrderButton("มีของอยู่แล้ว ส่งร่างเลย", OrderAct.SkipParcel)), quiet = !tracked,
        )
    }
    if (again) return OrderStep(
        "แก้ร่าง แล้วส่งใหม่", quote = o.events.lastOrNull { it.status == "revision_requested" }?.note, main = open("ส่งร่างใหม่", OrderSheet.Draft),
        links = listOfNotNull(o.reviewToken?.takeIf { it.isNotEmpty() }?.let { OrderButton("ดูจุดที่แบรนด์ปักไว้บนคลิป", OrderAct.Room(it)) }),
    )
    return OrderStep(
        "ทำคลิป แล้วส่งให้แบรนด์ตรวจ",
        (if (o.dueAt.isNullOrEmpty()) "ส่งร่างแรกภายใน ${o.days.whole} วัน" else "ส่งร่างแรกภายในวันที่ ${thDate(o.dueAt)}") + " ส่งให้ตรวจก่อน อย่าเพิ่งลงโพสต์จริง",
        main = open(label("submit_draft"), OrderSheet.Draft),
    )
}

private fun toReview(o: Order, auto: String?): OrderStep {
    val left = o.revisionsLeft
    return OrderStep(
        "ดูร่าง แล้วอนุมัติหรือขอแก้",
        (if (o.needsPost == false) "งานนี้ไม่ต้องลงโพสต์ อนุมัติแล้วถือว่าจบงาน และเงินจะถูกปล่อยให้ครีเอเตอร์" else "อนุมัติแล้วครีเอเตอร์จะลงโพสต์จริง") +
            (if (auto != null) " ถ้าไม่ตอบ ระบบจะอนุมัติให้เอง $auto" else "") + "\n" +
            if (left > 0) "ขอแก้ได้อีก ${left.whole} ครั้ง" else "ขอแก้ครบตามที่ตกลงแล้ว" + o.tip(" ถ้าอยากเพิ่ม คุยกับครีเอเตอร์ในแชต"),
        main = open(label("approve_draft"), OrderSheet.Approve), beside = open("ขอแก้", OrderSheet.Revise, off = left == 0.0),
        links = listOfNotNull(o.draft?.let { OrderButton(if (it.reviewToken == null) "เปิดดูร่าง" else "เปิดดูและปักความเห็นบนคลิป", OrderAct.Show(it)) }),
    )
}

private fun OrderReview.said(who: String) = "$who ${String.format(Locale.US, "%.1f", rating)} ดาว: “$text”"

private fun doneForBuyer(o: Order) = OrderStep(
    "งานเสร็จแล้ว", "เอาคลิปไปใช้ต่อได้ตามที่ตกลงกัน", quote = o.review?.said("คุณให้"),
    removed = if (o.review?.removed == true) "review" else null, main = if (o.review == null) open("ให้คะแนน ${o.creatorName}", OrderSheet.Rate) else null,
)

private fun doneForCreator(d: OrderView): OrderStep {
    val o = d.order
    val owes = o.owed
    val finance = OrderButton("ดูรายรับและการโอน", OrderAct.Finance)
    return OrderStep(
        if (owes.isEmpty()) "งานเสร็จแล้ว" else "เหลือส่ง${owes}ให้แบรนด์", "ยอดของคุณคือ ${baht(d.creatorNet)}" + if (owes.isEmpty()) "" else " แบรนด์จ่ายค่า${owes}ไปแล้ว ส่งได้ในหน้านี้",
        quote = o.review?.said("แบรนด์ให้"),
        main = if (owes.isEmpty()) finance else if (o.missesSpark) open("ใส่รหัสโฆษณา", OrderSheet.Spark) else open("แนบโปรเจกต์", OrderSheet.Handoff),
        links = if (owes.isEmpty()) emptyList() else listOf(finance), quiet = owes.isEmpty(),
    )
}
