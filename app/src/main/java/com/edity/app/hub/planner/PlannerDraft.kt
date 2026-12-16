package com.edity.app.hub.planner

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.net.toUri
import com.edity.app.core.Core
import com.edity.app.core.generated.CrmStage
import com.edity.app.core.generated.CrmStages
import com.edity.app.core.generated.DealType
import com.edity.app.core.generated.PayStatus
import com.edity.app.core.generated.PayStatuss
import com.edity.app.core.generated.PlannerCheck
import com.edity.app.core.generated.PlannerItem
import com.edity.app.core.generated.PlannerKind
import com.edity.app.core.generated.PlannerKinds
import com.edity.app.core.generated.PlannerStatus
import com.edity.app.core.generated.PlannerStatuss
import com.edity.app.core.generated.SocialPlatform
import com.edity.app.core.net.ApiException
import com.edity.app.core.net.asJson
import com.edity.app.core.net.json
import com.edity.app.core.upload.text
import com.edity.app.design.Toasts
import com.edity.app.hub.deals.message
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

@Serializable
data class PlannerFieldValues(
    val kind: PlannerKind = PlannerKinds.CONTENT,
    val title: String = "",
    val status: PlannerStatus = PlannerStatuss.IDEA,
    val date: String? = null,
    val time: String? = null,
    val platforms: List<SocialPlatform> = emptyList(),
    val brand: String = "",
    val dealType: DealType? = null,
    val amount: Double = 0.0,
    val pay: PayStatus = PayStatuss.NONE,
    val notes: String = "",
    val checklist: List<PlannerCheck> = emptyList(),
    val draftUrl: String = "",
    val postUrl: String = "",
    val views: Double = 0.0,
    val gmv: Double = 0.0,
    val crmStage: CrmStage = CrmStages.LEAD,
    val clientContact: String = "",
)

/**
 * A form's own copy of an item. One that exists saves itself as it is changed, choices at once and typing after a
 * pause; a new one is sent by its button.
 */
@Stable
class PlannerDraft private constructor(private val scope: CoroutineScope, val id: String?, start: PlannerFieldValues) {
    constructor(scope: CoroutineScope, i: PlannerItem) : this(
        scope, i.id,
        PlannerFieldValues(i.kind, i.title, i.status, i.day, i.time?.ifEmpty { null }, i.platforms, i.brand, i.dealType, i.amount, i.pay, i.notes, i.checklist, i.draftUrl.orEmpty(), i.postUrl.orEmpty(), i.views ?: 0.0, i.gmv ?: 0.0, if (i.kind == PlannerKinds.JOB) i.stage else CrmStages.LEAD, i.clientContact.orEmpty()),
    )
    constructor(scope: CoroutineScope, kind: PlannerKind, date: String?, title: String) : this(
        scope, null,
        if (kind == PlannerKinds.INCOME) PlannerFieldValues(kind, title, PlannerStatuss.POSTED, date ?: Day.today, pay = PayStatuss.PAID) else PlannerFieldValues(kind, title, date = date),
    )

    enum class Saving { Idle, Busy, Saved, Failed }

    var f by mutableStateOf(start)
        private set
    var saving by mutableStateOf(Saving.Idle)
        private set
    /** why the last save failed */
    var trouble by mutableStateOf("")
        private set
    var template: String? by mutableStateOf(null)
        private set

    private val dirty = HashSet<String>()
    private val failed = HashSet<String>()
    private var timer: Job? = null
    private var running = false
    private var closed = false

    val isWork get() = f.kind != PlannerKinds.INCOME
    val isMoney get() = f.kind != PlannerKinds.CONTENT
    /** something typed here would be lost */
    val typed get() = id == null && (f.title.isNotBlank() || f.notes.isNotBlank() || f.brand.isNotBlank() || f.amount > 0 || f.checklist.isNotEmpty())
    val daysLate get() = f.date?.let { if (it < Day.today) Day.between(it, Day.today) else 0 } ?: 0

    /** [key] is the field's name on the server. [now] for a choice, else the save waits until typing pauses */
    fun set(key: String, now: Boolean = false, change: PlannerFieldValues.() -> PlannerFieldValues) {
        val was = f
        var next = f.change()
        if (id == null && next.kind != was.kind) {
            // to or from income: start from that kind's usual state
            if (next.kind == PlannerKinds.INCOME) next = next.copy(status = PlannerStatuss.POSTED, date = next.date ?: Day.today, pay = if (next.pay == PayStatuss.NONE) PayStatuss.PAID else next.pay)
            else if (was.kind == PlannerKinds.INCOME) next = next.copy(status = PlannerStatuss.IDEA)
        }
        // the money rules the server applies too, so the form never shows a state it will not keep
        if (next.date == null) next = next.copy(time = null)
        if (next.amount > 0 && next.pay == PayStatuss.NONE) next = next.copy(pay = PayStatuss.WAITING)
        if (next.amount == 0.0 && next.kind != PlannerKinds.INCOME) next = next.copy(pay = PayStatuss.NONE)
        if (next == was) return
        f = next
        if (id == null) return
        dirty += key
        if (key == "date" && next.date == null) dirty += "time"
        // the server drops the money of a clip of one's own: it is sent again when the item earns after all
        if (key == "kind" && was.kind == PlannerKinds.CONTENT) dirty += setOf("amount", "pay")
        timer?.cancel()
        if (now) flush() else timer = scope.launch { delay(700); flush() }
    }

    /** sends what is waiting. One at a time: two answers in the wrong order would leave the older text on the server */
    fun flush() {
        timer?.cancel()
        if (id == null || dirty.isEmpty() || running) return
        val keys = dirty.toSet()
        dirty.clear()
        val body = body(keys)
        if (body.isEmpty()) return
        running = true
        saving = Saving.Busy
        // the last save goes on when the form is closed
        Core.scope.launch {
            try {
                val item = PlannerStore.patch(id, body)
                failed -= keys
                // posted or paid with no day given: the server puts it on the day it happened
                if (f.date == null && "date" !in dirty && "date" !in keys) item.day?.let { f = f.copy(date = it) }
                saving = if (failed.isEmpty()) Saving.Saved else Saving.Failed
                trouble = "ยังมีบางช่องที่ไม่ได้บันทึก"
            } catch (e: ApiException) {
                failed += keys
                saving = Saving.Failed
                trouble = e.message
                if (closed) Toasts.show("บันทึก “${f.title.trim()}” ไม่สำเร็จ จึงคืนค่าเดิมให้แล้ว (${e.message})")
            }
            running = false
            if (saving != Saving.Failed || dirty.isNotEmpty() && !closed) flush()
        }
    }

    fun retry() { dirty += failed; failed.clear(); flush() }
    fun open() { closed = false }
    /** nobody looks at the form any more, so a failure is told by a line at the bottom */
    fun close() { closed = true; if (failed.isEmpty()) flush() else retry() }
    /** the item goes away: nothing more is sent */
    fun forget() { timer?.cancel(); dirty.clear(); failed.clear() }
    /** the script was kept beside this form and moved an idea one step on */
    fun moved(status: PlannerStatus) { f = f.copy(status = status) }

    private fun value(key: String): JsonElement? {
        fun text(s: String?) = if (s.isNullOrEmpty()) JsonNull else JsonPrimitive(s)
        fun number(n: Double) = if (n > 0) JsonPrimitive(n) else JsonNull
        fun link(s: String) = if (s.isBlank()) JsonNull else webLink(s)?.let(::JsonPrimitive)
        return when (key) {
            "kind" -> JsonPrimitive(f.kind)
            "title" -> f.title.trim().ifEmpty { null }?.let(::JsonPrimitive)
            "status" -> JsonPrimitive(f.status)
            "date" -> text(f.date)
            "time" -> text(f.time)
            "platforms" -> f.platforms.asJson()
            "brand" -> JsonPrimitive(f.brand.trim())
            "dealType" -> text(f.dealType)
            "amount" -> JsonPrimitive(f.amount)
            "pay" -> JsonPrimitive(f.pay)
            "notes" -> JsonPrimitive(f.notes)
            "checklist" -> JsonArray(f.checklist.filter { it.text.isNotBlank() }.map { json("id" to it.id, "text" to it.text.trim(), "done" to it.done) })
            "draftUrl" -> link(f.draftUrl)
            "postUrl" -> link(f.postUrl)
            "views" -> number(f.views)
            "gmv" -> number(f.gmv)
            "crmStage" -> if (f.kind == PlannerKinds.JOB) JsonPrimitive(f.crmStage) else JsonNull
            "clientContact" -> JsonPrimitive(f.clientContact.trim())
            else -> null
        }
    }

    private fun body(keys: Set<String>) = JsonObject(keys.mapNotNull { k -> value(k)?.let { k to it } }.toMap())

    /** a new item: only what was filled in is sent */
    fun newItem(): JsonObject {
        if (f.title.isBlank()) throw ApiException(400, "ใส่ชื่อก่อน จึงจะเพิ่มได้")
        if (listOf(f.draftUrl, f.postUrl).any { it.isNotBlank() && webLink(it) == null }) throw ApiException(400, "มีลิงก์ที่ยังไม่ถูก แก้หรือลบออกก่อน")
        val empty = setOf(JsonNull, JsonPrimitive(""), JsonArray(emptyList()))
        return JsonObject(body(Keys).filterValues { it !in empty })
    }

    /** fills the checklist; steps typed by hand stay, after the template's. Picking it again takes them away */
    fun pick(t: ChecklistTemplate) {
        val off = template == t.id
        template = if (off) null else t.id
        val own = f.checklist.filter { !it.id.startsWith("t_") }
        val steps = if (off) emptyList() else t.steps.mapIndexed { i, s -> PlannerCheck("t_${t.id}_$i", s, false) }
        f = f.copy(checklist = steps + own, title = if (!off && f.title.isBlank()) t.label else f.title)
    }

    private companion object {
        val Keys = setOf("kind", "title", "status", "date", "time", "platforms", "brand", "dealType", "amount", "pay", "notes", "checklist", "draftUrl", "postUrl", "views", "gmv", "crmStage", "clientContact")
    }
}

/** a typed link with its scheme, null when it is none: "tiktok.com/x" becomes "https://tiktok.com/x" */
fun webLink(s: String): String? {
    val t = s.trim()
    val url = if (t.startsWith("http://", true) || t.startsWith("https://", true)) t else "https://$t"
    val host = runCatching { url.toUri().host }.getOrNull().orEmpty()
    return url.takeIf { "." in host && !host.endsWith(".") && " " !in t }
}

class ChecklistTemplate(val id: String, val label: String, val steps: List<String>)

val ChecklistTemplates = listOf(
    ChecklistTemplate("review", "รีวิวสินค้า", listOf("รับของ", "ลองใช้", "เขียนสคริปต์", "ถ่าย", "ตัดต่อ", "ส่งร่าง", "โพสต์และแนบลิงก์")),
    ChecklistTemplate("affiliate", "คลิป affiliate ปักตะกร้า", listOf("เลือกสินค้าและขอลิงก์ปักตะกร้า", "ลองใช้จริง จดจุดที่อยากบอกต่อ", "เขียนสคริปต์ 3 วินาทีแรก", "ถ่าย", "ตัดต่อ ใส่ราคาและโปรโมชัน", "โพสต์พร้อมปักตะกร้า", "ดูยอดคลิกและค่าคอมมิชชันหลัง 7 วัน")),
    ChecklistTemplate("live", "ไลฟ์ขายของ", listOf("นัดวันเวลา แจ้งผู้ติดตามล่วงหน้า", "เตรียมสินค้าและเช็กสต็อก", "ตั้งราคาและโค้ดส่วนลดในไลฟ์", "จัดมุมไลฟ์ ไฟ และไมค์", "ซ้อมลำดับการขาย", "ไลฟ์", "สรุปยอดและตอบคอมเมนต์ที่ค้าง")),
)
