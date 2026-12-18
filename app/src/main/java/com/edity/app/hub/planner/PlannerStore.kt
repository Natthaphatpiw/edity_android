package com.edity.app.hub.planner

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.edity.app.core.Core
import com.edity.app.core.Online
import com.edity.app.core.generated.PayStatuss
import com.edity.app.core.generated.PlannerData
import com.edity.app.core.generated.PlannerItem
import com.edity.app.core.generated.PlannerKinds
import com.edity.app.core.generated.PlannerOrder
import com.edity.app.core.generated.PlannerStatuss
import com.edity.app.core.net.Api
import com.edity.app.core.net.ApiException
import com.edity.app.core.net.AppJson
import com.edity.app.core.net.asJson
import com.edity.app.core.net.json
import com.edity.app.core.session.Session
import com.edity.app.core.state.Changes
import com.edity.app.core.state.Resource
import com.edity.app.core.state.everyRow
import com.edity.app.core.state.firstOf
import com.edity.app.core.state.page
import com.edity.app.design.Toasts
import com.edity.app.hub.deals.message
import com.edity.app.nav.Nav
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.time.Instant
import java.util.UUID

/** the calendar and the sums need every order, so the pages after the first are read too */
suspend fun readPlanner(): PlannerData {
    val d = Api.get<PlannerData>("/v1/hub/planner")
    val rest = d.ordersPage?.takeIf { it.nextCursor != null } ?: return d
    return d.copy(orders = everyRow(firstOf(d.orders, rest), PlannerOrder::id) { page(it, "/v1/hub/planner/orders") })
}

/**
 * The planner's data, shared by every screen that shows it. A change shows at once and is sent behind it;
 * when the server refuses, the change is taken back and a line says so.
 */
object PlannerStore {
    private var owner: String? = null
    private var held: Resource<PlannerData>? = null
    /** changes still on their way, per item: the server's copy is taken only when the last one lands */
    private val inFlight = HashMap<String, Int>()
    /** taken off the list, and not yet at the server: they may still come back */
    private val leaving = LinkedHashMap<String, PlannerItem>()
    /** how often this store itself said "planner" */
    private var told = 0

    private val data get() = held?.data
    val items get() = data?.items.orEmpty()
    fun item(id: String) = items.firstOrNull { it.id == id }

    /** another account's planner must never flash up */
    internal fun shared(): Resource<PlannerData> {
        val me = Session.user?.id
        held?.let { if (owner == me) return it }
        owner = me
        inFlight.clear()
        leaving.clear()
        return Resource(Core.scope) { merged(readPlanner()) }.also { held = it }
    }

    internal val version get() = Changes["planner"] - told

    /** an answer that left the server before a change of ours keeps that change */
    private fun merged(fresh: PlannerData): PlannerData {
        val now = data ?: return fresh.also { remind(it.items) }
        val mine = now.items.associateBy { it.id }
        return fresh.copy(items = fresh.items.filter { it.id !in leaving }.map { if (it.id in inFlight) mine[it.id] ?: it else it } + now.items.filter { it.isNew }).also { remind(it.items) }
    }

    private fun mutate(change: (List<PlannerItem>) -> List<PlannerItem>) {
        val r = held ?: return
        val now = r.data ?: return
        r.data = now.copy(items = change(now.items))
        remind(items)
    }

    /** an item that may still come back keeps its reminder */
    private fun remind(items: List<PlannerItem>) = Reminders.sync(items + leaving.values)

    private fun put(id: String, item: PlannerItem) = mutate { l -> l.map { if (it.id == id) item else it } }

    private fun landed() {
        told++
        Changes.tell("planner")
    }

    @Serializable
    private data class Answer(val item: PlannerItem)

    /** adds an item. Throws when it did not work, after taking it off the list again */
    suspend fun create(draft: JsonObject): PlannerItem {
        val now = Instant.now().toString()
        val kind = draft["kind"]?.jsonPrimitive?.content ?: PlannerKinds.CONTENT
        val temp = PlannerItem(id = "tmp_${UUID.randomUUID()}", kind = kind, status = if (kind == PlannerKinds.INCOME) PlannerStatuss.POSTED else PlannerStatuss.IDEA, pay = PayStatuss.NONE, createdAt = now, updatedAt = now)
        mutate { it + temp.with(draft) }
        try {
            val made = Api.post<Answer>("/v1/hub/planner/items", draft).item
            put(temp.id, made)
            landed()
            return made
        } catch (e: Exception) {
            mutate { l -> l.filter { it.id != temp.id } }
            throw e
        }
    }

    /** changes the given fields; [JsonNull] empties one. Throws when it did not work, after putting the old values back */
    suspend fun patch(id: String, changes: JsonObject): PlannerItem {
        val was = item(id) ?: throw ApiException(404, "ไม่พบรายการนี้แล้ว")
        put(id, was.with(changes))
        inFlight.merge(id, 1, Int::plus)
        var last = false
        try {
            val saved = try { Api.patch<Answer>("/v1/hub/planner/items/$id", changes).item } finally { last = inFlight.merge(id, -1, Int::plus)!! <= 0; if (last) inFlight.remove(id) }
            if (last) put(id, saved)
            landed()
            return saved
        } catch (e: Exception) {
            // only the fields this change touched go back, and pay, which the money rules may have moved
            val old = was.asJson().jsonObject
            item(id)?.let { now -> put(id, now.with(JsonObject((changes.keys + "pay").associateWith { old[it] ?: JsonNull }), settle = false)) }
            throw e
        }
    }

    /** a change made in passing, from a menu: a failure is told by a line at the bottom */
    fun change(id: String, vararg fields: Pair<String, Any?>) = quietly("บันทึก “${item(id)?.title.orEmpty()}” ไม่สำเร็จ จึงคืนค่าเดิมให้แล้ว") {
        patch(id, JsonObject(fields.associate { (k, v) -> k to (if (v == null) JsonNull else json(k to v).getValue(k)) }))
    }

    /** a new day for an item, or null to take its day away */
    fun move(id: String, day: String?) {
        val i = item(id) ?: return
        if (i.isNew || i.day == day) return
        if (day == null) change(id, "date" to null, "time" to null) else change(id, "date" to day)
    }

    fun add(draft: JsonObject) = quietly("เพิ่ม “${draft["title"]?.jsonPrimitive?.content.orEmpty()}” ไม่สำเร็จ จึงเอาออกจากรายการแล้ว") { create(draft) }

    /** Takes items off the list at once. They can come back for a moment, then the server is told. After closing a screen call this last */
    fun remove(nav: Nav, ids: List<String>) {
        val gone = items.filter { it.id in ids && !it.isNew }.ifEmpty { return }
        gone.forEach { leaving[it.id] = it }
        mutate { l -> l.filter { it.id !in leaving } }
        nav.offerUndo(if (gone.size == 1) "ลบ “${gone[0].title.short}” แล้ว" else "ลบ ${gone.size} รายการแล้ว", { gone.forEach(::comeBack) }) {
            gone.forEach { i -> quietly("ลบ “${i.title}” ไม่สำเร็จ จึงใส่กลับให้แล้ว") { delete(i) } }
        }
    }

    private fun comeBack(i: PlannerItem) {
        leaving.remove(i.id)
        mutate { l -> if (l.any { it.id == i.id }) l else l + i }
    }

    private suspend fun delete(i: PlannerItem) {
        try {
            Api.delete<Unit>("/v1/hub/planner/items/${i.id}")
            leaving.remove(i.id)
            remind(items)
            landed()
        } catch (e: ApiException) {
            comeBack(i)
            throw e
        }
    }

    /** the work is out, or the money is in. It is saved at once, and a line at the bottom can take it back */
    fun finish(nav: Nav, i: PlannerItem) {
        val (field, to, was) = if (i.workLeft) Triple("status", PlannerStatuss.POSTED, i.status) else Triple("pay", PayStatuss.PAID, i.pay)
        change(i.id, field to to)
        nav.offerUndo("“${i.title.short}” ${i.finishing}แล้ว", { change(i.id, field to was) }) { }
    }

    private fun quietly(failed: String, work: suspend () -> Unit) = Core.scope.launch {
        try { work() } catch (e: ApiException) { Toasts.show("$failed (${e.message})") }
    }
}

/** the planner, loaded once and shared. It loads again when it is looked at after a while, or when another screen added to it */
@Composable
fun plannerData(): Resource<PlannerData> {
    val r = PlannerStore.shared()
    val version = PlannerStore.version
    LaunchedEffect(r, version) { r.see(version) }
    LaunchedEffect(r, Online.now) { if (Online.now && r.error?.offline == true) r.reload() }
    return r
}

/** the item as the server will keep it after a change; it applies the same two money rules */
internal fun PlannerItem.with(changes: JsonObject, settle: Boolean = true): PlannerItem {
    val out: PlannerItem = runCatching { AppJson.decodeFromJsonElement<PlannerItem>(JsonObject(asJson().jsonObject + changes)) }.getOrDefault(this)
    if (!settle) return out
    return when {
        out.amount > 0 && out.pay == PayStatuss.NONE -> out.copy(pay = PayStatuss.WAITING)
        out.amount == 0.0 && out.kind != PlannerKinds.INCOME -> out.copy(pay = PayStatuss.NONE)
        else -> out
    }
}

/** a title inside a line of the app's own words */
private val String.short get() = if (length > 28) take(27).trimEnd() + "…" else this
