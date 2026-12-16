package com.edity.app.make.studio

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.unit.dp
import com.edity.app.design.Corner
import com.edity.app.design.NetImage
import com.edity.app.design.Palette
import com.edity.app.design.SampleTag
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.design.press

/** a trait and the part of the picture it stands on: left, top, width, height as parts of the whole */
private val Traits = listOf(
    "เฮดไลน์ขาวบนสุด ตัวเลขสำคัญเป็นสีเหลือง" to Rect(Offset(0.18f, 0.105f), Size(0.64f, 0.07f)),
    "ซับคำสั้น ๆ ขาวขอบดำ วางกลางค่อนล่าง" to Rect(Offset(0.36f, 0.695f), Size(0.28f, 0.07f)),
    "โลโก้เล็กมุมขวาบนตลอดคลิป" to Rect(Offset(0.7f, 0.035f), Size(0.27f, 0.055f)),
    "ตัดเงียบทิ้งหมด ช็อตละราว 2 วิ" to null,
)

/** What Edity reads from a reference, shown on a sample. A press on a line shows where it is on the picture */
@Composable
internal fun SampleReading() {
    var at by rememberSaveable { mutableIntStateOf(-1) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Edity อ่านจากคลิปต้นแบบนี้ได้ว่า", Modifier.weight(1f, fill = false), style = Type.Sm.medium)
            SampleTag()
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            val spot = Traits.getOrNull(at)?.second
            NetImage(
                "/brand/tpl/full.jpg",
                Modifier.size(104.dp, 185.dp).clip(Corner.tile).drawWithContent {
                    drawContent()
                    val r = spot ?: return@drawWithContent
                    val by = 3.dp.toPx()
                    val box = Rect(r.left * size.width, r.top * size.height, r.right * size.width, r.bottom * size.height).inflate(by)
                    clipRect(box.left, box.top, box.right, box.bottom, ClipOp.Difference) { drawRect(Palette.Ink.copy(alpha = 0.5f)) }
                    drawRoundRect(Palette.Card, box.topLeft, box.size, CornerRadius(4.dp.toPx()), Stroke(2.dp.toPx()))
                },
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Traits.forEachIndexed { i, (text, where) ->
                    val on = at == i && where != null
                    Box(
                        Modifier.fillMaxWidth().background(Palette.NoteSky, Corner.tile)
                            .then(if (on) Modifier.border(1.5.dp, Palette.Ink, Corner.tile) else Modifier)
                            .then(if (where != null) Modifier.press(Corner.tile, label = "ดูว่าอยู่ตรงไหนของภาพ") { at = if (on) -1 else i } else Modifier)
                            .heightIn(min = if (where != null) 48.dp else 0.dp).padding(horizontal = 12.dp, vertical = 8.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) { Text(text, style = Type.Sm) }
                }
            }
        }
    }
}
