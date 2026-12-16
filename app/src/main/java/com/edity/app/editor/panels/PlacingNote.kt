package com.edity.app.editor.panels

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.edity.app.core.generated.MediaAsset
import com.edity.app.design.BottomSheet
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.ChipFlow
import com.edity.app.design.Corner
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.Text
import com.edity.app.design.TextArea
import com.edity.app.design.Type
import com.edity.app.design.kept
import com.edity.app.design.medium
import com.edity.app.editor.engine.isVideo

private val pictureHints = listOf("ขึ้นใหญ่กลางจอแล้วย่อเกาะมุมค้างไว้ตอนพูดถึงสินค้านี้" to "รูปสินค้าใหญ่แล้วย่อเกาะมุม", "วางป๊อปกลางจอชั่วครู่" to "ป๊อปกลางจอ", "วางกรอบมุมจอไม่บังหน้า" to "กรอบมุมจอ (PiP)", "ขึ้นเต็มจอชั่วครู่ให้เห็นชัด" to "ขึ้นเต็มจอชั่วครู่")
private val videoHints = listOf("วางซ้อนเป็นกรอบเล็กในเฟรมเดียวกัน" to "ซ้อนในเฟรมเดียวกัน (PiP)", "สลับขึ้นเต็มจอระหว่างเสียงพูดหลักเดินต่อ" to "สลับขึ้นเต็มจอ (B-roll)", "แบ่งครึ่งจอบน-ล่าง" to "แบ่งครึ่งจอบน-ล่าง")

/** Where a picture or a second clip should go, in the owner's words: Edity reads it at the next request */
@Composable
internal fun PlacingNote(of: MediaAsset?, onClose: () -> Unit, onSave: (id: String, words: String) -> Unit) {
    val a = kept(of)
    var words by rememberSaveable(a?.id) { mutableStateOf(a?.userPrompt.orEmpty()) }
    val video = a?.isVideo == true
    val again = a?.userPrompt != null
    BottomSheet(
        of != null, onClose,
        title = if (again) { if (video) "คำสั่งการวางคลิปรอง" else "คำสั่งการวางรูปภาพ" } else if (video) "บอกตำแหน่งวางคลิปรองนี้" else "บอกตำแหน่งวางรูปนี้",
        help = "ระบุช่วงเวลาหรือวิธีวางที่อยากได้ ไม่ใส่ก็ได้ กดเสร็จสิ้นหรือข้ามเพื่อให้ AI เลือกช่วงที่เข้ากับคำพูดให้เอง",
        bottom = {
            PillButton(if (again) "บันทึกคำสั่ง" else "เสร็จสิ้น", { if (a != null) onSave(a.id, words.trim()) }, Modifier.fillMaxWidth(), size = ButtonSize.Large)
            PillButton(if (again) "ยกเลิก" else "ข้าม ให้ AI เลือกช่วงเอง", onClose, Modifier.fillMaxWidth(), kind = ButtonKind.Line, size = ButtonSize.Large)
        },
    ) {
        if (a == null) return@BottomSheet
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                AssetFace(a, false, Modifier.size(56.dp).clip(Corner.tile))
                Column(Modifier.weight(1f)) {
                    Text(a.name, style = Type.Base.medium, maxLines = 1)
                    Text(if (video) "คลิปฟุตเทจรอง (B-roll / ซ้อนจอ)" else "รูปภาพประกอบคลิป", style = Type.Sm, color = Palette.Ink2)
                }
            }
            TextArea(words, { words = it }, label = "คำสั่งเพิ่มเติม ไม่บังคับ", placeholder = if (video) "เช่น แปะเป็นจอเล็กมุมขวาตอนพูดถึงเนื้อครีม หรือ สลับเต็มจอตอนพูดถึงการอาบน้ำ" else "เช่น เอารูปผู้ชายสะอาดนี้ใส่ตอนคลิปพูดถึงผู้ชายสะอาด", minLines = 2, maxLines = 5, maxLength = 300)
            ChipFlow(if (video) videoHints else pictureHints, { false }, { hint -> if (hint !in words) words = listOf(words.trim(), hint).filter { it.isNotEmpty() }.joinToString(" ").take(300) })
        }
    }
}
