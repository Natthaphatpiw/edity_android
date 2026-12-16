package com.edity.app.editor.panels

import android.graphics.Color.HSVToColor
import android.graphics.Color.RGBToHSV
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.edity.app.design.BottomSheet
import com.edity.app.design.ButtonSize
import com.edity.app.design.Corner
import com.edity.app.design.EdityTextField
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.Slider
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.press
import com.edity.app.editor.engine.Ink
import kotlin.math.roundToInt

/** what is used most on clips, from the website's presets */
private val swatches = listOf("#ffffff", "#000000", "#fee500", "#ff3b5c", "#ff7ab8", "#ffb3c7", "#f6d7b0", "#8b5e3c", "#34c759", "#00f2ea", "#2a66ad", "#7b61ff")

/** A colour with its number. A press opens the colours; the clip follows while the finger moves */
@Composable
internal fun ColourPick(label: String, hex: String, onChange: (String) -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    PanelRow(label) {
        Row(
            Modifier.background(Palette.N100, Corner.pill).press(Corner.pill) { open = true }.semantics { contentDescription = label; stateDescription = hex }.padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
        ) {
            Text(hex.lowercase(), style = Type.Sm, color = Palette.Ink2, maxLines = 1)
            Spacer(Modifier.size(32.dp).background(inkOf(hex), Corner.pill).border(1.5.dp, Palette.N300, Corner.pill))
        }
    }
    BottomSheet(open, { open = false }, label, bottom = { PillButton("เสร็จ", { open = false }, Modifier.fillMaxWidth(), size = ButtonSize.Large) }) { Colours(hex, onChange) }
}

private fun inkOf(hex: String) = Ink.of(hex)?.let { Color(it.r, it.g, it.b) } ?: Color.Black
private fun hexOf(hsv: FloatArray) = String.format("#%06x", HSVToColor(hsv) and 0xffffff)

@Composable
private fun Colours(hex: String, onChange: (String) -> Unit) {
    var hsv by remember { mutableStateOf(hsvOf(hex)) }
    var typed by remember { mutableStateOf(hex.lowercase()) }
    // an answer to our own change keeps the hue, which a grey does not have
    LaunchedEffect(hex) { if (!hexOf(hsv).equals(hex, ignoreCase = true)) { hsv = hsvOf(hex); typed = hex.lowercase() } }
    fun take(next: FloatArray) { hsv = next; typed = hexOf(next); onChange(hexOf(next)) }
    val pick by rememberUpdatedState(::take)
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Box(
            Modifier.fillMaxWidth().height(188.dp).clip(Corner.field)
                .semantics { contentDescription = "ความสดและความสว่างของสี" }
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        fun to(p: Offset) = pick(floatArrayOf(hsv[0], (p.x / size.width).coerceIn(0f, 1f), (1 - p.y / size.height).coerceIn(0f, 1f)))
                        to(down.position)
                        drag(down.id) { it.consume(); to(it.position) }
                    }
                }
                .drawWithContent {
                    drawRect(Brush.horizontalGradient(listOf(Color.White, Color.hsv(hsv[0], 1f, 1f))))
                    drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
                    val at = Offset(hsv[1] * size.width, (1 - hsv[2]) * size.height)
                    drawCircle(Color.White, 11.dp.toPx(), at, style = Stroke(3.dp.toPx()))
                    drawCircle(Color.Black.copy(alpha = 0.35f), 13.dp.toPx(), at, style = Stroke(1.dp.toPx()))
                },
        )
        Slider(hsv[0], { take(floatArrayOf(it, hsv[1], hsv[2])) }, "เฉดสี", range = 0f..359f, valueText = "${hsv[0].roundToInt()}°")
        PanelGrid(swatches, 44.dp) { c, mod ->
            Box(mod, contentAlignment = Alignment.Center) {
                Spacer(Modifier.size(44.dp).background(inkOf(c), Corner.pill).border(if (c.equals(hex, true)) 3.dp else 1.dp, if (c.equals(hex, true)) Palette.Ink else Palette.N300, Corner.pill).press(Corner.pill) { take(hsvOf(c)) }.semantics { contentDescription = "สี $c" })
            }
        }
        EdityTextField(
            typed, { t -> typed = t; Ink.of(t.trim().let { if (it.startsWith("#")) it else "#$it" })?.takeIf { t.trim().removePrefix("#").length in setOf(3, 6) }?.let { hsv = hsvOf(t.trim().let { if (it.startsWith("#")) it else "#$it" }); onChange(hexOf(hsv)) } },
            label = "รหัสสี", placeholder = "#ffffff", keyboard = KeyboardType.Ascii, ime = ImeAction.Done, maxLength = 7,
        )
    }
}

private fun hsvOf(hex: String) = FloatArray(3).also { out ->
    val c = Ink.of(hex) ?: Ink.Black
    RGBToHSV((c.r * 255).roundToInt(), (c.g * 255).roundToInt(), (c.b * 255).roundToInt(), out)
}
