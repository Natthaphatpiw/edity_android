package com.edity.app.editor.room

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.edity.app.design.Corner
import com.edity.app.design.Palette
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.design.press

/** Files of the project that are not on this phone, with the way to bring them back */
@Composable
internal fun LostFiles(model: EditorModel, modifier: Modifier = Modifier) {
    val lost = model.project.assets.filter { it.id in model.missing }
    if (lost.isEmpty()) return
    Text(
        "ไม่พบไฟล์ ${lost.size} ไฟล์ในเครื่องนี้ แตะเพื่อเลือกใหม่",
        modifier.padding(8.dp).background(Palette.WarnTint, Corner.pill).press(Corner.pill) {
            // what came from the shelves has an address and is fetched again
            lost.filter { it.source != "upload" }.forEach { model.found(it.id) }
            if (lost.any { it.source == "upload" }) model.panel = EditorPanel.Media
        }.heightIn(min = 48.dp).wrapContentHeight().padding(horizontal = 16.dp, vertical = 8.dp),
        style = Type.Sm.medium, color = Palette.Warn,
    )
}
