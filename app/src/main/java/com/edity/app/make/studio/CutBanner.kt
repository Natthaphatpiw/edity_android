package com.edity.app.make.studio

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.edity.app.core.session.Session
import com.edity.app.design.Corner
import com.edity.app.design.Glyph
import com.edity.app.design.Icon
import com.edity.app.design.NumberText
import com.edity.app.design.Palette
import com.edity.app.design.ProgressBar
import com.edity.app.design.Star
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.design.press
import com.edity.app.make.cut.Cut
import com.edity.app.make.cut.HeldState

/** the clip being made: how far it is, and the way back to it */
@Composable
internal fun CutBanner(onClick: () -> Unit) {
    val phase = Cut.phase
    val running = phase == Cut.Phase.Working || phase == Cut.Phase.Rendering
    val title = when (phase) {
        Cut.Phase.Working, Cut.Phase.Rendering -> "กำลังตัดคลิปให้ ${(Cut.shown * 100).toInt()}%"
        Cut.Phase.Asking -> "Edity ขอถามก่อนตัด"
        Cut.Phase.Done -> if (Cut.preview) "ตัวอย่าง 15 วินาทีแรก" else "คลิปพร้อมโพสต์แล้ว"
        Cut.Phase.SignIn -> "เข้าสู่ระบบก่อนให้ Edity ตัดคลิป"
        Cut.Phase.Credits -> if (Session.user?.status == "suspended") "บัญชีนี้ถูกพักการใช้ AI" else "เครดิตไม่พอสำหรับคลิปนี้"
        is Cut.Phase.Failed -> if (Cut.paused) HeldState.Offline.title else "ตัดคลิปไม่สำเร็จ"
        Cut.Phase.Expired -> HeldState.Expired.title
        Cut.Phase.Idle -> ""
    }
    Row(
        Modifier.fillMaxWidth().background(Palette.NoteSky, Corner.inner).press(Corner.inner, onClick = onClick).padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Star(size = 40.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(if (running) 6.dp else 0.dp)) {
            NumberText(title, style = Type.Row.medium)
            if (running) ProgressBar(Cut.shown) else Text(Cut.project?.name ?: Cut.order?.name.orEmpty(), style = Type.Sm, color = Palette.Ink2, maxLines = 1)
        }
        Icon(Glyph.Next, size = 18.dp, tint = Palette.Muted)
    }
}

/** the clip that stopped before it was finished: what happened, and one press goes on with it */
@Composable
internal fun HeldBanner(state: HeldState, onGo: () -> Unit, onDrop: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(Palette.NoteSky, Corner.inner).then(if (state.action == null) Modifier else Modifier.press(Corner.inner, label = state.action, onClick = onGo)).padding(start = 14.dp, top = 14.dp, bottom = 14.dp, end = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Star(size = 40.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(state.title, style = Type.Row.medium)
            Text(state.line, style = Type.Sm, color = Palette.Ink2)
            state.action?.let { Text(it, Modifier.padding(top = 2.dp), style = Type.Sm.medium, color = Palette.SkyInk) }
        }
        CrossButton("ลบคลิปที่ค้างไว้", onDrop)
    }
}

/** where the words in the note came from */
@Composable
internal fun HandedNote(from: String, onDrop: () -> Unit) {
    Row(Modifier.fillMaxWidth().background(Palette.NoteSky, Corner.field).padding(start = 16.dp, top = 4.dp, bottom = 4.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("$from ใส่ไว้ในช่องคำสั่งแล้ว เลือกคลิปที่ถ่ายได้เลย", Modifier.weight(1f).padding(vertical = 8.dp), style = Type.Sm)
        CrossButton("ไม่ใช้", onDrop)
    }
}

/** a cross without a shape of its own, large enough to hit */
@Composable
internal fun CrossButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(modifier.size(48.dp).press(Corner.pill, label = label, onClick = onClick).semantics { contentDescription = label }, contentAlignment = Alignment.Center) { Icon(Glyph.Close, size = 18.dp, tint = Palette.Ink2) }
}
