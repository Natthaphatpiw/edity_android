package com.edity.app.make.styles

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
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
import com.edity.app.core.format.thDate
import com.edity.app.core.generated.StyleProfile
import com.edity.app.core.state.Action
import com.edity.app.design.AskDialog
import com.edity.app.design.ButtonKind
import com.edity.app.design.EdityCard
import com.edity.app.design.EdityTextField
import com.edity.app.design.Glyph
import com.edity.app.design.Icon
import com.edity.app.design.Menu
import com.edity.app.design.MenuItem
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.RoundIconButton
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.semibold
import com.edity.app.make.cut.highlights
import com.edity.app.make.cut.plainWords
import com.edity.app.make.studio.StyleLines
import com.edity.app.shared.CallError

/** a remembered style: what it looks like, whether it is the main one, and the way to cut with it */
@Composable
internal fun StyleCard(s: StyleProfile, usable: Boolean, onUse: () -> Unit, onMain: () -> Unit, onRename: () -> Unit, onDelete: () -> Unit) = EdityCard {
    var more by remember { mutableStateOf(false) }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(Modifier.weight(1f)) {
            Text(s.name, style = Type.Lg.semibold)
            Text("จาก ${s.sourceName} เมื่อ ${thDate(s.createdAt)}", style = Type.Sm, color = Palette.Ink2)
        }
        Box {
            RoundIconButton("เพิ่มเติม", { more = true }, glyph = Glyph.MoreVertical)
            Menu(more, { more = false }, listOfNotNull(
                if (s.isDefault) null else MenuItem("ตั้งเป็นสไตล์หลัก", glyph = Glyph.Check, onClick = onMain),
                MenuItem("เปลี่ยนชื่อสไตล์", glyph = Glyph.Edit, onClick = onRename),
                MenuItem("ลบสไตล์", glyph = Glyph.Trash, danger = true, onClick = onDelete),
            ))
        }
    }
    Text(plainWords(s.dna.summary), Modifier.padding(vertical = 10.dp), style = Type.Sm, color = Palette.Ink2)
    StyleLines(null, s.dna.highlights)
    if (s.isDefault) Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Glyph.Check, size = 16.dp, tint = Palette.Good, weight = 3f)
        Text("สไตล์หลัก ใช้ทุกครั้งที่ไม่ได้ส่งคลิปตัวอย่าง", style = Type.Sm)
    }
    PillButton("ตัดคลิปด้วยสไตล์นี้", onUse, Modifier.padding(top = 14.dp), kind = ButtonKind.Line, enabled = usable)
}

@Composable
internal fun RenameStyle(open: Boolean, s: StyleProfile, send: Action, onClose: () -> Unit, onSave: (String) -> Unit) {
    var name by rememberSaveable(s.id) { mutableStateOf(s.name) }
    fun save() { if (name.isNotBlank()) onSave(name.trim()) }
    AskDialog(open, onClose, "เปลี่ยนชื่อสไตล์", "บันทึกชื่อ", ::save, busy = send.busy) {
        EdityTextField(name, { name = it }, label = "ชื่อสไตล์", maxLength = 60, ime = ImeAction.Done, onIme = ::save)
        CallError(send.error, Modifier.padding(top = 8.dp))
    }
}
