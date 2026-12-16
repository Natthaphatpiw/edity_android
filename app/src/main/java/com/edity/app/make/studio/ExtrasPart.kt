package com.edity.app.make.studio

import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.edity.app.core.generated.MediaAsset
import com.edity.app.core.media.pickFiles
import com.edity.app.core.media.pickMedia
import com.edity.app.design.BottomSheet
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.Corner
import com.edity.app.design.DuoIcon
import com.edity.app.design.Glyph
import com.edity.app.design.Hairline
import com.edity.app.design.Icon
import com.edity.app.design.IconTile
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.Spinner
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.design.press
import com.edity.app.make.cut.Ai
import com.edity.app.make.cut.AiStatus
import com.edity.app.make.cut.CutDesk
import com.edity.app.make.cut.CutOrder
import com.edity.app.make.cut.credits
import com.edity.app.make.images.ImagePickSheet
import com.edity.app.nav.LocalNav

/** Pictures and second clips Edity may place, each with a note on where it goes */
@Composable
internal fun ExtrasPart() {
    val nav = LocalNav.current
    val order = CutDesk.order
    var placing by remember { mutableStateOf<Placing?>(null) }
    var making by rememberSaveable { mutableStateOf(false) }
    val ask = { new: List<MediaAsset> -> placing = Placing(new.map { it.id }, editing = false) }
    val pickPictures = pickMedia(PickVisualMedia.ImageOnly, CutOrder.PICTURES) { CutDesk.addPictures(it, ask) }
    val pickExtras = pickMedia(PickVisualMedia.VideoOnly, CutOrder.EXTRAS) { CutDesk.addExtras(it, ask) }
    val browseExtras = pickFiles("video/*", several = true) { CutDesk.addExtras(it, ask) }

    Column {
        Titled("ใส่เพิ่มได้", "ไม่บังคับ")
        Tray(DuoIcon.Image, "รูปภาพประกอบ", "รูปสินค้าหรือรีวิว สูงสุด ${CutOrder.PICTURES} รูป บอกจุดที่อยากให้วางได้", pictureInfo(), order.pictures, CutDesk.coming("pictures"), CutOrder.PICTURES, { placing = Placing(listOf(it.id), editing = true) }) {
            PillButton("อัปโหลดรูป", pickPictures, kind = ButtonKind.Line, size = ButtonSize.Small)
            PillButton("สร้างภาพด้วย AI", { nav.withAccount("สร้างภาพด้วย AI") { making = true } }, kind = ButtonKind.Line, size = ButtonSize.Small)
        }
        Hairline()
        Tray(DuoIcon.Overlay, "คลิปฟุตเทจรอง (B-roll / ซ้อนจอ)", "คลิปสาธิตหรือคลิปสินค้า สูงสุด ${CutOrder.EXTRAS} คลิป บอกช่วงเวลาและวิธีวางได้", extraInfo(), order.extras, CutDesk.coming("extras"), CutOrder.EXTRAS, { placing = Placing(listOf(it.id), editing = true) }) {
            PillButton("ใส่คลิปรอง", pickExtras, kind = ButtonKind.Line, size = ButtonSize.Small)
            PillButton("จากแอปไฟล์", browseExtras, kind = ButtonKind.Line, size = ButtonSize.Small)
        }
    }
    PlacingSheet(placing) { placing = null }
    ImagePickSheet(making, CutOrder.PICTURES - order.pictures.size, { making = false }) { making = false; CutDesk.addPictures(it, ask) }
}

private fun pictureInfo(): String {
    val c = Ai.typical?.pictures
    return "ให้ Edity อ่านและวางรูปให้ตรงจังหวะคำพูด ใช้เครดิตมากกว่าตัดคลิปอย่างเดียว" + more(c, "เมื่อใส่ 1 รูป", "รูป") +
        "\n\nพิมพ์คำสั่งบอกช่วงเวลาที่จะวางแต่ละรูปได้ หรือสร้างภาพใหม่ด้วย AI ก่อนนำมาใส่"
}

private fun extraInfo(): String {
    val c = Ai.typical?.overlays
    return "การวิเคราะห์และวางคลิปฟุตเทจรองใช้เครดิตมากกว่าตัดคลิปหลักอย่างเดียว เพราะ AI ต้องดูเนื้อหาในคลิปรองเพื่อจับจังหวะให้ตรงคำพูด" + more(c, "สำหรับ 1 คลิป", "คลิป") +
        "\n\nถ้าอยากประหยัดเครดิต ตัดคลิปหลักก่อนแล้วค่อยลากคลิปรองวางใน Editor เองได้ฟรี"
}

private fun more(c: AiStatus.PerFile?, one: String, unit: String): String {
    val all = c?.max?.toInt() ?: 0
    if (c == null || c.credits(1) == 0 || all == 0) return ""
    return " เพิ่มราว ${c.credits(1)} เครดิต$one และราว ${c.credits(all)} เครดิตเมื่อใส่ครบ $all $unit"
}

@Composable
private fun Tray(icon: DuoIcon, title: String, sub: String, info: String, items: List<MediaAsset>, coming: Int, most: Int, onNote: (MediaAsset) -> Unit, buttons: @Composable FlowRowScope.() -> Unit) {
    var told by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            IconTile(icon)
            Column(Modifier.weight(1f)) {
                Text(title, style = Type.Base.medium)
                Text(if (items.isEmpty()) sub else "แตะที่ไฟล์เพื่อบอกว่าอยากให้วางตรงไหน ${items.size} จาก $most", style = Type.Sm, color = Palette.Ink2)
            }
            Box(Modifier.size(48.dp).press(Corner.pill) { told = true }.semantics { contentDescription = "เครดิตที่ใช้ของ$title" }, contentAlignment = Alignment.Center) { Icon(Glyph.Info, size = 20.dp, tint = Palette.Muted) }
        }
        items.forEach { FileRow(it, { onNote(it) }) { CutDesk.remove(it) } }
        if (coming > 0) Row(Modifier.fillMaxWidth().background(Palette.N100, Corner.field).padding(18.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Spinner(size = 20.dp)
            Text("กำลังเตรียมไฟล์", style = Type.Sm, color = Palette.Ink2)
        }
        if (items.size + coming < most) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = buttons)
    }
    BottomSheet(told, { told = false }, title) { Text(info, color = Palette.N700) }
}

@Composable
private fun FileRow(file: MediaAsset, onNote: () -> Unit, onRemove: () -> Unit) {
    Row(Modifier.fillMaxWidth().background(Palette.N100, Corner.field), verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1f).press(Corner.field, label = "บอกตำแหน่งที่จะวาง", onClick = onNote).padding(8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            FileFace(file, Modifier.size(56.dp), shape = Corner.tile)
            Column(Modifier.weight(1f)) {
                Text(file.name, style = Type.Sm.medium, maxLines = 1)
                val note = file.userPrompt.orEmpty()
                Text(note.ifEmpty { "บอกตำแหน่งที่จะวาง" }, style = Type.Sm, color = if (note.isEmpty()) Palette.SkyDeep else Palette.Ink2, maxLines = 2)
            }
        }
        CrossButton("เอา ${file.name} ออก", onRemove)
    }
}
