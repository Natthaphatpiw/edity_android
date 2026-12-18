package com.edity.app.make.images

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.number
import com.edity.app.core.session.Session
import com.edity.app.design.ButtonSize
import com.edity.app.design.Notice
import com.edity.app.design.NoticeTone
import com.edity.app.design.NumberText
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.make.cut.credits
import com.edity.app.make.cut.MayClose
import com.edity.app.make.cut.ToolStopped
import com.edity.app.make.cut.ToolWorking
import com.edity.app.make.cut.freeAi
import com.edity.app.nav.LocalNav
import com.edity.app.shared.CallError

/** the main action of the image studio, or how long it has been at it */
@Composable
internal fun ColumnScope.DrawButton() {
    val nav = LocalNav.current
    val desk = ImageDesk
    val keyboard = LocalSoftwareKeyboardController.current
    desk.missing?.let { Notice(it, tone = NoticeTone.Warn) }
    CallError(desk.error)
    if (desk.busy) {
        val what = desk.tool.ask?.work
        if (what != ImageDesk.Work.Find) MayClose("ภาพ")
        return ToolWorking(if (desk.tool.resumed) "ทำภาพที่ค้างไว้ต่อ" else when (what) { ImageDesk.Work.Edit -> "กำลังแก้ภาพ"; ImageDesk.Work.Find -> "กำลังหาภาพ"; else -> "กำลังวาดภาพ" }, desk.tool.began, desk.tool::giveUp)
    }
    ToolStopped(desk.tool) { it.words }
    val text = when {
        desk.work == ImageDesk.Work.Find -> "หาภาพ"
        desk.work == ImageDesk.Work.Edit && desk.picture != null -> "แก้ภาพนี้"
        desk.all.isEmpty() -> "วาดภาพ"
        else -> "วาดภาพใหม่อีกภาพ"
    }
    val off = desk.work != ImageDesk.Work.Find && desk.closed || desk.work == ImageDesk.Work.Edit && desk.picture == null
    PillButton(text, { keyboard?.hide(); if (desk.ready()) nav.withAccount("สร้างภาพด้วย AI") { desk.go() } }, Modifier.fillMaxWidth(), size = ButtonSize.Large, enabled = !off)
    val cost = desk.cost
    if (desk.closed && desk.work != ImageDesk.Work.Find) Text("AI วาดภาพยังไม่ได้ตั้งค่าบนเซิร์ฟเวอร์", Modifier.fillMaxWidth(), style = Type.Sm, color = Palette.Ink2, align = TextAlign.Center)
    else if (cost != null && desk.work != ImageDesk.Work.Find && !Session.freeAi) NumberText("ใช้ราว $cost เครดิตต่อภาพ", Modifier.fillMaxWidth(), style = Type.Sm, color = Palette.Ink2, align = TextAlign.Center)
}

/** what an account has, and that only pictures that came out are counted */
@Composable
internal fun PictureCredits() {
    val user = Session.user ?: return
    Text(if (Session.freeAi) "บัญชีทดลองใช้: สร้างภาพได้โดยไม่หักเครดิต" else "คุณมี ${number(user.credits)} เครดิต คิดเครดิตเฉพาะภาพที่สร้างสำเร็จ", Modifier.padding(horizontal = 4.dp), style = Type.Sm, color = Palette.Ink2)
}
