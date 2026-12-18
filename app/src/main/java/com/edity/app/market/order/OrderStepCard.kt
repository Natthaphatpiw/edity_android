package com.edity.app.market.order

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.edity.app.core.generated.Order
import com.edity.app.core.upload.text
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.CheckRow
import com.edity.app.design.CopyButton
import com.edity.app.design.Corner
import com.edity.app.design.Glyph
import com.edity.app.design.Heading
import com.edity.app.design.HoldButton
import com.edity.app.design.Notice
import com.edity.app.design.NoticeTone
import com.edity.app.design.NumberText
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.SkyCard
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.market.Folded
import com.edity.app.market.WrittenBrief
import com.edity.app.market.brief
import com.edity.app.nav.LocalNav
import com.edity.app.safety.RemovedNote
import kotlinx.coroutines.delay

/**
 * What to do next in words, with what belongs to it: the agreement to read, a parcel number, the checklist of a draft,
 * what there is to take home. Its main button stands at the foot of the screen.
 */
@Composable
internal fun OrderStepCard(desk: OrderDesk, d: OrderView, modifier: Modifier = Modifier) {
    val nav = LocalNav.current
    val context = LocalContext.current
    val o = d.order
    // the 72 hours run while one reads
    val step = everyHalfMinute { stepOf(d, desk.checking, desk.skipsParcel) }
    SkyCard(modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Heading(step.title)
                step.text?.takeIf { it.isNotEmpty() }?.let { Text(it, color = Palette.N700) }
            }
            step.quote?.takeIf { it.isNotEmpty() }?.let { Slip { SelectionContainer { Text(it) } } }
            step.removed?.let { RemovedNote(it) }
            step.terms?.takeIf { it.isNotEmpty() }?.let { Slip { SelectionContainer { Text(it, style = Type.Sm) } } }
            step.warning?.let { Notice(it, tone = NoticeTone.Warn) }
            if (o.status in listOf("in_progress", "revision_requested") && d.canCreator && !o.trackingNo.isNullOrEmpty() && o.productReceivedAt.isNullOrEmpty()) Slip { ParcelNumber(o) }
            if (o.status == "draft_submitted" && d.isBuyer) DraftChecklist(d)
            if (o.status == "completed" && d.isBuyer) OrderResults(desk, d)
            if (step.links.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                step.links.forEach { b ->
                    if (b.act == OrderAct.Open(OrderSheet.Cancel)) HoldButton("กดค้างเพื่อ${b.title}", b.title, { desk.run(b.act, nav, context) }, glyph = Glyph.Close, busy = desk.press.busy && desk.sheet == null) { desk.cancel() }
                    else PillButton(b.title, { desk.run(b.act, nav, context) }, kind = ButtonKind.Line)
                }
            }
            if (step.links.any { it.act == OrderAct.Open(OrderSheet.Cancel) }) Text("ยกเลิกแล้วเปิดกลับมาไม่ได้ ถ้าเปลี่ยนใจต้องสร้างออเดอร์ใหม่", style = Type.Sm, color = Palette.N700)
            // with a button at the foot of the screen this stands above it
            if (step.main == null && desk.sheet == null) desk.press.error?.let { Notice(it.message, tone = NoticeTone.Bad) }
            desk.stale?.let { Notice("หน้านี้อาจไม่ใช่ข้อมูลล่าสุด $it", tone = NoticeTone.Bad) }
        }
    }
}

/** Recomputes [read] every half minute to show the time left. */
@Composable
private fun <T> everyHalfMinute(read: () -> T): T {
    val turn by produceState(0) {
        while (true) {
            delay(30_000)
            value = value + 1
        }
    }
    return turn.let { read() }
}

/** a white plate in the sky card, for words that are not Edity's own */
@Composable
internal fun Slip(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) =
    Column(modifier.fillMaxWidth().background(Palette.Card, Corner.inner).padding(14.dp), content = content)

@Composable
internal fun ParcelNumber(o: Order, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            o.carrier?.takeIf { it.isNotEmpty() }?.let { Text(it, style = Type.Sm, color = Palette.Ink2) }
            SelectionContainer { NumberText(o.trackingNo.orEmpty()) }
        }
        CopyButton("คัดลอก", { o.trackingNo.orEmpty() }, size = ButtonSize.Small, label = "คัดลอกเลขพัสดุ")
    }
}

/** five things worth looking at while the draft plays; a memory aid, nothing is kept */
@Composable
private fun DraftChecklist(d: OrderView) {
    val o = d.order
    val b = d.brief?.written ?: WrittenBrief(null)
    val checks = listOf(
        "ชื่อสินค้า ราคา และข้อมูลถูกต้อง",
        if (b.sellingPoints.isEmpty()) "พูดถึงจุดขายที่อยากให้พูดครบ" else "พูดครบ: ${b.sellingPoints.joinToString(", ")}",
        if (b.bannedClaims.isEmpty()) "ไม่มีคำอ้างเกินจริง" else "ไม่มีคำที่ห้าม: ${b.bannedClaims.joinToString(", ")}",
        if (b.mustShow.isEmpty()) "เห็นสินค้าชัด ภาพและเสียงฟังรู้เรื่อง" else "เห็นในคลิป: ${b.mustShow}",
        if (o.deliverables.isEmpty()) "จำนวนคลิปครบตามที่ตกลง" else "ครบตามที่ตกลง: ${o.deliverables.joinToString(", ")}",
    )
    var done by rememberSaveable { mutableStateOf(listOf<Int>()) }
    Folded("เช็ก 5 ข้อนี้ระหว่างดู", sub = "ช่วยจำ ไม่บังคับ") {
        checks.forEachIndexed { i, text -> CheckRow(text, i in done, { done = if (it) done + i else done - i }) }
    }
}
