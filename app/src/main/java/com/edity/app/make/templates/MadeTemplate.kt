package com.edity.app.make.templates

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.dp
import com.edity.app.core.generated.Labels
import com.edity.app.core.generated.TemplateSlot
import com.edity.app.core.generated.TemplateSpec
import com.edity.app.core.session.Session
import com.edity.app.design.AskDialog
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.CardHead
import com.edity.app.design.Corner
import com.edity.app.design.EdityCard
import com.edity.app.design.EdityTextField
import com.edity.app.design.Glyph
import com.edity.app.design.Heading
import com.edity.app.design.Labelled
import com.edity.app.design.LinkButton
import com.edity.app.design.NumberText
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.Segmented
import com.edity.app.design.SideScroll
import com.edity.app.design.Text
import com.edity.app.design.TextArea
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.make.cut.sellsHere
import com.edity.app.nav.LocalNav
import com.edity.app.shared.Facts
import java.util.Locale
import kotlin.math.roundToInt

/** what the AI laid out, shot by shot, with a line to have it changed */
@Composable
internal fun MadeTemplate(spec: TemplateSpec, onChange: () -> Unit) = EdityCard {
    val maker = TemplateMaker
    var clearing by rememberSaveable { mutableStateOf(false) }
    AskDialog(clearing, { clearing = false }, "ล้างเทมเพลตนี้ไหม", "ล้างเทมเพลตนี้", { clearing = false; maker.clear() }, kind = ButtonKind.Danger, cancel = "เก็บไว้")
    Column(Modifier.alpha(if (maker.busy == TemplateMaker.Busy.Making) 0.5f else 1f), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f)) {
                Heading("${spec.slots.size} ช่อง ${spec.seconds.roundToInt()} วินาที")
                Facts("หมวด${Labels.templateCategories[spec.category].orEmpty()}", spec.song, "โทน${spec.look}", modifier = Modifier.padding(top = 4.dp))
            }
            LinkButton("ล้าง", { clearing = true }, enabled = maker.busy == null)
        }
        SideScroll {
            itemsIndexed(spec.slots) { i, s ->
                Column(Modifier.width(136.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SlotFace(i, s, Modifier.fillMaxWidth().aspectRatio(ratioOf(spec.aspectRatio)))
                    NumberText("${String.format(Locale.US, "%.1f", s.duration)} วิ", style = Type.Sm, color = Palette.Ink2)
                    spec.texts.filter { it.slot.toInt() == i }.forEach { Text(it.text, Modifier.background(Palette.N100, Corner.tag).padding(horizontal = 8.dp, vertical = 4.dp), style = Type.Xs) }
                }
            }
        }
        TextArea(maker.tweak, { maker.tweak = it; maker.missing = null }, label = "ปรับต่อ", placeholder = "เช่น เพิ่มช่องโชว์ราคา ตัดให้เหลือ 15 วิ", minLines = 1, maxLines = 4, enabled = maker.busy == null)
        PillButton("ปรับ", onChange, kind = ButtonKind.Line, enabled = maker.busy == null, glyph = Glyph.Refresh)
    }
}

/** an empty slot: its number, what to film and how */
@Composable
private fun SlotFace(i: Int, slot: TemplateSlot, modifier: Modifier) = Column(modifier.background(if (i % 2 == 1) Palette.N100 else Palette.NoteSky, Corner.field).padding(12.dp)) {
    NumberText("${i + 1}", style = Type.Xl3)
    Spacer(Modifier.weight(1f))
    Text(slot.label, style = Type.Sm.medium, maxLines = 4)
    if (slot.hint.isNotBlank()) Text(slot.hint, style = Type.Xs, color = Palette.Ink2, maxLines = 3)
}

/** kept for oneself, or put up for others */
@Composable
internal fun PublishTemplate(onPublish: (Boolean) -> Unit) = EdityCard {
    val nav = LocalNav.current
    val maker = TemplateMaker
    val still = maker.busy == null
    CardHead("ใช้เองหรือเผยแพร่")
    Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        EdityTextField(maker.title, { maker.title = it }, label = "ชื่อเทมเพลต", maxLength = 40, enabled = still)
        TextArea(maker.about, { maker.about = it }, label = "เหมาะกับคลิปแบบไหน", minLines = 1, maxLines = 4, maxLength = 160, enabled = still)
        if (sellsHere) Labelled("ใครใช้ได้") { Segmented(listOf(false to "ทุกคน ฟรี", true to "พรีเมียม"), maker.premium, { maker.premium = it }) }
        if (sellsHere && maker.premium) Text("คนที่ใช้แพ็กเกจฟรีปลดล็อกด้วยเครดิต สมาชิก Pro ใช้ได้เลย คุณได้ส่วนแบ่งเป็นเงินตามจำนวนสมาชิก Pro ที่ใช้เทมเพลตนี้ตัดคลิปจนเสร็จในแต่ละเดือน", style = Type.Sm, color = Palette.Ink2)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (!Session.signedIn) PillButton("เข้าสู่ระบบเพื่อเผยแพร่", { nav.withAccount("เผยแพร่เทมเพลต") { } }, Modifier.fillMaxWidth(), kind = ButtonKind.Line, size = ButtonSize.Large)
            else {
                PillButton(
                    if (maker.busy == TemplateMaker.Busy.Publishing) "กำลังเผยแพร่" else if (maker.premium && sellsHere) "เผยแพร่แบบพรีเมียม" else "เผยแพร่ให้ใช้ฟรี", { onPublish(true) },
                    Modifier.fillMaxWidth(), kind = ButtonKind.Line, size = ButtonSize.Large, enabled = still, busy = maker.busy == TemplateMaker.Busy.Publishing,
                )
                PillButton(if (maker.busy == TemplateMaker.Busy.Keeping) "กำลังเก็บ" else "เก็บไว้ใช้เอง", { onPublish(false) }, Modifier.fillMaxWidth(), kind = ButtonKind.Quiet, enabled = still, busy = maker.busy == TemplateMaker.Busy.Keeping)
            }
        }
    }
}
