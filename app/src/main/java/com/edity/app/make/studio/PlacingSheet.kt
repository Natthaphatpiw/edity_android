package com.edity.app.make.studio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.edity.app.design.BottomSheet
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.ChipFlow
import com.edity.app.design.Corner
import com.edity.app.design.Hairline
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.Text
import com.edity.app.design.TextArea
import com.edity.app.design.Type
import com.edity.app.design.kept
import com.edity.app.design.medium
import com.edity.app.make.cut.CutDesk
import com.edity.app.make.cut.CutOrder

/** the files whose place is asked for: new ones all at once, or one from its row */
internal class Placing(val ids: List<String>, val editing: Boolean)

private val PhotoHints = listOf(
    "ขึ้นใหญ่กลางจอแล้วย่อเกาะมุมค้างไว้ตอนพูดถึงสินค้านี้" to "รูปสินค้าใหญ่แล้วย่อเกาะมุม",
    "วางป๊อปกลางจอชั่วครู่" to "ป๊อปกลางจอ",
    "วางกรอบมุมจอไม่บังหน้า" to "กรอบมุมจอ (PiP)",
    "ขึ้นเต็มจอชั่วครู่ให้เห็นชัด" to "ขึ้นเต็มจอชั่วครู่",
)
private val ClipHints = listOf(
    "วางซ้อนเป็นกรอบเล็กในเฟรมเดียวกัน" to "ซ้อนในเฟรมเดียวกัน (PiP)",
    "สลับขึ้นเต็มจอระหว่างเสียงพูดหลักเดินต่อ" to "สลับขึ้นเต็มจอ (B-roll)",
    "แบ่งครึ่งจอบน-ล่าง" to "แบ่งครึ่งจอบน-ล่าง",
)

/** Where each file should go. Left empty, Edity chooses */
@Composable
internal fun PlacingSheet(of: Placing?, onClose: () -> Unit) {
    val now = kept(of)
    val files = (CutDesk.order.pictures + CutDesk.order.extras).filter { it.id in now?.ids.orEmpty() }
    val words = remember(now) { mutableStateMapOf<String, String>().apply { files.forEach { put(it.id, it.userPrompt.orEmpty()) } } }
    val video = files.firstOrNull()?.kind == "video"
    val editing = now?.editing == true
    val title = when {
        editing -> if (video) "คำสั่งการวางคลิปรอง" else "คำสั่งการวางรูปภาพ"
        files.size > 1 -> if (video) "บอกตำแหน่งวางคลิปรอง ${files.size} คลิป" else "บอกตำแหน่งวางรูปภาพ ${files.size} รูป"
        else -> if (video) "บอกตำแหน่งวางคลิปรองนี้" else "บอกตำแหน่งวางรูปนี้"
    }
    BottomSheet(
        of != null, onClose, title,
        help = "ระบุช่วงเวลาหรือวิธีวางที่อยากได้ ไม่ใส่ก็ได้ กดเสร็จสิ้นหรือข้ามเพื่อให้ AI เลือกช่วงที่เข้ากับคำพูดให้เอง",
        bottom = {
            PillButton(if (editing) "บันทึกคำสั่ง" else "เสร็จสิ้น", { CutDesk.place(words.toMap()); onClose() }, Modifier.fillMaxWidth(), size = ButtonSize.Large)
            PillButton(if (editing) "ยกเลิก" else "ข้าม ให้ AI เลือกช่วงเอง", onClose, Modifier.fillMaxWidth(), kind = ButtonKind.Line, size = ButtonSize.Large)
        },
    ) {
        files.forEachIndexed { i, f ->
            if (i > 0) Hairline(Modifier.padding(vertical = 16.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    FileFace(f, Modifier.size(56.dp), shape = Corner.tile)
                    Column(Modifier.weight(1f)) {
                        Text(f.name, style = Type.Base.medium, maxLines = 1)
                        Text(if (video) "คลิปฟุตเทจรอง (B-roll / ซ้อนจอ)" else "รูปภาพประกอบคลิป", style = Type.Sm, color = Palette.Ink2)
                    }
                }
                val now = words[f.id].orEmpty()
                TextArea(
                    now, { words[f.id] = it }, label = "คำสั่งเพิ่มเติม ไม่บังคับ",
                    placeholder = if (video) "เช่น แปะเป็นจอเล็กมุมขวาตอนพูดถึงเนื้อครีม หรือ สลับเต็มจอตอนพูดถึงการอาบน้ำ" else "เช่น เอารูปผู้ชายสะอาดนี้ใส่ตอนคลิปพูดถึงผู้ชายสะอาด",
                    minLines = 2, maxLines = 5, maxLength = CutOrder.NOTE,
                )
                ChipFlow(if (video) ClipHints else PhotoHints, { false }, { hint -> if (hint !in now) words[f.id] = listOf(now.trim(), hint).filter { it.isNotEmpty() }.joinToString(" ").take(CutOrder.NOTE) })
            }
        }
    }
}
