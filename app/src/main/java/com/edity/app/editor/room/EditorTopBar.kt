package com.edity.app.editor.room

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.edity.app.design.AskDialog
import com.edity.app.design.ButtonSize
import com.edity.app.design.Corner
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityTextField
import com.edity.app.design.Glyph
import com.edity.app.design.Menu
import com.edity.app.design.MenuItem
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.RoundIconButton
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.press
import com.edity.app.design.semibold
import com.edity.app.editor.cloud.ProjectSync
import com.edity.app.editor.cloud.standingOf

/** Leaving, undo and redo, the project's name with what can be done to it, and exporting */
@Composable
internal fun EditorTopBar(model: EditorModel, onProjects: () -> Unit, onExport: () -> Unit, onClose: () -> Unit, modifier: Modifier = Modifier) {
    var menu by rememberSaveable { mutableStateOf(false) }
    var naming by rememberSaveable { mutableStateOf(false) }
    // once it is on the phone this says how it stands in the account
    val now = when {
        model.saving -> "กำลังบันทึก…"
        !model.kept -> "ใส่คลิปแล้วจะบันทึกให้"
        model.shelf.sync.state == ProjectSync.State.Off -> "บันทึกในเครื่องแล้ว"
        else -> model.shelf.standingOf(model.project.id)?.text ?: "บันทึกในเครื่องแล้ว"
    }
    Row(modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
        RoundIconButton("ออกจากห้องตัดต่อ", onClose, glyph = Glyph.Back)
        RoundIconButton("ย้อนกลับ", { model.undo() }, glyph = Glyph.Undo, enabled = model.canUndo)
        RoundIconButton("ทำซ้ำ", { model.redo() }, glyph = Glyph.Redo, enabled = model.canRedo)
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            Column(Modifier.press(Corner.field) { menu = true }.semantics { contentDescription = "โปรเจกต์ ${model.project.name}"; stateDescription = now }.heightIn(min = 48.dp).fillMaxWidth().padding(horizontal = 4.dp), Arrangement.Center, Alignment.CenterHorizontally) {
                Text(model.project.name, style = Type.Row.semibold, maxLines = 1)
                Text(now, style = Type.Xs, color = Palette.Ink2, maxLines = 1)
            }
            Menu(menu, { menu = false }, listOf(
                MenuItem("เปลี่ยนชื่อ", glyph = Glyph.Edit) { naming = true },
                MenuItem("รายละเอียดโปรเจกต์", glyph = Glyph.Info) { model.select(emptyList()); model.panel = EditorPanel.Project },
                MenuItem("โปรเจกต์ของฉัน", icon = DuoIcon.Folder, onClick = onProjects),
            ))
        }
        // with large letters the word would leave no room for the name, which opens the menu
        if (LocalDensity.current.fontScale > 1.4f) RoundIconButton("ส่งออก", onExport, glyph = Glyph.Upload, ink = true, enabled = model.length > 0)
        else PillButton("ส่งออก", onExport, size = ButtonSize.Medium, enabled = model.length > 0)
    }
    NameDialog(naming, model.project.name, { naming = false }) { model.rename(it); naming = false }
}

@Composable
internal fun NameDialog(open: Boolean, now: String, onClose: () -> Unit, onName: (String) -> Unit) {
    var name by rememberSaveable(open) { mutableStateOf(now) }
    AskDialog(open, onClose, "ชื่อโปรเจกต์", "บันทึก", { if (name.isNotBlank()) onName(name) }) {
        EdityTextField(name, { name = it }, Modifier.typeAtOnce(), placeholder = "ชื่อโปรเจกต์", ime = ImeAction.Done, onIme = { if (name.isNotBlank()) onName(name) }, maxLength = 80)
    }
}
