package com.edity.app.hub

import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.edity.app.core.Hosts
import com.edity.app.core.format.baht
import com.edity.app.core.generated.PayStatuss
import com.edity.app.core.generated.PlannerItem
import com.edity.app.core.media.openLink
import com.edity.app.core.media.pickFiles
import com.edity.app.core.media.pickMedia
import com.edity.app.core.media.smallJpeg
import com.edity.app.core.net.ApiException
import com.edity.app.core.net.json
import com.edity.app.core.session.Session
import com.edity.app.core.state.action
import com.edity.app.core.upload.UploadFor
import com.edity.app.core.upload.Uploads
import com.edity.app.design.AskDialog
import com.edity.app.design.BottomSheet
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.ChipFlow
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityCard
import com.edity.app.design.EmptyState
import com.edity.app.design.Fill
import com.edity.app.design.FormPage
import com.edity.app.design.Hairline
import com.edity.app.design.ListRow
import com.edity.app.design.Loaded
import com.edity.app.design.Notice
import com.edity.app.design.NoticeTone
import com.edity.app.design.PairRow
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.SkeletonRows
import com.edity.app.design.Text
import com.edity.app.design.Toasts
import com.edity.app.design.Type
import com.edity.app.employer.campaign.name
import com.edity.app.hub.deals.message
import com.edity.app.hub.money.Books
import com.edity.app.hub.money.hasTaxDoc
import com.edity.app.hub.money.moneyDay
import com.edity.app.hub.money.withheld
import com.edity.app.hub.money.year
import com.edity.app.hub.planner.PlannerStore
import com.edity.app.hub.planner.day
import com.edity.app.hub.planner.open
import com.edity.app.hub.planner.plannerData
import com.edity.app.market.FormCard
import com.edity.app.market.pct
import com.edity.app.nav.HubRoute
import com.edity.app.nav.LocalNav
import com.edity.app.shared.CallError
import com.edity.app.shared.DayField
import com.edity.app.shared.PickField
import com.edity.app.shared.askBeforeLeaving
import com.edity.app.shared.jsonSaver
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNull

private const val DocMost = 10 shl 20

/** one job's money: has it come in, was tax taken off, and the 50 ทวิ that proves it */
@Composable
fun JobMoneyScreen(route: HubRoute.JobMoney) {
    val planner = plannerData()
    Loaded(planner, Modifier.fillMaxSize(), skeleton = { FormPage("เงินและภาษี") { EdityCard { SkeletonRows(5) } } }) {
        val item = PlannerStore.item(route.id)
        if (item == null) FormPage("เงินและภาษี") { EdityCard { EmptyState("ไม่พบงานนี้แล้ว", text = "อาจถูกลบออกจากแพลนเนอร์ไปแล้ว", icon = DuoIcon.Coin) } }
        else JobMoney(item, route.paid)
    }
}

@Serializable
private data class MoneyDraft(val pay: String, val day: String, val rate: Double, val year: Int)

@Composable
private fun JobMoney(item: PlannerItem, paid: Boolean) {
    val nav = LocalNav.current
    val first = remember(item.id) { MoneyDraft(item.pay, if (item.paidAt.isNullOrEmpty()) Books.today else Books.day(item.paidAt), item.whtPct ?: 0.0, (item.taxYear ?: 0.0).toInt()) }
    var f by rememberSaveable(stateSaver = jsonSaver()) { mutableStateOf(if (paid) first.copy(pay = PayStatuss.PAID) else first) }
    val leave = askBeforeLeaving(f != first && !(paid && f == first.copy(pay = PayStatuss.PAID)))
    val save = action("save money")
    val isPaid = f.pay == PayStatuss.PAID
    val auto = Books.year(if (isPaid) f.day else item.moneyDay)
    val near = (listOf(auto + 1, auto, auto - 1, auto - 2) + f.year).filter { it > 0 }.distinct()
    FormPage(
        item.title, sub = listOf(item.brand, "ค่าจ้าง ${baht(item.amount)}").filter { it.isNotEmpty() }.joinToString(" "), onBack = leave,
        bottom = {
            CallError(save.error)
            PillButton(if (save.busy) "กำลังบันทึก" else "บันทึก", {
                save.run {
                    PlannerStore.patch(item.id, json("pay" to f.pay, "paidAt" to if (isPaid) "${f.day}T12:00:00+07:00" else JsonNull, "whtPct" to (f.rate.takeIf { it > 0 } ?: JsonNull), "taxYear" to (f.year.takeIf { it > 0 } ?: JsonNull)))
                    Toasts.show("บันทึกแล้ว")
                    nav.back()
                }
            }, Modifier.fillMaxWidth(), size = ButtonSize.Large, busy = save.busy)
        },
    ) {
        FormCard("เงินเข้าหรือยัง") {
            // a request from the media kit arrives with a budget but nothing agreed
            ChipFlow(listOf(PayStatuss.NONE to "ยังไม่ตกลงกัน", PayStatuss.WAITING to "รอโอน", PayStatuss.PAID to "ได้รับแล้ว"), { it == f.pay }, { f = f.copy(pay = it) })
            if (isPaid) DayField("วันที่ได้รับเงิน", f.day, { if (it != null) f = f.copy(day = it) }, to = LocalDate.parse(Books.today), clears = false, help = "รายได้นับเข้าปีของวันที่ได้รับเงิน")
        }
        FormCard("ลูกค้าหักภาษี ณ ที่จ่ายกี่เปอร์เซ็นต์", sub = "ดูจากยอดที่โอนมาจริงหรือใบ 50 ทวิ ลูกค้าบุคคลธรรมดามักไม่หัก") {
            ChipFlow(listOf(0.0, 1.0, 2.0, 3.0, 5.0).map { it to if (it == 0.0) "ไม่หัก" else pct(it) }, { it == f.rate }, { f = f.copy(rate = it) })
            if (f.rate > 0) Fill {
                val wht = Books.withheld(item.amount, f.rate)
                PairRow("ถูกหัก", baht(wht))
                PairRow("รับสุทธิ", baht(item.amount - wht), strong = true)
            }
        }
        TaxDocCard(item)
        FormCard("ปีภาษี") {
            PickField("นับเข้าปีภาษี", listOf(0 to "ตามวันที่ได้รับเงิน (${Books.be(auto)})") + near.map { it to Books.be(it) }, f.year, { f = f.copy(year = it) }, help = "ปกติใช้ปีที่ได้รับเงิน เปลี่ยนเฉพาะเมื่อใบ 50 ทวิ ระบุปีอื่น")
        }
    }
}

/** the 50 ทวิ of the job: a photo or a PDF, kept at once and not with the form */
@Composable
private fun TaxDocCard(item: PlannerItem) {
    val nav = LocalNav.current
    val context = LocalContext.current
    val isPro = Session.user?.plan == "pro"
    val file = action("tax doc")
    var from by rememberSaveable { mutableStateOf(false) }
    var removing by rememberSaveable { mutableStateOf(false) }
    fun send(read: suspend () -> Triple<ByteArray, String, String>) = file.run {
        val (bytes, name, type) = read()
        if (bytes.size > DocMost) throw ApiException(400, "ไฟล์ต้องไม่เกิน 10 MB")
        PlannerStore.patch(item.id, json("taxDocUrl" to Uploads.send(bytes, name, type, UploadFor.Doc)))
        Toasts.show("เก็บใบ 50 ทวิไว้กับงานนี้แล้ว")
    }
    val photo = pickMedia(ActivityResultContracts.PickVisualMedia.ImageOnly) { l -> l.firstOrNull()?.let { p -> send { Triple(smallJpeg(p, 2400) ?: throw ApiException(400, "เปิดรูปนี้ไม่ได้ ลองไฟล์อื่น"), p.name.substringBeforeLast('.') + ".jpg", "image/jpeg") } } }
    val paper = pickFiles("application/pdf", "image/jpeg", "image/png", "image/webp") { l -> l.firstOrNull()?.let { p -> send { if (p.size > DocMost) throw ApiException(400, "ไฟล์ต้องไม่เกิน 10 MB"); Triple(withContext(Dispatchers.IO) { p.open().use { it.readBytes() } }, p.name, p.type) } } }
    FormCard("ใบ 50 ทวิ", sub = "หนังสือรับรองที่ลูกค้าออกให้เมื่อหักภาษี ใช้ตอนยื่นภาษีเพื่อขอเครดิตหรือขอคืน") {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (item.hasTaxDoc) PillButton("เปิดใบ 50 ทวิ", { context.openLink(Hosts.absolute(item.taxDocUrl.orEmpty())) }, kind = ButtonKind.Line)
            PillButton(if (file.busy) "กำลังเก็บไฟล์" else if (item.hasTaxDoc) "เปลี่ยนไฟล์" else "แนบไฟล์", { if (isPro) from = true else nav.open(HubRoute.HubPlan) }, kind = ButtonKind.Line, busy = file.busy)
            if (item.hasTaxDoc) PillButton("เอาออก", { removing = true }, kind = ButtonKind.Danger, enabled = !file.busy)
        }
        if (!isPro && !item.hasTaxDoc) Text("การเก็บใบ 50 ทวิ เป็นส่วนหนึ่งของแพ็กเกจ Pro", style = Type.Sm, color = Palette.Ink2)
        if (!removing) CallError(file.error)
    }
    BottomSheet(from, { from = false }, "แนบใบ 50 ทวิ") {
        ListRow("เลือกจากรูปถ่าย", icon = DuoIcon.Image, onClick = { from = false; photo() })
        Hairline()
        ListRow("เลือกไฟล์", sub = "PDF หรือรูป ไม่เกิน 10 MB", icon = DuoIcon.Folder, onClick = { from = false; paper() })
    }
    AskDialog(
        removing, { file.error = null; removing = false }, "เอาใบ 50 ทวิออก", "เอาออก", { file.run { PlannerStore.patch(item.id, json("taxDocUrl" to JsonNull)); removing = false } },
        text = "ไฟล์นี้จะไม่อยู่กับงาน “${item.title}” อีก", kind = ButtonKind.Delete, cancel = "ไม่เอาออก", busy = file.busy,
    ) { file.error?.let { Notice(it.message, tone = NoticeTone.Bad) } }
}
