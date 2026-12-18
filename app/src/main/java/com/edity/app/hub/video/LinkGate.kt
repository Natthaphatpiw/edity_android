package com.edity.app.hub.video

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.thDate
import com.edity.app.core.generated.ReviewAccessModes
import com.edity.app.core.net.json
import com.edity.app.design.ChipFlow
import com.edity.app.design.EdityTextField
import com.edity.app.design.Labelled
import com.edity.app.design.TextArea
import kotlinx.serialization.Serializable

internal val LinkAccess = listOf(ReviewAccessModes.PUBLIC to "ทุกคนที่มีลิงก์", ReviewAccessModes.PASSWORD to "ต้องใส่รหัส", ReviewAccessModes.EMAILS to "เฉพาะอีเมลที่เลือก")
private val Spans = listOf(7 to "7 วัน", 30 to "30 วัน", 90 to "90 วัน", 0 to "ไม่หมดอายุ")

/** Who may open a link and for how long, as the form holds it. [days] 0 never ends, null leaves the end date as it is */
@Serializable
data class LinkGate(val access: String = ReviewAccessModes.PUBLIC, val password: String = "", val emails: String = "", val days: Int? = 30, val asked: Boolean = false) {
    private val list get() = emails.split(Regex("[\\s,;]+")).filter { it.isNotEmpty() }

    /** [keeps]: the link has a password already, an empty field leaves it */
    fun badPassword(keeps: Boolean) = password.trim().let { p -> if (access == ReviewAccessModes.PASSWORD && p.length < 6 && !(keeps && p.isEmpty())) "อย่างน้อย 6 ตัวอักษร" else null }
    val badEmails get() = if (access == ReviewAccessModes.EMAILS && list.none { Regex("\\S+@\\S+\\.\\S+").matches(it) }) "ใส่อย่างน้อย 1 อีเมล" else null
    fun ok(keeps: Boolean) = badPassword(keeps) == null && badEmails == null

    val fields get() = json(
        "accessMode" to access, "expiresDays" to days, "password" to password.trim().takeIf { access == ReviewAccessModes.PASSWORD && it.isNotEmpty() },
        "allowedEmails" to if (access == ReviewAccessModes.EMAILS) list else null,
    )
}

/** [until] is the end date an existing link has, "" for none */
@Composable
internal fun LinkGateFields(gate: LinkGate, onChange: (LinkGate) -> Unit, until: String? = null, keeps: Boolean = false, enabled: Boolean = true) {
    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Labelled("ใครเปิดดูได้") { ChipFlow(LinkAccess, { it == gate.access }, { onChange(gate.copy(access = it)) }, enabled = { enabled }) }
        if (gate.access == ReviewAccessModes.PASSWORD) EdityTextField(
            gate.password, { onChange(gate.copy(password = it)) }, label = "รหัสผ่าน", placeholder = if (keeps) "เว้นว่างไว้ถ้าใช้รหัสเดิม" else "", help = "ส่งรหัสให้ลูกค้าแยกจากลิงก์",
            check = { gate.badPassword(keeps) }, asked = gate.asked, enabled = enabled, keyboard = KeyboardType.Ascii, maxLength = 64,
        )
        if (gate.access == ReviewAccessModes.EMAILS) TextArea(
            gate.emails, { onChange(gate.copy(emails = it)) }, label = "อีเมลที่เปิดได้", help = "คั่นด้วยเว้นวรรคหรือจุลภาค คนที่เปิดต้องเข้าสู่ระบบ Edity ด้วยอีเมลนี้",
            check = { gate.badEmails }, asked = gate.asked, enabled = enabled, minLines = 2, maxLines = 5,
        )
        Labelled("เปิดได้นานแค่ไหน", help = until?.let { if (it.isEmpty()) "ตอนนี้ไม่หมดอายุ" else "ตอนนี้เปิดได้ถึง ${thDate(it)} เลือกใหม่จะนับจากวันนี้" }) {
            ChipFlow(Spans, { it == gate.days }, { onChange(gate.copy(days = if (until != null && gate.days == it) null else it)) }, enabled = { enabled })
        }
    }
}
