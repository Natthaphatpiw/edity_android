package com.edity.app.editor.panels

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.edity.app.design.Corner
import com.edity.app.design.Glyph
import com.edity.app.design.Icon
import com.edity.app.design.Menu
import com.edity.app.design.MenuItem
import com.edity.app.design.Palette
import com.edity.app.design.Slider
import com.edity.app.design.Switch
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.focusEdge
import com.edity.app.design.medium
import com.edity.app.design.press
import com.edity.app.design.tabular
import java.util.Locale
import kotlin.math.abs
import kotlin.math.round

/** Its name at the left, what it is at the right; under each other when the words are large */
@Composable
internal fun PanelRow(label: String, content: @Composable () -> Unit) {
    if (LocalDensity.current.fontScale > 1.45f) Column(Modifier.fillMaxWidth()) { Text(label, style = Type.Sm, color = Palette.N700); content() }
    else Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = Type.Sm, color = Palette.N700)
        content()
    }
}

@Composable
internal fun PanelSwitch(label: String, on: Boolean, onChange: (Boolean) -> Unit) = PanelRow(label) { Switch(on, onChange, label) }

/** A value on an ink track. The first move of a drag calls [onBegin], lifting the finger [onEnd]: one drag is one step of undo */
@Composable
internal fun EditSlider(label: String, value: Double, range: ClosedFloatingPointRange<Double>, step: Double, shown: (Double) -> String, modifier: Modifier = Modifier, onBegin: () -> Unit, onEnd: () -> Unit, onChange: (Double) -> Unit) {
    var moving by remember { mutableStateOf(false) }
    val held = value.coerceIn(range.start, range.endInclusive)
    val slider: @Composable (Modifier) -> Unit = { mod ->
        Slider(
            held.toFloat(),
            {
                if (!moving) { moving = true; onBegin() }
                onChange((round(it / step) * step).coerceIn(range.start, range.endInclusive))
            },
            label, mod, range.start.toFloat()..range.endInclusive.toFloat(), step.toFloat(), shown(held), showLabel = false,
            onDone = { if (moving) { moving = false; onEnd() } },
        )
    }
    if (LocalDensity.current.fontScale > 1.45f) Column(modifier.fillMaxWidth()) { Text(label, style = Type.Sm, color = Palette.N700); slider(Modifier) }
    else Row(modifier.fillMaxWidth().heightIn(min = 48.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        Text(label, Modifier.width(88.dp), style = Type.Sm, color = Palette.N700, maxLines = 2)
        slider(Modifier.weight(1f))
    }
}

/** One of a list, behind a pill that shows the pick */
@Composable
internal fun <K> MenuPick(label: String, value: K, options: List<Pair<K, String>>, onPick: (K) -> Unit) = PanelRow(label) { PickPill(label, value, options, onPick = onPick) }

@Composable
internal fun <K> PickPill(label: String, value: K, options: List<Pair<K, String>>, modifier: Modifier = Modifier, fill: androidx.compose.ui.graphics.Color = Palette.N100, onPick: (K) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val now = options.firstOrNull { it.first == value }?.second.orEmpty()
    Box(modifier) {
        Row(
            Modifier.background(fill, Corner.pill).press(Corner.pill) { open = true }.semantics { contentDescription = label; stateDescription = now }.heightIn(min = 48.dp).padding(start = 16.dp, end = 12.dp),
            Arrangement.spacedBy(6.dp), Alignment.CenterVertically,
        ) {
            Text(now, Modifier.weight(1f, fill = false).widthIn(max = 190.dp), style = Type.Sm.medium, maxLines = 1)
            Icon(Glyph.Down, size = 14.dp, tint = Palette.Muted)
        }
        Menu(open, { open = false }, options.map { (k, name) -> MenuItem(name, glyph = if (k == value) Glyph.Check else null) { onPick(k) } })
    }
}

/** A number typed with the keyboard, taken when typing ends. [bare] without its name beside it, for tables */
@Composable
internal fun NumberPick(label: String, value: Double, range: ClosedFloatingPointRange<Double>, modifier: Modifier = Modifier, unit: String = "", bare: Boolean = false, onChange: (Double) -> Unit) {
    val focus = LocalFocusManager.current
    val touch = remember { MutableInteractionSource() }
    val typing by touch.collectIsFocusedAsState()
    var typed by remember { mutableStateOf(plain(value)) }
    var was by remember { mutableStateOf(false) }
    fun take() {
        val v = typed.replace(',', '.').toDoubleOrNull()
        if (v != null && v.isFinite() && abs(v - value) > 1e-9) onChange(v.coerceIn(range.start, range.endInclusive))
        typed = plain(value)
    }
    LaunchedEffect(value, typing) {
        if (was && !typing) take() else if (!typing) typed = plain(value)
        was = typing
    }
    val field: @Composable (Modifier) -> Unit = { mod ->
        Row(mod.background(Palette.N100, Corner.tile).focusEdge(touch, Corner.tile).heightIn(min = 48.dp).padding(horizontal = if (bare) 8.dp else 14.dp), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) {
            BasicTextField(
                typed, { typed = it.take(14) }, if (bare) Modifier.weight(1f).semantics { contentDescription = label } else Modifier.widthIn(60.dp, 100.dp).semantics { contentDescription = label },
                textStyle = Type.Sm.medium.tabular.copy(textAlign = TextAlign.End, color = Palette.Ink), singleLine = true, interactionSource = touch, cursorBrush = SolidColor(Palette.Ink),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
            )
            if (unit.isNotEmpty()) Text(unit, style = Type.Sm, color = Palette.Ink2)
        }
    }
    if (bare) field(modifier) else PanelRow(label) { field(modifier) }
}

private fun plain(v: Double): String = String.format(Locale.US, "%.6f", v).trimEnd('0').trimEnd('.')

/** Things side by side in columns of one width, as many as fit */
@Composable
internal fun <T> PanelGrid(items: List<T>, least: Dp, modifier: Modifier = Modifier, gap: Dp = 8.dp, rowGap: Dp = gap, tile: @Composable (T, Modifier) -> Unit) {
    androidx.compose.foundation.layout.BoxWithConstraints(modifier.fillMaxWidth()) {
        val n = ((maxWidth + gap) / (least + gap)).toInt().coerceAtLeast(1)
        Column(verticalArrangement = Arrangement.spacedBy(rowGap)) {
            items.chunked(n).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    row.forEach { tile(it, Modifier.weight(1f)) }
                    repeat(n - row.size) { Box(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
internal fun ChipWrap(content: @Composable () -> Unit) = FlowRow(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp)) { content() }

/** Names in a grid, for things a name says enough about */
@Composable
internal fun NamedTiles(items: Map<String, String>, on: String?, onPick: (String) -> Unit) = PanelGrid(items.toList(), 104.dp) { (id, label), mod ->
    val picked = id == on
    Box(
        mod.background(if (picked) Palette.Ink else Palette.N100, Corner.field).press(Corner.field, onInk = picked) { onPick(id) }.semantics { if (picked) stateDescription = "ใช้อยู่" }.heightIn(min = 54.dp).padding(horizontal = 8.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) { Text(label, style = Type.Sm.medium, color = if (picked) Palette.Card else Palette.Ink, align = TextAlign.Center) }
}

/** how values are written beside their sliders */
internal object Shown {
    val percent = { v: Double -> "${round(v * 100).toInt()}%" }
    val whole = { v: Double -> "${round(v * 100).toInt()}" }
    val signed = { v: Double -> round(v * 100).toInt().let { if (it > 0) "+$it" else "$it" } }
    val times = { v: Double -> String.format(Locale.US, "%.2f×", v) }
    val degrees = { v: Double -> "${round(v).toInt()}°" }
    val seconds = { v: Double -> String.format(Locale.US, "%.2f วิ", v) }
    val plain = { v: Double -> "${round(v).toInt()}" }
    val tenth = { v: Double -> String.format(Locale.US, "%.1f", v) }
}
