package com.edity.app.shared

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.edity.app.core.state.GoesOn
import com.edity.app.design.BottomSheet
import com.edity.app.design.Corner
import com.edity.app.design.Glyph
import com.edity.app.design.Hairline
import com.edity.app.design.Icon
import com.edity.app.design.Labelled
import com.edity.app.design.MoreRows
import com.edity.app.design.Palette
import com.edity.app.design.Text
import com.edity.app.design.Tick
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.design.press
import com.edity.app.design.pressRow
import com.edity.app.design.raised

/** what a field that opens something shows: its value, and a small sign at the right. Same size as a text field */
@Composable
fun FieldFace(text: String, onClick: () -> Unit, label: String, modifier: Modifier = Modifier, empty: String = "เลือก", glyph: Glyph = Glyph.Down, enabled: Boolean = true) {
    Row(
        modifier.fillMaxWidth().alpha(if (enabled) 1f else 0.45f).raised(Corner.field).press(Corner.field, enabled = enabled, onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = "$label ${text.ifEmpty { empty }}" }
            .heightIn(min = 52.dp).padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text.ifEmpty { empty }, Modifier.weight(1f).clearAndSetSemantics { }, color = if (text.isEmpty()) Palette.Muted else Palette.Ink, maxLines = 2)
        Icon(glyph, size = 18.dp, tint = Palette.Ink2)
    }
}

/** One of a list, picked in a sheet. For two to six short options use chips or a segmented control instead. [more] where the options come in pages */
@Composable
fun <K> PickField(label: String, options: List<Pair<K, String>>, value: K, onPick: (K) -> Unit, modifier: Modifier = Modifier, help: String? = null, error: String? = null, empty: String = "เลือก", enabled: Boolean = true, more: GoesOn? = null) {
    var open by rememberSaveable { mutableStateOf(false) }
    Labelled(label, modifier, help, error) { FieldFace(options.firstOrNull { it.first == value }?.second.orEmpty(), { open = true }, label, empty = empty, enabled = enabled) }
    PickSheet(open, { open = false }, label, options, value, onPick, more = more)
}

/** the list behind [PickField], also used alone where a small control opens it */
@Composable
fun <K> PickSheet(open: Boolean, onClose: () -> Unit, title: String, options: List<Pair<K, String>>, value: K?, onPick: (K) -> Unit, help: String? = null, more: GoesOn? = null) {
    BottomSheet(open, onClose, title, help) {
        options.forEachIndexed { i, (key, name) ->
            if (i > 0) Hairline()
            PickRow(name, key == value, { onClose(); onPick(key) })
        }
        if (more != null) MoreRows(more)
    }
}

/** one choice of several as a row, in a sheet or inside a card: the picked one has the tick */
@Composable
fun PickRow(name: String, picked: Boolean, onPick: () -> Unit, sub: String? = null) = Row(
    Modifier.fillMaxWidth().pressRow(role = Role.RadioButton, onClick = onPick).semantics { selected = picked }.heightIn(min = 54.dp).padding(vertical = 8.dp),
    horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically,
) {
    Column(Modifier.weight(1f)) {
        Text(name, style = if (picked) Type.Base.medium else Type.Base)
        if (sub != null) Text(sub, style = Type.Sm, color = Palette.Ink2)
    }
    if (picked) Tick()
}

/** a small pill that changes one thing in place: the step of a clip, whether the money is in */
@Composable
fun <K> PickPill(title: String, options: List<Pair<K, String>>, value: K, onPick: (K) -> Unit, modifier: Modifier = Modifier, tone: Color = Palette.Ink, enabled: Boolean = true) {
    var open by rememberSaveable { mutableStateOf(false) }
    val name = options.firstOrNull { it.first == value }?.second.orEmpty()
    Row(
        modifier.raised(Corner.pill).press(Corner.pill, enabled = enabled) { open = true }.semantics(mergeDescendants = true) { contentDescription = "$title $name" }.heightIn(min = 48.dp).padding(horizontal = 14.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(name, Modifier.weight(1f, fill = false).clearAndSetSemantics { }, style = Type.Sm.medium, color = tone, maxLines = 1)
        Icon(Glyph.Down, size = 14.dp, tint = tone)
    }
    PickSheet(open, { open = false }, title, options, value, { if (it != value) onPick(it) })
}
