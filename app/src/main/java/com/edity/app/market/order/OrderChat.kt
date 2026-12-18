package com.edity.app.market.order

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.baht
import com.edity.app.core.format.thDate
import com.edity.app.core.format.whole
import com.edity.app.core.generated.Labels
import com.edity.app.core.generated.OrderDelivery
import com.edity.app.core.generated.OrderEvent
import com.edity.app.core.generated.OrderMessage
import com.edity.app.core.upload.text
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.Duo
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityCard
import com.edity.app.design.Notice
import com.edity.app.design.NumberText
import com.edity.app.design.PairRow
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.design.moreRows
import com.edity.app.design.raised
import com.edity.app.nav.LocalNav
import com.edity.app.safety.ClosedChat
import com.edity.app.safety.ReportFlag
import com.edity.app.safety.Reportable
import com.edity.app.safety.closed
import com.edity.app.safety.removed
import com.edity.app.safety.them
import com.edity.app.shared.Facts

/** one line of the conversation */
private sealed interface Line {
    val at: String
    class Said(val message: OrderMessage) : Line { override val at get() = message.at }
    class Done(val event: OrderEvent) : Line { override val at get() = event.at }
}

/** What was said and what was done, in the order it happened, with the next step as its last word */
@Composable
internal fun OrderChat(desk: OrderDesk, d: OrderView, pad: PaddingValues, state: LazyListState) {
    val o = d.order
    val nav = LocalNav.current
    val context = LocalContext.current
    val me = if (d.party == "creator" || desk.asCreator && d.actingAsDemoCreator) "creator" else "buyer"
    // what happened at the same moment keeps its order: the step first, then what was said about it
    // while older messages are still to come, so are the steps that happened among them
    val from = if (desk.older.next != null) o.messages.firstOrNull()?.at.orEmpty() else ""
    val lines = remember(o.events, o.messages, from) { (o.events.filter { it.at >= from }.map { Line.Done(it) } + o.messages.map { Line.Said(it) }).sortedBy { it.at }.asReversed() }
    // written from its end, so it opens there and stays there while the keyboard comes and goes
    LazyColumn(Modifier.fillMaxSize(), state, pad, reverseLayout = true, verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.Top)) {
        item(key = "step") { OrderStepCard(desk, d, Modifier.padding(top = 4.dp)) }
        if (o.closed) item(key = "closed") { ClosedChat(d) }
        else if (from.isEmpty() && o.messages.all { it.from == "system" }) item(key = "quiet") { Aside("ยังไม่มีข้อความ ทักไปคุยรายละเอียดได้เลย") }
        items(lines.size, key = { i -> when (val l = lines[i]) { is Line.Said -> l.message.id; is Line.Done -> "${l.at} ${l.event.status} $i" } }) { i ->
            when (val l = lines[i]) {
                is Line.Done -> EventCard(l.event, o.deliveries.firstOrNull { it.at == l.at }) { desk.show(it, nav, context) }
                is Line.Said ->
                    if (l.message.from == "system") Aside(l.message.text.replace(" · ", ", "))
                    else Bubble(l.message, mine = l.message.from == me, name = if (l.message.from == "buyer") o.buyerName else o.creatorName) {
                        // only on what the other side wrote
                        if (l.message.from != d.party && !d.actingAsDemoCreator && !l.message.removed) ReportFlag(Reportable("message", l.message.id, l.message.text, o.id), "รายงานข้อความนี้", Modifier.asTallAsWords(), d.them)
                    }
            }
        }
        if (from.isNotEmpty()) return@LazyColumn moreRows(desk.older)
        if (d.actingAsDemoCreator) item(key = "demo") { Notice("ครีเอเตอร์คนนี้เป็นโปรไฟล์ตัวอย่าง คุณกดแทนครีเอเตอร์ได้เพื่อลองดูทั้งเส้นทางของงาน ไม่มีการเก็บเงินจริง") }
        item(key = "deal") { DealSummary(d) }
    }
}

@Composable
private fun Aside(text: String) = Text(text, Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 4.dp), style = Type.Sm, color = Palette.Ink2, align = TextAlign.Center)

/** The deal in three lines, as the first thing in the conversation */
@Composable
private fun DealSummary(d: OrderView) {
    val o = d.order
    Box(Modifier.fillMaxWidth(), contentAlignment = if (d.isBuyer) Alignment.CenterEnd else Alignment.CenterStart) {
        EdityCard(Modifier.widthIn(max = BubbleWidth)) {
            Text(if (d.isBuyer) "ยอดที่คุณจ่าย" else "ยอดที่คุณจะได้รับ", style = Type.Sm, color = Palette.Ink2)
            NumberText(baht(if (d.isBuyer) d.payable else d.creatorNet), Modifier.padding(bottom = 6.dp), style = Type.Xl3)
            if (o.packageName.isNotEmpty()) PairRow("แพ็กเกจ", o.packageName)
            if (o.dueAt.isNullOrEmpty()) PairRow("ส่งร่างใน", "${o.days.whole} วัน") else PairRow("ส่งร่าง", thDate(o.dueAt))
            PairRow("ขอแก้ได้", "${o.revisionsAllowed.whole} ครั้ง")
        }
    }
}

private val BubbleWidth = 300.dp

/** a full touch target that takes no more height than the line beside it */
private fun Modifier.asTallAsWords() = layout { m, c ->
    val p = m.measure(c)
    val h = 20.dp.roundToPx()
    layout(p.width, h) { p.place(0, (h - p.height) / 2) }
}

@Composable
private fun Bubble(m: OrderMessage, mine: Boolean, name: String, flag: @Composable () -> Unit) {
    val round = 20.dp
    val near = 6.dp
    Column(
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(4.dp), horizontalAlignment = if (mine) Alignment.End else Alignment.Start,
    ) {
        val shape = RoundedCornerShape(if (mine) round else near, if (mine) near else round, round, round)
        Box(Modifier.widthIn(max = BubbleWidth).then(if (m.removed) Modifier.background(Palette.N200, shape) else if (mine) Modifier.background(Palette.Ink, shape) else Modifier.raised(shape)).padding(horizontal = 16.dp, vertical = 11.dp)) {
            SelectionContainer { Text(m.text, color = if (m.removed) Palette.Ink2 else if (mine) Palette.Card else Palette.Ink) }
        }
        if (m.removed) Text(Labels.removedNotes["message"].orEmpty(), Modifier.widthIn(max = BubbleWidth).padding(horizontal = 4.dp), style = Type.Xs, color = Palette.Bad, align = if (mine) TextAlign.End else TextAlign.Start)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Facts(name, thDate(m.at, withTime = true), modifier = Modifier.padding(horizontal = 4.dp), style = Type.Xs)
            flag()
        }
    }
}

private val OrderEvent.icon
    get() = when (status) {
        "in_progress" -> DuoIcon.Shield
        "draft_submitted" -> DuoIcon.Video
        "revision_requested" -> DuoIcon.Pen
        "draft_approved" -> DuoIcon.ChatCheck
        "posted" -> DuoIcon.Send
        "completed", "refunded" -> DuoIcon.Wallet
        "disputed" -> DuoIcon.Megaphone
        else -> DuoIcon.Receipt
    }

/** One thing that happened to the order, told inside the conversation. A draft or a post opens from here */
@Composable
private fun EventCard(e: OrderEvent, sent: OrderDelivery?, onShow: (OrderDelivery) -> Unit) {
    EdityCard(padding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Duo(e.icon)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, itemVerticalAlignment = Alignment.CenterVertically) {
                    Text(Labels.orderStatus[e.status].orEmpty(), style = Type.Row.medium)
                    NumberText(thDate(e.at, withTime = true), style = Type.Xs, color = Palette.Ink2)
                }
                e.note?.takeIf { it.isNotEmpty() }?.let { Text(it, style = Type.Sm, color = Palette.Ink2) }
                if (sent != null) PillButton(
                    if (sent.reviewToken != null) "เปิดห้องตรวจ" else if (sent.kind == "draft") "เปิดดูร่าง" else "เปิดโพสต์",
                    { onShow(sent) }, Modifier.padding(top = 6.dp), kind = ButtonKind.Line, size = ButtonSize.Small,
                )
            }
        }
    }
}
