package com.edity.app.market.order

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.error
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.thDate
import com.edity.app.core.state.action
import com.edity.app.core.upload.text
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.CopyButton
import com.edity.app.design.Hairline
import com.edity.app.design.Notice
import com.edity.app.design.NoticeTone
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.design.semibold
import com.edity.app.market.adRights
import com.edity.app.market.paperOf
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MarketRoute
import com.edity.app.safety.tip
import com.edity.app.shared.Facts
import com.edity.app.shared.share

/** what the buyer takes home once it is over */
@Composable
internal fun OrderResults(desk: OrderDesk, d: OrderView) {
    val nav = LocalNav.current
    val context = LocalContext.current
    val o = d.order
    val print = action("order paper")
    Slip {
        o.post?.let { Take("โพสต์จริง", "แชร์ลิงก์หรือฝังในหน้าร้านได้", "เปิดโพสต์") { desk.show(it, nav, context) }; Hairline() }
        o.reviewToken?.takeIf { it.isNotEmpty() }?.let { token ->
            Take("ไฟล์คลิปฉบับจริง", if ((o.sparkAdsDays ?: 0.0) > 0 && !o.needsSpark) "ไม่มีลายน้ำ ${adRights(o.sparkAdsDays)}" else "ไม่มีลายน้ำ ดาวน์โหลดได้ในห้องตรวจ", "เปิดห้องตรวจ") { nav.open(MarketRoute.ReviewRoom(token)) }
            Hairline()
        }
        if (o.needsSpark) {
            Take("ยิงแอดจากโพสต์ของครีเอเตอร์", if (o.missesSpark) "ครีเอเตอร์ยังไม่ได้ส่งรหัส" + o.tip(" ทักขอในแชตได้") else "${adRights(o.sparkAdsDays)} วางรหัสนี้ใน TikTok Ads Manager", copies = o.sparkCode.takeIf { !o.missesSpark })
            Hairline()
        }
        if (o.editableHandoff == true) {
            Take("แก้คลิปเองใน Edity", if (o.editableProject == null) "ครีเอเตอร์ยังไม่ได้แนบโปรเจกต์" + o.tip(" ทักขอในแชตได้") else "เปลี่ยนข้อความ ราคา หรือช่วงเปิดคลิปได้")
            o.editableProject?.let { OpenProject(it, Modifier.padding(bottom = 12.dp)) }
            Hairline()
        }
        Take("หลักฐานการชำระเงิน", if (o.taxInvoiceNo.isNullOrEmpty()) "ยอดและรายการของงานนี้เป็นไฟล์ PDF" else "ใบกำกับภาษีเลขที่ ${o.taxInvoiceNo}", "บันทึก PDF", print.busy) {
            print.run { context.share(paperOf(context, "edity-order-${o.shortId}.pdf") { OrderPaper(d) }, "application/pdf") }
        }
        print.error?.let { Notice(it.message, tone = NoticeTone.Bad) }
    }
}

/** one thing to take home, with its [button]; a code is there to be copied ([copies]) */
@Composable
private fun Take(title: String, text: String, button: String? = null, busy: Boolean = false, copies: String? = null, onClick: () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = Type.Row.medium)
            Text(text, style = Type.Sm, color = Palette.Ink2)
        }
        if (copies != null) CopyButton("คัดลอกรหัส", { copies }, size = ButtonSize.Small)
        if (button != null) PillButton(button, onClick, kind = ButtonKind.Line, size = ButtonSize.Small, busy = busy)
    }
}

/** The order on one page: what was agreed, what was paid and when each step was reached */
@Composable
private fun OrderPaper(d: OrderView) {
    val o = d.order
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("ออเดอร์ ${o.shortId}", style = Type.Sm, color = Palette.Ink2)
            Text(o.title, style = Type.Xl2)
            Facts("แบรนด์ ${o.buyerName}", "ครีเอเตอร์ ${o.creatorName}", o.packageName, "สร้างเมื่อ ${thDate(o.createdAt)}")
        }
        Hairline()
        MoneyLines(d)
        Hairline()
        OrderPath(o)
        if (o.hasTerms) {
            Hairline()
            Text("ข้อตกลงของงานนี้", style = Type.Base.semibold)
            Text(o.termsText.orEmpty(), style = Type.Sm)
        }
    }
}
