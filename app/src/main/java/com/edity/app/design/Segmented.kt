package com.edity.app.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/**
 * Two to four ways of looking at the same thing: a grey track, the picked part white. Equal parts while every name
 * fits its own; with longer names or larger text the parts take the width of their names, and when a row
 * cannot hold them they stand under each other. A name is never cut.
 */
@Composable
fun <K> Segmented(options: List<Pair<K, String>>, selected: K, onSelect: (K) -> Unit, modifier: Modifier = Modifier) {
    val track = if (LocalGround.current == Ground.Card) Palette.N100 else Palette.N200
    val measure = rememberTextMeasurer()
    val density = LocalDensity.current
    val names = remember(options, density, measure) { options.map { (_, label) -> with(density) { measure.measure(label, Type.Base.semibold, maxLines = 1).size.width.toDp() } + PartPadding * 2 } }
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val room = maxWidth - 8.dp
        val equal = names.all { it <= room / options.size }
        val total = names.fold(0.dp) { sum, w -> sum + w }
        if (total <= room) Row(Modifier.fillMaxWidth().background(track, Corner.pill).padding(4.dp).selectableGroup()) {
            options.forEachIndexed { i, (key, label) -> Part(label, key == selected, Modifier.weight(if (equal) 1f else names[i] / room)) { onSelect(key) } }
        } else Column(Modifier.fillMaxWidth().background(track, Corner.card).padding(4.dp).selectableGroup()) {
            options.forEach { (key, label) -> Part(label, key == selected, Modifier.fillMaxWidth()) { onSelect(key) } }
        }
    }
}

private val PartPadding = 8.dp

@Composable
private fun Part(label: String, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .then(if (on) Modifier.knobShadow(Corner.pill).background(Palette.Card, Corner.pill) else Modifier)
            .press(Corner.pill, role = Role.Tab, onClick = onClick)
            .semantics { this.selected = on }
            .heightIn(min = 48.dp)
            .padding(horizontal = PartPadding, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = if (on) Type.Base.semibold else Type.Base.medium, color = if (on) Palette.Ink else Palette.Ink2, align = TextAlign.Center)
    }
}
