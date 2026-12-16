package com.edity.app.make.images

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.number
import com.edity.app.core.session.Session
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.Corner
import com.edity.app.design.Notice
import com.edity.app.design.NoticeTone
import com.edity.app.design.NumberText
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.Spinner
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.design.raised
import com.edity.app.make.cut.credits
import com.edity.app.make.cut.freeAi
import com.edity.app.make.cut.sellsHere
import com.edity.app.nav.AccountRoute
import com.edity.app.nav.LocalNav
import com.edity.app.shared.CallError
import kotlinx.coroutines.delay

/** the main action of the image studio, or how long it has been at it */
@Composable
internal fun ColumnScope.DrawButton() {
    val nav = LocalNav.current
    val desk = ImageDesk
    val keyboard = LocalSoftwareKeyboardController.current
    desk.missing?.let { Notice(it, tone = NoticeTone.Warn) }
    desk.error?.let { if (it.needsCredits && sellsHere) Notice(it.message, tone = NoticeTone.Warn, action = "เติมเครดิต") { nav.open(AccountRoute.Credits) } else if (it.needsCredits) Notice(it.message, tone = NoticeTone.Warn) else CallError(it) }
    val began = desk.started
    if (began != null) return Working(began)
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

@Composable
private fun Working(began: Long) {
    val gone by produceState(0L, began) { while (true) { value = (System.currentTimeMillis() - began) / 1000; delay(1000) } }
    Row(Modifier.fillMaxWidth().heightIn(min = 60.dp).raised(Corner.pill, Palette.Card).padding(start = 20.dp, end = 10.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Spinner(size = 22.dp)
        Column(Modifier.weight(1f)) {
            Text(when (ImageDesk.doing) { ImageDesk.Work.Edit -> "กำลังแก้ภาพ"; ImageDesk.Work.Find -> "กำลังหาภาพ"; ImageDesk.Work.Draw -> "กำลังวาดภาพ" }, style = Type.Base.medium)
            NumberText("ผ่านไป ${gone.coerceAtLeast(0)} วินาที", style = Type.Sm, color = Palette.Ink2)
        }
        PillButton("ยกเลิก", ImageDesk::stop, kind = ButtonKind.Line, size = ButtonSize.Small)
    }
}

/** what an account has, and that only pictures that came out are counted */
@Composable
internal fun PictureCredits() {
    val user = Session.user ?: return
    Text(if (Session.freeAi) "บัญชีทดลองใช้: สร้างภาพได้โดยไม่หักเครดิต" else "คุณมี ${number(user.credits)} เครดิต คิดเครดิตเฉพาะภาพที่สร้างสำเร็จ", Modifier.padding(horizontal = 4.dp), style = Type.Sm, color = Palette.Ink2)
}
