package com.edity.app.design

import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp

/** The code from an email, one box per digit. One real field sits behind the boxes, so pasting and autofill work. [onFull] fires when the last digit is in */
@Composable
fun CodeField(value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier, length: Int = 6, label: String? = null, error: String? = null, enabled: Boolean = true, onFull: (String) -> Unit = {}) {
    val source = remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    Labelled(label, error = error, modifier = modifier) {
        BasicTextField(
            TextFieldValue(value, TextRange(value.length)),
            { next ->
                val digits = next.text.filter(Char::isDigit).take(length)
                if (digits != value) {
                    onChange(digits)
                    if (digits.length == length) onFull(digits)
                }
            },
            Modifier.fillMaxWidth().semantics {
                contentDescription = label ?: "รหัส"
                contentType = ContentType.SmsOtpCode
            },
            enabled = enabled,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions { if (value.length == length) onFull(value) },
            singleLine = true,
            interactionSource = source,
            decorationBox = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(length) { i ->
                        val here = focused && i == value.length.coerceAtMost(length - 1)
                        val edge = if (error != null) Palette.Bad else if (here) Palette.Ink else Color.Transparent
                        Box(
                            Modifier.weight(1f).widthIn(max = 60.dp).raised(Corner.field).border(1.5.dp, edge, Corner.field).heightIn(min = 60.dp),
                            contentAlignment = Alignment.Center,
                        ) { NumberText(value.getOrNull(i)?.toString().orEmpty(), style = Type.Xl2) }
                    }
                }
            },
        )
    }
}
