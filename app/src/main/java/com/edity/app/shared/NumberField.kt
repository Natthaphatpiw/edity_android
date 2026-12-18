package com.edity.app.shared

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.edity.app.core.format.whole
import com.edity.app.design.EdityTextField

/** A whole number. Zero shows as an empty field, so nobody has to delete it first */
@Composable
fun NumberField(label: String?, value: Double, onChange: (Double) -> Unit, modifier: Modifier = Modifier, suffix: String? = null, placeholder: String = "0", help: String? = null, error: String? = null, max: Double = 100_000_000.0, enabled: Boolean = true, ime: ImeAction = ImeAction.Next, check: Check? = null, asked: Boolean = false) {
    var typed by rememberSaveable { mutableStateOf(if (value == 0.0) "" else value.whole) }
    // the form may change the value by itself: a template, an answer of the AI
    LaunchedEffect(value) { if ((typed.toDoubleOrNull() ?: 0.0) != value) typed = if (value == 0.0) "" else value.whole }
    EdityTextField(
        typed,
        {
            val digits = it.filter(Char::isDigit).trimStart('0').take(9)
            val n = digits.toDoubleOrNull() ?: 0.0
            if (n <= max) { typed = digits; onChange(n) }
        },
        modifier, label = label, placeholder = placeholder, help = help, error = error, enabled = enabled, keyboard = KeyboardType.Number, ime = ime, suffix = suffix,
        check = check, asked = asked,
    )
}
