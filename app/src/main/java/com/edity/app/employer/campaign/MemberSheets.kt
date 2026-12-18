package com.edity.app.employer.campaign

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.edity.app.core.Waiting
import com.edity.app.core.format.baht
import com.edity.app.core.generated.CampaignMember
import com.edity.app.core.generated.CampaignMemberOrder
import com.edity.app.core.net.Api
import com.edity.app.core.net.json
import com.edity.app.core.state.Changes
import com.edity.app.core.state.action
import com.edity.app.design.BottomSheet
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.EdityTextField
import com.edity.app.design.Fill
import com.edity.app.design.Hairline
import com.edity.app.design.PairRow
import com.edity.app.design.PillButton
import com.edity.app.design.Toasts
import com.edity.app.market.pct
import com.edity.app.nav.EmployerRoute
import com.edity.app.shared.CallError
import kotlinx.serialization.json.JsonElement

/** hiring makes the order: with a pack it starts at once, otherwise it waits for the payment */
@Composable
internal fun HireSheet(open: Boolean, onClose: () -> Unit, d: CampaignDetail, m: CampaignMember, feePct: Double) {
    val c = d.campaign
    val pack = d.pack
    val price = m.price ?: c.budgetPerCreator
    val cost = CampaignCost(price, c.editableHandoff, feePct)
    val hire = action("hire ${m.id}")
    BottomSheet(
        open, { hire.error = null; onClose() }, "จ้าง ${m.name}",
        help = when {
            pack != null -> "ใช้ 1 คลิปจากแพ็ก เหลือ ${(pack.clipsTotal - pack.clipsUsed).toInt()} จาก ${pack.clipsTotal.toInt()} คลิป งานเริ่มทันทีหลังกดจ้าง"
            m.isDemo -> "งานซ้อมกับครีเอเตอร์ตัวอย่าง ไม่มีเงินจริง กดซ้อมจ่ายได้ในห้องงาน"
            else -> "สร้างห้องงานให้ทันที ครีเอเตอร์เริ่มงานเมื่อคุณชำระเงินเข้า Safe Pay"
        },
        bottom = {
            CallError(hire.error, plans = EmployerRoute.EmployerPlan)
            PillButton(if (hire.busy) "กำลังจ้าง" else "ยืนยันจ้าง", {
                hire.run {
                    Api.post<JsonElement>("/v1/employer/campaigns/${c.id}/members/${m.id}/hire")
                    onClose()
                    Toasts.show("จ้าง ${m.name} แล้ว")
                    Changes.tell("campaigns", "orders", "packs")
                    Waiting.refresh(now = true)
                }
            }, Modifier.fillMaxWidth(), size = ButtonSize.Large, busy = hire.busy)
            PillButton("ยังไม่จ้าง", { hire.error = null; onClose() }, Modifier.fillMaxWidth(), kind = ButtonKind.Line, size = ButtonSize.Large)
        },
    ) {
        if (pack == null) Fill {
            PairRow(if (m.price != null && m.price != c.budgetPerCreator) "ราคาที่ครีเอเตอร์เสนอ" else "ค่าจ้าง", baht(price))
            if (cost.project > 0) PairRow("ไฟล์โปรเจกต์", baht(cost.project))
            PairRow("ค่าบริการ ${pct(feePct)}", baht(cost.fee))
            Hairline(Modifier.padding(vertical = 4.dp))
            PairRow("ยอดที่ต้องชำระ", baht(cost.total), strong = true)
        }
    }
}

/** the parcel of one creator; the carrier is whatever the employer used */
@Composable
internal fun ParcelSheet(open: Boolean, onClose: () -> Unit, o: CampaignMemberOrder, name: String) {
    var no by rememberSaveable(o.trackingNo) { mutableStateOf(o.trackingNo) }
    var carrier by rememberSaveable(o.carrier) { mutableStateOf(o.carrier) }
    var bad by rememberSaveable { mutableStateOf(false) }
    val save = action("parcel ${o.id}")
    BottomSheet(
        open, { save.error = null; onClose() }, "เลขพัสดุสินค้า", help = "ส่งให้ $name ครีเอเตอร์เห็นเลขนี้ในห้องงาน",
        bottom = {
            CallError(save.error)
            PillButton(if (save.busy) "กำลังบันทึก" else "บันทึก", {
                bad = no.isBlank()
                if (!bad) save.run {
                    Api.post<JsonElement>("/v1/market/orders/${o.id}/actions", json("action" to "set_tracking", "trackingNo" to no.trim(), "carrier" to carrier.trim()), "messages" to 1)
                    onClose()
                    Toasts.show("บันทึกเลขพัสดุของ $name แล้ว")
                    Changes.tell("campaigns", "orders")
                    Waiting.refresh(now = true)
                }
            }, Modifier.fillMaxWidth(), size = ButtonSize.Large, busy = save.busy)
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
            EdityTextField(no, { no = it.uppercase(); bad = false }, label = "เลขพัสดุ", error = if (bad) "ใส่เลขพัสดุก่อนบันทึก" else null, maxLength = 60, ime = ImeAction.Next)
            EdityTextField(carrier, { carrier = it }, label = "ส่งกับขนส่งเจ้าไหน (ไม่บังคับ)", placeholder = "เช่น ไปรษณีย์ไทย", maxLength = 40, ime = ImeAction.Done)
        }
    }
}
