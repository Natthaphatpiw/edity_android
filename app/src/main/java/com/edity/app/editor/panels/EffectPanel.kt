package com.edity.app.editor.panels

import androidx.compose.runtime.Composable
import com.edity.app.core.generated.Labels
import com.edity.app.editor.engine.isMedia
import com.edity.app.editor.room.EditorModel
import com.edity.app.editor.room.addEffect
import com.edity.app.editor.room.applyTransition

@Composable
internal fun EffectPanel(model: EditorModel) = ToolPanel("เอฟเฟกต์", model) {
    PanelHint("วางเป็นเลเยอร์เอฟเฟกต์ที่หัวอ่าน ครอบทุกอย่างที่อยู่ข้างใต้")
    NamedTiles(Labels.effectLabels, null) { model.buzz(); model.addEffect(it) }
}

@Composable
internal fun TransitionPanel(model: EditorModel) = ToolPanel("ทรานสิชัน", model) {
    PanelHint("ใส่ที่ต้นคลิปที่เลือก (หรือคลิปใต้หัวอ่าน)")
    val on = model.picked.firstOrNull { it.isMedia } ?: model.project.clips.firstOrNull { it.isMedia && it.start <= model.time && model.time < it.start + it.duration }
    NamedTiles(Labels.transitionLabels, on?.let { it.transition?.type ?: "none" }) { id ->
        model.buzz()
        model.say(if (model.applyTransition(id)) "ใส่ “${Labels.transitionLabels[id]}” แล้ว" else "เลือกคลิปวิดีโอก่อน")
    }
}
