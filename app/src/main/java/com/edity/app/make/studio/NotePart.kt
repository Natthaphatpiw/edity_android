package com.edity.app.make.studio

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.edity.app.design.Corner
import com.edity.app.design.LocalSide
import com.edity.app.design.Palette
import com.edity.app.design.Text
import com.edity.app.design.TextArea
import com.edity.app.design.Type
import com.edity.app.design.bleed
import com.edity.app.design.medium
import com.edity.app.design.press
import com.edity.app.make.cut.CutDesk
import com.edity.app.make.cut.CutOrder

/** what to tell Edity in one's own words, with sentences to borrow while it is empty */
@Composable
internal fun NotePart() {
    val order = CutDesk.order
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Titled(if (order.follows) "บอกเพิ่มได้" else "อยากได้คลิปแบบไหน", if (order.follows) "ไม่บังคับ" else "ไม่พิมพ์ก็ได้")
        TextArea(
            order.words, { CutDesk.change { copy(words = it) } },
            placeholder = if (order.follows) "เช่น ขอสั้นลงเหลือ 30 วิ" else "เช่น ตัดรีวิวน้ำหอมให้วัยรุ่น เน้นว่ากลิ่นติดทน ใส่ราคา 290 บาท ปิดท้ายชวนกดตะกร้า",
            minLines = if (order.follows) 1 else 3, maxLines = 9,
        )
        hint(order)?.let { Text(it, style = Type.Sm, color = Palette.Ink2) }
        if (!order.follows && order.words.isBlank()) {
            Text("ตัวอย่างที่กดใช้ได้เลย", Modifier.padding(top = 2.dp), style = Type.Sm.medium)
            Row(Modifier.bleed().horizontalScroll(rememberScrollState()).padding(horizontal = LocalSide.current).height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (e in CutOrder.examples) Box(Modifier.width(224.dp).fillMaxHeight().background(Palette.N100, Corner.field).press(Corner.field) { CutDesk.change { copy(words = e) } }.padding(14.dp)) { Text(e, style = Type.Sm, color = Palette.N700) }
            }
        }
    }
}

private fun hint(o: CutOrder) = when {
    !o.follows -> "ก่อนตัด Edity จะถามสั้น ๆ เช่น ระดับความกระชับ รูปแบบซับ เสียงเอฟเฟกต์ และตำแหน่งไฟล์แนบ กดเลือกหรือพิมพ์เองได้เลย"
    o.pictures.isNotEmpty() || o.extras.isNotEmpty() -> "Edity จะวิเคราะห์ไฟล์ที่แนบมา แล้วถามก่อนตัดว่าจะให้วางแบบไหนและช่วงไหนของคลิป"
    o.words.isNotBlank() -> "มีคำสั่งเพิ่ม Edity จะถามกลับ 2–3 ข้อก่อนตัด เพื่อให้ตรงกับที่คุณต้องการ"
    else -> null
}

/** a part's name, and in grey that it may be left out */
@Composable
internal fun Titled(title: String, aside: String) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), itemVerticalAlignment = Alignment.CenterVertically) {
        Text(title, style = Type.Base.medium)
        Text(aside, style = Type.Sm, color = Palette.Ink2)
    }
}
