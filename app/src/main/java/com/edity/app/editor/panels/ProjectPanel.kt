package com.edity.app.editor.panels

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.edity.app.design.ButtonSize
import com.edity.app.design.EdityTextField
import com.edity.app.design.Glyph
import com.edity.app.design.PairRow
import com.edity.app.design.PillButton
import com.edity.app.design.ButtonKind
import com.edity.app.design.RoundIconButton
import com.edity.app.core.state.action
import com.edity.app.editor.cloud.GuestNote
import com.edity.app.editor.cloud.KeepingPart
import com.edity.app.editor.cloud.ProjectSync
import com.edity.app.editor.cloud.items
import com.edity.app.editor.engine.TimeScale
import com.edity.app.editor.engine.TimelineOps
import com.edity.app.editor.engine.frameOf
import com.edity.app.editor.room.EditorModel
import com.edity.app.editor.room.NameDialog
import com.edity.app.editor.room.addMarker

/** The whole project: what it is, its shape and ground, and the marks on the timeline */
@Composable
internal fun ProjectPanel(model: EditorModel) = ToolPanel("รายละเอียดโปรเจกต์", model) {
    val p = model.project
    var naming by rememberSaveable { mutableStateOf(false) }
    model.shelf.items().find { it.id == p.id }?.let { c ->
        val work = action("keep files")
        PanelPart("การเก็บงาน") {
            KeepingPart(model.shelf, c, work)
            if (model.shelf.sync.state == ProjectSync.State.Off) GuestNote()
        }
    }
    PanelPart("ภาพรวม", action = "เปลี่ยนชื่อ", onAction = { naming = true }) {
        val (w, h) = frameOf(p.aspectRatio)
        PairRow("ชื่อ", p.name)
        PairRow("ความยาว", TimeScale.clock(model.length, 1))
        PairRow("ขนาดภาพ", "$w × $h พิกเซล")
        PairRow("ชิ้นบนไทม์ไลน์", "${p.clips.size} ชิ้น ใน ${p.tracks.size} แทร็ก")
    }
    PanelPart("สัดส่วนภาพ") { ShapePick(model) }
    PanelPart("พื้นหลัง") { BackdropPick(model) }
    PanelPart("หมุดบนไทม์ไลน์") {
        val marks = p.markers.orEmpty()
        if (marks.isEmpty()) PanelHint("ยังไม่มีหมุด ปักไว้ตรงจุดที่จะกลับมาแก้ เช่น จังหวะเพลงหรือคำที่ต้องใส่ข้อความ แล้วคลิปจะดูดเข้าหาหมุดตอนลาก")
        PillButton("ปักที่หัวอ่าน", { model.addMarker() }, kind = ButtonKind.Line, size = ButtonSize.Medium, glyph = Glyph.Plus)
        marks.forEach { m ->
            androidx.compose.runtime.key(m.id) {
                var name by remember { mutableStateOf(m.label.orEmpty()) }
                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
                    PillButton(TimeScale.clock(m.t, 2), { model.pause(); model.seek(m.t) }, kind = ButtonKind.Quiet, size = ButtonSize.Small)
                    EdityTextField(name, { t -> name = t; model.trail { TimelineOps.changeMarker(it, m.id) { k -> k.copy(label = t.trim().ifEmpty { null }) } } }, Modifier.weight(1f), placeholder = "ชื่อหมุด", ime = ImeAction.Done, maxLength = 40)
                    RoundIconButton("ลบหมุดที่ ${TimeScale.clock(m.t, 2)}", { model.commit { TimelineOps.removeMarker(it, m.id) } }, glyph = Glyph.Trash)
                }
            }
        }
    }
    NameDialog(naming, p.name, { naming = false }) { model.rename(it); naming = false }
}
