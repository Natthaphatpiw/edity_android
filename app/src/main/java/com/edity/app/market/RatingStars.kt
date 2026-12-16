package com.edity.app.market

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.edity.app.design.Corner
import com.edity.app.design.Text
import com.edity.app.design.press
import com.edity.app.shared.RatingStar
import java.util.Locale

/** five stars, filled up to the rating */
@Composable
internal fun Stars(value: Double, modifier: Modifier = Modifier, size: Dp = 16.dp) {
    Row(modifier.clearAndSetSemantics { contentDescription = "${String.format(Locale.US, "%.1f", value)} จาก 5 ดาว" }, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        repeat(5) { i -> RatingStar(size = size, fill = if (value >= i + 0.75) 1f else if (value >= i + 0.25) 0.5f else 0f) }
    }
}

/** tap a star to give that many */
@Composable
internal fun StarPicker(label: String, value: Int, onChange: (Int) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        Row(Modifier.selectableGroup()) {
            for (n in 1..5) {
                Box(
                    Modifier.size(42.dp, 48.dp).press(Corner.pill, role = Role.RadioButton) { onChange(n) }.semantics { contentDescription = "$label $n ดาว"; selected = value == n },
                    contentAlignment = Alignment.Center,
                ) { RatingStar(size = 28.dp, fill = if (n <= value) 1f else 0f) }
            }
        }
    }
}
