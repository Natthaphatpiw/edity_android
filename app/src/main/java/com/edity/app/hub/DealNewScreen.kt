package com.edity.app.hub

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.baht
import com.edity.app.core.format.thDate
import com.edity.app.core.generated.DealInvite
import com.edity.app.core.media.shareText
import com.edity.app.core.net.Api
import com.edity.app.core.net.json
import com.edity.app.core.state.Changes
import com.edity.app.core.state.action
import com.edity.app.core.upload.text
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.ChipFlow
import com.edity.app.design.Corner
import com.edity.app.design.EdityTextField
import com.edity.app.design.Fill
import com.edity.app.design.FormPage
import com.edity.app.design.Glyph
import com.edity.app.design.Heading
import com.edity.app.design.Labelled
import com.edity.app.design.Notice
import com.edity.app.design.NoticeTone
import com.edity.app.design.Page
import com.edity.app.design.PairRow
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.SkyCard
import com.edity.app.design.Space
import com.edity.app.design.SwitchRow
import com.edity.app.design.Text
import com.edity.app.design.TextArea
import com.edity.app.design.Type
import com.edity.app.hub.deals.message
import com.edity.app.hub.deals.pageAddress
import com.edity.app.hub.planner.open
import com.edity.app.market.AdRightsDays
import com.edity.app.market.FormCard
import com.edity.app.market.fees
import com.edity.app.market.pct
import com.edity.app.nav.HubRoute
import com.edity.app.nav.LocalNav
import com.edity.app.shared.CallError
import com.edity.app.shared.LinesField
import com.edity.app.shared.NumberField
import com.edity.app.shared.askBeforeLeaving
import com.edity.app.shared.copyText
import com.edity.app.shared.jsonSaver
import com.edity.app.shared.showField
import kotlin.math.roundToLong
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

@Serializable
private data class DealMade(val deal: DealInvite)

@Serializable
private data class DealDraft(
    val client: String = "", val title: String = "", val price: Double = 0.0, val days: Double = 7.0, val revisions: Double = 2.0, val items: List<String> = listOf("คลิปแนวตั้ง 1 คลิป"),
    val note: String = "", val terms: String = "", val ads: Int = 0, val handoff: Boolean = false, val sendsProduct: Boolean = false,
) {
    val lines get() = items.map { it.trim() }.filter { it.isNotEmpty() }
    val badTitle get() = if (title.trim().length < 4) "ใส่ชื่องานอย่างน้อย 4 ตัวอักษร" else null
    val badPrice get() = if (price < 300 || price > 1_000_000) "ราคาต้องอยู่ระหว่าง ฿300 ถึง ฿1,000,000" else null
    val badItems get() = if (lines.isEmpty()) "ใส่อย่างน้อย 1 ข้อ" else null
}

/** a job agreed outside Edity, turned into a link the client can read, accept and pay */
@Composable
fun DealNewScreen() {
    val nav = LocalNav.current
    var f by rememberSaveable(stateSaver = jsonSaver()) { mutableStateOf(DealDraft()) }
    var tried by rememberSaveable { mutableStateOf(false) }
    var made by rememberSaveable(stateSaver = jsonSaver<DealInvite?>()) { mutableStateOf(null) }
    made?.let { return DealReady(it) }

    val fees = fees()
    val leave = askBeforeLeaving(f != DealDraft())
    val act = action("make deal")
    val density = LocalDensity.current
    val top = remember { BringIntoViewRequester() }
    val scope = rememberCoroutineScope()
    fun make() {
        tried = true
        if (f.badTitle != null || f.badPrice != null || f.badItems != null) { scope.launch { top.showField(density) }; return }
        act.run {
            made = Api.post<DealMade>(
                "/v1/market/deals",
                json(
                    "clientName" to f.client.trim(), "title" to f.title.trim(), "price" to f.price, "days" to (f.days.takeIf { it > 0 } ?: 7.0), "revisions" to f.revisions, "deliverables" to f.lines,
                    "note" to f.note.trim(), "termsText" to f.terms.trim(), "sparkAdsDays" to f.ads, "editableHandoff" to f.handoff, "sendsProduct" to f.sendsProduct,
                ),
            ).deal
            Changes.tell("deals")
        }
    }
    FormPage(
        "ลิงก์งานให้ลูกค้าของคุณ", onBack = leave,
        bottom = {
            if (act.error?.needsProfile == true) Notice(act.error?.message.orEmpty(), tone = NoticeTone.Warn, action = "ไปสร้างโปรไฟล์") { nav.open(HubRoute.HubProfile) } else CallError(act.error)
            PillButton(if (act.busy) "กำลังสร้าง" else "สร้างลิงก์", ::make, Modifier.fillMaxWidth(), size = ButtonSize.Large, busy = act.busy)
        },
    ) {
        Text("คุยงานกันที่อื่นแล้ว ให้ลูกค้าอ่านข้อตกลง กดรับ และจ่ายผ่าน Safe Pay ในลิงก์เดียว", Modifier.padding(horizontal = Space.text).bringIntoViewRequester(top), style = Type.Sm, color = Palette.N700)
        FormCard("งานและราคา") {
            EdityTextField(f.client, { f = f.copy(client = it) }, label = "ชื่อแบรนด์หรือลูกค้า (ไม่บังคับ)", maxLength = 80, ime = ImeAction.Next)
            EdityTextField(f.title, { f = f.copy(title = it) }, label = "งานอะไร", placeholder = "เช่น รีวิวครีมกันแดดลง TikTok", error = if (tried) f.badTitle else null, maxLength = 100, ime = ImeAction.Next)
            NumberField("ราคา", f.price, { f = f.copy(price = it) }, suffix = "บาท", error = if (tried) f.badPrice else null)
            if (f.price >= 300) Fill {
                PairRow("ลูกค้าจ่าย", baht(f.price + if (f.handoff) fees.editableHandoffThb else 0.0))
                PairRow("คุณได้รับ", baht(f.price - (f.price * fees.byocPct / 100).roundToLong() + if (f.handoff) fees.editableHandoffCreatorThb else 0.0), strong = true)
                Text("หักค่าบริการ ${pct(fees.byocPct)} เพราะเป็นลูกค้าที่คุณพามาเอง ถ้าเคยจ้างกันบน Edity มาก่อน จะคิดค่าบริการปกติ ${pct(fees.creatorPct)} หรือ ${pct(fees.creatorProPct)} สำหรับ Pro", Modifier.padding(top = 6.dp), style = Type.Sm, color = Palette.Ink2)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                NumberField("ส่งร่างแรกใน", f.days, { f = f.copy(days = it) }, Modifier.weight(1f), suffix = "วัน", placeholder = "7", max = 90.0)
                NumberField("แก้ได้", f.revisions, { f = f.copy(revisions = it) }, Modifier.weight(1f), suffix = "ครั้ง", max = 10.0)
            }
            LinesField("สิ่งที่จะส่ง", f.items, { f = f.copy(items = it) }, placeholder = "เช่น คลิปแนวตั้ง 1 คลิป", help = "ไม่เกิน 8 ข้อ", error = if (tried) f.badItems else null)
        }
        FormCard("เงื่อนไข") {
            Labelled("ลูกค้านำคลิปไปยิงแอดได้นานแค่ไหน") { ChipFlow(AdRightsDays, { it == f.ads }, { f = f.copy(ads = it) }) }
            Column {
                SwitchRow("ลูกค้าส่งสินค้าให้", f.sendsProduct, { f = f.copy(sendsProduct = it) }, sub = "กำหนดส่งจะเริ่มนับตอนคุณกดว่าได้รับของ")
                SwitchRow("ขายไฟล์โปรเจกต์ด้วย +${baht(fees.editableHandoffThb)}", f.handoff, { f = f.copy(handoff = it) }, sub = "ลูกค้าแก้ข้อความหรือราคาในคลิปเองได้ คุณได้รับเพิ่ม ${baht(fees.editableHandoffCreatorThb)}")
            }
        }
        FormCard("ที่คุยกันไว้") {
            TextArea(f.note, { f = f.copy(note = it) }, label = "รายละเอียดที่คุยกันไว้ (ไม่บังคับ)", minLines = 3, maxLines = 10, maxLength = 1000)
            TextArea(f.terms, { f = f.copy(terms = it) }, label = "ข้อตกลงเพิ่มเติม (ไม่บังคับ)", help = "Edity ใส่ข้อตกลงมาตรฐาน 5 ข้อให้แล้ว ใส่เฉพาะที่ต่างออกไป", minLines = 2, maxLines = 10, maxLength = 2000)
        }
    }
}

@Composable
private fun DealReady(d: DealInvite) {
    val context = LocalContext.current
    Page("ลิงก์พร้อมส่งให้ลูกค้า", bottom = { PillButton("ส่งให้ลูกค้า", { context.shareText(d.message, d.title) }, Modifier.fillMaxWidth(), size = ButtonSize.Large, glyph = Glyph.Share) }) {
        item {
            SkyCard {
                Heading(d.title, style = Type.Xl)
                Box(Modifier.padding(vertical = 14.dp).fillMaxWidth().background(Palette.Card, Corner.field).padding(14.dp)) { SelectionContainer { Text(d.pageAddress, style = Type.Sm) } }
                Text("ใช้ได้ถึง ${thDate(d.expiresAt)} ใครมีลิงก์นี้เปิดอ่านได้ คนแรกที่กดรับจะเป็นผู้จ้าง", style = Type.Sm, color = Palette.N700)
                FlowRow(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PillButton("คัดลอกลิงก์", { context.copyText(d.pageAddress) }, kind = ButtonKind.Line, glyph = Glyph.Copy)
                    PillButton("คัดลอกพร้อมข้อความ", { context.copyText(d.message, "คัดลอกแล้ว") }, kind = ButtonKind.Line)
                }
            }
        }
        item { Text("ลูกค้ากดรับและชำระเงินแล้ว งานจะขึ้นใน “งานที่กำลังทำ” เริ่มถ่ายหลังเงินเข้า Safe Pay เท่านั้น", Modifier.padding(horizontal = Space.text), style = Type.Sm, color = Palette.Ink2) }
    }
}
