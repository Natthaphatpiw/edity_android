package com.edity.app.editor.timeline

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.edity.app.design.Menu
import com.edity.app.design.MenuItem
import com.edity.app.design.Palette
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.design.press
import com.edity.app.design.tabular
import com.edity.app.editor.engine.TimeScale
import com.edity.app.editor.room.EditorModel
import com.edity.app.editor.room.EditorPanel
import com.edity.app.editor.room.addMarker
import com.edity.app.editor.room.copy
import com.edity.app.editor.room.cut
import com.edity.app.editor.room.cutOut
import com.edity.app.editor.room.delete
import com.edity.app.editor.room.duplicate
import com.edity.app.editor.room.freeze
import com.edity.app.editor.room.jump
import com.edity.app.editor.room.mirror
import com.edity.app.editor.room.mute
import com.edity.app.editor.room.open
import com.edity.app.editor.room.openCrop
import com.edity.app.editor.room.openSpeed
import com.edity.app.editor.room.paste
import com.edity.app.editor.room.rotate
import com.edity.app.editor.room.split
import kotlinx.coroutines.launch

private enum class Tone { Plain, Ink, Red }
private val scales = listOf(120.0, 60.0, 10.0, 1.0, 0.1, 0.01, 0.001, 0.0001, 0.00001, 0.000001)

/** The tiles under the rows: what can be done at the playhead and with the picked clip */
@Composable
internal fun ClipActions(model: EditorModel, state: TimelineState, modifier: Modifier = Modifier) {
    val picked = model.selection.isNotEmpty()
    val scope = rememberCoroutineScope()
    var freezing by remember { mutableStateOf(false) }
    Row(modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp), Arrangement.spacedBy(8.dp)) {
        if (model.clip != null) Tile(ActionGlyph.Settings, "ปรับแต่ง", tone = Tone.Ink) { model.open(model.tab) }
        Tile(ActionGlyph.Split, "แยก", "ตัดคลิปที่หัวอ่าน") { model.split() }
        Tile(ActionGlyph.Trash, "ลบ", tone = Tone.Red, enabled = picked) { model.delete() }
        Tile(ActionGlyph.Twice, "ทำสำเนา", enabled = picked) { model.duplicate() }
        Tile(ActionGlyph.Speed, "ความเร็ว") { model.openSpeed() }
        Tile(ActionGlyph.CutLeft, "ตัดซ้าย", "ตัดทิ้งด้านซ้ายของหัวอ่าน") { model.cut(left = true) }
        Tile(ActionGlyph.CutRight, "ตัดขวา", "ตัดทิ้งด้านขวาของหัวอ่าน") { model.cut(left = false) }
        Tile(ActionGlyph.Mute, "ปิดเสียง", "ปิดหรือเปิดเสียงของคลิป") { model.mute() }
        Tile(ActionGlyph.Freeze, "หยุดภาพ", "หยุดภาพ 3 วินาทีที่หัวอ่าน", enabled = !freezing) {
            freezing = true
            scope.launch { try { model.freeze() } finally { freezing = false } }
        }
        Tile(ActionGlyph.Rotate, "หมุน", "หมุน 90 องศา") { model.rotate() }
        Tile(ActionGlyph.Mirror, "กลับด้าน", "กลับด้านซ้ายขวา") { model.mirror() }
        Tile(ActionGlyph.Crop, "ครอป", "ครอปภาพ") { model.openCrop() }
        Tile(ActionGlyph.Flag, "ปักหมุด", "ปักหมุดที่หัวอ่าน") { model.addMarker() }
        Tile(ActionGlyph.Copy, "คัดลอก", enabled = picked) { model.copy() }
        Tile(ActionGlyph.CutOut, "ตัดไปวาง", "ตัดไปวางที่อื่น", enabled = picked) { model.cutOut() }
        Tile(ActionGlyph.Paste, "วาง", "วางที่หัวอ่าน", enabled = model.clipboard.isNotEmpty()) { model.paste() }
        Tile(ActionGlyph.Several, "เลือกหลายชิ้น", on = model.choosing) {
            model.choosing = !model.choosing
            if (!model.choosing && model.selection.size > 1) model.select(emptyList())
        }
        if (model.choosing) Tile(ActionGlyph.Several, "เลือกทั้งหมด") { model.select(model.project.clips.map { it.id }) }
        Tile(ActionGlyph.Blade, "ใบมีด", "ใบมีด แตะตรงไหนตัดตรงนั้น", on = model.blade) { model.blade = !model.blade }
        Tile(ActionGlyph.Magnet, "ดูดขอบ", "ดูดเข้าหาขอบคลิปและหัวอ่าน", on = model.snapping) { model.snapping = !model.snapping }
        Tile(ActionGlyph.Close, "ชิดกันเอง", "แทร็กหลักชิดกันเอง ไม่เหลือช่องว่าง", on = model.magnet) { model.magnet = !model.magnet }
        Tile(ActionGlyph.FrameBack, "ถอยเฟรม", "ถอยหนึ่งเฟรม") { model.step(-1) }
        Tile(ActionGlyph.FrameOn, "ไปหนึ่งเฟรม", "ไปข้างหน้าหนึ่งเฟรม") { model.step(1) }
        Tile(ActionGlyph.EdgeBack, "จุดตัดก่อน", "ไปจุดตัดก่อนหน้า") { model.jump(false) }
        Tile(ActionGlyph.EdgeOn, "จุดตัดถัดไป") { model.jump(true) }
        Tile(ActionGlyph.Fit, "พอดีจอ", "ให้ทั้งคลิปพอดีความกว้างจอ") { model.showAll(state) }
        Scale(model)
        Tile(ActionGlyph.List, "รายละเอียด", "รายละเอียดโปรเจกต์") { model.panel = EditorPanel.Project }
    }
}

@Composable
private fun Scale(model: EditorModel) {
    var open by remember { mutableStateOf(false) }
    Box {
        val now = "ขีดละ ${TimeScale.label(TimeScale.tick(model.pps).step)}"
        Tile(ActionGlyph.Ruler, now, "ความละเอียดของเวลา ตอนนี้$now") { open = true }
        Menu(open, { open = false }, scales.map { step -> MenuItem("ขีดละ ${TimeScale.label(step)}") { model.pps = scaleFor(step) } })
    }
}

/** the closest zoom that shows ticks of [step] */
private fun scaleFor(step: Double): Double {
    val room = 54 + TimeScale.decimals(step).let { if (it > 0) 6 + it * 7.5 else 0.0 }
    return TimeScale.clamp(room / step * 1.02)
}

@Composable
private fun Tile(glyph: ActionGlyph, label: String, hint: String = label, tone: Tone = Tone.Plain, on: Boolean? = null, enabled: Boolean = true, onClick: () -> Unit) {
    val dark = tone == Tone.Ink || on == true
    val shape = RoundedCornerShape(18.dp)
    val tint = if (dark) Color.White else if (tone == Tone.Red) Palette.Bad else Palette.Ink
    Column(
        Modifier.alpha(if (enabled) 1f else 0.4f).background(if (dark) Palette.Ink else if (tone == Tone.Red) Palette.BadTint else Palette.N100, shape)
            .press(shape, enabled = enabled, onInk = dark, onClick = onClick)
            .clearAndSetSemantics { contentDescription = hint; if (on != null) selected = on }
            .defaultMinSize(68.dp, 62.dp).padding(horizontal = 8.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically), horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ActionIcon(glyph, tint)
        Text(label, style = Type.Xs.medium.tabular, color = tint, maxLines = 1)
    }
}
