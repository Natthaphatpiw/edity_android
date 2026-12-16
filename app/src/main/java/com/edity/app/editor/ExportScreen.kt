package com.edity.app.editor

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.edity.app.core.state.retain
import com.edity.app.design.AskDialog
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.DuoIcon
import com.edity.app.design.EmptyState
import com.edity.app.design.FormPage
import com.edity.app.design.Notice
import com.edity.app.design.NoticeTone
import com.edity.app.design.PillButton
import com.edity.app.design.BackHandler
import com.edity.app.editor.export.ExportDone
import com.edity.app.editor.export.ExportSetup
import com.edity.app.editor.export.ExportTask
import com.edity.app.editor.export.ExportWorking
import com.edity.app.nav.EditorRoute
import com.edity.app.nav.HideTabBar
import com.edity.app.nav.LocalNav
import com.edity.app.shared.KeepScreenOn

/** The finished video: how it should be made, how far it is, and where it goes */
@Composable
fun ExportScreen(route: EditorRoute.Export) {
    HideTabBar()
    val nav = LocalNav.current
    val task = retain("export", route.projectId) { ExportTask(it, route.projectId) }
    var stopping by rememberSaveable { mutableStateOf(false) }
    fun leave() { if (task.running) stopping = true else nav.back() }
    KeepScreenOn(task.running)
    BackHandler(task.running) { leave() }

    FormPage(
        "ส่งออกวิดีโอ", sub = task.project?.name, onBack = ::leave,
        bottom = if (task.project == null) null else ({
            when {
                task.running -> PillButton("ยกเลิก", { stopping = true }, Modifier.fillMaxWidth(), kind = ButtonKind.Line, size = ButtonSize.Large)
                task.file != null -> PillButton("ส่งออกอีกครั้ง", task::reset, Modifier.fillMaxWidth(), kind = ButtonKind.Line, size = ButtonSize.Large)
                else -> PillButton("เริ่มส่งออก", task::start, Modifier.fillMaxWidth(), size = ButtonSize.Large, enabled = task.seconds > 0)
            }
        }),
    ) {
        val file = task.file
        when {
            task.lost -> EmptyState("ไม่พบโปรเจกต์นี้ในเครื่อง", icon = DuoIcon.Folder, action = "ไปที่โปรเจกต์ของฉัน", onAction = { nav.replace(EditorRoute.Projects) })
            file != null -> ExportDone(task, file)
            task.running -> ExportWorking(task)
            else -> ExportSetup(task)
        }
        task.trouble?.let { Notice("ส่งออกไม่สำเร็จ: $it", tone = NoticeTone.Bad) }
    }
    AskDialog(stopping && task.running, { stopping = false }, "หยุดส่งออกไหม", "หยุดส่งออก", { stopping = false; task.cancel() }, text = "ส่วนที่ทำไปแล้วจะไม่ถูกเก็บไว้ โปรเจกต์ยังอยู่ครบ", cancel = "ทำต่อ")
}
