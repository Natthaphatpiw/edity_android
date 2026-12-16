package com.edity.app.make.templates

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.clock
import com.edity.app.core.generated.Labels
import com.edity.app.core.generated.TemplateSpec
import com.edity.app.design.Corner
import com.edity.app.design.Hairline
import com.edity.app.design.NumberText
import com.edity.app.design.Palette
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.medium
import java.util.Locale

/** every shot in order: when, what, how, the words on it */
@Composable
internal fun SlotList(spec: TemplateSpec) = Column {
    var start = 0.0
    spec.slots.forEachIndexed { i, s ->
        if (i > 0) Hairline()
        val from = start
        start += s.duration
        Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) { }.padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            NumberText(clock(from), Modifier.widthIn(min = 34.dp).alignByBaseline(), style = Type.Sm, color = Palette.Ink2)
            Column(Modifier.weight(1f).alignByBaseline()) {
                Text(s.label, style = Type.Base.medium)
                if (s.hint.isNotBlank()) Text(s.hint, style = Type.Sm, color = Palette.Ink2)
                val words = spec.texts.filter { it.slot.toInt() == i }
                if (words.isNotEmpty()) FlowRow(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    words.forEach { Text("“${it.text}”", Modifier.background(Palette.N100, Corner.tag).padding(horizontal = 10.dp, vertical = 4.dp), style = Type.Sm) }
                }
            }
            Column(Modifier.alignByBaseline(), horizontalAlignment = Alignment.End) {
                NumberText("${String.format(Locale.US, "%.1f", s.duration)} วิ", style = Type.Sm, color = Palette.Ink2)
                if (i > 0 && s.transition.isNotEmpty() && s.transition != "none") Text(Labels.transitionLabels[s.transition] ?: s.transition, style = Type.Sm, color = Palette.Ink2)
            }
        }
    }
}
