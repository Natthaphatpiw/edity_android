package com.edity.app.design

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.snap
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.edity.app.hub.me.step
import kotlinx.coroutines.delay

/**
 * A small count with a minus and a plus: people, rounds, days. Money is typed. [label] and the line under it stand at
 * the left, the buttons at the right. A button that stays pressed goes on by itself, so 30 days are not 23 taps.
 */
@Composable
fun StepperRow(label: String, value: Int, onChange: (Int) -> Unit, range: IntRange, unit: String, modifier: Modifier = Modifier, help: String? = null, error: String? = null) {
    val count by rememberUpdatedState(value)
    fun step(by: Int): Boolean {
        val next = (count + by).coerceIn(range)
        if (next != count) onChange(next)
        return next != range.first && next != range.last
    }
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(label, style = Type.Sm.medium)
            (error ?: help)?.let { Text(it, Modifier.then(if (error != null) Modifier.semantics { liveRegion = LiveRegionMode.Polite } else Modifier), style = Type.Sm, color = if (error != null) Palette.Bad else Palette.Ink2) }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            StepButton("ลด$label", Glyph.Minus, value > range.first) { step(-1) }
            Column(
                Modifier.widthIn(min = 56.dp).clearAndSetSemantics { contentDescription = "$label $value $unit"; liveRegion = LiveRegionMode.Polite },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                RollingNumber(value)
                Text(unit, style = Type.Xs, color = Palette.Ink2)
            }
            StepButton("เพิ่ม$label", Glyph.Plus, value < range.last) { step(1) }
        }
    }
}

/** one step for a tap; while it stays pressed, one after another. [onStep] is false at the end of the range */
@Composable
private fun StepButton(label: String, glyph: Glyph, enabled: Boolean, onStep: () -> Boolean) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val step by rememberUpdatedState(onStep)
    var ran by remember { mutableStateOf(false) }
    LaunchedEffect(pressed) {
        if (!pressed) return@LaunchedEffect
        ran = false
        delay(450)
        ran = true
        while (step()) delay(110)
    }
    Box(
        Modifier
            .alpha(if (enabled) 1f else 0.45f)
            .raised(Corner.pill)
            .clip(Corner.pill)
            .clickable(source, InkPress.OnLight, enabled, role = Role.Button) { if (ran) ran = false else step() }
            .semantics { contentDescription = label }
            .size(48.dp),
        contentAlignment = Alignment.Center,
    ) { Icon(glyph, size = 20.dp) }
}

/** Every digit rolls by itself: up from below when the number grows, down from above when it shrinks. All digits are equally wide, so nothing around them moves */
@Composable
fun RollingNumber(value: Int, modifier: Modifier = Modifier, style: TextStyle = Type.Lg.semibold) {
    val last = remember { intArrayOf(value) }
    val up = value >= last[0]
    SideEffect { last[0] = value }
    Row(modifier.clipToBounds()) {
        val digits = value.toString()
        digits.forEachIndexed { i, digit ->
            // counted from the right, so the ones stay the ones when a ten comes before them
            key(digits.length - i) {
                AnimatedContent(digit, transitionSpec = {
                    val way = if (up) 1 else -1
                    (slideInVertically(Motion.normal()) { it * way } + fadeIn(Motion.quick()) togetherWith slideOutVertically(Motion.normal()) { -it * way } + fadeOut(Motion.quick())) using SizeTransform(clip = false) { _, _ -> snap() }
                }, label = "digit") { NumberText("$it", style = style) }
            }
        }
    }
}
