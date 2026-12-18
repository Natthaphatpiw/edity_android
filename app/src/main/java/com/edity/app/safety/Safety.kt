package com.edity.app.safety

import com.edity.app.core.generated.BlockedPerson
import com.edity.app.core.generated.Labels
import com.edity.app.core.generated.Order
import com.edity.app.core.generated.ReportAnswer
import com.edity.app.core.generated.ReportRequest
import com.edity.app.core.net.Api
import com.edity.app.core.net.Paged
import com.edity.app.core.net.asJson
import com.edity.app.core.net.json
import com.edity.app.market.order.OrderView
import com.edity.app.market.order.isLive

/** Someone who can be blocked: the id of their creator profile or of their account */
data class OtherPerson(val id: String, val name: String)

/** What is being reported, in the reader's own words: a name, a title, the message itself */
data class Reportable(
    /** a key of [Labels.reportTargets] */
    val target: String,
    val id: String,
    val name: String,
    /** the order whose chat it is in: needed for a message, useful for a person met there */
    val orderId: String? = null,
) {
    val title
        get() = when (target) {
            "message" -> "รายงานข้อความ"
            "job" -> "รายงานประกาศงาน"
            "service" -> "รายงานบริการ"
            "review" -> "รายงานรีวิว"
            "template" -> "รายงานเทมเพลต"
            "style_pack" -> "รายงาน Style Pack"
            else -> "รายงานผู้ใช้"
        }

    /** [reason] a key of [Labels.reportReasons] */
    fun request(reason: String, note: String, block: Boolean) =
        ReportRequest(target = target, id = id, orderId = orderId, reason = reason, note = note.trim().ifEmpty { null }, block = if (block) true else null)
}

/** Report and block, said the same way on the website and on both phones */
object Safety {
    const val NOTE_MAX = 1000
    const val BLOCK_MEANS = "คุณสองคนจะไม่เห็นโปรไฟล์ บริการ ประกาศงาน และข้อเสนอของกัน และทักแชตหากันไม่ได้"
    val blockDetails = listOf(BLOCK_MEANS, "งานที่จ่ายเงินแล้วยังทำต่อจนจบได้ ส่งงานและแจ้งปัญหาได้ตามเดิม", "เราไม่แจ้งให้อีกฝ่ายรู้ และคุณเลิกบล็อกได้ในตั้งค่าบัญชี")
    const val RECEIVED = "ทีมงาน Edity จะตรวจเรื่องนี้ และไม่บอกอีกฝ่ายว่าใครเป็นคนรายงาน"

    suspend fun report(r: ReportRequest): ReportAnswer = Api.post("/v1/safety/reports", r.asJson())
    suspend fun block(p: OtherPerson) = Api.post<Unit>("/v1/safety/blocks", json("id" to p.id))
    /** [id] is the block's own: `BlockedPerson.id`, `Order.blockId` */
    suspend fun unblock(id: String) = Api.delete<Unit>("/v1/safety/blocks/$id")
    suspend fun blocked(): List<BlockedPerson> = Api.get<Paged<BlockedPerson>>("/v1/safety/blocks").items
}

/** whoever really is at the other end, also while the buyer plays a sample creator's part */
val OrderView.them get() = if (party == "creator") OtherPerson(order.buyerId, order.buyerName) else OtherPerson(order.creatorId, order.creatorName)
/** nobody to block behind a sample creator */
val OrderView.blockable get() = if (actingAsDemoCreator) null else them

/** one side blocked the other: nobody can write, the paid work goes on */
val Order.closed get() = chatClosed == true
/** blocked, or its service or job post taken down, before any money moved: the order can only be called off */
val Order.stuck get() = (closed || sourceRemoved == true) && status == "awaiting_payment"
/** why, for the lists, in place of "pay" or "wait for the money" */
val Order.stuckText
    get() = when {
        !stuck -> null
        sourceRemoved == true -> Labels.sourceRemoved[if (serviceId.isNullOrEmpty()) "job" else "service"]
        else -> "ไปต่อไม่ได้เพราะแชตปิดอยู่ ยกเลิกออเดอร์นี้ได้"
    }
/** a tip that sends people to the chat, left out when there is none */
fun Order.tip(text: String) = if (closed) "" else text

/** conversations: an order whose chat is closed is not one */
val List<Order>.chats get() = filter { !it.closed }
/** paid work that goes on without a chat, so nobody misses their turn in it */
val List<Order>.withoutChat get() = filter { it.closed && it.isLive && !it.stuck }
