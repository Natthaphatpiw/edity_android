package com.edity.app.market.kit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.error
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.edity.app.core.net.Api
import com.edity.app.core.net.json
import com.edity.app.core.state.action
import com.edity.app.design.BottomSheet
import com.edity.app.design.ButtonSize
import com.edity.app.design.EdityTextField
import com.edity.app.design.Notice
import com.edity.app.design.NoticeTone
import com.edity.app.design.PillButton
import com.edity.app.design.TextArea
import com.edity.app.make.home.budget
import com.edity.app.market.order.path
import com.edity.app.market.order.post
import com.edity.app.shared.Check
import com.edity.app.shared.NumberField

/** A brand asks for a quote. It lands in the creator's planner as a new deal */
@Composable
internal fun InquirySheet(open: Boolean, path: String, name: String, onClose: () -> Unit) {
    var brand by rememberSaveable { mutableStateOf("") }
    var contact by rememberSaveable { mutableStateOf("") }
    var budget by rememberSaveable { mutableDoubleStateOf(0.0) }
    var message by rememberSaveable { mutableStateOf("") }
    var tried by rememberSaveable { mutableStateOf(false) }
    var sent by rememberSaveable { mutableStateOf(false) }
    val send = action("inquire")
    val aBrand: Check = { if (it.trim().length < 2) "ใส่ชื่อแบรนด์หรือร้าน" else null }
    val aContact: Check = { if (it.trim().length < 4) "ใส่ช่องทางติดต่อกลับ" else null }
    BottomSheet(
        open, onClose, if (sent) "ส่งให้ครีเอเตอร์แล้ว" else "ขอใบเสนอราคาจาก $name",
        help = if (sent) "$name จะติดต่อกลับทาง ${contact.trim()}" else "บอกสั้น ๆ ว่าอยากได้อะไร ครีเอเตอร์จะติดต่อกลับเอง",
        bottom = {
            if (sent) PillButton("ปิด", onClose, Modifier.fillMaxWidth(), size = ButtonSize.Large)
            else {
                send.error?.let { Notice(it.message, tone = NoticeTone.Bad) }
                PillButton("ส่งคำขอ", {
                    tried = true
                    if (aBrand(brand) == null && aContact(contact) == null) send.run {
                        // the empty field is a trap for robots: a person never fills it in
                        Api.post<Unit>("$path/inquire", json("brandName" to brand.trim(), "contact" to contact.trim(), "budget" to budget, "message" to message.trim(), "website" to ""))
                        sent = true
                    }
                }, Modifier.fillMaxWidth(), size = ButtonSize.Large, busy = send.busy)
            }
        },
    ) {
        if (!sent) Column(Modifier.padding(bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
            EdityTextField(brand, { brand = it }, label = "ชื่อแบรนด์หรือร้าน", check = aBrand, asked = tried, maxLength = 80, ime = ImeAction.Next)
            EdityTextField(contact, { contact = it }, label = "ติดต่อกลับทางไหน", help = "LINE ID เบอร์โทร หรืออีเมล", check = aContact, asked = tried, maxLength = 120, ime = ImeAction.Next)
            NumberField("งบประมาณ (ไม่บังคับ)", budget, { budget = it }, suffix = "บาท")
            TextArea(message, { message = it }, label = "อยากได้คลิปแบบไหน (ไม่บังคับ)", help = "สินค้าอะไร กี่คลิป อยากลงเมื่อไร", minLines = 4, maxLines = 9, maxLength = 1000)
        }
    }
}
