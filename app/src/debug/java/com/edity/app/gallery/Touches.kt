package com.edity.app.gallery

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.edity.app.core.net.ApiException
import com.edity.app.core.state.Action
import com.edity.app.core.state.action
import com.edity.app.design.AskDialog
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.CardHead
import com.edity.app.design.CopyButton
import com.edity.app.design.CopyIconButton
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityCard
import com.edity.app.design.EdityTextField
import com.edity.app.design.Glyph
import com.edity.app.design.Hairline
import com.edity.app.design.HoldButton
import com.edity.app.design.ListRow
import com.edity.app.design.Notice
import com.edity.app.design.NoticeTone
import com.edity.app.design.PillButton
import com.edity.app.design.RoundIconButton
import com.edity.app.design.SwipeAction
import com.edity.app.design.SwipeRow
import com.edity.app.design.SwitchRow
import com.edity.app.design.Toasts
import com.edity.app.nav.LocalNav
import com.edity.app.shared.Checks
import com.edity.app.shared.PasswordMeter
import kotlinx.coroutines.delay

/** what answers the finger: saving, holding, undoing, copying, what stands behind a row */
fun LazyListScope.touches() {
    item { EdityCard { Saving() } }
    item { EdityCard { Holding() } }
    item { EdityCard { Rows() } }
    item { EdityCard { Copying() } }
    item { EdityCard { Checking() } }
}

@Composable
private fun Saving() = Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    val save = action("gallery save")
    val flip = action("gallery flip")
    var on by rememberSaveable { mutableStateOf(true) }
    CardHead("บันทึก")
    PillButton(if (save.busy) "กำลังบันทึก" else "บันทึก", { save.run { delay(700) } }, Modifier.fillMaxWidth(), size = ButtonSize.Large, busy = save.busy, done = save.done)
    SwitchRow("บันทึกเองทันที", on, { on = it; flip.run(Action.WORD) { delay(300) } }, saved = flip.done)
    SwitchRow("เซิร์ฟเวอร์ไม่รับ", false, { flip.run(Action.WORD) { delay(300); throw ApiException(400, "เปิดโปรไฟล์ก่อน") } })
    flip.error?.let { Notice(it.message, tone = NoticeTone.Bad) }
}

@Composable
private fun Holding() = Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    var asks by remember { mutableStateOf(false) }
    var n by rememberSaveable { mutableIntStateOf(0) }
    CardHead("กดค้าง", sub = "ลบไปแล้ว $n ครั้ง")
    HoldButton("กดค้างเพื่อลบคลิปนี้", "ลบคลิปนี้", { asks = true }, Modifier.fillMaxWidth()) { n++ }
    AskDialog(asks, { asks = false }, "ลบคลิปนี้", "ลบคลิป", { n++; asks = false }, text = "กล่องนี้สำหรับคนที่กดค้างไม่ได้", kind = ButtonKind.Delete)
}

@Composable
private fun Rows() {
    val nav = LocalNav.current
    var rows by remember { mutableStateOf(List(4) { "รายการที่ ${it + 1}" }) }
    CardHead("ปัดและเลิกทำ", sub = "ปัดแถวไปทางซ้าย")
    rows.forEachIndexed { i, r ->
        key(r) {
            if (i > 0) Hairline()
            SwipeRow(listOf(
                SwipeAction("เสร็จแล้ว", Glyph.Check) { Toasts.show("$r เสร็จแล้ว") },
                SwipeAction("ลบ", Glyph.Trash, label = "ลบ$r", danger = true) { val was = rows; rows = rows - r; nav.offerUndo("ลบ$r แล้ว", { rows = was }) { } },
            )) { offers -> ListRow(r, offers, sub = "19:00 Sunny Skin", icon = DuoIcon.Video, onClick = {}) }
        }
    }
}

@Composable
private fun Copying() = Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    var n by rememberSaveable { mutableIntStateOf(1) }
    CardHead("คัดลอกและตัวนับ")
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        CopyButton("คัดลอกลิงก์", { "https://example.com" })
        CopyIconButton("คัดลอกเลขพัสดุ", { "TH0123" })
    }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        RoundIconButton("การแจ้งเตือน", { n++ }, icon = DuoIcon.Bell, badge = n)
        PillButton("ลดจำนวน", { n = (n - 1).coerceAtLeast(0) }, kind = ButtonKind.Line)
    }
}

@Composable
private fun Checking() = Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    var phone by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("Summer2026") }
    CardHead("ตรวจเมื่อออกจากช่อง")
    EdityTextField(phone, { phone = it }, label = "เบอร์โทร", check = Checks.phone)
    EdityTextField(password, { password = it }, label = "รหัสผ่านใหม่", check = Checks.newPassword)
    PasswordMeter(password)
}
