package com.edity.app.make.studio

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.edity.app.core.generated.ClarifyOption
import com.edity.app.core.generated.ClarifyQuestion
import com.edity.app.core.generated.ClarifySliderConfig
import com.edity.app.design.ChipFlow
import com.edity.app.design.Corner
import com.edity.app.design.Glyph
import com.edity.app.design.Icon
import com.edity.app.design.LinkButton
import com.edity.app.design.NetImage
import com.edity.app.design.OptionCard
import com.edity.app.design.Palette
import com.edity.app.design.Slider
import com.edity.app.design.Tag
import com.edity.app.design.TagTone
import com.edity.app.design.Text
import com.edity.app.design.TextArea
import com.edity.app.design.Tick
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.design.press
import com.edity.app.make.cut.CutQuestions
import com.edity.app.make.cut.anchor
import com.edity.app.make.cut.picks
import com.edity.app.make.cut.short
import com.edity.app.make.cut.text
import com.edity.app.make.cut.withoutPictographs
import com.edity.app.make.cut.zone

/** The right control for a question: a scale with named parts, chips, pictures or cards, and one's own words beside them */
@Composable
internal fun QuestionAnswer(q: CutQuestions, one: ClarifyQuestion) {
    val scale = one.slider
    if (one.inputType == "slider" && scale != null) return ScaleAnswer(scale, q.level(one)) { q.set(one, it) }
    val offered = q.offered(one)
    val picks = q.picks(one)
    val several = one.inputType == "multi"
    var writing by rememberSaveable(one.id) { mutableStateOf(false) }
    when {
        several -> ChipFlow(offered.map { it.id to withoutPictographs(it.label) }, { it in picks }, { q.flip(one, it) })
        offered.any { it.preview != null || it.previews != null } -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            offered.chunked(2).forEach { pair ->
                Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { o -> PictureAnswer(o, q.picture(one, o), o.id in picks, Modifier.weight(1f).fillMaxHeight()) { writing = false; q.pick(one, o.id) } }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
        else -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            offered.forEach { o -> OptionCard(withoutPictographs(o.label), o.id in picks, { writing = false; q.pick(one, o.id) }, text = withoutPictographs(o.desc).ifEmpty { null }, foot = if (o.recommended) "แนะนำ" else null) }
        }
    }
    if (writing || q.isOwn(one) || q.typed(one).isNotEmpty()) TextArea(
        q.typed(one), { q.type(one, it) }, label = if (several) "ระบุเพิ่มเติมสำหรับข้อนี้" else "กำหนดคำตอบเอง",
        placeholder = if (several) "พิมพ์สิ่งที่อยากเน้นเพิ่มในข้อนี้ได้เลย" else "พิมพ์ความต้องการของคุณสำหรับข้อนี้ เช่น วางมุมขวาบนตอนพูดถึงผิวดี",
        minLines = 1, maxLines = 4,
    ) else LinkButton(if (several) "พิมพ์เพิ่มเติมเอง" else "อื่น ๆ / พิมพ์คำตอบเอง", { writing = true; if (!several) q.pick(one, CutQuestions.OWN) }, Modifier.offset(x = (-8).dp).heightIn(min = 48.dp))
}

/** a range whose parts have names; a press on a name jumps there */
@Composable
private fun ScaleAnswer(scale: ClarifySliderConfig, value: Double, onChange: (Double) -> Unit) {
    val zone = scale.zone(value)
    val name = withoutPictographs(zone?.label.orEmpty())
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(name, Modifier.weight(1f, fill = false), style = Type.Base.medium)
            if (zone?.recommended == true) Tag("แนะนำ", tone = TagTone.Sky)
        }
        Slider(
            value.toFloat(), { onChange(it.toDouble()) }, name, range = scale.min.toFloat()..scale.max.coerceAtLeast(scale.min + 1).toFloat(),
            step = if (scale.step > 0) scale.step.toFloat() else 1f, valueText = scale.text(value), showLabel = false,
        )
        ChipFlow(scale.zones.indices.map { it to "${scale.text(scale.anchor(it))} ${withoutPictographs(scale.zones[it].label)}" }, { scale.zones[it] == zone }, { onChange(scale.anchor(it)) })
        if (zone != null && zone.desc.isNotBlank()) {
            val span = if (zone.min == zone.max) scale.text(zone.min) else "${short(zone.min)}–${scale.text(zone.max)}"
            Text(
                buildAnnotatedString {
                    withStyle(SpanStyle(fontWeight = FontWeight.Medium, color = Palette.Ink)) { append("ช่วง $span ($name): ") }
                    append(withoutPictographs(zone.desc))
                },
                Modifier.fillMaxWidth().background(Palette.Card, Corner.field).padding(14.dp), style = Type.Sm, color = Palette.Ink2,
            )
        }
    }
}

@Composable
private fun PictureAnswer(option: ClarifyOption, picture: String?, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Column(modifier.clip(Corner.field).background(Palette.Card).border(1.5.dp, if (on) Palette.Ink else Palette.N200, Corner.field).press(Corner.field, role = Role.RadioButton, onClick = onClick).semantics { selected = on }) {
        Box(Modifier.fillMaxWidth().aspectRatio(1f).background(Palette.N200), contentAlignment = Alignment.Center) {
            if (picture.isNullOrEmpty()) Icon(Glyph.Close, size = 28.dp, tint = Palette.N400) else NetImage(picture, Modifier.fillMaxSize(), scale = ContentScale.Fit)
            if (on) Tick(Modifier.align(Alignment.TopEnd).padding(9.dp))
        }
        Column(Modifier.padding(12.dp)) {
            Text(withoutPictographs(option.label), style = Type.Sm.medium)
            if (option.recommended) Text("แนะนำ", style = Type.Xs.medium, color = Palette.SkyDeep)
            if (option.desc.isNotBlank()) Text(withoutPictographs(option.desc), style = Type.Xs, color = Palette.Ink2, maxLines = 2)
        }
    }
}
