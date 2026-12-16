package com.edity.app.market

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.unit.dp
import com.edity.app.design.DuoIcon
import com.edity.app.design.RoundIconButton
import com.edity.app.design.Spinner
import com.edity.app.design.TextArea

/** The line to write in at the foot of a room, with its round send button */
@Composable
internal fun Composer(value: String, onChange: (String) -> Unit, hint: String, onSend: () -> Unit, modifier: Modifier = Modifier, busy: Boolean = false, label: String = "ส่งข้อความ", ready: Boolean = true, onWriting: (Boolean) -> Unit = {}) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
        TextArea(value, { onChange(it.take(1000)) }, Modifier.weight(1f).onFocusChanged { onWriting(it.hasFocus) }, placeholder = hint, minLines = 1, maxLines = 4)
        if (busy) Box(Modifier.size(52.dp), contentAlignment = Alignment.Center) { Spinner() }
        else RoundIconButton(label, onSend, icon = DuoIcon.Send, ink = true, enabled = ready && value.isNotBlank(), size = 52.dp)
    }
}
