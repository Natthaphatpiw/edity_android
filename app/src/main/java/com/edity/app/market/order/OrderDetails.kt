package com.edity.app.market.order

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.thDate
import com.edity.app.core.format.whole
import com.edity.app.core.generated.Labels
import com.edity.app.core.generated.Order
import com.edity.app.core.media.openLink
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.CardHead
import com.edity.app.design.EdityCard
import com.edity.app.design.Fill
import com.edity.app.design.Glyph
import com.edity.app.design.Hairline
import com.edity.app.design.NumberText
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.RoundIconButton
import com.edity.app.design.Space
import com.edity.app.design.Text
import com.edity.app.design.Tick
import com.edity.app.design.Toasts
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.market.BriefFacts
import com.edity.app.market.Folded
import com.edity.app.market.Points
import com.edity.app.market.brief
import com.edity.app.nav.LocalNav
import com.edity.app.safety.closed
import com.edity.app.shared.copyText

/** The deal behind the conversation: the next step in words, the money, what was sent, what was agreed and everything that travels with it */
@Composable
internal fun OrderDetails(desk: OrderDesk, d: OrderView, pad: PaddingValues, state: LazyListState, step: Boolean = true) {
    val o = d.order
    LazyColumn(Modifier.fillMaxSize(), state, pad, verticalArrangement = Arrangement.spacedBy(Space.cards)) {
        if (step) item(key = "step") { OrderStepCard(desk, d) }
        item(key = "money") { OrderMoneyCard(d) }
        if (o.deliveries.isNotEmpty()) item(key = "sent") { SentCard(desk, o) }
        item(key = "scope") { ScopeCard(d) }
        if (o.status != "awaiting_payment") {
            if (showsParcel(d)) item(key = "parcel") { ParcelCard(desk, d) }
            if (o.needsSpark) item(key = "spark") { SparkCard(desk, d) }
            if (o.editableHandoff == true || o.hasProject == true) item(key = "project") { ProjectFileCard(desk, d) }
            if (o.hasTerms) item(key = "terms") { AgreementCard(o) }
        }
        item(key = "path") { PathCard(o) }
        item(key = "contact") { ContactCard(d) }
        if (o.canDispute && (d.isBuyer || d.canCreator)) item(key = "dispute") {
            PillButton("มีปัญหากับออเดอร์นี้", { desk.open(OrderSheet.Dispute) }, Modifier.fillMaxWidth(), kind = ButtonKind.Line, size = ButtonSize.Large)
        }
    }
}

@Composable
private fun SentCard(desk: OrderDesk, o: Order) {
    val nav = LocalNav.current
    val context = LocalContext.current
    EdityCard {
        CardHead("งานที่ส่ง")
        o.deliveries.asReversed().forEachIndexed { i, x ->
            if (i > 0) Hairline()
            Column(Modifier.padding(vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(if (x.kind == "draft") "ร่างคลิป" else "โพสต์จริง", Modifier.weight(1f), style = Type.Base.medium)
                    NumberText(thDate(x.at, withTime = true), style = Type.Sm, color = Palette.Ink2)
                }
                if (x.note.isNotEmpty()) Text(x.note, style = Type.Sm, color = Palette.Ink2)
                if (x.reviewToken == null && !x.isStored) SelectionContainer { Text(x.link, style = Type.Sm, color = Palette.Ink2, maxLines = 2) }
                PillButton(if (x.reviewToken != null) "เปิดห้องตรวจ" else if (x.isClip) "เล่นคลิป" else if (x.isStored) "เปิดไฟล์ที่แนบ" else "เปิดลิงก์", { desk.show(x, nav, context) }, kind = ButtonKind.Line)
            }
        }
    }
}

@Composable
private fun ScopeCard(d: OrderView) {
    val o = d.order
    EdityCard {
        CardHead("ขอบเขตงาน", sub = "ส่งร่างใน ${o.days.whole} วัน ขอแก้ได้ ${o.revisionsAllowed.whole} ครั้ง ใช้ไป ${o.revisionsUsed.whole}")
        Points(o.deliverables.ifEmpty { listOf(o.packageName.ifEmpty { o.title }) }, Modifier.padding(top = 12.dp))
        val b = d.brief
        if (b != null && !b.isEmpty) {
            Hairline(Modifier.padding(vertical = 18.dp))
            CardHead("บรีฟ")
            b.body?.takeIf { it.isNotBlank() }?.let { SelectionContainer(Modifier.padding(top = 10.dp)) { Text(it) } }
            BriefFacts(b.written, Modifier.padding(top = 14.dp), evergreen = b.evergreen == true, threeHooks = b.threeHooks == true)
        }
    }
}

@Composable
private fun AgreementCard(o: Order) {
    EdityCard {
        CardHead("ข้อตกลงของงานนี้")
        Fill(Modifier.padding(vertical = 12.dp)) { SelectionContainer { Text(o.termsText.orEmpty(), style = Type.Sm) } }
        Signed("แบรนด์ (${o.buyerName})", o.buyerAgreedAt)
        Signed("ครีเอเตอร์ (${o.creatorName})", o.creatorAgreedAt)
    }
}

@Composable
private fun Signed(who: String, at: String?) {
    val done = !at.isNullOrEmpty()
    Row(Modifier.padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Tick(Modifier.padding(top = 1.dp), done)
        Text(buildAnnotatedString {
            append("$who ")
            withStyle(SpanStyle(color = Palette.Ink2)) { append(if (done) "ตกลงเมื่อ ${thDate(at, withTime = true)}" else "ยังไม่ได้กดตกลง") }
        }, style = Type.Sm)
    }
}

@Composable
private fun PathCard(o: Order) {
    EdityCard {
        CardHead("ดีลนี้", sub = "สร้างเมื่อ ${thDate(o.createdAt)}")
        if (o.stage != null) OrderPath(o, Modifier.padding(top = 14.dp, bottom = 8.dp))
        Folded("ประวัติ") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                o.events.asReversed().forEach { e ->
                    Column {
                        Text(buildAnnotatedString {
                            append(Labels.orderStatus[e.status].orEmpty())
                            withStyle(SpanStyle(color = Palette.Ink2)) { append(" โดย${when (e.by) { "buyer" -> "แบรนด์"; "creator" -> "ครีเอเตอร์"; else -> "ระบบ" }} ${e.note.orEmpty()}") }
                        }, style = Type.Sm.medium)
                        NumberText(thDate(e.at, withTime = true), style = Type.Sm, color = Palette.Ink2)
                    }
                }
            }
        }
    }
}

@Composable
private fun ContactCard(d: OrderView) {
    EdityCard {
        CardHead("ช่องทางติดต่อ")
        if (d.order.closed) return@EdityCard Text("แชตของออเดอร์นี้ปิดอยู่ จึงไม่แสดงช่องทางติดต่อ", Modifier.padding(top = 6.dp), style = Type.Sm, color = Palette.Ink2)
        val c = d.contact
        if (c == null) return@EdityCard Text("เปิดให้หลังชำระเงิน ก่อนหน้านั้นคุยในแชตของออเดอร์", Modifier.padding(top = 6.dp), style = Type.Sm, color = Palette.Ink2)
        if (d.isBuyer) {
            Way("LINE", c.line)
            Way("โทร", c.phone, "โทรออก") { "tel:${it.filter { x -> x.isDigit() || x == '+' }}" }
            Way("อีเมล", c.email, "เขียนอีเมล") { "mailto:$it" }
        }
        Text("คุยกันนอกหน้านี้ได้ แต่ส่งงานและขอแก้ที่นี่ Safe Pay จะได้คุ้มครองทั้งสองฝ่าย", Modifier.padding(top = 6.dp), style = Type.Sm, color = Palette.Ink2)
    }
}

/** one way to reach the creator: opens where it can, and copies */
@Composable
private fun Way(name: String, value: String?, opens: String? = null, link: ((String) -> String)? = null) {
    if (value.isNullOrEmpty()) return
    val context = LocalContext.current
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            SelectionContainer { Text(value, style = Type.Base.medium) }
            Text(name, style = Type.Sm, color = Palette.Ink2)
        }
        RoundIconButton("คัดลอก$name", { context.copyText(value, "คัดลอกแล้ว") }, glyph = Glyph.Copy)
        if (opens != null && link != null) RoundIconButton(opens, { if (!context.openLink(link(value))) Toasts.show("เปิดลิงก์นี้ไม่ได้") }, glyph = Glyph.External)
    }
}
