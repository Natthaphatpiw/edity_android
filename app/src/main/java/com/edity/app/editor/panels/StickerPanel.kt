package com.edity.app.editor.panels

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.edity.app.design.Corner
import com.edity.app.design.Palette
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.press
import com.edity.app.editor.EditorCatalog
import com.edity.app.editor.room.EditorModel
import com.edity.app.editor.room.addSticker

@Composable
internal fun StickerPanel(model: EditorModel) = ToolPanel("สติกเกอร์", model) {
    PanelHint("กดเพื่อวางที่หัวอ่าน แล้วลากย้ายในจอพรีวิว")
    PanelGrid(EditorCatalog.stickers, 56.dp) { e, mod ->
        Box(mod.background(Palette.N100, Corner.field).press(Corner.field) { model.buzz(); model.addSticker(e) }.heightIn(min = 58.dp), contentAlignment = Alignment.Center) { Text(e, style = Type.Xl.copy(fontSize = 28.sp, lineHeight = 36.sp)) }
    }
}
