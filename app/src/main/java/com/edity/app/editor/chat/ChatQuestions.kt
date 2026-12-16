package com.edity.app.editor.chat

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.edity.app.core.generated.ConfirmProduct
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.Corner
import com.edity.app.design.EdityTextField
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.Text
import com.edity.app.design.TextArea
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.design.semibold
import com.edity.app.editor.panels.PanelHint
import com.edity.app.make.cut.CutQuestions
import com.edity.app.make.cut.CutReply
import com.edity.app.make.cut.TypedAccents
import com.edity.app.make.cut.withoutPictographs
import com.edity.app.make.studio.QuestionAnswer

/** What Edity asks before it cuts, inside the conversation. Every question starts on the recommended answer, so a press on the button is enough */
@Composable
internal fun ChatQuestions(q: CutQuestions, onReply: (CutReply) -> Unit) = Column(Modifier.fillMaxWidth().border(1.5.dp, Palette.N200, Corner.inner).padding(14.dp), Arrangement.spacedBy(18.dp)) {
    if (q.summary.isNotEmpty()) PanelHint(q.summary)
    q.shown.forEachIndexed { i, one ->
        key(one.id) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("${i + 1}. ${withoutPictographs(one.question)}", style = Type.Base.semibold)
                if (one.hint.isNotBlank()) PanelHint(withoutPictographs(one.hint))
                if (one.inputType == "multi") Text("เลือกได้หลายข้อ", style = Type.Sm.medium, color = Palette.SkyDeep)
                QuestionAnswer(q, one)
            }
        }
    }
    if (q.products.isNotEmpty()) SeenNames(q)
    if (q.shown.isNotEmpty()) TextArea(q.note, { q.note = it }, label = "หมายเหตุเพิ่มเติม ไม่บังคับ", placeholder = "เช่น เน้นคำว่าราคาหลักร้อยให้ชัด หรือไม่ต้องใส่เพลงเลย", minLines = 1, maxLines = 4)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        PillButton("ยืนยันและเริ่มตัดต่อ", { onReply(q.reply()) }, Modifier.fillMaxWidth())
        PillButton("ข้าม ใช้ค่าแนะนำ", { onReply(q.skipped()) }, Modifier.fillMaxWidth(), kind = ButtonKind.Line)
    }
}

/** the names the AI read from the packaging go on screen, so they are put right first */
@Composable
private fun SeenNames(q: CutQuestions) = Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    Text("ชื่อสินค้าที่ AI อ่านได้", style = Type.Base.semibold)
    PanelHint("แก้ชื่อแบรนด์ ชื่อรุ่น หรือเบอร์สีให้ตรงกับของจริง ชื่อที่นี่คือชื่อที่จะขึ้นบนคลิป")
    q.products.forEach { p ->
        key(p.key) {
            fun set(new: ConfirmProduct) { q.products = q.products.map { if (it.key == p.key) new else it } }
            val brand = TypedAccents.fix(p.brand)
            val name = TypedAccents.fix(p.name)
            EdityTextField(p.brand, { set(p.copy(brand = it)) }, label = "แบรนด์", maxLength = 60)
            EdityTextField(p.name, { set(p.copy(name = it)) }, label = "ชื่อรุ่น เบอร์สี", maxLength = 100, ime = ImeAction.Done)
            if (brand.pairs.isNotEmpty() || name.pairs.isNotEmpty()) PillButton("เปลี่ยน ${TypedAccents.label(brand.pairs + name.pairs)}", { set(p.copy(brand = brand.text, name = name.text)) }, kind = ButtonKind.Line, size = ButtonSize.Small)
        }
    }
}
