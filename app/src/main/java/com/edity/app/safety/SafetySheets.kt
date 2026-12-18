package com.edity.app.safety

import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.edity.app.core.generated.Labels
import com.edity.app.design.BottomSheet
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.Corner
import com.edity.app.design.DuoIcon
import com.edity.app.design.EmptyState
import com.edity.app.design.Hairline
import com.edity.app.design.ListRow
import com.edity.app.design.Notice
import com.edity.app.design.NoticeTone
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.SwitchRow
import com.edity.app.design.Text
import com.edity.app.design.TextArea
import com.edity.app.design.Type
import com.edity.app.design.kept
import com.edity.app.design.pressRow
import com.edity.app.design.semibold
import com.edity.app.market.Points
import com.edity.app.nav.AccountRoute
import com.edity.app.nav.Nav

/** what [SafetyDesk] has open, over the whole app */
@Composable
internal fun SafetySheets(nav: Nav) {
    fun list() {
        SafetyDesk.close()
        nav.open(AccountRoute.Blocked)
    }
    ReportSheet(SafetyDesk.report, ::list)
    BlockSheet(SafetyDesk.block, ::list)
}

/** Telling Edity about something: one reason, a few words if there are any, and a block along with it */
@Composable
private fun ReportSheet(open: SafetyAsk?, onList: () -> Unit) {
    val a = kept(open) ?: return
    val done = a.sent != null
    BottomSheet(
        open != null, SafetyDesk::close, if (done) "ได้รับรายงานแล้ว" else a.what?.title, if (done) null else a.what?.name?.let { if (it.length > 90) it.take(90).trimEnd() + "…" else it },
        bottom = {
            a.work.error?.let { Notice("ส่งรายงานไม่สำเร็จ ${it.message}", tone = NoticeTone.Bad) }
            if (done) PillButton("เสร็จแล้ว", SafetyDesk::close, Modifier.fillMaxWidth(), size = ButtonSize.Large)
            else PillButton(if (a.work.busy) "กำลังส่ง" else "ส่งรายงาน", { SafetyDesk.send(a) }, Modifier.fillMaxWidth(), size = ButtonSize.Large, enabled = a.reason != null, busy = a.work.busy)
        },
    ) { if (done) Thanks(a, onList) else Form(a) }
}

@Composable
private fun Form(a: SafetyAsk) {
    val free = !a.work.busy
    Column(Modifier.padding(bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Column {
            Text("เกิดอะไรขึ้น", Modifier.padding(bottom = 4.dp), style = Type.Base.semibold)
            Labels.reportReasons.entries.forEachIndexed { i, (id, label) ->
                if (i > 0) Hairline()
                ReasonRow(label, a.reason == id, free) { a.reason = id }
            }
        }
        a.person?.let { SwitchRow("บล็อก ${it.name} ด้วย", a.block, { on -> a.block = on }, sub = Safety.BLOCK_MEANS, enabled = free) }
        TextArea(a.note, { a.note = it }, label = "เล่าเพิ่มให้ทีมงานฟัง (ไม่บังคับ)", placeholder = "เกิดเมื่อไร เขาพูดหรือทำอะไร", enabled = free, maxLength = Safety.NOTE_MAX)
    }
}

/** one of several: the whole line is the target */
@Composable
private fun ReasonRow(text: String, picked: Boolean, enabled: Boolean, onPick: () -> Unit) = Row(
    Modifier.fillMaxWidth().pressRow(enabled, role = Role.RadioButton, onClick = onPick).semantics { selected = picked }.heightIn(min = 48.dp).padding(vertical = 10.dp),
    horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically,
) {
    Box(Modifier.size(22.dp).border(if (picked) 2.dp else 1.5.dp, if (picked) Palette.Ink else Palette.Muted, Corner.pill), contentAlignment = Alignment.Center) {
        if (picked) Box(Modifier.size(12.dp).background(Palette.Ink, Corner.pill))
    }
    Text(text, Modifier.weight(1f))
}

@Composable
private fun Thanks(a: SafetyAsk, onList: () -> Unit) {
    EmptyState("ขอบคุณที่บอก", text = Safety.RECEIVED, icon = DuoIcon.Shield)
    val person = a.person
    if (a.blocked && person != null) ListRow("คุณบล็อก ${person.name} แล้วด้วย", sub = "เลิกบล็อกได้ทุกเมื่อในตั้งค่าบัญชี", icon = DuoIcon.User, onClick = onList)
}

/** What a block does, before it is done; afterwards, where to undo it */
@Composable
private fun BlockSheet(open: SafetyAsk?, onList: () -> Unit) {
    val a = kept(open) ?: return
    val person = a.person ?: return
    BottomSheet(
        open != null, SafetyDesk::close, if (a.blocked) "บล็อก ${person.name} แล้ว" else "บล็อก ${person.name}",
        if (a.blocked) "เราไม่แจ้งให้อีกฝ่ายรู้ เลิกบล็อกได้ทุกเมื่อในตั้งค่าบัญชี" else null,
        bottom = {
            a.work.error?.let { Notice("บล็อกไม่สำเร็จ ${it.message}", tone = NoticeTone.Bad) }
            if (a.blocked) {
                PillButton("เสร็จแล้ว", SafetyDesk::close, Modifier.fillMaxWidth(), size = ButtonSize.Large)
                PillButton("ดูคนที่บล็อกไว้", onList, Modifier.fillMaxWidth(), kind = ButtonKind.Line, size = ButtonSize.Large)
            } else {
                PillButton(if (a.work.busy) "กำลังบล็อก" else "บล็อก", { SafetyDesk.send(a, person) }, Modifier.fillMaxWidth(), kind = ButtonKind.Delete, size = ButtonSize.Large, busy = a.work.busy)
                PillButton("ยังก่อน", SafetyDesk::close, Modifier.fillMaxWidth(), kind = ButtonKind.Line, size = ButtonSize.Large, enabled = !a.work.busy)
            }
        },
    ) { if (!a.blocked) Points(Safety.blockDetails, Modifier.padding(bottom = 8.dp)) }
}
