package com.edity.app.hub

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.edity.app.core.generated.CreatorTaxInfo
import com.edity.app.core.generated.FinanceSummary
import com.edity.app.core.generated.PayStatuss
import com.edity.app.core.generated.PlannerItem
import com.edity.app.core.generated.PlannerStatuss
import com.edity.app.core.net.Api
import com.edity.app.core.net.json
import com.edity.app.core.state.Resource
import com.edity.app.core.state.action
import com.edity.app.core.state.resource
import com.edity.app.core.upload.address
import com.edity.app.core.upload.text
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.Corner
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityCard
import com.edity.app.design.EdityTextField
import com.edity.app.design.EmptyState
import com.edity.app.design.FormPage
import com.edity.app.design.Loaded
import com.edity.app.design.Notice
import com.edity.app.design.NoticeTone
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.Segmented
import com.edity.app.design.SkeletonRows
import com.edity.app.design.Space
import com.edity.app.design.SwitchRow
import com.edity.app.design.Text
import com.edity.app.design.TextArea
import com.edity.app.design.Type
import com.edity.app.design.raised
import com.edity.app.hub.deals.message
import com.edity.app.hub.money.Books
import com.edity.app.hub.money.MoneyPaper
import com.edity.app.hub.money.PaperKind
import com.edity.app.hub.money.PaperText
import com.edity.app.hub.money.canBePaid
import com.edity.app.hub.money.moneyDay
import com.edity.app.hub.money.paperNumber
import com.edity.app.hub.planner.Day
import com.edity.app.hub.planner.PlannerStore
import com.edity.app.hub.planner.entries
import com.edity.app.hub.planner.open
import com.edity.app.hub.planner.plannerData
import com.edity.app.market.FormCard
import com.edity.app.market.paperOf
import com.edity.app.market.pct
import com.edity.app.nav.HubRoute
import com.edity.app.nav.LocalNav
import com.edity.app.shared.CallError
import com.edity.app.shared.PickField
import com.edity.app.shared.jsonSaver
import com.edity.app.shared.printPdf
import com.edity.app.shared.share
import java.io.File
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNull

/**
 * Quotation, invoice and receipt for one job. What is typed here (client, number, tax) is kept on the job,
 * so the next paper starts from it.
 */
@Composable
fun JobPapersScreen(route: HubRoute.JobPapers) {
    val planner = plannerData()
    val books = resource("tax", on = "tax info") { Api.get<FinanceSummary>("/v1/hub/finance/summary", "year" to Books.thisYear) }
    Loaded(planner, Modifier.fillMaxSize(), skeleton = { FormPage("ออกเอกสาร") { EdityCard { SkeletonRows(5) } } }) {
        val item = PlannerStore.item(route.id)
        if (item == null) FormPage("ออกเอกสาร") { EdityCard { EmptyState("ไม่พบงานนี้แล้ว", text = "อาจถูกลบออกจากแพลนเนอร์ไปแล้ว", icon = DuoIcon.Receipt) } }
        else JobPapers(item, books)
    }
}

@Serializable
private data class PaperDraft(val number: String, val client: String, val taxId: String, val address: String, val detail: String = "", val days: Int = 15, val withhold: Boolean)

@Composable
private fun JobPapers(item: PlannerItem, books: Resource<FinanceSummary>) {
    val nav = LocalNav.current
    val context = LocalContext.current
    val tax = books.data?.taxInfo ?: CreatorTaxInfo()
    val paid = item.pay == PayStatuss.PAID
    var kind by rememberSaveable { mutableStateOf(if (paid) PaperKind.Receipt else if (item.status == PlannerStatuss.POSTED) PaperKind.Invoice else PaperKind.Quotation) }
    var f by rememberSaveable(stateSaver = jsonSaver()) { mutableStateOf(PaperDraft(item.paperNumber, item.brand, item.clientTaxId.orEmpty(), item.clientAddress.orEmpty(), withhold = (item.whtPct ?: 0.0) > 0)) }
    val usual = item.whtPct?.takeIf { it > 0 } ?: 3.0
    val blocked = kind == PaperKind.Receipt && !paid
    val unnamed = books.data != null && tax.fullName.isEmpty()
    val send = action("paper")
    val paper = PaperText(
        kind, kind.prefix + f.number.trim(), if (kind == PaperKind.Receipt) item.moneyDay else Books.today, if (kind == PaperKind.Receipt) null else Day.add(Books.today, f.days), tax,
        f.client.trim().ifEmpty { "ลูกค้า" }, f.taxId.trim(), f.address.trim(), item.title, f.detail.trim(), item.amount, if (f.withhold) usual else 0.0,
    )

    /** the server keeps it first: a paper that went out always has its number and tax on the job */
    fun make(then: Context.(File) -> Unit) = send.run {
        PlannerStore.patch(item.id, json("invoiceNo" to f.number.trim(), "brand" to f.client.trim(), "clientTaxId" to f.taxId.trim(), "clientAddress" to f.address.trim(), "whtPct" to (paper.pct.takeIf { it > 0 } ?: JsonNull)))
        context.then(paperOf(context, paper.fileName) { MoneyPaper(paper, printed = true) })
    }
    FormPage(
        "ออกเอกสาร", sub = item.title,
        bottom = {
            CallError(send.error)
            val can = !blocked && tax.fullName.isNotEmpty() && f.number.isNotBlank() && !send.busy
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PillButton("พิมพ์", { make { printPdf(it) } }, Modifier.weight(1f), kind = ButtonKind.Line, size = ButtonSize.Large, enabled = can)
                PillButton(if (send.busy) "กำลังเตรียม" else "ส่งไฟล์ PDF", { make { share(it, "application/pdf", paper.fileName) } }, Modifier.weight(1.6f), size = ButtonSize.Large, enabled = can || send.busy, busy = send.busy)
            }
        },
    ) {
        Segmented(PaperKind.entries.map { it to it.short }, kind, { kind = it })
        if (unnamed) Notice("ใส่ชื่อของคุณก่อน เอกสารจึงมีชื่อผู้ออก", tone = NoticeTone.Warn, action = "ใส่ข้อมูลผู้ออกเอกสาร") { nav.open(HubRoute.TaxInfo) }
        books.error?.let { if (books.data == null) Notice(it.message, tone = NoticeTone.Bad, action = "ลองใหม่") { books.reload() } }
        if (blocked) EdityCard {
            EmptyState("ใบเสร็จออกได้เมื่อได้รับเงินแล้ว", text = "งานนี้ยังไม่ได้รับเงิน บันทึกวันที่ได้รับเงินก่อน ใบเสร็จจะใช้วันนั้น", icon = DuoIcon.Receipt, action = "บันทึกว่าได้รับเงินแล้ว", onAction = { nav.open(HubRoute.JobMoney(item.id, paid = true)) })
        } else {
            FormCard("รายละเอียดในเอกสาร") {
                EdityTextField(f.client, { f = f.copy(client = it) }, label = "ชื่อลูกค้า", help = "ชื่อบริษัทหรือร้านที่ให้ออกเอกสาร", maxLength = 60, ime = ImeAction.Next)
                EdityTextField(f.taxId, { f = f.copy(taxId = it.idDigits) }, label = "เลขประจำตัวผู้เสียภาษีของลูกค้า (ไม่บังคับ)", keyboard = KeyboardType.Phone, maxLength = 20, ime = ImeAction.Next)
                TextArea(f.address, { f = f.copy(address = it) }, label = "ที่อยู่ลูกค้า (ไม่บังคับ)", minLines = 2, maxLines = 5, maxLength = 300)
                TextArea(f.detail, { f = f.copy(detail = it) }, label = "รายละเอียดใต้ชื่องาน (ไม่บังคับ)", help = "เช่น คลิป 1 ชิ้น ลง TikTok ใช้ยิงแอดได้ 30 วัน", minLines = 2, maxLines = 6, maxLength = 400)
                EdityTextField(f.number, { f = f.copy(number = it) }, label = "เลขที่เอกสาร", error = if (f.number.isBlank()) "ใส่เลขที่เอกสาร" else null, maxLength = 40)
                if (kind != PaperKind.Receipt) PickField(if (kind == PaperKind.Quotation) "ยืนราคา" else "ให้เวลาชำระ", listOf(7, 15, 30, 45, 60).map { it to "$it วัน" }, f.days, { f = f.copy(days = it) })
                SwitchRow("ลูกค้าหักภาษี ณ ที่จ่าย ${pct(usual)}", f.withhold, { f = f.copy(withhold = it) }, sub = "ลูกค้าที่เป็นบริษัทมักหักไว้แล้วออกใบ 50 ทวิให้คุณ ถ้าไม่แน่ใจ ถามลูกค้าก่อน")
            }
            Box(Modifier.fillMaxWidth().raised(Corner.tag).background(Palette.Card, Corner.tag).padding(20.dp).semantics { contentDescription = "ตัวอย่าง${kind.title}" }) { MoneyPaper(paper) }
            if (kind == PaperKind.Invoice && !tax.canBePaid && !unnamed) Notice("ยังไม่มีช่องทางรับเงินในใบนี้", tone = NoticeTone.Warn, action = "ใส่พร้อมเพย์หรือเลขบัญชี") { nav.open(HubRoute.TaxInfo) }
            if (kind == PaperKind.Receipt) Text("วันที่ในใบเสร็จคือวันที่ได้รับเงิน ${Books.longDate(item.moneyDay)}", Modifier.padding(horizontal = Space.text), style = Type.Sm, color = Palette.Ink2)
        }
    }
}
