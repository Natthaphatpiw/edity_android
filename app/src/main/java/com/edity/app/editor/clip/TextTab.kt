package com.edity.app.editor.clip

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.edity.app.core.generated.Clip
import com.edity.app.core.generated.Labels
import com.edity.app.core.generated.TextStyle
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.Corner
import com.edity.app.design.EdityTextField
import com.edity.app.design.Fill
import com.edity.app.design.LinkButton
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.Text
import com.edity.app.design.TextArea
import com.edity.app.design.Type
import com.edity.app.design.press
import com.edity.app.editor.EditorCatalog
import com.edity.app.editor.draw.VideoFonts
import com.edity.app.editor.engine.isCaption
import com.edity.app.editor.panels.ColourPick
import com.edity.app.editor.panels.MenuPick
import com.edity.app.editor.panels.PanelHint
import com.edity.app.editor.panels.PanelPart
import com.edity.app.editor.panels.PanelSwitch
import com.edity.app.editor.panels.Shown
import com.edity.app.editor.panels.TextLooks
import com.edity.app.editor.room.EditorModel
import com.edity.app.make.cut.TypedAccents
import java.text.Normalizer
import java.util.Locale
import kotlin.math.abs

private val firstStyle = EditorCatalog.text("title-tiktok").style
/** the plate of a text that gets one now */
private const val PLATE = "#ffd6e7"
private val weightNames = mapOf(400 to "ปกติ", 500 to "กลาง", 600 to "หนา", 700 to "หนามาก", 800 to "หนาสุด")

/** The words of a text clip and how they look */
@Composable
internal fun TextTab(model: EditorModel, clip: Clip) {
    val st = clip.style ?: firstStyle
    fun style(edit: (TextStyle) -> TextStyle) = model.change(clip.id) { it.copy(style = edit(it.style ?: firstStyle)) }

    Words(model, clip)
    PanelPart("สไตล์สำเร็จรูป") {
        TextLooks(model, EditorCatalog.texts.filter { !clip.isCaption || it.role == "caption" }, lit = clip.isCaption, on = EditorCatalog.texts.find { it.style == clip.style }) { l -> model.change(clip.id) { it.copy(style = l.style, role = l.role) } }
    }
    PanelPart("ตัวอักษร") {
        MenuPick("ฟอนต์", st.font, Labels.fontMeta.toList()) { v -> style { it.copy(font = v) } }
        StyleSlider(model, clip, "ขนาด", st.size, 20.0..200.0, 1.0, Shown.plain) { s, v -> s.copy(size = v) }
        // the weights this face really has
        val have = VideoFonts.weights(st.font).let { w -> if (st.weight.toInt() in w) w else (w + st.weight.toInt()).sorted() }
        MenuPick("น้ำหนัก", st.weight.toInt(), have.map { it to (weightNames[it] ?: "$it") }) { v -> style { it.copy(weight = v.toDouble()) } }
        MenuPick("จัดวาง", st.align, listOf("left" to "ชิดซ้าย", "center" to "กึ่งกลาง", "right" to "ชิดขวา")) { v -> style { it.copy(align = v) } }
        StyleSlider(model, clip, "กว้างสุด", st.maxWidth, 0.3..1.0, 0.01, Shown.percent) { s, v -> s.copy(maxWidth = v) }
        StyleColour(model, clip, "สีตัวอักษร", st.color) { s, v -> s.copy(color = v) }
        StyleColour(model, clip, "สีคำเน้น", st.highlightColor) { s, v -> s.copy(highlightColor = v) }
        PanelSwitch("ขีดเส้นใต้บรรทัดสุดท้าย", st.underline == true) { v -> style { it.copy(underline = if (v) true else null) } }
        StyleSlider(model, clip, "โค้ง", st.arc ?: 0.0, -60.0..60.0, 1.0, { if (abs(it) < 3) "ตรง" else Shown.degrees(it) }) { s, v -> s.copy(arc = v.takeIf { abs(it) >= 3 }) }
    }
    PanelPart("ขอบ พื้นหลัง เงา") {
        StyleSlider(model, clip, "ขอบ", st.strokeWidth, 0.0..20.0, 0.5, Shown.tenth) { s, v -> s.copy(strokeWidth = v) }
        if (st.strokeWidth > 0) StyleColour(model, clip, "สีขอบ", st.strokeColor) { s, v -> s.copy(strokeColor = v) }
        PanelSwitch("พื้นหลัง", st.background != null) { v -> style { it.copy(background = if (v) PLATE else null) } }
        st.background?.let { StyleColour(model, clip, "สีพื้น", it) { s, v -> s.copy(background = v) } }
        PanelSwitch("เงา", st.shadow) { v -> style { it.copy(shadow = v) } }
    }
    PlacePart(model, clip)
    TimePart(model, clip)
}

@Composable
private fun StyleSlider(model: EditorModel, clip: Clip, label: String, value: Double, range: ClosedFloatingPointRange<Double>, step: Double, shown: (Double) -> String, write: (TextStyle, Double) -> TextStyle) =
    ClipSlider(model, clip, label, value, range, step, shown) { c, v -> c.copy(style = write(c.style ?: firstStyle, v)) }

@Composable
private fun StyleColour(model: EditorModel, clip: Clip, label: String, value: String, write: (TextStyle, String) -> TextStyle) =
    ColourPick(label, value) { v -> model.type(clip.id) { c -> c.copy(style = write(c.style ?: firstStyle, v)) } }

private val accents = listOf("a" to "àáâäãå", "e" to "èéêë", "i o u" to "ìíîïòóôöõùúûü", "อื่น ๆ" to "çñßœæÿ")

@Composable
private fun Words(model: EditorModel, clip: Clip) {
    var letters by rememberSaveable { mutableStateOf(false) }
    var lit by remember { mutableStateOf(clip.highlights.orEmpty().joinToString(", ")) }
    // what is in the field may be behind the project for a moment, never the other way round
    var typed by remember { mutableStateOf(clip.text.orEmpty()) }
    LaunchedEffect(clip.text) { if (Normalizer.normalize(typed, Normalizer.Form.NFC) != clip.text.orEmpty()) typed = clip.text.orEmpty() }
    fun write(words: String) {
        typed = words
        // composed letters: "e" and an accent after it are one "é", so they measure and draw as one
        val t = Normalizer.normalize(words, Normalizer.Form.NFC)
        if (t != clip.text) model.type(clip.id) { it.copy(text = t, name = t.take(24)) }
    }
    PanelPart {
        TextArea(typed, ::write, label = "ข้อความ", minLines = 2, maxLines = 5)
        val fix = TypedAccents.fix(typed)
        if (fix.pairs.isNotEmpty()) PillButton("เปลี่ยน ${TypedAccents.label(fix.pairs)}", { write(fix.text) }, kind = ButtonKind.Line, size = ButtonSize.Small)
        LinkButton(if (letters) "ซ่อนตัวอักษรมีเครื่องหมาย" else "ใส่ é à ç ñ", { letters = !letters })
        if (letters) AccentKeys { write(typed + it) }
        EdityTextField(lit, { now ->
            lit = now
            val words = now.split(",").map { it.trim() }.filter { it.isNotEmpty() }
            if (words != clip.highlights.orEmpty()) model.type(clip.id) { it.copy(highlights = words) }
        }, label = "เน้นคำ", placeholder = "คั่นด้วย , เช่น ติดทน, 290.-", ime = ImeAction.Done)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AccentKeys(onKey: (String) -> Unit) {
    var capital by rememberSaveable { mutableStateOf(false) }
    Fill(padding = PaddingValues(12.dp)) {
        PanelSwitch("ตัวพิมพ์ใหญ่", capital) { capital = it }
        accents.forEach { (_, row) ->
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { c ->
                    val ch = if (capital && c != 'ß') "$c".uppercase(Locale.ROOT) else "$c"
                    Box(Modifier.size(48.dp).background(Palette.Card, Corner.tile).press(Corner.tile) { onKey(ch) }.semantics { contentDescription = "ใส่ $ch" }, contentAlignment = Alignment.Center) { Text(ch, style = Type.Base) }
                }
            }
            Box(Modifier.size(6.dp))
        }
        PanelHint("พิมพ์ e' แล้วกดปุ่มเปลี่ยนเป็น é ที่ขึ้นใต้ช่องข้อความก็ได้ หรือกดตัวอักษรบนแป้นพิมพ์อังกฤษค้างไว้")
    }
}
