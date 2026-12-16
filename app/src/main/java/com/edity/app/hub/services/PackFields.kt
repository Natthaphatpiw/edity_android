package com.edity.app.hub.services

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.baht
import com.edity.app.design.EdityTextField
import com.edity.app.design.TextArea
import com.edity.app.employer.campaign.name
import com.edity.app.market.pct
import com.edity.app.shared.LinesField
import com.edity.app.shared.NumberField

/** one package of a service. [fee] and [buyerPct] are today's percentages of the two sides */
@Composable
internal fun PackFields(p: ServiceDraft.Pack, onChange: (ServiceDraft.Pack) -> Unit, tried: Boolean, fee: Double, buyerPct: Double) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        EdityTextField(p.name, { onChange(p.copy(name = it)) }, label = "ชื่อแพ็กเกจ", maxLength = 40, ime = ImeAction.Next)
        NumberField(
            "ราคา", p.price, { onChange(p.copy(price = it)) }, suffix = "บาท", error = if (tried && !p.priceOk) "100 ถึง 1,000,000 บาท" else null,
            help = if (p.price >= 100) "คุณได้รับ ${baht(p.price * (1 - fee / 100))} นายจ้างจ่าย ${baht(p.price * (1 + buyerPct / 100))} (รวมค่าบริการฝั่งนายจ้าง ${pct(buyerPct)})" else null,
        )
        LinesField("ลูกค้าได้อะไร", p.deliverables, { onChange(p.copy(deliverables = it)) }, placeholder = "เช่น คลิปแนวตั้ง 30-45 วินาที 1 คลิป", error = if (tried && p.lines.isEmpty()) "ใส่อย่างน้อยหนึ่งข้อ" else null)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            NumberField("ส่งงานภายใน", p.days, { onChange(p.copy(days = it)) }, Modifier.weight(1f), suffix = "วัน", placeholder = "7", max = 90.0)
            NumberField("แก้งานได้", p.revisions, { onChange(p.copy(revisions = it)) }, Modifier.weight(1f), suffix = "ครั้ง", max = 10.0)
        }
        EdityTextField(p.usageRights, { onChange(p.copy(usageRights = it)) }, label = "สิทธิ์ยิงโฆษณา", placeholder = "เช่น 30 วัน หรือ ไม่รวม", help = "แบรนด์นำคลิปของคุณไปใช้เป็นโฆษณาได้นานแค่ไหน ถ้าไม่รวมในราคา ให้เขียนว่า ไม่รวม", maxLength = 120, ime = ImeAction.Next)
        TextArea(p.description, { onChange(p.copy(description = it)) }, label = "คำอธิบายสั้น", placeholder = "แพ็กเกจนี้เหมาะกับใคร", minLines = 1, maxLines = 4, maxLength = 200)
    }
}
