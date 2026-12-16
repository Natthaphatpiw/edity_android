package com.edity.app.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/** two to four ways of looking at the same thing: a grey track, the picked part white */
@Composable
fun <K> Segmented(options: List<Pair<K, String>>, selected: K, onSelect: (K) -> Unit, modifier: Modifier = Modifier) {
    val track = if (LocalGround.current == Ground.Card) Palette.N100 else Palette.N200
    Row(modifier.fillMaxWidth().background(track, Corner.pill).padding(4.dp).selectableGroup()) {
        options.forEach { (key, label) ->
            val on = key == selected
            Box(
                Modifier
                    .weight(1f)
                    .then(if (on) Modifier.knobShadow(Corner.pill).background(Palette.Card, Corner.pill) else Modifier)
                    .press(Corner.pill, role = Role.Tab) { onSelect(key) }
                    .semantics { this.selected = on }
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(label, style = if (on) Type.Base.semibold else Type.Base.medium, color = if (on) Palette.Ink else Palette.Ink2, align = TextAlign.Center, maxLines = 1)
            }
        }
    }
}
