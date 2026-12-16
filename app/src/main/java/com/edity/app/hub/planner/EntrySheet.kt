package com.edity.app.hub.planner

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.thDate
import com.edity.app.core.format.thDateNear
import com.edity.app.core.generated.Labels
import com.edity.app.core.generated.PayStatuss
import com.edity.app.core.generated.PlannerItem
import com.edity.app.core.generated.PlannerKinds
import com.edity.app.design.AskDialog
import com.edity.app.design.BottomSheet
import com.edity.app.design.ButtonKind
import com.edity.app.design.DuoIcon
import com.edity.app.design.ListRow
import com.edity.app.design.Menu
import com.edity.app.design.PillButton
import com.edity.app.design.kept
import com.edity.app.nav.HubRoute
import com.edity.app.nav.LocalNav
import com.edity.app.shared.DaySheet
import com.edity.app.shared.PickSheet

private enum class Step { Menu, Move, Work, Deal, Delete }

/** what else can be done with an item, from anywhere it is listed: another day, another step, the money, away with it */
@Composable
internal fun EntrySheet(itemId: String?, onClose: () -> Unit) {
    val nav = LocalNav.current
    val item = kept(itemId?.let(PlannerStore::item))
    var step by rememberSaveable(itemId) { mutableStateOf(Step.Menu) }
    val open = itemId != null && PlannerStore.item(itemId) != null
    fun close(then: () -> Unit = {}) { onClose(); then() }

    BottomSheet(open && step == Step.Menu, onClose, item?.title) {
        val i = item ?: return@BottomSheet
        ListRow("เปิด", icon = DuoIcon.Pen, onClick = { close { nav.open(HubRoute.PlannerItem(i.id)) } })
        ListRow("ย้ายวัน", icon = DuoIcon.Calendar, value = i.day?.let { thDateNear(it) } ?: "ยังไม่ลงวัน", onClick = { step = Step.Move })
        if (i.kind != PlannerKinds.INCOME) ListRow("ย้ายไปขั้น", icon = DuoIcon.Checklist, value = Labels.plannerStatus[i.status], onClick = { step = Step.Work })
        if (i.kind == PlannerKinds.JOB) ListRow("ดีลถึงขั้นไหน", icon = DuoIcon.Deal, value = Labels.crmStages[i.stage], onClick = { step = Step.Deal })
        if (i.hasMoney) {
            val paid = i.pay == PayStatuss.PAID
            ListRow(if (paid) "ยังไม่ได้รับเงิน" else "ได้รับเงินแล้ว", icon = DuoIcon.Coin, chevron = false, onClick = { close { PlannerStore.change(i.id, "pay" to if (paid) PayStatuss.WAITING else PayStatuss.PAID) } })
        }
        PillButton("ลบรายการนี้", { step = Step.Delete }, Modifier.fillMaxWidth().padding(top = 12.dp), kind = ButtonKind.Danger)
    }

    val i = item ?: return
    val today = Day.today
    DaySheetWithShortcuts(open && step == Step.Move, onClose, i, today)
    PickSheet(open && step == Step.Work, onClose, "ย้ายไปขั้น", Labels.plannerStatus.toList(), i.status, { PlannerStore.change(i.id, "status" to it) })
    PickSheet(open && step == Step.Deal, onClose, "ดีลถึงขั้นไหน", Labels.crmStages.toList(), i.stage, { PlannerStore.change(i.id, "crmStage" to it) })
    AskDialog(open && step == Step.Delete, onClose, "ลบ “${i.title}” เลยไหม", "ลบเลย", { close { PlannerStore.remove(i.id) } }, text = "ลบแล้วกู้คืนไม่ได้", kind = ButtonKind.Delete, cancel = "ไม่ลบ")
}

/** the usual moves first, then the month */
@Composable
private fun DaySheetWithShortcuts(open: Boolean, onClose: () -> Unit, i: PlannerItem, today: String) {
    var month by rememberSaveable { mutableStateOf(false) }
    fun go(day: String?) { onClose(); PlannerStore.move(i.id, day) }
    BottomSheet(open && !month, onClose, "ย้ายไปวันไหน") {
        if (i.day != today) ListRow("วันนี้", value = thDate(today), chevron = false, onClick = { go(today) })
        ListRow("พรุ่งนี้", value = thDate(Day.add(today, 1)), chevron = false, onClick = { go(Day.add(today, 1)) })
        i.day?.let { d -> ListRow("เลื่อนไปอีก 7 วัน", value = thDate(Day.add(d, 7)), chevron = false, onClick = { go(Day.add(d, 7)) }) }
        ListRow("เลือกวัน", onClick = { month = true })
        if (i.day != null) ListRow("เอาวันออก", chevron = false, onClick = { go(null) })
    }
    DaySheet(open && month, { month = false; onClose() }, "ย้ายไปวันไหน", i.day, { month = false; go(it) })
}
