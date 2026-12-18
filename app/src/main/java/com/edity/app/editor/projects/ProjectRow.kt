package com.edity.app.editor.projects

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.thDateNear
import com.edity.app.design.Corner
import com.edity.app.design.Duo
import com.edity.app.design.DuoIcon
import com.edity.app.design.Glyph
import com.edity.app.design.Menu
import com.edity.app.design.MenuItem
import com.edity.app.design.NetImage
import com.edity.app.design.Palette
import com.edity.app.design.RoundIconButton
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.cardShadow
import com.edity.app.design.medium
import com.edity.app.design.press
import com.edity.app.design.tabular
import com.edity.app.editor.cloud.ShelfItem
import com.edity.app.editor.cloud.Standing
import com.edity.app.editor.engine.TimeScale
import com.edity.app.make.cut.HeldState
import java.time.Instant

/** One project: how it looks, how long it is, when it was last touched and where it is kept. [onKeepFiles] null when there is nothing to switch */
@Composable
internal fun ProjectRow(
    c: ShelfItem, now: Standing, held: HeldState?, modifier: Modifier, onOpen: () -> Unit, onRename: () -> Unit, onCopy: () -> Unit, onKeepFiles: (() -> Unit)?, onDelete: () -> Unit, onAskDelete: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    Row(
        modifier.fillMaxWidth().cardShadow(Corner.card).background(Palette.Card, Corner.card).press(Corner.card, label = "เปิดโปรเจกต์", onClick = onOpen).padding(start = 12.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
        Arrangement.spacedBy(14.dp), Alignment.CenterVertically,
    ) {
        Box(Modifier.size(72.dp, 96.dp).clip(Corner.field).background(Palette.N100), contentAlignment = Alignment.Center) {
            if (c.cover != null) NetImage(c.cover, Modifier.fillMaxSize(), scale = ContentScale.Crop) else Duo(DuoIcon.Scissors, size = 26.dp)
        }
        Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) {
            Text(c.name.ifBlank { "ยังไม่ตั้งชื่อ" }, style = Type.Base.medium, maxLines = 2)
            if (held != null) Text(held.inList, style = Type.Sm.medium, color = if (held.bad) Palette.Bad else Palette.SkyInk)
            Text("ยาว ${TimeScale.clock(c.seconds)} แก้ล่าสุด ${thDateNear(Instant.ofEpochMilli(c.changed).toString())}", style = Type.Sm.tabular, color = Palette.Ink2)
            Text(now.text, style = if (now.bad) Type.Sm.medium else Type.Sm.tabular, color = if (now.bad) Palette.Bad else Palette.Ink2)
        }
        Box {
            RoundIconButton("ตัวเลือกของ ${c.name}", { menu = true }, glyph = Glyph.MoreVertical)
            Menu(menu, { menu = false }, listOfNotNull(
                // one that is only in the account is brought here first, by opening it
                if (c.here) MenuItem("เปลี่ยนชื่อ", glyph = Glyph.Edit, onClick = onRename) else null,
                if (c.here) MenuItem("ทำสำเนา", glyph = Glyph.Copy, onClick = onCopy) else null,
                if (onKeepFiles != null) MenuItem(if (c.keepFiles) "เลิกเก็บไฟล์บนคลาวด์" else "เก็บไฟล์บนคลาวด์", icon = DuoIcon.Folder, onClick = onKeepFiles) else null,
                MenuItem("กดค้างเพื่อลบ", glyph = Glyph.Trash, danger = true, label = "ลบโปรเจกต์", onHeld = onDelete, onClick = onAskDelete),
            ))
        }
    }
}
