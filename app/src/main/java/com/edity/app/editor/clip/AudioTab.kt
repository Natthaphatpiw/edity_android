package com.edity.app.editor.clip

import androidx.compose.runtime.Composable
import com.edity.app.core.generated.Clip
import com.edity.app.design.Chip
import com.edity.app.editor.engine.TimeScale
import com.edity.app.editor.engine.TimelineOps
import com.edity.app.editor.engine.isAudio
import com.edity.app.editor.engine.rate
import com.edity.app.editor.panels.ChipWrap
import com.edity.app.editor.panels.EditSlider
import com.edity.app.editor.panels.PanelHint
import com.edity.app.editor.panels.PanelPart
import com.edity.app.editor.panels.PanelSwitch
import com.edity.app.editor.panels.Shown
import com.edity.app.editor.room.EditorModel
import com.edity.app.editor.room.fit
import kotlin.math.abs

@Composable
internal fun AudioTab(model: EditorModel, clip: Clip) {
    PanelPart("เสียงของคลิป") {
        KeyedSlider(model, clip, "volume", "ระดับเสียง", "ระดับเสียง", 0.0..2.0, shown = Shown.percent)
        ClipSlider(model, clip, "ค่อย ๆ ดังขึ้น", clip.fadeIn ?: 0.0, 0.0..5.0, 0.1, { "${Shown.tenth(it)} วิ" }) { c, v -> c.copy(fadeIn = v) }
        ClipSlider(model, clip, "ค่อย ๆ เบาลง", clip.fadeOut ?: 0.0, 0.0..5.0, 0.1, { "${Shown.tenth(it)} วิ" }) { c, v -> c.copy(fadeOut = v) }
        PanelSwitch("ปิดเสียง", clip.muted == true) { v -> model.change(clip.id) { it.copy(muted = v) } }
        if (clip.isAudio) {
            PanelSwitch("วนซ้ำ", clip.loop == true) { v -> model.change(clip.id) { it.copy(loop = v) } }
            PanelSwitch("เบาลงตอนพูด", clip.duck == true) { v -> model.change(clip.id) { it.copy(duck = v) } }
        }
    }
    if (clip.isAudio) TimePart(model, clip)
}

private val speeds = listOf(0.5 to "0.5×", 0.75 to "0.75×", 1.0 to "1×", 1.25 to "1.25×", 1.5 to "1.5×", 2.0 to "2×", 3.0 to "3×")

@Composable
internal fun SpeedTab(model: EditorModel, clip: Clip) = PanelPart {
    EditSlider("ความเร็ว", clip.rate, 0.25..4.0, 0.05, Shown.times, onBegin = model::beginGesture, onEnd = model::endGesture) { v ->
        // from the clip as it was, so a slide there and back changes nothing
        val base = model.gestureBase
        model.live { model.fit(TimelineOps.setSpeed(base, clip.id, v), clip.id) }
    }
    ChipWrap { speeds.forEach { (v, name) -> Chip(name, abs(clip.rate - v) < 0.001, { model.commit { model.fit(TimelineOps.setSpeed(it, clip.id, v), clip.id) } }) } }
    PanelHint("คลิปนี้จะยาว ${TimeScale.clock(clip.duration, 2)} เสียงจะแหลมขึ้นเมื่อเร่ง และทุ้มลงเมื่อหน่วง ทั้งตอนดูตัวอย่างและในไฟล์ที่ส่งออก")
}
