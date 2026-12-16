package com.edity.app.hub.kit

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.edity.app.design.BottomSheet
import com.edity.app.design.ButtonSize
import com.edity.app.design.Corner
import com.edity.app.design.KitTheme
import com.edity.app.design.Labelled
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.Slider
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.design.press
import com.edity.app.design.semibold
import kotlin.math.roundToInt

private val AccentNames = listOf("ฟ้า", "ดำ", "เขียว", "ส้ม", "ชมพู", "ม่วง")

/** the colour of the button: six that read well, or any other */
@Composable
internal fun KitAccents(accent: String, onChange: (String) -> Unit) {
    var own by rememberSaveable { mutableStateOf(false) }
    val ready = KitTheme.Accents.any { it.equals(accent, true) }
    Labelled("สีปุ่ม") {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            KitTheme.Accents.zip(AccentNames).forEach { (hex, name) ->
                val on = hex.equals(accent, true)
                Box(
                    Modifier.size(48.dp).then(if (on) Modifier.border(2.dp, Palette.Ink, Corner.pill) else Modifier).press(Corner.pill, role = Role.RadioButton, label = "สี$name") { onChange(hex) }.semantics { selected = on }.padding(6.dp).background(KitTheme.accentOf(hex), Corner.pill),
                )
            }
            Row(
                Modifier.background(Palette.N100, Corner.pill).then(if (!ready) Modifier.border(2.dp, Palette.Ink, Corner.pill) else Modifier).press(Corner.pill) { own = true }.heightIn(min = 48.dp).padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically,
            ) {
                if (!ready) Spacer(Modifier.size(20.dp).background(KitTheme.accentOf(accent), Corner.pill))
                Text("เลือกเอง", style = Type.Sm.medium)
            }
        }
    }
    OwnAccent(own, accent, { own = false }, onChange)
}

@Composable
private fun OwnAccent(open: Boolean, accent: String, onClose: () -> Unit, onChange: (String) -> Unit) {
    val hsv = remember(open) { FloatArray(3).also { android.graphics.Color.colorToHSV(KitTheme.accentOf(accent).toArgb(), it) } }
    var hue by remember(open) { mutableFloatStateOf(hsv[0]) }
    var depth by remember(open) { mutableFloatStateOf(hsv[1] * 100) }
    var light by remember(open) { mutableFloatStateOf(hsv[2] * 100) }
    val text = KitTheme.textOf(Color.hsv(hue.coerceIn(0f, 360f), depth / 100, light / 100))
    BottomSheet(open, onClose, "สีปุ่ม", bottom = { PillButton("ใช้สีนี้", { onChange(text); onClose() }, Modifier.fillMaxWidth(), size = ButtonSize.Large) }) {
        val t = KitTheme.of("clean", text)
        Box(Modifier.fillMaxWidth().heightIn(min = 56.dp).background(t.accent, Corner.pill), contentAlignment = Alignment.Center) { Text("ขอใบเสนอราคา", style = Type.Base.semibold, color = t.onAccent) }
        Column(Modifier.padding(vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Slider(hue, { hue = it }, "เฉดสี", range = 0f..360f, step = 1f, valueText = hue.roundToInt().toString())
            Slider(depth, { depth = it }, "ความเข้ม", range = 0f..100f, step = 1f, valueText = "${depth.roundToInt()}%")
            Slider(light, { light = it }, "ความสว่าง", range = 0f..100f, step = 1f, valueText = "${light.roundToInt()}%")
        }
    }
}
