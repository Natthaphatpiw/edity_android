package com.edity.app.design

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp

/** The switch alone, with [label] for TalkBack. Beside words use [SwitchRow], where the whole line is the target */
@Composable
fun Switch(checked: Boolean, onChange: (Boolean) -> Unit, label: String, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Box(
        modifier
            .clip(Corner.pill)
            .toggleable(checked, enabled = enabled, role = Role.Switch, onValueChange = onChange)
            .semantics { contentDescription = label },
    ) { SwitchKnob(checked, enabled) }
}

@Composable
private fun SwitchKnob(checked: Boolean, enabled: Boolean) {
    val track by animateColorAsState(if (checked) Palette.Ink else Palette.N300, Motion.quick())
    val at by animateDpAsState(if (checked) 21.dp else 3.dp, Motion.quick())
    Box(Modifier.alpha(if (enabled) 1f else 0.45f).size(48.dp, 30.dp).background(track, Corner.pill)) {
        Box(Modifier.offset { IntOffset(at.roundToPx(), 3.dp.roundToPx()) }.size(24.dp).background(Color.White, Corner.pill))
    }
}

/** a setting that is on or off: name, one line of help, the switch */
@Composable
fun SwitchRow(title: String, checked: Boolean, onChange: (Boolean) -> Unit, modifier: Modifier = Modifier, sub: String? = null, enabled: Boolean = true) {
    Row(
        modifier.fillMaxWidth().clip(Corner.field).toggleable(checked, enabled = enabled, role = Role.Switch, onValueChange = onChange).heightIn(min = 56.dp).padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = Type.Base.medium)
            if (sub != null) Text(sub, style = Type.Sm, color = Palette.Ink2)
        }
        SwitchKnob(checked, enabled)
    }
}

/** a box to tick, with its sentence */
@Composable
fun CheckRow(text: String, checked: Boolean, onChange: (Boolean) -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Row(
        modifier.fillMaxWidth().clip(Corner.field).toggleable(checked, enabled = enabled, role = Role.Checkbox, onValueChange = onChange).heightIn(min = 48.dp).padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val fill by animateColorAsState(if (checked) Palette.Ink else Color.White, Motion.quick())
        Box(
            Modifier.padding(top = 1.dp).size(22.dp).background(fill, Corner.tag).border(1.5.dp, if (checked) Palette.Ink else Palette.Muted, Corner.tag),
            contentAlignment = Alignment.Center,
        ) { if (checked) Icon(Glyph.Check, size = 15.dp, tint = Color.White, weight = 3f) }
        Text(text, Modifier.weight(1f), style = Type.Base, color = if (enabled) Palette.Ink else Palette.Muted)
    }
}

/** A choice that needs a sentence: name, help and what it costs. The picked one has an ink edge and a tick */
@Composable
fun OptionCard(title: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, text: String? = null, foot: String? = null, enabled: Boolean = true) {
    Box(
        modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.5f)
            .then(if (selected) Modifier else Modifier.raiseShadow(Corner.inner))
            .background(Palette.Card, Corner.inner)
            .border(1.5.dp, if (selected) Palette.Ink else Palette.N200, Corner.inner)
            .press(Corner.inner, enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .semantics { this.selected = selected }
            .padding(16.dp),
    ) {
        Column(Modifier.padding(end = 34.dp)) {
            Text(title, style = Type.Base.medium)
            if (text != null) Text(text, style = Type.Sm, color = Palette.Ink2)
            if (foot != null) Text(foot, Modifier.padding(top = 4.dp), style = Type.Sm.medium, color = Palette.SkyDeep)
        }
        if (selected) Tick(Modifier.align(Alignment.TopEnd))
    }
}

/** the round ink tick: done, or picked. Grey while it waits */
@Composable
fun Tick(modifier: Modifier = Modifier, done: Boolean = true) {
    Box(modifier.size(22.dp).background(if (done) Palette.Ink else Palette.N200, Corner.pill), contentAlignment = Alignment.Center) {
        Icon(Glyph.Check, size = 14.dp, tint = Color.White, weight = 3f)
    }
}

/** a whole number with a minus and a plus */
@Composable
fun Stepper(value: Int, onChange: (Int) -> Unit, label: String, modifier: Modifier = Modifier, range: IntRange = 0..99, unit: String = "") {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        RoundIconButton("ลด$label", { onChange(value - 1) }, glyph = Glyph.Minus, enabled = value > range.first, size = 44.dp)
        NumberText(if (unit.isEmpty()) "$value" else "$value $unit", Modifier.widthIn(min = 52.dp).semantics { contentDescription = "$label $value $unit" }, align = TextAlign.Center)
        RoundIconButton("เพิ่ม$label", { onChange(value + 1) }, glyph = Glyph.Plus, enabled = value < range.last, size = 44.dp)
    }
}
