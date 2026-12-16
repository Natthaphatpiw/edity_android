package com.edity.app.editor.clip

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.edity.app.core.generated.Clip
import com.edity.app.core.generated.FilterSettings
import com.edity.app.core.generated.HueShift
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.Chip
import com.edity.app.design.PillButton
import com.edity.app.editor.EditorCatalog
import com.edity.app.editor.engine.FirstKey
import com.edity.app.editor.engine.PlainLook
import com.edity.app.editor.engine.firstMask
import com.edity.app.editor.engine.look
import com.edity.app.editor.panels.ChipWrap
import com.edity.app.editor.panels.ColourPick
import com.edity.app.editor.panels.PanelHint
import com.edity.app.editor.panels.PanelPart
import com.edity.app.editor.panels.PanelSwitch
import com.edity.app.editor.panels.Shown
import com.edity.app.editor.room.EditorModel
import kotlin.math.abs
import kotlin.math.roundToInt

/** so close to nothing that it is nothing */
private fun some(v: Double) = v.takeIf { abs(it) >= 0.01 }

/** Colour and light, the curve, one family of colours at a time, the green screen and the mask */
@Composable
internal fun AdjustTab(model: EditorModel, clip: Clip) {
    val f = clip.look
    PanelPart("ฟิลเตอร์สำเร็จรูป", action = if (f.copy(preset = "none") != PlainLook) "คืนค่าเดิม" else null, onAction = { model.change(clip.id) { it.copy(filter = PlainLook) } }) {
        ChipWrap { EditorCatalog.looks.forEach { l -> Chip(l.label, f.preset == l.id, { model.change(clip.id) { it.copy(filter = l.filter) } }) } }
    }
    PanelPart("แสง") {
        LookSlider(model, clip, "ความสว่าง", f.brightness, 0.5..1.6, shown = { Shown.signed(it - 1) }) { k, v -> k.copy(brightness = v) }
        LookSlider(model, clip, "คอนทราสต์", f.contrast, 0.5..1.6, shown = { Shown.signed(it - 1) }) { k, v -> k.copy(contrast = v) }
        LookSlider(model, clip, "ส่วนสว่าง", f.highlights ?: 0.0, -1.0..1.0, shown = Shown.signed) { k, v -> k.copy(highlights = some(v)) }
        LookSlider(model, clip, "ส่วนมืด", f.shadows ?: 0.0, -1.0..1.0, shown = Shown.signed) { k, v -> k.copy(shadows = some(v)) }
        LookSlider(model, clip, "ซีดจาง", f.fade ?: 0.0, 0.0..1.0, shown = Shown.whole) { k, v -> k.copy(fade = some(v)) }
        LookSlider(model, clip, "ขอบมืด", f.vignette, 0.0..1.0, shown = Shown.whole) { k, v -> k.copy(vignette = v) }
    }
    PanelPart("สี") {
        LookSlider(model, clip, "ความสด", f.saturation, 0.0..2.0, shown = { Shown.signed(it - 1) }) { k, v -> k.copy(saturation = v) }
        LookSlider(model, clip, "เย็น–อุ่น", f.temperature, -1.0..1.0, shown = Shown.signed) { k, v -> k.copy(temperature = v) }
        LookSlider(model, clip, "เขียว–ชมพู", f.tint ?: 0.0, -1.0..1.0, shown = Shown.signed) { k, v -> k.copy(tint = some(v)) }
        LookSlider(model, clip, "เฉดสี", f.hue ?: 0.0, -180.0..180.0, 1.0, Shown.degrees) { k, v -> k.copy(hue = v.takeIf { abs(it) >= 1 }) }
    }
    PanelPart("ความคมและเนื้อภาพ") {
        LookSlider(model, clip, "คมชัด", f.sharpen ?: 0.0, 0.0..1.0, shown = Shown.whole) { k, v -> k.copy(sharpen = some(v)) }
        LookSlider(model, clip, "เกรนฟิล์ม", f.grain ?: 0.0, 0.0..1.0, shown = Shown.whole) { k, v -> k.copy(grain = some(v)) }
        LookSlider(model, clip, "เบลอ", f.blur, 0.0..20.0, 0.5, Shown.tenth) { k, v -> k.copy(blur = v) }
    }
    CurvePart(model, clip)
    FamiliesPart(model, clip)
    GreenScreenPart(model, clip)
    MaskPart(model, clip)
}

@Composable
private fun LookSlider(model: EditorModel, clip: Clip, label: String, value: Double, range: ClosedFloatingPointRange<Double>, step: Double = 0.01, shown: (Double) -> String, write: (FilterSettings, Double) -> FilterSettings) =
    ClipSlider(model, clip, label, value, range, step, shown) { c, v -> c.copy(filter = write(c.look, v).copy(preset = "custom")) }

private val families = listOf("red" to "แดง", "yellow" to "เหลือง", "green" to "เขียว", "cyan" to "ฟ้าอมเขียว", "blue" to "น้ำเงิน", "magenta" to "ม่วงชมพู")
private fun moved(s: HueShift?) = s != null && (abs(s.hue) >= 0.01 || abs(s.sat) >= 0.01 || abs(s.lum) >= 0.01)

/** One family of colours: its shade, how strong and how light */
@Composable
private fun FamiliesPart(model: EditorModel, clip: Clip) {
    var family by rememberSaveable { mutableStateOf("red") }
    val all = clip.look.hsl
    val now = all?.get(family) ?: HueShift()
    fun write(f: FilterSettings, edit: (HueShift) -> HueShift) = (f.hsl.orEmpty() + (family to edit(f.hsl?.get(family) ?: HueShift()))).filterValues(::moved).let { f.copy(hsl = it.ifEmpty { null }) }
    PanelPart("ปรับทีละสี", action = if (all == null) null else "คืนค่าทุกสี", onAction = { model.change(clip.id) { it.copy(filter = it.look.copy(hsl = null, preset = "custom")) } }) {
        ChipWrap { families.forEach { (id, name) -> Chip(if (moved(all?.get(id))) "$name (ปรับแล้ว)" else name, id == family, { family = id }) } }
        LookSlider(model, clip, "เฉด", now.hue, -1.0..1.0, shown = { val n = (it * 30).roundToInt(); if (n > 0) "+$n°" else "$n°" }) { f, v -> write(f) { it.copy(hue = v) } }
        LookSlider(model, clip, "ความสด", now.sat, -1.0..1.0, shown = Shown.signed) { f, v -> write(f) { it.copy(sat = v) } }
        LookSlider(model, clip, "ความสว่าง", now.lum, -1.0..1.0, shown = Shown.signed) { f, v -> write(f) { it.copy(lum = v) } }
        PanelHint("มีผลเฉพาะส่วนของภาพที่เป็นสี${families.first { it.first == family }.second} ส่วนที่เป็นสีเทา ขาว หรือดำไม่เปลี่ยน")
    }
}

@Composable
private fun GreenScreenPart(model: EditorModel, clip: Clip) {
    DisposableEffect(Unit) { onDispose { model.picking = false } }
    PanelPart("กรีนสกรีน (ลบสีพื้นหลัง)") {
        PanelSwitch("เปิดใช้", clip.chroma != null) { v -> model.picking = false; model.change(clip.id) { it.copy(chroma = if (v) FirstKey else null) } }
        val k = clip.chroma
        if (k == null) PanelHint("ใช้กับคลิปที่ถ่ายหน้าฉากสีเดียว เช่น ผ้าเขียวหรือผ้าน้ำเงิน สีนั้นจะหายไปและเห็นชั้นที่อยู่ข้างล่างแทน")
        else {
            ColourPick("สีที่ลบ", k.color) { v -> model.type(clip.id) { it.copy(chroma = it.chroma?.copy(color = v)) } }
            PillButton(if (model.picking) "แตะบนภาพตรงสีที่จะลบ กดอีกครั้งเพื่อยกเลิก" else "ดูดสีจากภาพ", { model.pause(); model.picking = !model.picking }, Modifier.fillMaxWidth(), kind = if (model.picking) ButtonKind.Sky else ButtonKind.Line, size = ButtonSize.Medium)
            ClipSlider(model, clip, "ช่วงสีที่ลบ", k.tolerance, 0.0..1.0, shown = Shown.whole) { c, v -> c.copy(chroma = c.chroma?.copy(tolerance = v)) }
            ClipSlider(model, clip, "ขอบนุ่ม", k.softness, 0.0..1.0, shown = Shown.whole) { c, v -> c.copy(chroma = c.chroma?.copy(softness = v)) }
            ClipSlider(model, clip, "ลดสีสะท้อน", k.spill, 0.0..1.0, shown = Shown.whole) { c, v -> c.copy(chroma = c.chroma?.copy(spill = v)) }
            PanelHint("วางคลิปนี้ไว้แทร็กบน แล้ววางภาพพื้นหลังใหม่ไว้แทร็กล่าง ส่วนที่ถูกลบจะเห็นทะลุลงไป")
        }
    }
}

@Composable
private fun MaskPart(model: EditorModel, clip: Clip) {
    val m = clip.mask
    val percent = { v: Double -> "${v.roundToInt()}%" }
    PanelPart("มาสก์ (โชว์เฉพาะบางส่วน)") {
        ChipWrap {
            Chip("ไม่มี", m == null, { model.change(clip.id) { it.copy(mask = null) } })
            listOf("rect" to "สี่เหลี่ยม", "ellipse" to "วงรี").forEach { (shape, name) -> Chip(name, m?.shape == shape, { model.change(clip.id) { it.copy(mask = it.mask?.copy(shape = shape) ?: firstMask(shape)) } }) }
        }
        if (m == null) PanelHint("เลือกรูปร่าง แล้วภาพจะเหลือเฉพาะส่วนที่อยู่ในกรอบ ใช้ทำภาพวงกลม หรือเน้นสินค้าตรงกลางจอ")
        else {
            ClipSlider(model, clip, "ซ้าย–ขวา", m.x * 100, 0.0..100.0, 0.5, percent) { c, v -> c.copy(mask = c.mask?.copy(x = v / 100)) }
            ClipSlider(model, clip, "บน–ล่าง", m.y * 100, 0.0..100.0, 0.5, percent) { c, v -> c.copy(mask = c.mask?.copy(y = v / 100)) }
            ClipSlider(model, clip, "กว้าง", m.w * 100, 2.0..150.0, 0.5, percent) { c, v -> c.copy(mask = c.mask?.copy(w = v / 100)) }
            ClipSlider(model, clip, "สูง", m.h * 100, 2.0..150.0, 0.5, percent) { c, v -> c.copy(mask = c.mask?.copy(h = v / 100)) }
            ClipSlider(model, clip, "ขอบนุ่ม", m.feather, 0.0..1.0, shown = Shown.whole) { c, v -> c.copy(mask = c.mask?.copy(feather = v)) }
            PanelSwitch("กลับด้าน", m.invert == true) { v -> model.change(clip.id) { it.copy(mask = it.mask?.copy(invert = if (v) true else null)) } }
            PanelHint("บนภาพ ลากกรอบเส้นประเพื่อย้ายมาสก์ และลากจุดที่มุมกรอบเพื่อปรับขนาด")
        }
    }
}
