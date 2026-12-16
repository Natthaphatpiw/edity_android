package com.edity.app.gallery

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.CardHead
import com.edity.app.design.Chip
import com.edity.app.design.ChipFlow
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityCard
import com.edity.app.design.Glyph
import com.edity.app.design.LinkButton
import com.edity.app.design.PillButton
import com.edity.app.design.RoundIconButton
import com.edity.app.design.SectionHead
import com.edity.app.design.Segmented
import com.edity.app.design.Text
import com.edity.app.design.Type

fun LazyListScope.controls() {
    item { SectionHead("บนพื้น") }
    item { Buttons() }
    item { EdityCard { Column(verticalArrangement = Arrangement.spacedBy(12.dp)) { CardHead("ในการ์ด"); Buttons() } } }
    item { EdityCard { Column(verticalArrangement = Arrangement.spacedBy(16.dp)) { CardHead("ตัวเลือก"); Picks() } } }
    item { Picks() }
}

@Composable
private fun Buttons() = Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    PillButton("ปุ่มหลักของหน้า", {}, Modifier.fillMaxWidth(), size = ButtonSize.Large)
    PillButton("กำลังบันทึก", {}, Modifier.fillMaxWidth(), size = ButtonSize.Large, busy = true)
    PillButton("ยังกดไม่ได้", {}, Modifier.fillMaxWidth(), size = ButtonSize.Large, enabled = false)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp), itemVerticalAlignment = Alignment.CenterVertically) {
        PillButton("รอง", {}, kind = ButtonKind.Line)
        PillButton("เพิ่มคลิป", {}, kind = ButtonKind.Line, glyph = Glyph.Plus)
        PillButton("เบา ๆ", {}, kind = ButtonKind.Quiet)
        PillButton("ข้อเสนอ", {}, kind = ButtonKind.Sky, icon = DuoIcon.Gift)
        PillButton("เอาออก", {}, kind = ButtonKind.Danger)
        PillButton("ลบคลิป", {}, kind = ButtonKind.Delete)
        PillButton("รอง", {}, kind = ButtonKind.Line, enabled = false)
        PillButton("เล็ก", {}, size = ButtonSize.Small)
        PillButton("เล็ก รอง", {}, kind = ButtonKind.Line, size = ButtonSize.Small)
        LinkButton("ลิงก์", {})
    }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        RoundIconButton("กลับ", {}, glyph = Glyph.Back)
        RoundIconButton("การแจ้งเตือน", {}, icon = DuoIcon.Bell, badge = 3)
        RoundIconButton("เพิ่ม", {}, glyph = Glyph.Plus, ink = true, badge = 12)
        RoundIconButton("เพิ่มเติม", {}, glyph = Glyph.More, enabled = false)
    }
}

@Composable
private fun Picks() = Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    var side by rememberSaveable { mutableStateOf("take") }
    var picked by rememberSaveable { mutableStateOf(listOf("a")) }
    Segmented(listOf("take" to "รับงาน", "hire" to "จ้างงาน"), side, { side = it })
    Segmented(listOf("take" to "วัน", "hire" to "สัปดาห์", "c" to "เดือน"), side, { side = it })
    ChipFlow(listOf("a" to "บิวตี้", "b" to "แฟชั่น", "c" to "อาหาร/คาเฟ่", "d" to "ท่องเที่ยว"), { it in picked }, { picked = if (it in picked) picked - it else picked + it }, enabled = { it != "d" })
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Chip("ตัวกรอง", false, {}, icon = DuoIcon.Sliders)
        Chip("ตามต้นแบบ", true, {}, icon = DuoIcon.Reference)
    }
    Text("เลือกแล้ว ${picked.size} อย่าง", style = Type.Sm)
}
