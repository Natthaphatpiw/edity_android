package com.edity.app.market.order

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.thDate
import com.edity.app.core.format.whole
import com.edity.app.design.ButtonKind
import com.edity.app.design.CardHead
import com.edity.app.design.EdityCard
import com.edity.app.design.Fill
import com.edity.app.design.Glyph
import com.edity.app.design.NumberText
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.Tag
import com.edity.app.design.TagTone
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.market.Folded
import com.edity.app.market.NumberedLines
import com.edity.app.market.adRights
import com.edity.app.safety.tip
import com.edity.app.shared.copyText

// What travels with an order besides the clip: a parcel, an ad code, the project file. Each card is there only when the deal has it.

private val OrderView.working get() = order.status == "in_progress" || order.status == "revision_requested"

internal fun showsParcel(d: OrderView) = d.order.sendsProduct == true || !d.order.trackingNo.isNullOrEmpty() || d.isBuyer && d.working

@Composable
internal fun ParcelCard(desk: OrderDesk, d: OrderView) {
    val o = d.order
    val tracked = !o.trackingNo.isNullOrEmpty()
    val received = !o.productReceivedAt.isNullOrEmpty()
    EdityCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            CardHead("สินค้าที่ส่งให้ครีเอเตอร์")
            if (tracked) Fill { ParcelNumber(o) }
            else Text(if (o.sendsProduct == true) "แบรนด์ยังไม่ได้ใส่เลขพัสดุ" else "งานนี้ไม่ได้ตกลงว่าจะส่งสินค้า ถ้าส่งไปด้วย ใส่เลขพัสดุไว้ให้ครีเอเตอร์ตามของได้", color = Palette.Ink2)
            if (tracked || o.sendsProduct == true)
                Text(if (received) "ครีเอเตอร์ได้รับของแล้วเมื่อ ${thDate(o.productReceivedAt, withTime = true)}" else "กำหนดส่งร่าง ${o.days.whole} วัน เริ่มนับตอนครีเอเตอร์กดว่าได้รับของ", style = Type.Sm, color = Palette.Ink2)
            if (d.isBuyer && d.working && !received) PillButton(if (tracked) "แก้เลขพัสดุ" else "ใส่เลขพัสดุ", { desk.open(OrderSheet.Tracking) }, kind = ButtonKind.Line)
        }
    }
}

@Composable
internal fun SparkCard(desk: OrderDesk, d: OrderView) {
    val o = d.order
    val context = LocalContext.current
    val posted = o.status in listOf("draft_approved", "posted", "completed")
    val code = o.sparkCode
    EdityCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            CardHead("รหัสยิงแอดใน TikTok (Spark Ads)", sub = adRights(o.sparkAdsDays))
            if (!code.isNullOrEmpty()) {
                Fill { SelectionContainer { NumberText(code, style = Type.Sm) } }
                PillButton("คัดลอกรหัส", { context.copyText(code, "คัดลอกรหัสแล้ว") }, kind = ButtonKind.Line, glyph = Glyph.Copy)
                if (d.isBuyer) Folded("วิธีนำรหัสไปยิงแอด") {
                    NumberedLines(listOf("เปิด TikTok Ads Manager แล้วไปที่ Tools แล้วเลือก Creative library", "เปิดแท็บ Spark Ads posts แล้วกด Apply for authorization", "วางรหัสนี้ กดค้นหา แล้วยืนยันว่าเป็นคลิปที่ถูกต้อง", "ตอนสร้างโฆษณา เปิด Spark Ads แล้วเลือกคลิปนี้"), style = Type.Base)
                    Text("ชื่อเมนูอาจต่างไปเล็กน้อยตามรุ่นของ TikTok", Modifier.padding(top = 10.dp), style = Type.Sm, color = Palette.Ink2)
                }
            } else if (!posted) Text(if (d.canCreator && !d.isBuyer) "ส่งรหัสได้หลังแบรนด์อนุมัติร่างและคุณลงโพสต์แล้ว" else "ครีเอเตอร์จะส่งรหัสให้หลังลงโพสต์จริง แล้วคุณยิงแอดจากโพสต์ของครีเอเตอร์ได้เลย", color = Palette.Ink2)
            else if (!d.canCreator) Text("รอครีเอเตอร์ส่งรหัส" + o.tip(" ถ้าจำเป็นต้องใช้ด่วน ทักในแชตของออเดอร์นี้ได้"), color = Palette.Ink2)
            if (d.canCreator && posted) PillButton(if (o.missesSpark) "ใส่รหัสโฆษณา" else "ส่งรหัสใหม่", { desk.open(OrderSheet.Spark) }, kind = ButtonKind.Line)
        }
    }
}

@Composable
internal fun ProjectFileCard(desk: OrderDesk, d: OrderView) {
    val o = d.order
    val attached = o.hasProject == true
    EdityCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            CardHead("ไฟล์โปรเจกต์ Edity") { if (attached) Tag("แนบแล้ว", tone = TagTone.Good) }
            Text(
                if (d.canCreator && !d.isBuyer) "แบรนด์จ่ายเพิ่มเพื่อรับโปรเจกต์ไปแก้ข้อความ ราคา หรือช่วงเปิดคลิปเองได้ ฟุตเทจที่ใช้ในโปรเจกต์จะถูกส่งไปด้วย และแบรนด์เปิดได้หลังอนุมัติร่าง"
                else "เปิดใน Edity แล้วแก้ข้อความ ราคา หรือช่วงเปิดคลิปเองได้ โดยไม่ต้องถ่ายใหม่",
                style = Type.Sm, color = Palette.Ink2,
            )
            if (d.isBuyer) {
                val project = o.editableProject
                if (project != null) OpenProject(project) else Text(if (attached) "ครีเอเตอร์แนบมาแล้ว เปิดได้หลังคุณอนุมัติร่าง" else "ครีเอเตอร์ยังไม่ได้แนบ", style = Type.Sm, color = Palette.Ink2)
            }
            if (d.canCreator && o.status !in listOf("awaiting_payment", "cancelled", "refunded", "disputed"))
                PillButton(if (attached) "แนบโปรเจกต์ใหม่แทน" else "แนบโปรเจกต์", { desk.open(OrderSheet.Handoff) }, kind = ButtonKind.Line)
        }
    }
}
