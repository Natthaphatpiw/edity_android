package com.edity.app.editor.clip

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.edity.app.core.generated.Clip
import com.edity.app.core.generated.CropRect
import com.edity.app.core.generated.Labels
import com.edity.app.design.Chip
import com.edity.app.design.Corner
import com.edity.app.design.Palette
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.focusEdge
import com.edity.app.design.medium
import com.edity.app.design.tabular
import com.edity.app.editor.engine.Keys
import com.edity.app.editor.engine.TimeScale
import com.edity.app.editor.engine.TimelineOps
import com.edity.app.editor.engine.asset
import com.edity.app.editor.engine.covers
import com.edity.app.editor.engine.inner
import com.edity.app.editor.engine.isEffect
import com.edity.app.editor.engine.isMedia
import com.edity.app.editor.engine.isPlaced
import com.edity.app.editor.engine.isSticker
import com.edity.app.editor.engine.main
import com.edity.app.editor.engine.place
import com.edity.app.editor.engine.stickerSize
import com.edity.app.editor.engine.strength
import com.edity.app.editor.panels.ChipWrap
import com.edity.app.editor.panels.EditSlider
import com.edity.app.editor.panels.MenuPick
import com.edity.app.editor.panels.NumberPick
import com.edity.app.editor.panels.PanelPart
import com.edity.app.editor.panels.PanelRow
import com.edity.app.editor.panels.Shown
import com.edity.app.editor.room.EditorModel
import com.edity.app.editor.room.fit
import com.edity.app.editor.room.rotate
import kotlin.math.max

/** Place and size, crop, frame and time of a clip; what a sticker shows and how strong an effect is */
@Composable
internal fun BasicTab(model: EditorModel, clip: Clip) {
    if (clip.isSticker) PanelPart("สติกเกอร์") {
        PanelRow("อีโมจิ") {
            val touch = remember { MutableInteractionSource() }
            BasicTextField(
                clip.emoji.orEmpty(), { v -> model.type(clip.id) { it.copy(emoji = v) } },
                Modifier.width(96.dp).background(Palette.N100, Corner.tile).focusEdge(touch, Corner.tile).heightIn(min = 52.dp).padding(8.dp).semantics { contentDescription = "อีโมจิของสติกเกอร์" },
                textStyle = Type.Xl.copy(textAlign = TextAlign.Center), singleLine = true, interactionSource = touch, cursorBrush = SolidColor(Palette.Ink),
            )
        }
        ClipSlider(model, clip, "ขนาด", clip.stickerSize, 40.0..600.0, 1.0, Shown.plain) { c, v -> c.copy(size = v) }
    }
    if (clip.isEffect) PanelPart("เอฟเฟกต์") {
        MenuPick("แบบ", clip.effect ?: "flash", Labels.effectLabels.toList()) { v -> model.change(clip.id) { it.copy(effect = v) } }
        ClipSlider(model, clip, "ความแรง", clip.strength, 0.0..1.0, shown = Shown.percent) { c, v -> c.copy(intensity = v) }
    }
    if (clip.isPlaced) PlacePart(model, clip)
    if (clip.isMedia) {
        CropPart(model, clip)
        if (clip.trackId != model.project.main.id) PanelPart("กรอบภาพ / PiP") {
            MenuPick("แบบ", clip.frame ?: "none", Labels.frameLabels.toList()) { v -> model.change(clip.id) { it.copy(frame = v.takeIf { f -> f != "none" }) } }
        }
    }
    TimePart(model, clip)
}

private val blends = listOf(
    "normal" to "ปกติ", "screen" to "สกรีน (สว่างขึ้น)", "lighten" to "เอาส่วนสว่าง", "multiply" to "คูณ (มืดลง)", "darken" to "เอาส่วนมืด",
    "overlay" to "โอเวอร์เลย์", "soft-light" to "แสงนุ่ม", "hard-light" to "แสงจัด", "difference" to "ส่วนต่างสี",
)

/** Where a clip lies, how large and how turned. Every value here can be keyframed */
@Composable
internal fun PlacePart(model: EditorModel, clip: Clip) = PanelPart("ตำแหน่งและขนาด", action = "คืนค่าเดิม", onAction = {
    // back to the middle at full size, with no keys left on these values; words keep their height
    model.change(clip.id) { c ->
        val lt = c.inner(model.time)
        val n = listOf("x", "y", "scale", "rotation").fold(c) { k, p -> Keys.clear(k, p, lt) }
        n.copy(transform = n.place.copy(x = 0.5, y = if (c.isMedia) 0.5 else n.place.y, scale = 1.0, rotation = 0.0))
    }
}) {
    KeyedSlider(model, clip, "x", "ซ้าย–ขวา", "ตำแหน่งซ้าย–ขวา", -20.0..120.0, 0.5, 100.0) { "${Math.round(it)}%" }
    KeyedSlider(model, clip, "y", "บน–ล่าง", "ตำแหน่งบน–ล่าง", -20.0..120.0, 0.5, 100.0) { "${Math.round(it)}%" }
    KeyedSlider(model, clip, "scale", "ขนาด", "ขนาด", 0.1..4.0, shown = Shown.times)
    KeyedSlider(model, clip, "rotation", "หมุน", "การหมุน", -180.0..180.0, 1.0, shown = Shown.degrees)
    ChipWrap {
        Chip("หมุน 90°", false, { model.rotate() })
        if (clip.isMedia) {
            Chip("กลับซ้ายขวา", clip.flipH == true, { model.change(clip.id) { it.copy(flipH = if (it.flipH == true) null else true) } })
            Chip("กลับบนล่าง", clip.flipV == true, { model.change(clip.id) { it.copy(flipV = if (it.flipV == true) null else true) } })
        }
    }
    KeyedSlider(model, clip, "opacity", "ทึบแสง", "ความทึบแสง", 0.0..1.0, shown = Shown.percent)
    if (clip.isMedia) {
        MenuPick("การเต็มจอ", clip.covers, listOf(true to "เต็มจอ (ตัดขอบที่เกิน)", false to "พอดีจอ (เห็นทั้งภาพ)")) { v -> model.change(clip.id) { it.copy(fit = if (v) "cover" else "contain") } }
        MenuPick("ผสมกับชั้นล่าง", clip.blend ?: "normal", blends) { v -> model.change(clip.id) { it.copy(blend = v.takeIf { b -> b != "normal" }) } }
    }
}

private enum class Side(val label: String) { Left("ตัดซ้าย"), Right("ตัดขวา"), Top("ตัดบน"), Bottom("ตัดล่าง") }

@Composable
private fun CropPart(model: EditorModel, clip: Clip) {
    val crop = clip.crop ?: CropRect()
    val a = model.project.asset(clip.assetId)
    val shape = if ((a?.width ?: 0.0) > 0 && (a?.height ?: 0.0) > 0) a!!.width!! / a.height!! else null
    fun kept(c: CropRect) = c.takeIf { it.left + it.top + it.right + it.bottom >= 0.002 }
    PanelPart("ครอป", action = if (clip.crop == null) null else "ไม่ครอป", onAction = { model.change(clip.id) { it.copy(crop = null) } }) {
        if (shape != null) ChipWrap {
            listOf("9:16" to 9.0 / 16, "4:5" to 0.8, "1:1" to 1.0, "16:9" to 16.0 / 9).forEach { (name, r) ->
                Chip(name, false, {
                    // evenly from both sides
                    val cut = if (shape > r) (1 - r / shape) / 2 else (1 - shape / r) / 2
                    model.change(clip.id) { it.copy(crop = kept(if (shape > r) CropRect(left = cut, right = cut) else CropRect(top = cut, bottom = cut))) }
                })
            }
        }
        Side.entries.forEach { s ->
            val (now, other) = when (s) { Side.Left -> crop.left to crop.right; Side.Right -> crop.right to crop.left; Side.Top -> crop.top to crop.bottom; Side.Bottom -> crop.bottom to crop.top }
            EditSlider(s.label, now * 100, 0.0..max(0.5, 90 - other * 100), 0.5, { "${Math.round(it)}%" }, onBegin = model::beginGesture, onEnd = model::endGesture) { v ->
                model.changeLive(clip.id) {
                    val c = it.crop ?: CropRect()
                    it.copy(crop = kept(when (s) { Side.Left -> c.copy(left = v / 100); Side.Right -> c.copy(right = v / 100); Side.Top -> c.copy(top = v / 100); Side.Bottom -> c.copy(bottom = v / 100) }))
                }
            }
        }
    }
}

@Composable
internal fun TimePart(model: EditorModel, clip: Clip) = PanelPart("เวลา") {
    if (clip.trackId == model.project.main.id && model.magnet) PanelRow("เริ่มที่") { Text(TimeScale.clock(clip.start, 2), style = Type.Sm.medium.tabular) }
    else NumberPick("เริ่มที่", clip.start, 0.0..86_400.0, unit = "วิ") { v -> model.change(clip.id) { it.copy(start = TimeScale.round(v)) } }
    NumberPick("ยาว", clip.duration, 0.1..86_400.0, unit = "วิ") { v -> model.commit { p -> model.fit(TimelineOps.change(p, clip.id) { it.copy(duration = TimeScale.round(v)) }, clip.id) } }
}
