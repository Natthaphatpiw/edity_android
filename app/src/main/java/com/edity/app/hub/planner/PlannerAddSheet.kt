package com.edity.app.hub.planner

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.edity.app.core.net.json
import com.edity.app.design.BottomSheet
import com.edity.app.design.ButtonSize
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityTextField
import com.edity.app.design.Hairline
import com.edity.app.design.ListRow
import com.edity.app.design.PillButton
import com.edity.app.nav.HubRoute
import com.edity.app.nav.LocalNav
import kotlinx.coroutines.delay

/** The quickest way in: a line of text becomes an idea. The full forms are one press further and take the words along */
@Composable
internal fun PlannerAddSheet(open: Boolean, onClose: () -> Unit) {
    val nav = LocalNav.current
    var text by rememberSaveable { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    fun add() {
        val title = text.trim().ifEmpty { return }
        text = ""
        onClose()
        PlannerStore.add(json("title" to title, "kind" to "content", "status" to "idea"))
    }
    fun form(kind: String) {
        val title = text.trim()
        text = ""
        onClose()
        nav.open(HubRoute.PlannerItem(kind = kind, title = title))
    }
    BottomSheet(open, onClose, "เพิ่มลงแพลนเนอร์", "เก็บเป็นไอเดียไว้ก่อน วันและรายละเอียดใส่ทีหลังได้") {
        LaunchedEffect(Unit) { delay(350); runCatching { focus.requestFocus() } }
        EdityTextField(text, { text = it }, Modifier.focusRequester(focus), placeholder = "ไอเดียหรืองาน", maxLength = 120, ime = ImeAction.Done, onIme = ::add)
        PillButton("เก็บเป็นไอเดีย", ::add, Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 14.dp), size = ButtonSize.Large, enabled = text.isNotBlank())
        ListRow("คลิปพร้อมวันและขั้นตอน", sub = "ใส่วันโพสต์ เช็กลิสต์ และโน้ต", icon = DuoIcon.Video, onClick = { form("content") })
        Hairline()
        ListRow("งานจ้าง", sub = "แบรนด์ วันส่ง และค่าจ้าง", icon = DuoIcon.Briefcase, onClick = { form("job") })
        Hairline()
        ListRow("รายรับ", sub = "เงินที่ได้แล้ว หรือที่รอรับ", icon = DuoIcon.Coin, onClick = { form("income") })
    }
}
