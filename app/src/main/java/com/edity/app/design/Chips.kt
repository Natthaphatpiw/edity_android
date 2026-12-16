package com.edity.app.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** a filter, or one option among many. The picked one is ink */
@Composable
fun Chip(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, icon: DuoIcon? = null, glyph: Glyph? = null) {
    Row(
        modifier
            .then(if (selected) Modifier.background(Palette.Ink, Corner.pill) else Modifier.raised(Corner.pill))
            .press(Corner.pill, enabled = enabled, role = Role.Tab, onInk = selected, onClick = onClick)
            .semantics { this.selected = selected }
            .heightIn(min = 44.dp)
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(LocalTint provides if (selected) Color.White else Palette.N700) {
            if (icon != null) Duo(icon, size = 20.dp, invert = selected)
            Text(text, style = if (selected) Type.Sm.medium else Type.Sm, maxLines = 1)
            if (glyph != null) Icon(glyph, size = 16.dp)
        }
    }
}

/**
 * One choice from a row that scrolls sideways, out to the edges of the page or sheet it is on.
 * Options are key to label, as in Labels.kt: `Labels.marketCategories.toList()`.
 */
@Composable
fun <K> ChipRow(options: List<Pair<K, String>>, selected: K?, onSelect: (K) -> Unit, modifier: Modifier = Modifier) {
    val state = rememberLazyListState(initialFirstVisibleItemIndex = options.indexOfFirst { it.first == selected }.coerceAtLeast(0))
    LazyRow(
        modifier.bleed().selectableGroup(),
        state = state,
        contentPadding = PaddingValues(start = LocalSide.current, end = LocalSide.current, top = 4.dp, bottom = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(options) { (key, label) -> Chip(label, key == selected, { onSelect(key) }) }
    }
}

/** the same chips wrapping over several lines. Several can be picked: the caller keeps the set */
@Composable
fun <K> ChipFlow(options: List<Pair<K, String>>, isSelected: (K) -> Boolean, onToggle: (K) -> Unit, modifier: Modifier = Modifier, enabled: (K) -> Boolean = { true }) {
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { (key, label) -> Chip(label, isSelected(key), { onToggle(key) }, enabled = enabled(key) || isSelected(key)) }
    }
}
