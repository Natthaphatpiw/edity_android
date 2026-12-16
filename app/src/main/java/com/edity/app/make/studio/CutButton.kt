package com.edity.app.make.studio

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.edity.app.design.Corner
import com.edity.app.design.NumberText
import com.edity.app.design.Palette
import com.edity.app.design.Spinner
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.design.press
import com.edity.app.design.semibold

/** the studio's main action, with what it will take at its end */
@Composable
internal fun CutButton(text: String, cost: String?, onClick: () -> Unit, modifier: Modifier = Modifier, busy: Boolean = false) {
    Row(
        modifier.fillMaxWidth().background(Palette.Ink, Corner.pill).press(Corner.pill, enabled = !busy, onInk = true, onClick = onClick).heightIn(min = 56.dp).padding(horizontal = 24.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (busy) Spinner(size = 18.dp, color = Palette.Card)
        Text(text, Modifier.weight(1f), style = Type.Base.semibold, color = Palette.Card)
        if (cost != null) NumberText(cost, style = Type.Sm.medium, color = Palette.Sky2)
    }
}
