package com.edity.app.shared

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.EdityTextField
import com.edity.app.design.Glyph
import com.edity.app.design.Labelled
import com.edity.app.design.PillButton
import com.edity.app.design.RoundIconButton

/** A list of short lines a form grows one by one: deliverables, the points of a brief */
@Composable
fun LinesField(label: String, lines: List<String>, onChange: (List<String>) -> Unit, modifier: Modifier = Modifier, placeholder: String = "", most: Int = 8, maxLength: Int = 120, help: String? = null, error: String? = null, add: String = "เพิ่มอีกข้อ") {
    Labelled(label, help, error, modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            lines.forEachIndexed { i, line ->
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    EdityTextField(line, { v -> onChange(lines.mapIndexed { j, l -> if (j == i) v else l }) }, Modifier.weight(1f), placeholder = if (i == 0) placeholder else "ข้อ ${i + 1}", maxLength = maxLength)
                    if (lines.size > 1) RoundIconButton("เอาข้อ ${i + 1} ออก", { onChange(lines.filterIndexed { j, _ -> j != i }) }, glyph = Glyph.Close)
                }
            }
            if (lines.size < most) PillButton(add, { onChange(lines + "") }, kind = ButtonKind.Line, size = ButtonSize.Small, glyph = Glyph.Plus)
        }
    }
}
