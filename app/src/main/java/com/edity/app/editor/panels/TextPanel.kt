package com.edity.app.editor.panels

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.edity.app.design.ButtonKind
import com.edity.app.design.Glyph
import com.edity.app.design.PillButton
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.semibold
import com.edity.app.editor.EditorCatalog
import com.edity.app.editor.engine.isCaption
import com.edity.app.editor.room.EditorModel
import com.edity.app.editor.room.EditorPanel
import com.edity.app.editor.room.addText
import com.edity.app.editor.room.captionLook

private val textGroups = listOf("เฮดไลน์ / ฮุก" to setOf("title"), "ป้ายราคา ชวนกด ป้ายเล็ก" to setOf("price", "cta", "label"))

@Composable
internal fun TextPanel(model: EditorModel) = ToolPanel("ข้อความ", model) {
    PanelHint("กดเพื่อเพิ่มที่หัวอ่าน แล้วแก้ข้อความในแผงปรับแต่ง")
    textGroups.forEach { (title, roles) ->
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = Type.Sm.semibold)
            TextLooks(model, EditorCatalog.texts.filter { it.role in roles }) { model.addText(it) }
        }
    }
}

@Composable
internal fun CaptionPanel(model: EditorModel) = ToolPanel("ซับ", model) {
    val n = model.project.clips.count { it.isCaption }
    PanelHint("ซับไทยตัดบรรทัดตามคำ ไม่ตัดกลางคำ เน้นคำสำคัญเป็นสีได้")
    PillButton("ให้น้อง Edity ถอดเสียงทำซับ", { model.panel = EditorPanel.Chat }, Modifier.fillMaxWidth(), kind = ButtonKind.Sky)
    PanelHint("พิมพ์บอกน้อง Edity ได้เลย เช่น “ทำซับให้หน่อย ขาวขอบดำ เน้นคำว่า ติดทน”")
    PillButton("เพิ่มซับเอง 1 บรรทัด", { model.addText(EditorCatalog.text("caption-kol-clean")) }, Modifier.fillMaxWidth(), kind = ButtonKind.Line, glyph = Glyph.Plus)
    Text(if (n > 0) "สไตล์ซับ (ใช้กับซับทั้งหมด $n บรรทัด)" else "สไตล์ซับ", Modifier.padding(top = 6.dp), style = Type.Sm.semibold)
    TextLooks(model, EditorCatalog.texts.filter { it.role == "caption" }, lit = true) { if (n > 0) model.captionLook(it) else model.addText(it) }
}
