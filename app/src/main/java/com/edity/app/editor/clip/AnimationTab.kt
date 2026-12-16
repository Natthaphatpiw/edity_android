package com.edity.app.editor.clip

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.edity.app.core.generated.Clip
import com.edity.app.core.generated.ClipAnimation
import com.edity.app.core.generated.ClipTransition
import com.edity.app.core.generated.Labels
import com.edity.app.core.generated.ZoomKey
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.Chip
import com.edity.app.design.Glyph
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.RoundIconButton
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.editor.EditorCatalog
import com.edity.app.editor.engine.inner
import com.edity.app.editor.engine.isMedia
import com.edity.app.editor.engine.isText
import com.edity.app.editor.panels.ChipWrap
import com.edity.app.editor.panels.MenuPick
import com.edity.app.editor.panels.NumberPick
import com.edity.app.editor.panels.PanelHint
import com.edity.app.editor.panels.PanelPart
import com.edity.app.editor.panels.Shown
import com.edity.app.editor.room.EditorModel
import java.util.Locale
import kotlin.math.abs

/** How a clip comes, goes and moves in between; the transition before it and the zoom on the beat */
@Composable
internal fun AnimationTab(model: EditorModel, clip: Clip) {
    PanelPart("ตอนเข้าและตอนออก") {
        AnimationPick("เข้า", clip.animationIn, grouped = clip.isText) { a -> model.change(clip.id) { it.copy(animationIn = a) } }
        AnimationPick("ออก", clip.animationOut, grouped = false) { a -> model.change(clip.id) { it.copy(animationOut = a) } }
    }
    PanelPart("ขยับระหว่างอยู่บนจอ") {
        MenuPick("แบบ", clip.motion?.type ?: "none", Labels.motionLabels.toList()) { v -> model.change(clip.id) { it.copy(motion = EditorCatalog.motion(v)) } }
        clip.motion?.takeIf { it.type != "none" }?.let { m ->
            ClipSlider(model, clip, "แรง", m.amount, 0.05..1.0, shown = Shown.percent) { c, v -> c.copy(motion = c.motion?.copy(amount = v)) }
            ClipSlider(model, clip, "รอบต่อวินาที", m.speed, 0.05..3.0, 0.05, { String.format(Locale.US, "%.2f", it) }) { c, v -> c.copy(motion = c.motion?.copy(speed = v)) }
        }
    }
    if (clip.isMedia) {
        PanelPart("ทรานสิชันตอนเริ่มคลิป") {
            MenuPick("แบบ", clip.transition?.type ?: "none", Labels.transitionLabels.toList()) { v ->
                model.change(clip.id) { it.copy(transition = if (v == "none") null else ClipTransition(v, it.transition?.duration ?: 0.4)) }
            }
            clip.transition?.takeIf { it.type != "none" }?.let { t -> ClipSlider(model, clip, "ยาว", t.duration, 0.1..2.0, 0.05, Shown.seconds) { c, v -> c.copy(transition = c.transition?.copy(duration = v)) } }
        }
        ZoomKeys(model, clip)
    }
}

/** [grouped] words have many ways to come: by kind, not in one long menu */
@Composable
private fun AnimationPick(label: String, value: ClipAnimation?, grouped: Boolean, onChange: (ClipAnimation?) -> Unit) {
    val now = value?.type ?: "none"
    fun pick(a: String) = onChange(if (a == "none") null else ClipAnimation(a, value?.duration?.takeIf { now != "none" } ?: if (a == "tracking-in" || a == "wave" || a == "letter-pop") 0.42 else 0.32))
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        MenuPick(label, now, Labels.animationLabels.toList(), ::pick)
        if (value != null && now != "none") NumberPick("ยาว", value.duration, 0.05..10.0, unit = "วิ") { onChange(value.copy(duration = it)) }
        if (grouped) EditorCatalog.animations.forEach { g ->
            Text(g.label, style = Type.Sm.medium, color = Palette.Ink2)
            ChipWrap { g.items.forEach { a -> Chip(Labels.animationLabels[a].orEmpty(), a == now, { pick(a) }) } }
        }
    }
}

/** Zoom keys: the picture eases from one to the next and holds before the first and after the last */
@Composable
private fun ZoomKeys(model: EditorModel, clip: Clip) {
    val keys = clip.zoom.orEmpty().sortedBy { it.t }
    fun write(list: List<ZoomKey>) = model.change(clip.id) { it.copy(zoom = list.sortedBy { k -> k.t }.ifEmpty { null }) }
    fun edit(i: Int, change: (ZoomKey) -> ZoomKey) = write(keys.mapIndexed { j, k -> if (j == i) change(k) else k })
    PanelPart("ซูมตามจังหวะ (คีย์เฟรม)") {
        PillButton("เพิ่มคีย์ที่หัวอ่าน", {
            model.pause()
            val t = clip.inner(model.time)
            // the first key keeps the picture as it is; later ones push in
            if (keys.any { abs(it.t - t) < 0.03 }) model.say("มีคีย์ซูมอยู่ที่หัวอ่านแล้ว") else write(keys + ZoomKey(t = t, scale = if (keys.isEmpty()) 1.0 else 1.3, x = 0.5, y = 0.5))
        }, kind = ButtonKind.Line, size = ButtonSize.Medium, glyph = Glyph.Plus)
        if (keys.isEmpty()) PanelHint("วางหัวอ่านตรงจุดเริ่มซูมแล้วเพิ่มคีย์ จากนั้นเลื่อนไปจุดที่อยากให้ซูมสุดแล้วเพิ่มอีกคีย์ ภาพจะค่อย ๆ ขยายจากคีย์แรกไปคีย์ที่สอง")
        else {
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp), Alignment.Bottom) {
                listOf("วินาทีที่", "ซูม (เท่า)", "จุดเน้น X%", "จุดเน้น Y%").forEach { Text(it, Modifier.weight(1f), style = Type.Xs, color = Palette.Ink2, align = TextAlign.End) }
                Spacer(Modifier.width(48.dp))
            }
            keys.forEachIndexed { i, k ->
                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
                    NumberPick("วินาทีที่", k.t, 0.0..clip.duration, Modifier.weight(1f), bare = true) { v -> edit(i) { it.copy(t = v) } }
                    NumberPick("ซูม (เท่า)", k.scale, 1.0..4.0, Modifier.weight(1f), bare = true) { v -> edit(i) { it.copy(scale = v) } }
                    NumberPick("จุดเน้น X%", k.x * 100, 0.0..100.0, Modifier.weight(1f), bare = true) { v -> edit(i) { it.copy(x = v / 100) } }
                    NumberPick("จุดเน้น Y%", k.y * 100, 0.0..100.0, Modifier.weight(1f), bare = true) { v -> edit(i) { it.copy(y = v / 100) } }
                    RoundIconButton("ลบคีย์ซูมที่ ${Shown.tenth(k.t)} วินาที", { write(keys.filterIndexed { j, _ -> j != i }) }, glyph = Glyph.Trash)
                }
            }
            PillButton("ลบซูมทั้งหมด", { write(emptyList()) }, kind = ButtonKind.Danger, size = ButtonSize.Small)
        }
    }
}
