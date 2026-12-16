package com.edity.app.shared

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.edity.app.core.net.ApiException
import com.edity.app.design.ButtonKind
import com.edity.app.design.Corner
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.Text
import com.edity.app.design.Type

/** Help from Edity inside a form: what it can do, one button, and the answer under it */
@Composable
fun OfferBox(text: String, button: String, onClick: () -> Unit, modifier: Modifier = Modifier, busy: String? = null, error: ApiException? = null, content: @Composable ColumnScope.() -> Unit = {}) {
    Column(modifier.fillMaxWidth().background(Palette.NoteSky, Corner.field).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(text, style = Type.Sm)
        PillButton(busy ?: button, onClick, kind = ButtonKind.Line, busy = busy != null)
        CallError(error)
        content()
    }
}
