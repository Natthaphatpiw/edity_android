package com.edity.app.hub

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.edity.app.core.generated.CreatorTaxInfo
import com.edity.app.core.generated.FinanceSummary
import com.edity.app.core.net.Api
import com.edity.app.core.net.json
import com.edity.app.core.state.Changes
import com.edity.app.core.state.action
import com.edity.app.core.state.resource
import com.edity.app.core.upload.address
import com.edity.app.design.ButtonSize
import com.edity.app.design.EdityCard
import com.edity.app.design.EdityTextField
import com.edity.app.design.FormPage
import com.edity.app.design.Loaded
import com.edity.app.design.PillButton
import com.edity.app.design.SkeletonRows
import com.edity.app.design.Space
import com.edity.app.design.TextArea
import com.edity.app.design.Toasts
import com.edity.app.hub.money.Books
import com.edity.app.market.FormCard
import com.edity.app.nav.LocalNav
import com.edity.app.shared.CallError
import com.edity.app.shared.askBeforeLeaving
import com.edity.app.shared.jsonSaver
import kotlinx.serialization.Serializable

/** digits, spaces and dashes only: ids and account numbers */
internal val String.idDigits get() = filter { it in '0'..'9' || it == ' ' || it == '-' }

@Serializable
private data class TaxAnswer(val taxInfo: CreatorTaxInfo)

/** who issues the papers, and where clients and Edity send the money */
@Composable
fun TaxInfoScreen() {
    val nav = LocalNav.current
    val books = resource("tax") { Api.get<FinanceSummary>("/v1/hub/finance/summary", "year" to Books.thisYear) }
    val first = books.data?.taxInfo
    var draft by rememberSaveable(stateSaver = jsonSaver<CreatorTaxInfo?>()) { mutableStateOf(null) }
    val f = draft ?: first ?: CreatorTaxInfo()
    val dirty = first != null && f != first
    val leave = askBeforeLeaving(dirty)
    val save = action("tax info")
    val pay = f.promptPayId.filter(Char::isDigit)
    val badTax = if (f.taxId.isNotEmpty() && f.taxId.count(Char::isDigit) != 13) "ต้องมี 13 หลัก" else null
    val badPay = if (f.promptPayId.isNotEmpty() && !(pay.length == 10 && pay[0] == '0' || pay.length == 13 || pay.length == 15)) "ใส่เบอร์มือถือ 10 หลัก หรือเลข 13 หลัก" else null
    var asked by rememberSaveable { mutableStateOf(false) }
    FormPage(
        "ผู้ออกเอกสารและรับเงิน", onBack = leave,
        bottom = if (first == null) null else ({
            CallError(save.error)
            PillButton(if (save.busy) "กำลังบันทึก" else "บันทึก", {
                asked = true
                if (badTax == null && badPay == null) save.run {
                    Api.put<TaxAnswer>("/v1/hub/finance/tax-info", json("fullName" to f.fullName, "taxId" to f.taxId, "address" to f.address, "promptPayId" to f.promptPayId, "bankName" to f.bankName, "bankAccount" to f.bankAccount))
                    Changes.tell("tax info")
                    Toasts.show("บันทึกแล้ว")
                    nav.back()
                }
            }, Modifier.fillMaxWidth(), size = ButtonSize.Large, enabled = dirty, busy = save.busy)
        }),
    ) {
        Loaded(books, skeleton = { EdityCard { SkeletonRows(4) } }) {
            Column(verticalArrangement = Arrangement.spacedBy(Space.cards)) {
                FormCard("ผู้ออกเอกสาร") {
                    EdityTextField(f.fullName, { draft = f.copy(fullName = it) }, label = "ชื่อ นามสกุล หรือชื่อบริษัท", help = "ตรงกับบัตรประชาชนหรือทะเบียนบริษัท", maxLength = 120, autofill = ContentType.PersonFullName, ime = ImeAction.Next)
                    EdityTextField(f.taxId, { draft = f.copy(taxId = it.idDigits) }, label = "เลขประจำตัวผู้เสียภาษี (ไม่บังคับ)", help = "บุคคลธรรมดาใช้เลขบัตรประชาชน 13 หลัก", check = { badTax }, asked = asked, keyboard = KeyboardType.Phone, maxLength = 20, ime = ImeAction.Next)
                    TextArea(f.address, { draft = f.copy(address = it) }, label = "ที่อยู่ (ไม่บังคับ)", minLines = 2, maxLines = 5, maxLength = 300)
                }
                FormCard("บัญชีรับเงิน") {
                    EdityTextField(f.promptPayId, { draft = f.copy(promptPayId = it.idDigits) }, label = "พร้อมเพย์ (ไม่บังคับ)", help = "ใช้ทำ QR ในใบแจ้งหนี้", check = { badPay }, asked = asked, keyboard = KeyboardType.Phone, maxLength = 20, ime = ImeAction.Next)
                    EdityTextField(f.bankName, { draft = f.copy(bankName = it) }, label = "ธนาคาร (ไม่บังคับ)", help = "เช่น กสิกรไทย", maxLength = 60, ime = ImeAction.Next)
                    EdityTextField(f.bankAccount, { draft = f.copy(bankAccount = it.idDigits) }, label = "เลขที่บัญชี (ไม่บังคับ)", help = "ชื่อบัญชีต้องตรงกับชื่อด้านบน", keyboard = KeyboardType.Phone, maxLength = 40)
                }
            }
        }
    }
}
