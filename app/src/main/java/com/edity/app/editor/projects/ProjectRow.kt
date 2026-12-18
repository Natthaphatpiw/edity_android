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
import com.edity.app.editor.ProjectCard
import com.edity.app.editor.engine.TimeScale
import com.edity.app.make.cut.HeldState
import java.time.Instant

/** One project: how it looks, how long it is and when it was last touched */
@Composable
internal fun ProjectRow(c: ProjectCard, held: HeldState?, modifier: Modifier, onOpen: () -> Unit, onRename: () -> Unit, onCopy: () -> Unit, onDelete: () -> Unit, onAskDelete: () -> Unit) {
    var menu by remember { mutableStateOf(false) }
    Row(
        modifier.fillMaxWidth().cardShadow(Corner.card).background(Palette.Card, Corner.card).press(Corner.card, label = "เปิดโปรเจกต์", onClick = onOpen).padding(start = 12.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
        Arrangement.spacedBy(14.dp), Alignment.CenterVertically,
    ) {
        Box(Modifier.size(72.dp, 96.dp).clip(Corner.field).background(Palette.N100), contentAlignment = Alignment.Center) {
            if (c.cover != null) NetImage(c.cover, Modifier.fillMaxSize(), scale = ContentScale.Crop) else Duo(DuoIcon.Scissors, size = 26.dp)
        }
        Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) {
            Text(c.name, style = Type.Base.medium, maxLines = 2)
            if (held != null) Text(held.inList, style = Type.Sm.medium, color = if (held.bad) Palette.Bad else Palette.SkyInk)
            Text("ยาว ${TimeScale.clock(c.seconds)}", style = Type.Sm.tabular, color = Palette.Ink2)
            Text("แก้ล่าสุด ${thDateNear(Instant.ofEpochMilli(c.changed).toString())}", style = Type.Sm, color = Palette.Ink2)
        }
        Box {
            RoundIconButton("ตัวเลือกของ ${c.name}", { menu = true }, glyph = Glyph.MoreVertical)
            Menu(menu, { menu = false }, listOf(
                MenuItem("เปลี่ยนชื่อ", glyph = Glyph.Edit, onClick = onRename),
                MenuItem("ทำสำเนา", glyph = Glyph.Copy, onClick = onCopy),
                MenuItem("กดค้างเพื่อลบ", glyph = Glyph.Trash, danger = true, label = "ลบโปรเจกต์", onHeld = onDelete, onClick = onAskDelete),
            ))
        }
    }
}
