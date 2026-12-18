package com.edity.app.editor

import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.edity.app.core.media.pickFiles
import com.edity.app.core.media.pickMedia
import com.edity.app.core.state.action
import com.edity.app.core.state.retain
import com.edity.app.design.AskDialog
import com.edity.app.design.BottomSheet
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityCard
import com.edity.app.design.EmptyState
import com.edity.app.design.Glyph
import com.edity.app.design.Hairline
import com.edity.app.design.ListRow
import com.edity.app.design.Notice
import com.edity.app.design.NoticeTone
import com.edity.app.design.Page
import com.edity.app.design.PillButton
import com.edity.app.design.kept
import com.edity.app.editor.media.ProjectShelf
import com.edity.app.editor.projects.ProjectRow
import com.edity.app.editor.projects.ProjectStart
import com.edity.app.editor.room.NameDialog
import com.edity.app.nav.EditorRoute
import com.edity.app.nav.HideTabBar
import com.edity.app.nav.LocalNav

/** The projects kept on this phone: open one, rename, copy or delete it, or begin a new one */
@Composable
fun ProjectsScreen() {
    HideTabBar()
    val nav = LocalNav.current
    val cards = Editor.projects
    val held = ProjectShelf.current.held
    LaunchedEffect(held) { held.look() }
    val start = retain("new project") { ProjectStart(it) }
    val work = action("project")
    var starting by rememberSaveable { mutableStateOf(false) }
    var naming by rememberSaveable { mutableStateOf<String?>(null) }
    var dropping by rememberSaveable { mutableStateOf<String?>(null) }
    val gallery = pickMedia(PickVisualMedia.ImageAndVideo, most = 20) { files -> start.make(files) { nav.open(EditorRoute.Editor(it)) } }
    val files = pickFiles("video/*", "image/*", "audio/*", several = true) { picked -> start.make(picked) { nav.open(EditorRoute.Editor(it)) } }

    Page(
        "โปรเจกต์ของฉัน", sub = "เก็บอยู่ในเครื่องนี้",
        bottom = { PillButton(if (start.busy) "กำลังนำเข้า" else "เริ่มโปรเจกต์ใหม่", { starting = true }, Modifier.fillMaxWidth(), size = ButtonSize.Large, busy = start.busy, glyph = if (start.busy) null else Glyph.Plus) },
    ) {
        if (start.refused.isNotEmpty()) item("refused") { Notice(start.refused.joinToString("\n"), tone = NoticeTone.Bad) }
        if (cards.isEmpty()) item("empty") { EmptyState("ยังไม่มีโปรเจกต์", text = "งานที่ตัดในห้องนี้จะเก็บไว้ให้เองที่นี่", icon = DuoIcon.Scissors) }
        else items(cards.size, key = { cards[it].id }) { i ->
            val c = cards[i]
            ProjectRow(
                c, held.states[c.id], Modifier.animateItem(), onOpen = { nav.open(EditorRoute.Editor(c.id)) }, onRename = { naming = c.id },
                onCopy = { work.run { Editor.copy(c.id) } }, onDelete = { work.run { Editor.delete(c.id) } }, onAskDelete = { dropping = c.id },
            )
        }
    }

    BottomSheet(starting, { starting = false }, "เริ่มโปรเจกต์ใหม่") {
        EdityCard {
            ListRow("เลือกวิดีโอหรือรูป", sub = "เรียงต่อกันตามลำดับที่เลือก", icon = DuoIcon.Image, onClick = { starting = false; gallery() })
            Hairline()
            ListRow("เลือกจากไฟล์ในเครื่อง", sub = "วิดีโอ รูป หรือเสียง", icon = DuoIcon.Folder, onClick = { starting = false; files() })
            Hairline()
            ListRow("เริ่มจากหน้าเปล่า", icon = DuoIcon.Scissors, onClick = { starting = false; nav.open(EditorRoute.Editor()) })
        }
    }
    val named = cards.find { it.id == naming }
    NameDialog(named != null, named?.name.orEmpty(), { naming = null }) { name ->
        val id = naming
        naming = null
        if (id != null) work.run { Editor.project(id)?.let { Editor.save(it.copy(name = name.trim().take(80))) } }
    }
    val gone = cards.find { it.id == dropping }
    AskDialog(
        gone != null, { dropping = null }, "ลบ “${kept(gone)?.name.orEmpty()}” ไหม", "ลบโปรเจกต์", { val id = dropping; dropping = null; if (id != null) work.run { Editor.delete(id) } },
        text = "คลิปและรูปที่ใช้ในโปรเจกต์นี้อย่างเดียวจะถูกลบออกจากแอปด้วย ลบแล้วเอากลับมาไม่ได้", kind = ButtonKind.Delete, cancel = "เก็บไว้",
    )
}
