package com.edity.app.make.images

import android.net.Uri
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.edity.app.core.generated.Labels
import com.edity.app.core.media.pickMedia
import com.edity.app.core.upload.text
import com.edity.app.design.ButtonKind
import com.edity.app.design.ChipFlow
import com.edity.app.design.Corner
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityCard
import com.edity.app.design.EmptyState
import com.edity.app.design.Glyph
import com.edity.app.design.Hairline
import com.edity.app.design.Icon
import com.edity.app.design.Labelled
import com.edity.app.design.NetImage
import com.edity.app.design.OptionCard
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.Segmented
import com.edity.app.design.Text
import com.edity.app.design.TextArea
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.design.press
import com.edity.app.design.pressRow
import com.edity.app.make.cut.Ai
import com.edity.app.make.templates.look
import com.edity.app.make.templates.ratioOf
import kotlinx.coroutines.launch

/** What picture: drawn from words, changed from one that is here, or found in the free library */
@Composable
internal fun ImageForm() = EdityCard {
    val desk = ImageDesk
    val scope = rememberCoroutineScope()
    val bring = pickMedia(ActivityResultContracts.PickVisualMedia.ImageOnly) { photo -> photo.firstOrNull()?.let { scope.launch { desk.bring(it) } } }
    Segmented(listOf(ImageDesk.Work.Draw to "วาดใหม่", ImageDesk.Work.Edit to "แก้ภาพ", ImageDesk.Work.Find to "คลังภาพฟรี"), desk.work, { desk.work = it; desk.clearErrors() })
    Column(Modifier.padding(top = 18.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        when (desk.work) {
            ImageDesk.Work.Draw -> { Draw(); Engine() }
            ImageDesk.Work.Edit -> { Change(bring); if (desk.picture != null) Engine() }
            ImageDesk.Work.Find -> Find()
        }
    }
}

@Composable
private fun ColumnScope.Draw() {
    val desk = ImageDesk
    TextArea(desk.prompt, { desk.prompt = it; desk.missing = null }, label = "อธิบายภาพที่อยากได้ (ไทยหรืออังกฤษ)", placeholder = "เช่น หยดเซรั่มใสบนกระจก แสงเช้านุ่ม หรือ ผลราสป์เบอร์รีสดกับดอกกุหลาบชมพู", minLines = 3, maxLines = 8, maxLength = 400)
    ChipFlow(ImageWords.starters.map { it to it.label }, { it.prompt == desk.prompt }, {
        desk.prompt = it.prompt
        desk.style = it.style
        desk.aspect = it.aspect
        desk.clearErrors()
    })
    Labelled("สไตล์ภาพ") {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Labels.imageStudioStyles.forEach { (id, name) -> OptionCard(name, desk.style == id, { desk.style = id }, text = Labels.imageStudioStylesDesc[id]) }
        }
    }
    Labelled("สัดส่วนภาพ") {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ImageWords.shapes.chunked(2).forEach { pair ->
                Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) { pair.forEach { ShapeBox(it, desk.aspect == it.key, Modifier.weight(1f).fillMaxHeight()) { desk.aspect = it.key } } }
            }
        }
    }
}

/** a ratio, drawn to scale */
@Composable
private fun ShapeBox(shape: ImageWords.Shape, on: Boolean, modifier: Modifier, onClick: () -> Unit) = Column(
    modifier.clip(Corner.field).background(Palette.Card).border(1.5.dp, if (on) Palette.Ink else Palette.N200, Corner.field).press(Corner.field, role = Role.RadioButton, onClick = onClick).semantics { selected = on }.padding(horizontal = 8.dp, vertical = 14.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
) {
    val ratio = ratioOf(shape.key)
    val tall = if (ratio == 1f) 32.dp else if (ratio > 1) 30.dp else 40.dp
    Box(Modifier.height(44.dp).padding(bottom = 4.dp), contentAlignment = Alignment.Center) { Spacer(Modifier.size(tall * ratio, tall).background(if (on) Palette.Ink else Palette.N300, RoundedCornerShape(5.dp))) }
    Text(shape.name, style = Type.Sm.medium, align = TextAlign.Center)
    Text(shape.hint, style = Type.Xs, color = Palette.Ink2, align = TextAlign.Center)
}

@Composable
private fun ColumnScope.Change(onBring: () -> Unit) {
    val desk = ImageDesk
    val p = desk.picture ?: return EmptyState("เลือกรูปที่จะแก้", text = "รูปสินค้าหรือรูปที่ถ่ายไว้ ตัดพื้นหลัง เปลี่ยนฉาก หรือปรับแสงได้", icon = DuoIcon.Image, action = "เลือกรูปจากเครื่อง", onAction = onBring)
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        NetImage(Uri.fromFile(p.path).toString(), Modifier.size(64.dp), shape = Corner.tile, fill = Palette.N100)
        Text("แก้จากภาพนี้ ภาพเดิมยังอยู่ และจะได้ภาพใหม่เพิ่มอีกหนึ่งภาพ", Modifier.weight(1f), style = Type.Sm, color = Palette.Ink2)
    }
    PillButton("ใช้รูปจากเครื่อง", onBring, kind = ButtonKind.Line)
    TextArea(desk.change, { desk.change = it; desk.missing = null }, label = "อยากแก้ตรงไหน", placeholder = "เช่น เปลี่ยนพื้นหลังเป็นสีชมพูอ่อน หรือ ลบโลโก้มุมขวาออก", minLines = 2, maxLines = 6, maxLength = 300)
    Column {
        ImageWords.edits.forEachIndexed { i, e ->
            if (i > 0) Hairline()
            Row(Modifier.fillMaxWidth().pressRow { desk.change = e; desk.clearErrors() }.heightIn(min = 48.dp).padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(e, Modifier.weight(1f), style = Type.Sm, color = Palette.Ink2)
                Icon(Glyph.Plus, size = 16.dp, tint = Palette.Muted)
            }
        }
    }
}

@Composable
private fun Engine() = Labelled("ใช้ AI ตัวไหน") {
    val desk = ImageDesk
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ImageWords.engines.forEach { (id, name, text) ->
            val off = Ai.status != null && (if (id == "gemini") desk.can?.gemini else desk.can?.openai) != true
            OptionCard(name, desk.maker == id && !off, { desk.maker = id }, text = if (off) "ยังไม่ได้ตั้งค่าบนเซิร์ฟเวอร์" else text, enabled = !off)
        }
    }
}

@Composable
private fun ColumnScope.Find() {
    val desk = ImageDesk
    TextArea(desk.search, { desk.search = it; desk.missing = null }, label = "อยากได้ภาพอะไร", placeholder = "เช่น ขวดน้ำหอมสีชมพู, ดอกกุหลาบ", help = "ภาพถ่ายและภาพวาดที่ใช้ได้ฟรี ไม่ใช้โควตา ภาพจากคลังต้องใส่เครดิตใต้โพสต์", minLines = 1, maxLines = 4, maxLength = 120)
    Labelled("แนวภาพ") { ChipFlow(listOf("realistic", "cartoon").map { it to Labels.lookNames[it].orEmpty() }, { it == desk.look }, { desk.look = it }) }
}
