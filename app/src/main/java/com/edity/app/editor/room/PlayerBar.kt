package com.edity.app.editor.room

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.edity.app.design.AskDialog
import com.edity.app.design.Corner
import com.edity.app.design.EdityTextField
import com.edity.app.design.Glyph
import com.edity.app.design.Menu
import com.edity.app.design.MenuItem
import com.edity.app.design.Palette
import com.edity.app.design.RoundIconButton
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.design.press
import com.edity.app.design.raised
import com.edity.app.design.semibold
import com.edity.app.design.tabular
import com.edity.app.editor.engine.TimeScale
import com.edity.app.editor.timeline.ActionGlyph
import com.edity.app.editor.timeline.ActionIcon

/** Under the picture: play, the clock, the frame's shape, safe zones and the whole screen */
@Composable
internal fun PlayerBar(model: EditorModel, full: Boolean, onFull: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val ink = if (full) Color.White else Palette.Ink
    BoxWithConstraints(modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
        val wide = maxWidth >= 560.dp
        // in a narrow half of an open fold the safe zones step aside before the clock is cut
        val measurer = rememberTextMeasurer()
        val density = LocalDensity.current
        fun wide(text: String) = with(density) { measurer.measure(text, Type.Row.tabular, maxLines = 1).size.width.toDp() }
        val safe = maxWidth >= 220.dp + wide(TimeScale.clock(model.time, TimeScale.tick(model.pps).decimals)) + wide("9:16") + wide("เซฟโซน")
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
            RoundIconButton(if (model.playing) "หยุด" else "เล่น", { model.toggle() }, glyph = if (model.playing) Glyph.Pause else Glyph.Play)
            PlayerClock(model, ink, Modifier.weight(1f))
            if (wide) {
                Bare(ActionGlyph.FrameBack, "ถอยหนึ่งเฟรม", ink) { model.step(-1) }
                Bare(ActionGlyph.FrameOn, "ไปข้างหน้าหนึ่งเฟรม", ink) { model.step(1) }
            }
            if (!full) {
                ShapeMenu(model)
                if (safe && model.project.aspectRatio == "9:16") SafeMenu(model)
            }
            Bare(if (full) ActionGlyph.Small else ActionGlyph.Whole, if (full) "ออกจากเต็มจอ" else "ดูเต็มจอ", ink) { onFull(!full) }
        }
    }
}

@Composable
private fun Bare(glyph: ActionGlyph, label: String, ink: Color, onClick: () -> Unit) =
    Box(Modifier.size(48.dp).press(Corner.pill, onInk = ink == Color.White, onClick = onClick).clearAndSetSemantics { contentDescription = label }, contentAlignment = Alignment.Center) { ActionIcon(glyph, ink, size = 22.dp) }

/** The moment under the playhead, with as many digits as the ruler. A tap lets one type an exact moment */
@Composable
private fun PlayerClock(model: EditorModel, ink: Color, modifier: Modifier) {
    var asking by rememberSaveable { mutableStateOf(false) }
    var typed by rememberSaveable { mutableStateOf("") }
    var wrong by rememberSaveable { mutableStateOf(false) }
    val digits = TimeScale.tick(model.pps).decimals
    val now = TimeScale.clock(model.time, digits)
    val all = TimeScale.clock(model.length)
    fun go() {
        val t = TimeScale.parse(typed)
        if (t == null) wrong = true else { model.seek(t); asking = false }
    }
    BoxWithConstraints(
        modifier.press(Corner.pill, onInk = ink == Color.White) {
            model.pause()
            typed = ""
            wrong = false
            asking = true
        }.semantics { contentDescription = "เวลาปัจจุบัน $now จาก $all กดเพื่อพิมพ์เวลาที่จะไป" }.heightIn(min = 48.dp).padding(horizontal = 6.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        val measurer = rememberTextMeasurer()
        val both = with(LocalDensity.current) { measurer.measure("$now / $all", Type.Row.medium.tabular, maxLines = 1).size.width.toDp() } <= maxWidth
        Text(buildAnnotatedString {
            withStyle(SpanStyle(fontWeight = FontWeight.Medium, color = ink)) { append(now) }
            // a clock with many digits needs the room of the length
            if (digits < 3 && both) withStyle(SpanStyle(color = if (ink == Color.White) Palette.N300 else Palette.Muted)) { append(" / $all") }
        }, Modifier.clearAndSetSemantics { }, style = Type.Row.tabular, maxLines = 1)
    }
    AskDialog(asking, { asking = false }, "ไปที่เวลา", "ไป", ::go, text = "พิมพ์ได้ละเอียดถึง 0.000001 วินาที เช่น 4.25 หรือ 1:02.5") {
        EdityTextField(typed, { typed = it; wrong = false }, Modifier.typeAtOnce(), placeholder = TimeScale.clock(model.time, maxOf(2, digits)), error = if (wrong) "พิมพ์เวลาแบบ 4.25 หรือ 1:02.5" else null, keyboard = KeyboardType.Ascii, ime = ImeAction.Go, onIme = ::go, maxLength = 20)
    }
}

@Composable
private fun ShapeMenu(model: EditorModel) {
    var open by remember { mutableStateOf(false) }
    val now = model.project.aspectRatio
    Box {
        Box(Modifier.raised(Corner.pill).press(Corner.pill) { open = true }.semantics { contentDescription = "สัดส่วนภาพ"; stateDescription = now }.heightIn(min = 48.dp).padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
            Text(now, style = Type.Sm.medium.tabular, maxLines = 1)
        }
        Menu(open, { open = false }, FrameShape.all.map { s -> MenuItem(s.label, glyph = if (s.shape == now) Glyph.Check else null) { model.commit { it.copy(aspectRatio = s.shape) } } })
    }
}

@Composable
private fun SafeMenu(model: EditorModel) {
    var open by remember { mutableStateOf(false) }
    val now = model.safeView
    Box {
        Box(Modifier.press(Corner.pill) { open = true }.semantics { contentDescription = "แสดงเซฟโซน"; stateDescription = now?.label ?: "ไม่แสดง" }.heightIn(min = 48.dp).padding(horizontal = 6.dp), contentAlignment = Alignment.Center) {
            Text("เซฟโซน", Modifier.clearAndSetSemantics { }, style = if (now == null) Type.Sm else Type.Sm.semibold, color = if (now == null) Palette.N700 else Palette.SkyDeep, maxLines = 1)
        }
        Menu(open, { open = false }, SafeView.entries.map { v -> MenuItem(v.label, glyph = if (v == now) Glyph.Check else null) { model.safeView = v } } + MenuItem("ไม่แสดง", glyph = if (now == null) Glyph.Check else null) { model.safeView = null })
    }
}
