package com.edity.app.safety

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.edity.app.core.Waiting
import com.edity.app.core.generated.ReportAnswer
import com.edity.app.core.net.ApiException
import com.edity.app.core.state.Action
import com.edity.app.core.state.Changes
import com.edity.app.design.Toasts
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** one visit to a sheet: what it is about, what was filled in, how it ended */
@Stable
internal class SafetyAsk(scope: CoroutineScope, val what: Reportable?, val person: OtherPerson?, val onBlocked: () -> Unit) {
    var reason by mutableStateOf<String?>(null)
    var note by mutableStateOf("")
    var block by mutableStateOf(false)
    var sent by mutableStateOf<ReportAnswer?>(null)
    var blocked by mutableStateOf(false)
    val work = Action(scope)
}

/**
 * The report and the block sheet. They are drawn once, over the whole app: what was reported (a message, an offer)
 * may be gone from the page while its sheet still says thank you.
 */
object SafetyDesk {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    internal var report by mutableStateOf<SafetyAsk?>(null)
        private set
    internal var block by mutableStateOf<SafetyAsk?>(null)
        private set
    /** a report that was closed half written, for when the same thing is opened again */
    private var draft: SafetyAsk? = null

    /** [onBlocked] runs once the sheet is closed, if it ended in a block: the page may no longer be theirs to see */
    fun report(what: Reportable, person: OtherPerson?, onBlocked: () -> Unit) {
        val old = draft?.takeIf { it.what == what && it.person == person }
        draft = null
        report = SafetyAsk(scope, what, person, onBlocked).also { if (old != null) { it.reason = old.reason; it.note = old.note; it.block = old.block } }
    }

    fun block(person: OtherPerson, onBlocked: () -> Unit) { block = SafetyAsk(scope, null, person, onBlocked) }

    internal fun send(a: SafetyAsk) {
        val what = a.what ?: return
        val reason = a.reason ?: return
        a.work.run {
            try {
                val r = Safety.report(what.request(reason, a.note, a.block))
                a.blocked = r.blocked
                a.sent = r
            } catch (e: ApiException) {
                if (report !== a) Toasts.show("ส่งรายงานไม่สำเร็จ ${e.message}")
                throw e
            }
            if (report !== a) { Toasts.show("ได้รับรายงานแล้ว"); left(a) }
        }
    }

    internal fun send(a: SafetyAsk, person: OtherPerson) = a.work.run {
        try {
            Safety.block(person)
            a.blocked = true
        } catch (e: ApiException) {
            if (block !== a) Toasts.show("บล็อกไม่สำเร็จ ${e.message}")
            throw e
        }
        if (block !== a) { Toasts.show("บล็อก ${person.name} แล้ว"); left(a) }
    }

    internal fun close() {
        val a = report ?: block ?: return
        report = null
        block = null
        if (a.work.busy) return
        if (a.what != null && a.sent == null) draft = a
        left(a)
    }

    private fun left(a: SafetyAsk) {
        if (!a.blocked) return
        a.onBlocked()
        changed()
    }

    /** lets somebody back in; [id] is the block's own */
    internal suspend fun unblock(id: String, name: String) {
        Safety.unblock(id)
        Toasts.show("เลิกบล็อก $name แล้ว")
        changed()
    }

    /** who may see whom is different now, in every list */
    private fun changed() {
        Changes.tell("jobs", "orders", "services", "saved", "proposals", "blocks")
        scope.launch { Waiting.refresh(now = true) }
    }
}
