package com.edity.app.hub.planner

import androidx.compose.ui.graphics.Color
import com.edity.app.core.generated.CrmStage
import com.edity.app.core.generated.CrmStages
import com.edity.app.core.generated.Labels
import com.edity.app.core.generated.Order
import com.edity.app.core.generated.OrderStatuss
import com.edity.app.core.generated.PayStatuss
import com.edity.app.core.generated.PlannerData
import com.edity.app.core.generated.PlannerItem
import com.edity.app.core.generated.PlannerKinds
import com.edity.app.core.generated.PlannerOrder
import com.edity.app.core.generated.PlannerStatuss
import com.edity.app.design.DuoIcon
import com.edity.app.design.Palette
import kotlinx.coroutines.Job

enum class EntryKind(val icon: DuoIcon, val mark: Color, val tint: Color) {
    Content(DuoIcon.Video, Palette.MarkOwn, Palette.N100),
    Job(DuoIcon.Briefcase, Palette.MarkJob, Palette.NoteSky),
    Order(DuoIcon.Shield, Palette.Ink, Palette.TrackEffect),
    Income(DuoIcon.Coin, Palette.Good, Palette.GoodTint);

    val label get() = if (this == Order) "ออเดอร์ Edity" else Labels.plannerKind.getValue(name.lowercase())
}

/** one row of the planner: the creator's own item, or an order on Edity */
class PlannerEntry private constructor(val item: PlannerItem?, val order: PlannerOrder?) {
    constructor(item: PlannerItem) : this(item, null)
    constructor(order: PlannerOrder) : this(null, order)

    val id = item?.id ?: "o:${order!!.id}"
    val title = item?.title ?: order!!.title
    val brand = item?.brand ?: order!!.brand
    val date = item?.day ?: order?.date?.ifEmpty { null }
    val amount = item?.amount ?: order!!.net
    val paid = if (item != null) item.pay == PayStatuss.PAID else order!!.paid
    val kind = when { order != null -> EntryKind.Order; item!!.kind == PlannerKinds.JOB -> EntryKind.Job; item.kind == PlannerKinds.INCOME -> EntryKind.Income; else -> EntryKind.Content }
    val hasMoney = item?.hasMoney ?: (order!!.net > 0)
    val late = item?.let { it.workLate || it.payLate } ?: order!!.late
    /** nothing is left to do */
    val done = item?.done ?: (order!!.status == OrderStatuss.COMPLETED)

    /** where it stands, in words and a colour */
    val state: Pair<String, Color>
        get() {
            if (order != null) return Labels.orderStatus[order.status].orEmpty() to if (order.status == OrderStatuss.COMPLETED) Palette.Good else if (order.late) Palette.Bad else Palette.Ink
            val i = item!!
            val step = Labels.plannerStatus[i.status].orEmpty()
            return when {
                i.kind == PlannerKinds.INCOME && i.pay == PayStatuss.PAID -> Labels.payStatus.getValue("paid") to Palette.Good
                i.kind == PlannerKinds.INCOME -> Labels.payStatus.getValue("waiting") to if (i.payLate) Palette.Bad else Palette.Ink2
                i.workLate -> "$step เลยกำหนด" to Palette.Bad
                i.status == PlannerStatuss.POSTED -> step to Palette.Good
                i.status == PlannerStatuss.IDEA -> step to Palette.Ink2
                else -> step to Palette.Ink
            }
        }

    /** how late, in the words the creator needs: the work, the money, or both */
    val lateText: String?
        get() {
            val today = Day.today
            val d = date?.takeIf { it < today } ?: return null
            val n = Day.between(d, today)
            if (order != null) return if (order.late) "เลยกำหนดส่ง $n วัน" else null
            val i = item!!
            return when {
                i.workLate -> "เลยวันที่ตั้งไว้ $n วัน ยังไม่ได้โพสต์" + if (i.payLate) "และยังไม่ได้รับเงิน" else ""
                i.payLate -> "เลยวันที่ตั้งไว้ $n วัน ยังไม่ได้รับเงิน"
                else -> null
            }
        }

    companion object {
        /** by day, then time, own items before orders; no day comes last */
        val inOrder = compareBy<PlannerEntry>({ it.date ?: "9" }, { if (it.item != null) 0 else 1 }, { it.item?.time ?: "99" }, { it.item?.createdAt.orEmpty() })
    }
}

fun PlannerData.entries(): List<PlannerEntry> = (items.map { PlannerEntry(it) } + orders.map { PlannerEntry(it) }).sortedWith(PlannerEntry.inOrder)

val PlannerItem.day get() = date?.ifEmpty { null }
/** still being made on the server: shown, not yet to be changed */
val PlannerItem.isNew get() = id.startsWith("tmp_")
/** money counts for hired work and income; a clip of one's own never carries an amount */
val PlannerItem.hasMoney get() = kind != PlannerKinds.CONTENT && amount > 0 && pay != PayStatuss.NONE
val PlannerItem.workLate get() = kind != PlannerKinds.INCOME && status != PlannerStatuss.POSTED && day.let { it != null && it < Day.today }
val PlannerItem.payLate get() = hasMoney && pay == PayStatuss.WAITING && day.let { it != null && it < Day.today }
val PlannerItem.done get() = (kind == PlannerKinds.INCOME || status == PlannerStatuss.POSTED) && pay != PayStatuss.WAITING

/** the clip is not out yet. Income has no work in it */
internal val PlannerItem.workLeft get() = kind != PlannerKinds.INCOME && status != PlannerStatuss.POSTED
/** what finishing the next thing is called: the work comes first, then its money. Nothing when all is done */
internal val PlannerItem.finishing get() = if (done) null else if (workLeft) "เสร็จ" else "ได้รับเงิน"

/** where a deal stands; one that was never placed is read from its work and its money */
val PlannerItem.stage: CrmStage
    get() = crmStage ?: when {
        status == PlannerStatuss.POSTED -> if (pay == PayStatuss.WAITING) CrmStages.WAITING_PAY else CrmStages.DONE
        status == PlannerStatuss.IDEA -> CrmStages.LEAD
        else -> if (draftUrl != null) CrmStages.DRAFT_SENT else CrmStages.PRODUCING
    }

/** the next move is the creator's */
val PlannerOrder.mine get() = status in setOf(OrderStatuss.IN_PROGRESS, OrderStatuss.REVISION_REQUESTED, OrderStatuss.DRAFT_APPROVED)
val PlannerOrder.open get() = mine || status == OrderStatuss.DRAFT_SUBMITTED
val PlannerOrder.late get() = mine && date < Day.today
val PlannerOrder.stage: CrmStage?
    get() = when (status) {
        OrderStatuss.AWAITING_PAYMENT -> CrmStages.QUOTED
        OrderStatuss.IN_PROGRESS, OrderStatuss.REVISION_REQUESTED, OrderStatuss.DRAFT_APPROVED -> CrmStages.PRODUCING
        OrderStatuss.DRAFT_SUBMITTED -> CrmStages.DRAFT_SENT
        OrderStatuss.POSTED -> CrmStages.WAITING_PAY
        OrderStatuss.COMPLETED -> CrmStages.DONE
        else -> null
    }
