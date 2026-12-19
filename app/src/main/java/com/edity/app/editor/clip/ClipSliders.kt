package com.edity.app.editor.clip

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.edity.app.core.generated.Clip
import com.edity.app.design.Corner
import com.edity.app.design.Glyph
import com.edity.app.design.LinkButton
import com.edity.app.design.Palette
import com.edity.app.design.RoundIconButton
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.press
import com.edity.app.design.tabular
import com.edity.app.editor.engine.Keys
import com.edity.app.editor.engine.TimelineOps
import com.edity.app.editor.engine.inner
import com.edity.app.editor.panels.EditSlider
import com.edity.app.editor.panels.PanelHint
import com.edity.app.editor.panels.PickPill
import com.edity.app.editor.room.EditorModel

/** A slider bound to a plain value of the clip */
@Composable
internal fun ClipSlider(model: EditorModel, clip: Clip, label: String, value: Double, range: ClosedFloatingPointRange<Double>, step: Double = 0.01, shown: (Double) -> String, write: (Clip, Double) -> Clip) =
    EditSlider(label, value, range, step, shown, onBegin = model::beginGesture, onEnd = model::endGesture) { v -> model.changeLive(clip.id) { write(it, v) } }

/**
 * A value that can be keyframed. Without keys it belongs to the clip; with keys it shows the value under the playhead, and moving it writes a key there.
 * [name] is how it is called inside a sentence, [scale] the slider's units per unit of the clip.
 */
@Composable
internal fun KeyedSlider(model: EditorModel, clip: Clip, prop: String, label: String, name: String, range: ClosedFloatingPointRange<Double>, step: Double = 0.01, scale: Double = 1.0, shown: (Double) -> String) {
    val keyed = Keys.has(clip, prop)
    // a clip without keys does not follow the playhead
    val now = if (keyed) clip.inner(model.time) else 0.0
    val on = keyed && Keys.at(clip, prop, now) != null
    var held by remember(clip.id, prop) { mutableStateOf<Double?>(null) }
    Column {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            EditSlider(
                label, (Keys.shown(clip, prop, now) ?: 0.0) * scale, range, step, shown, Modifier.weight(1f),
                // the moment a drag writes to is fixed when it starts, so it never leaves a trail of keys
                onBegin = { if (keyed) model.pause(); held = clip.inner(model.time); model.beginGesture() },
                onEnd = { held = null; model.endGesture() },
            ) { v -> model.changeLive(clip.id) { Keys.write(it, held ?: it.inner(model.time), mapOf(prop to v / scale)) } }
            Diamond(on, keyed, if (on) "ลบคีย์เฟรม${name}ที่หัวอ่าน" else "เพิ่มคีย์เฟรม${name}ที่หัวอ่าน") {
                model.buzz()
                model.pause()
                model.change(clip.id) { Keys.toggle(it, prop, it.inner(model.time)) }
            }
        }
        if (keyed) KeySteps(model, clip, prop, name)
    }
}

@Composable
private fun Diamond(on: Boolean, keyed: Boolean, label: String, onClick: () -> Unit) {
    val ink = if (keyed) Palette.SkyDeep else Palette.Muted
    Box(Modifier.size(48.dp).press(Corner.pill, onClick = onClick).semantics { contentDescription = label }, contentAlignment = Alignment.Center) {
        Box(Modifier.size(18.dp).drawBehind {
            val c = Offset(size.width / 2, size.height / 2)
            val r = 7.5.dp.toPx()
            val p = Path().apply { moveTo(c.x, c.y - r); lineTo(c.x + r, c.y); lineTo(c.x, c.y + r); lineTo(c.x - r, c.y); close() }
            if (on) drawPath(p, ink)
            drawPath(p, ink, style = Stroke(1.8.dp.toPx(), join = StrokeJoin.Round))
        })
    }
}

/** the website's graphs, in its order: steady ones, the ones that slow down, the ones that speed up, the ones that bounce */
private val eases = listOf(
    "linear" to "สม่ำเสมอ", "sine-in-out" to "นุ่มทั้งต้นและปลาย", "quad-in-out" to "ช้า เร็ว ช้า", "in-out" to "ช้า เร็วมาก ช้า", "expo-in-out" to "นิ่ง พุ่ง นิ่ง",
    "sine-out" to "ชะลอเบา ๆ", "quad-out" to "ชะลอ", "out" to "พุ่งแล้วชะลอ", "expo-out" to "พุ่งแรงแล้วชะลอ",
    "sine-in" to "เร่งเบา ๆ", "quad-in" to "เร่ง", "in" to "เร่งแรง", "expo-in" to "นิ่งแล้วพุ่ง",
    "back-out" to "เลยเป้าแล้วเด้งกลับ", "back-in" to "ถอยก่อนแล้วพุ่ง", "back-in-out" to "ถอย พุ่ง เด้งกลับ", "bounce-out" to "กระดอนตอนถึง", "elastic-out" to "สปริง",
)
/** a curve drawn on the website is kept and shown; this app does not draw one yet */
private val ownEase = "custom" to "กำหนดเอง"

/** Under a keyframed value: from key to key, how it moves between them, and dropping them all */
@Composable
private fun KeySteps(model: EditorModel, clip: Clip, prop: String, name: String) {
    val lt = clip.inner(model.time)
    val times = Keys.times(clip, prop)
    val hidden = (clip.keys?.get(prop)?.size ?: 0) - times.size
    val before = times.lastOrNull { it < lt - Keys.NEAR }
    val after = times.firstOrNull { it > lt + Keys.NEAR }
    fun go(t: Double?) { if (t != null) { model.pause(); model.seek(clip.start + t) } }
    Column(Modifier.fillMaxWidth().background(Palette.N100, Corner.field).padding(horizontal = 2.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            RoundIconButton("ไปคีย์เฟรม${name}ก่อนหน้า", { go(before) }, glyph = Glyph.Back, enabled = before != null)
            Text("${times.size} คีย์", style = Type.Sm.tabular, color = Palette.Ink2, maxLines = 1)
            RoundIconButton("ไปคีย์เฟรม${name}ถัดไป", { go(after) }, glyph = Glyph.Next, enabled = after != null)
            val ease = Keys.easeAt(clip, prop, lt)
            PickPill("จังหวะการเปลี่ยน${name}จากคีย์นี้ไปคีย์ถัดไป", ease, if (ease == "custom") eases + ownEase else eases, Modifier.weight(1f), Palette.Card) { e -> model.change(clip.id) { Keys.setEase(it, prop, lt, e) } }
            LinkButton("ล้างคีย์", { model.change(clip.id) { Keys.clear(it, prop, lt) } })
        }
        if (hidden > 0) PanelHint("อีก $hidden คีย์อยู่ในช่วงที่ตัดออกไป ยังมีผลกับการเคลื่อนของส่วนที่เหลือ", Modifier.padding(start = 12.dp, end = 12.dp, bottom = 10.dp))
    }
}

/** typing and colours: what follows closely is one step of undo */
internal fun EditorModel.type(id: String, edit: (Clip) -> Clip) = trail { TimelineOps.change(it, id, edit) }
