package com.edity.app.gallery

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.edity.app.design.AskDialog
import com.edity.app.design.BottomSheet
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityCard
import com.edity.app.design.EdityTextField
import com.edity.app.design.Glyph
import com.edity.app.design.Hairline
import com.edity.app.design.ListRow
import com.edity.app.design.Menu
import com.edity.app.design.MenuItem
import com.edity.app.design.PillButton
import com.edity.app.design.Toasts

fun LazyListScope.layers() {
    item { EdityCard { Openers() } }
}

@Composable
private fun Openers() = Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    var short by rememberSaveable { mutableStateOf(false) }
    var long by rememberSaveable { mutableStateOf(false) }
    var ask by rememberSaveable { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    var name by rememberSaveable { mutableStateOf("") }
    PillButton("แผ่นสั้น มีช่องกรอก", { short = true }, Modifier.fillMaxWidth(), kind = ButtonKind.Line)
    PillButton("แผ่นยาว", { long = true }, Modifier.fillMaxWidth(), kind = ButtonKind.Line)
    PillButton("ถามก่อนลบ", { ask = true }, Modifier.fillMaxWidth(), kind = ButtonKind.Line)
    PillButton("ข้อความสั้น", { Toasts.show("บันทึกแล้ว") }, Modifier.fillMaxWidth(), kind = ButtonKind.Line)
    PillButton("ข้อความสั้นที่ย้อนได้", { Toasts.show("ลบคลิปแล้ว", "ย้อนกลับ") { Toasts.show("เอากลับมาแล้ว") } }, Modifier.fillMaxWidth(), kind = ButtonKind.Line)
    Box {
        PillButton("เมนู", { menu = true }, kind = ButtonKind.Line, glyph = Glyph.More)
        Menu(menu, { menu = false }, listOf(MenuItem("เปลี่ยนชื่อ", DuoIcon.Pen) {}, MenuItem("ดาวน์โหลด", DuoIcon.Download) {}, MenuItem("ลบ", glyph = Glyph.Trash, danger = true) { ask = true }))
    }

    BottomSheet(short, { short = false }, title = "เปลี่ยนชื่อคลิป", bottom = { PillButton("บันทึก", { short = false }, Modifier.fillMaxWidth(), size = ButtonSize.Large) }) {
        EdityTextField(name, { name = it }, label = "ชื่อ", placeholder = "เช่น รีวิวลิป 3 สี")
    }
    BottomSheet(long, { long = false }, title = "เลือกคลิป", help = "เลือกได้ 1 คลิป") {
        repeat(20) { i ->
            if (i > 0) Hairline()
            ListRow("คลิปที่ ${i + 1}", sub = "0:24", icon = DuoIcon.Video, onClick = { long = false })
        }
    }
    AskDialog(ask, { ask = false }, "ลบคลิปนี้", "ลบคลิป", { ask = false; Toasts.show("ลบคลิปแล้ว") }, text = "ลบแล้วเอากลับมาไม่ได้", kind = ButtonKind.Delete)
}
