package com.edity.app.editor.panels

import androidx.compose.runtime.Composable
import com.edity.app.design.Chip
import com.edity.app.editor.room.EditorModel

private val plainGrounds = listOf("blur" to "เบลอจากคลิป", "#000000" to "ดำ", "#ffffff" to "ขาว")

/** What is seen where the video does not fill the frame */
@Composable
internal fun BackdropPanel(model: EditorModel) = ToolPanel("พื้นหลัง", model) {
    PanelHint("เห็นเมื่อวิดีโอไม่เต็มจอ เช่น คลิปแนวนอนในจอแนวตั้ง")
    BackdropPick(model)
}

@Composable
internal fun BackdropPick(model: EditorModel) {
    val now = model.project.background
    ChipWrap { plainGrounds.forEach { (v, name) -> Chip(name, now.equals(v, ignoreCase = true), { model.commit { it.copy(background = v) } }) } }
    ColourPick("สีอื่น", if (now == "blur") "#000000" else now) { v -> model.trail { it.copy(background = v) } }
}
