package com.edity.app.hub

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.edity.app.core.generated.Labels
import com.edity.app.core.generated.PlannerItem
import com.edity.app.core.state.LocalScreenStore
import com.edity.app.core.state.action
import com.edity.app.core.state.retain
import com.edity.app.core.upload.text
import com.edity.app.design.AskDialog
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityCard
import com.edity.app.design.EmptyState
import com.edity.app.design.FormPage
import com.edity.app.design.Notice
import com.edity.app.design.NoticeTone
import com.edity.app.design.Page
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.SkyCard
import com.edity.app.design.Text
import com.edity.app.design.Toasts
import com.edity.app.design.Type
import com.edity.app.design.loaded
import com.edity.app.design.semibold
import com.edity.app.hub.planner.PlannerDraft
import com.edity.app.hub.planner.PlannerFields
import com.edity.app.hub.planner.PlannerStore
import com.edity.app.hub.planner.open
import com.edity.app.hub.planner.plannerData
import com.edity.app.nav.HubRoute
import com.edity.app.nav.LocalNav
import com.edity.app.shared.CallError
import com.edity.app.shared.askBeforeLeaving
import kotlinx.coroutines.CoroutineScope

/** one clip, job or income: a new one is sent by its button, one that exists saves itself as it is changed */
@Composable
fun PlannerItemScreen(route: HubRoute.PlannerItem) {
    val planner = plannerData()
    if (route.id == null) return NewItem(route)
    val item = PlannerStore.item(route.id)
    // the draft is made once the item is there, and goes on when the item is gone
    if (item != null || planner.data != null) KeptItem(route.id, item) else Page("แพลนเนอร์", onRefresh = planner::refresh) { loaded(planner) { } }
}

@Composable
private fun KeptItem(id: String, item: PlannerItem?) {
    val nav = LocalNav.current
    var deleting by rememberSaveable { mutableStateOf(false) }
    val box = retain("draft") { DraftBox() }
    if (item != null && box.draft == null) box.draft = PlannerDraft(retainedScope(), item)
    val draft = box.draft
    if (draft == null || item == null) return Page("แพลนเนอร์") {
        item { EdityCard { EmptyState("ไม่พบรายการนี้แล้ว", text = "อาจถูกลบไปแล้ว", icon = DuoIcon.Calendar, action = "เปิดแพลนเนอร์", onAction = { nav.back(); nav.open(HubRoute.Planner()) }) } }
    }
    DisposableEffect(draft) { draft.open(); onDispose(draft::close) }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { draft.flush() }

    FormPage(
        Labels.plannerKind[draft.f.kind].orEmpty(),
        sub = when (draft.saving) { PlannerDraft.Saving.Busy -> "กำลังบันทึก"; PlannerDraft.Saving.Saved -> "บันทึกแล้ว"; PlannerDraft.Saving.Failed -> "บันทึกไม่สำเร็จ"; else -> "แก้แล้วบันทึกให้เอง" },
    ) {
        if (draft.saving == PlannerDraft.Saving.Failed) Notice("ที่แก้ล่าสุดยังไม่ได้บันทึก (${draft.trouble})", tone = NoticeTone.Bad, action = "ลองอีกครั้ง", onAction = draft::retry)
        if (draft.isWork) ScriptCard(item) { draft.flush(); nav.open(HubRoute.PlannerScript(id)) }
        PlannerFields(draft, item)
        PillButton("ลบรายการนี้", { deleting = true }, Modifier.fillMaxWidth(), kind = ButtonKind.Danger)
    }
    AskDialog(deleting, { deleting = false }, "ลบ “${item.title}” เลยไหม", "ลบเลย", { draft.forget(); nav.back(); PlannerStore.remove(id) }, text = "ลบแล้วกู้คืนไม่ได้", kind = ButtonKind.Delete, cancel = "ไม่ลบ")
    // the script page moves an idea one step on
    LaunchedEffect(item.status) { if (draft.saving != PlannerDraft.Saving.Busy && draft.f.status != item.status) draft.moved(item.status) }
}

private class DraftBox { var draft: PlannerDraft? by mutableStateOf(null) }

@Composable
private fun retainedScope(): CoroutineScope = LocalScreenStore.current.scope

@Composable
private fun ScriptCard(item: PlannerItem, onOpen: () -> Unit) {
    SkyCard {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("สคริปต์", style = Type.Base.semibold)
                Text(item.scriptData?.hooks?.firstOrNull()?.text ?: "ยังไม่มีบทสำหรับคลิปนี้", style = Type.Sm, color = Palette.N700, maxLines = 2)
            }
            PillButton(if (item.scriptData == null) "ให้ Edity เขียน" else "เปิดบท", onOpen, kind = ButtonKind.Line)
        }
    }
}

@Composable
private fun NewItem(route: HubRoute.PlannerItem) {
    val nav = LocalNav.current
    val scope = retainedScope()
    val draft = retain("draft") { PlannerDraft(scope, route.kind, route.date, route.title) }
    val send = action("add")
    FormPage(
        "เพิ่ม${Labels.plannerKind[draft.f.kind].orEmpty()}",
        onBack = askBeforeLeaving(draft.typed && !send.busy, "ปิดโดยไม่เพิ่มรายการนี้ไหม", "ทิ้งที่พิมพ์ไว้", "กลับไปกรอกต่อ"),
        bottom = {
            CallError(send.error)
            PillButton(if (send.busy) "กำลังเพิ่ม" else "เพิ่มรายการ", { send.run { PlannerStore.create(draft.newItem()); Toasts.show("เพิ่มแล้ว"); nav.back() } }, Modifier.fillMaxWidth(), size = ButtonSize.Large, busy = send.busy)
        },
    ) { PlannerFields(draft, null) }
}
