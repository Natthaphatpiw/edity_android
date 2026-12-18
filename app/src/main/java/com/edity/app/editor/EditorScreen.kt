package com.edity.app.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.edity.app.core.state.retain
import com.edity.app.design.DuoIcon
import com.edity.app.design.EmptyState
import com.edity.app.design.Sky
import com.edity.app.design.Spinner
import com.edity.app.design.Text
import com.edity.app.design.TopBar
import com.edity.app.design.Type
import com.edity.app.design.sky
import com.edity.app.editor.room.EditorOpening
import com.edity.app.editor.room.EditorRoom
import com.edity.app.nav.EditorRoute
import com.edity.app.nav.HideTabBar
import com.edity.app.nav.LocalNav

/** The editor. The room opens at once for a project on the phone; until then, and when it is gone, this says so */
@Composable
fun EditorScreen(route: EditorRoute.Editor) {
    HideTabBar()
    // a new project keeps its id when the system closes and restores the app, so what was cut is there again
    var id by rememberSaveable(route.projectId) { mutableStateOf(route.projectId ?: Editor.newId("prj")) }
    val opening = retain("editor", route.projectId ?: "") { EditorOpening(it, id, fresh = route.projectId == null) }
    val model = opening.model
    if (model != null) {
        // it goes on under another id when it was split from the work of another device: that one is restored
        LaunchedEffect(model.project.id) { id = model.project.id }
        return EditorRoom(model, opening.words)
    }
    val nav = LocalNav.current
    Box(Modifier.fillMaxSize().sky(Sky.Short).safeDrawingPadding()) {
        TopBar("ตัดต่อ", { nav.back() })
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            val trouble = opening.trouble
            if (trouble != null) EmptyState("เปิดโปรเจกต์ไม่สำเร็จ", text = trouble, icon = DuoIcon.Folder, action = "ไปที่โปรเจกต์ของฉัน", onAction = { nav.replace(EditorRoute.Projects) })
            else Column(Modifier.padding(24.dp), Arrangement.spacedBy(12.dp), Alignment.CenterHorizontally) {
                Spinner()
                Text(if (opening.part > 0) "กำลังโหลดคลิป ${(opening.part * 100).toInt()}%" else "กำลังเปิดห้องตัดต่อ…", style = Type.Sm)
            }
        }
    }
}
