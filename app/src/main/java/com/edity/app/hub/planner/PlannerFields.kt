package com.edity.app.hub.planner

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.baht
import com.edity.app.core.format.dateTime
import com.edity.app.core.generated.Labels
import com.edity.app.core.generated.PayStatuss
import com.edity.app.core.generated.PlannerItem
import com.edity.app.core.generated.PlannerKinds
import com.edity.app.core.generated.PlannerStatuss
import com.edity.app.core.media.openLink
import com.edity.app.design.CardHead
import com.edity.app.design.ChipFlow
import com.edity.app.design.ChipRow
import com.edity.app.design.Corner
import com.edity.app.design.EdityCard
import com.edity.app.design.EdityTextField
import com.edity.app.design.Labelled
import com.edity.app.design.LinkButton
import com.edity.app.design.Palette
import com.edity.app.design.PlatformIcon
import com.edity.app.design.Segmented
import com.edity.app.design.Text
import com.edity.app.design.TextArea
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.design.press
import com.edity.app.design.raised
import com.edity.app.shared.DayField
import com.edity.app.shared.NumberField
import com.edity.app.shared.PickField
import com.edity.app.shared.TimeField
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.drop

/** the fields of a planner item, the same for a new one and for one that is [kept] */
@Composable
internal fun PlannerFields(draft: PlannerDraft, kept: PlannerItem?) {
    val f = draft.f
    val income = f.kind == PlannerKinds.INCOME
    if (draft.id == null && draft.isWork) EdityCard {
        CardHead("เริ่มจากแม่แบบ", sub = "ใส่ขั้นตอนของงานแบบนี้ให้ในเช็กลิสต์ แก้หรือลบทีหลังได้")
        ChipFlow(ChecklistTemplates.map { it to it.label }, { draft.template == it.id }, draft::pick, Modifier.padding(top = 12.dp))
    }
    EdityCard {
        Segmented(Labels.plannerKind.map { it.key to if (it.key == PlannerKinds.CONTENT) "คลิปเอง" else it.value }, f.kind, { k -> draft.set("kind", now = true) { copy(kind = k) } })
        EdityTextField(
            f.title, { v -> draft.set("title") { copy(title = v) } }, Modifier.padding(top = 18.dp),
            label = if (income) "รายรับจากอะไร" else "ชื่อคลิปหรืองาน",
            placeholder = if (income) "เช่น ค่าคอมมิชชันเดือนนี้" else if (f.kind == PlannerKinds.JOB) "เช่น รีวิวเซรั่มให้แบรนด์" else "เช่น 5 ของใช้ที่ซื้อซ้ำ",
            error = if (draft.id != null && f.title.isBlank()) "ต้องมีชื่อ จึงจะบันทึกได้" else null, maxLength = 120, ime = ImeAction.Done,
        )
        if (draft.isWork) Labelled("ถึงขั้นไหนแล้ว", modifier = Modifier.padding(top = 18.dp)) {
            ChipRow(Labels.plannerStatus.toList(), f.status, { v -> draft.set("status", now = true) { copy(status = v) } })
        }
    }
    WhenCard(draft, kept)
    if (draft.isMoney) PlannerMoneyFields(draft)
    if (draft.isWork) PlannerSteps(draft)
    EdityCard {
        TextArea(
            f.notes, { v -> draft.set("notes") { copy(notes = v) } }, label = "โน้ต",
            placeholder = if (income) "เลขอ้างอิง หรือสิ่งที่อยากจำไว้" else "บรีฟ มุมที่อยากเล่า ของที่ต้องเตรียม", minLines = 4, maxLines = 12, maxLength = 4000,
        )
        if (draft.isWork) LinkFields(draft)
    }
}

@Composable
private fun WhenCard(draft: PlannerDraft, kept: PlannerItem?) {
    val f = draft.f
    EdityCard {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            DayField("วันที่", f.date, { v -> draft.set("date", now = true) { copy(date = v) } }, Modifier.weight(1f))
            if (draft.isWork) TimeField("เวลา", f.time, { v -> draft.set("time", now = true) { copy(time = v) } }, Modifier.weight(1f), enabled = f.date != null)
        }
        Text(
            when (f.kind) { PlannerKinds.CONTENT -> "วันที่ตั้งใจจะโพสต์"; PlannerKinds.INCOME -> "วันที่ได้รับ หรือวันที่นัดจ่าย"; else -> "วันส่งงานหรือวันโพสต์ที่ตกลงกับนายจ้าง" },
            Modifier.padding(top = 6.dp), style = Type.Sm, color = Palette.Ink2,
        )
        if (draft.isWork && draft.daysLate > 0 && f.status != PlannerStatuss.POSTED) Text("เลยวันที่ตั้งไว้ ${draft.daysLate} วัน ยังไม่ได้โพสต์", style = Type.Sm, color = Palette.Bad)
        if (!draft.isWork) return@EdityCard
        if (kept != null) ReminderRow(kept, Modifier.padding(top = 12.dp))
        Labelled("ลงที่ไหน", modifier = Modifier.padding(top = 16.dp)) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Labels.platforms.forEach { (key, name) ->
                    val on = key in f.platforms
                    PlatformChip(key, name, on) { draft.set("platforms", now = true) { copy(platforms = if (on) platforms - key else platforms + key) } }
                }
            }
        }
    }
}

/** a channel with its mark, to pick */
@Composable
fun PlatformChip(platform: String, name: String, on: Boolean, enabled: Boolean = true, onClick: () -> Unit) {
    Row(
        Modifier.alpha(if (enabled) 1f else 0.45f).then(if (on) Modifier.background(Palette.Ink, Corner.pill) else Modifier.raised(Corner.pill))
            .press(Corner.pill, enabled = enabled, role = Role.Checkbox, onInk = on, onClick = onClick).semantics { selected = on }.heightIn(min = 48.dp).padding(horizontal = 14.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PlatformIcon(platform, size = 18.dp)
        Text(name, style = if (on) Type.Sm.medium else Type.Sm, color = if (on) Palette.Card else Palette.N700, maxLines = 1)
    }
}

@Composable
private fun LinkFields(draft: PlannerDraft) {
    val f = draft.f
    val context = LocalContext.current
    fun wrong(s: String) = if (s.isNotBlank() && webLink(s) == null) "ลิงก์นี้ยังไม่ถูก ลองวางลิงก์เต็มที่ขึ้นต้นด้วย https://" else null
    EdityTextField(f.draftUrl, { v -> draft.set("draftUrl") { copy(draftUrl = v) } }, Modifier.padding(top = 18.dp), label = "ลิงก์ร่าง", placeholder = "https://", help = "ไฟล์หรือคลิปที่ส่งให้ตรวจก่อนโพสต์", error = wrong(f.draftUrl), keyboard = KeyboardType.Uri, maxLength = 300)
    EdityTextField(f.postUrl, { v -> draft.set("postUrl") { copy(postUrl = v) } }, Modifier.padding(top = 18.dp), label = "ลิงก์โพสต์", placeholder = "https://", error = wrong(f.postUrl), keyboard = KeyboardType.Uri, maxLength = 300)
    val post = webLink(f.postUrl)
    if (draft.id != null && f.postUrl.isNotBlank() && post != null) LinkButton("เปิดโพสต์", { context.openLink(post) }, Modifier.offset(x = (-8).dp))
    if (f.status == PlannerStatuss.POSTED || f.views > 0 || f.gmv > 0) {
        NumberField("ยอดวิว", f.views, { v -> draft.set("views") { copy(views = v) } }, Modifier.padding(top = 18.dp), suffix = "วิว", help = "ใช้คิดค่าเฉลี่ยในมีเดียคิท")
        NumberField("ยอดขายจากตะกร้า", f.gmv, { v -> draft.set("gmv") { copy(gmv = v) } }, Modifier.padding(top = 18.dp), suffix = "บาท", help = "จดไว้ตอบแบรนด์")
    }
}

/** who pays, how far the deal is, and how much */
@Composable
private fun PlannerMoneyFields(draft: PlannerDraft) {
    val f = draft.f
    EdityCard {
        EdityTextField(f.brand, { v -> draft.set("brand") { copy(brand = v) } }, label = if (f.kind == PlannerKinds.INCOME) "ได้จากใคร" else "แบรนด์หรือนายจ้าง", placeholder = "ไม่บังคับ", maxLength = 60)
        if (f.kind == PlannerKinds.JOB) {
            historyWith(f.brand, draft.id)?.let { Text(it, Modifier.padding(top = 6.dp), style = Type.Sm, color = Palette.Ink2) }
            EdityTextField(f.clientContact, { v -> draft.set("clientContact") { copy(clientContact = v) } }, Modifier.padding(top = 18.dp), label = "ติดต่อทางไหน", placeholder = "เช่น LINE หรือเบอร์ของคนที่คุยด้วย", maxLength = 120)
            PickField("ดีลถึงขั้นไหน", Labels.crmStages.toList(), f.crmStage, { v -> draft.set("crmStage", now = true) { copy(crmStage = v) } }, Modifier.padding(top = 18.dp))
        }
        PickField("รูปแบบค่าตอบแทน", listOf<Pair<String?, String>>(null to "ไม่ระบุ") + Labels.dealTypes.toList(), f.dealType, { v -> draft.set("dealType", now = true) { copy(dealType = v) } }, Modifier.padding(top = 18.dp))
        NumberField("จำนวนเงิน", f.amount, { v -> draft.set("amount") { copy(amount = v) } }, Modifier.padding(top = 18.dp), suffix = "บาท", help = if (f.kind == PlannerKinds.JOB) "ถ้าเป็นสินค้าแลกรีวิว เว้นว่างไว้ได้" else null)
        if (f.amount > 0) {
            Segmented(Labels.payStatus.toList().drop(1), f.pay, { v -> draft.set("pay", now = true) { copy(pay = v) } }, Modifier.padding(top = 14.dp))
            if (f.pay == PayStatuss.WAITING && draft.daysLate > 0) Text("เลยวันที่ตั้งไว้ ${draft.daysLate} วัน ยังไม่ได้รับเงิน", Modifier.padding(top = 6.dp), style = Type.Sm, color = Palette.Bad)
        }
    }
}

/** earlier work with the same client: how often, the last fee, and how fast they pay */
private fun historyWith(brand: String, id: String?): String? {
    val name = brand.trim().lowercase().ifEmpty { return null }
    if (id == null) return null
    val past = PlannerStore.items.filter { it.id != id && it.kind == PlannerKinds.JOB && it.brand.trim().lowercase() == name }.ifEmpty { return null }
    val last = past.filter { it.amount > 0 }.maxByOrNull { it.day ?: it.createdAt }
    val waits = past.mapNotNull { i ->
        val posted = dateTime(i.postedAt) ?: return@mapNotNull null
        val paid = dateTime(i.paidAt) ?: return@mapNotNull null
        ChronoUnit.HOURS.between(posted, paid).coerceAtLeast(0) / 24.0
    }
    return listOfNotNull(
        "เคยทำงานด้วยกัน ${past.size} ครั้ง",
        last?.let { "ล่าสุด ${baht(it.amount)}" },
        waits.ifEmpty { null }?.let { "จ่ายเงินหลังโพสต์เฉลี่ย ${it.average().roundToInt()} วัน" },
        past.mapNotNull { it.clientContact }.firstOrNull { it.isNotEmpty() }?.let { "ติดต่อทาง $it" },
    ).joinToString(" ")
}
