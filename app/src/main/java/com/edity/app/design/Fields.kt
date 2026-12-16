package com.edity.app.design

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * A field with its label above, and under it one line: the error if there is one, else [help].
 * White on the ground, grey inside a card. [maxLength] cuts typing off and is counted only in [TextArea].
 */
@Composable
fun EdityTextField(
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String = "",
    help: String? = null,
    error: String? = null,
    enabled: Boolean = true,
    keyboard: KeyboardType = KeyboardType.Text,
    ime: ImeAction = ImeAction.Next,
    onIme: (() -> Unit)? = null,
    maxLength: Int = Int.MAX_VALUE,
    autofill: ContentType? = null,
    prefix: String? = null,
    suffix: String? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val secret = keyboard == KeyboardType.Password || keyboard == KeyboardType.NumberPassword
    var open by rememberSaveable { mutableStateOf(false) }
    Labelled(label, help, error, modifier) {
        FieldBox(
            value, { onChange(it.take(maxLength)) }, label ?: placeholder, placeholder, error, enabled,
            options = KeyboardOptions(if (keyboard == KeyboardType.Text) KeyboardCapitalization.Sentences else KeyboardCapitalization.None, autoCorrectEnabled = keyboard == KeyboardType.Text, keyboardType = keyboard, imeAction = ime),
            onIme = onIme,
            autofill = autofill,
            mask = if (secret && !open) PasswordVisualTransformation() else VisualTransformation.None,
            leading = prefix?.let { { Text(it, color = Palette.Ink2) } },
            trailing = when {
                secret -> ({ FieldButton(if (open) "ซ่อนรหัสผ่าน" else "แสดงรหัสผ่าน", if (open) Glyph.EyeOff else Glyph.Eye) { open = !open } })
                suffix != null -> ({ Text(suffix, Modifier.padding(end = 10.dp), style = Type.Sm, color = Palette.Ink2) })
                else -> trailing
            },
        )
    }
}

/** Several lines of text. With [maxLength] the count shows under the field */
@Composable
fun TextArea(
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String = "",
    help: String? = null,
    error: String? = null,
    enabled: Boolean = true,
    minLines: Int = 3,
    maxLines: Int = 10,
    maxLength: Int = Int.MAX_VALUE,
) {
    val count = if (maxLength == Int.MAX_VALUE) null else "${value.length}/$maxLength"
    Labelled(label, help, error, modifier, count) {
        FieldBox(
            value, { onChange(it.take(maxLength)) }, label ?: placeholder, placeholder, error, enabled,
            options = KeyboardOptions(KeyboardCapitalization.Sentences),
            minLines = minLines, maxLines = maxLines,
        )
    }
}

/** the search pill. [onSearch] fires on the keyboard's search key */
@Composable
fun SearchField(value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier, placeholder: String = "ค้นหา", onSearch: () -> Unit = {}) {
    FieldBox(
        value, onChange, placeholder, placeholder, null, true, modifier,
        options = KeyboardOptions(imeAction = ImeAction.Search),
        onIme = onSearch,
        shape = Corner.pill,
        leading = { Icon(Glyph.Search, size = 20.dp, tint = Palette.Ink2) },
        trailing = if (value.isEmpty()) null else ({ FieldButton("ล้างคำค้น", Glyph.Close) { onChange("") } }),
    )
}

/** label above, error or help below: for any control that is not a text field too */
@Composable
fun Labelled(label: String?, help: String? = null, error: String? = null, modifier: Modifier = Modifier, count: String? = null, content: @Composable () -> Unit) {
    Column(modifier.fillMaxWidth()) {
        if (label != null) Text(label, Modifier.padding(bottom = 6.dp), style = Type.Sm.medium)
        content()
        val under = error ?: help
        if (under != null || count != null) Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                under.orEmpty(),
                Modifier.weight(1f).then(if (error != null) Modifier.semantics { liveRegion = LiveRegionMode.Polite } else Modifier),
                style = Type.Sm, color = if (error != null) Palette.Bad else Palette.Ink2,
            )
            if (count != null) NumberText(count, style = Type.Sm, color = Palette.Ink2)
        }
    }
}

@Composable
private fun FieldBox(
    value: String,
    onChange: (String) -> Unit,
    name: String,
    placeholder: String,
    error: String?,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    options: KeyboardOptions = KeyboardOptions.Default,
    onIme: (() -> Unit)? = null,
    autofill: ContentType? = null,
    mask: VisualTransformation = VisualTransformation.None,
    minLines: Int = 1,
    maxLines: Int = 1,
    shape: androidx.compose.ui.graphics.Shape = Corner.field,
    style: TextStyle = Type.Base,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val source = remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    val edge = when {
        error != null -> Palette.Bad
        focused -> Palette.Ink
        else -> Color.Transparent
    }
    CompositionLocalProvider(LocalTextSelectionColors provides Selection) {
        BasicTextField(
            value, onChange,
            modifier.fillMaxWidth().semantics {
                contentDescription = name
                if (error != null) error(error)
                if (autofill != null) contentType = autofill
            },
            enabled = enabled,
            textStyle = style.copy(color = if (enabled) Palette.Ink else Palette.Muted),
            keyboardOptions = options,
            keyboardActions = if (onIme == null) KeyboardActions.Default else KeyboardActions { onIme() },
            singleLine = maxLines == 1,
            minLines = minLines,
            maxLines = maxLines,
            visualTransformation = mask,
            interactionSource = source,
            cursorBrush = SolidColor(Palette.Ink),
        ) { inner ->
            Row(
                Modifier.raised(shape).border(1.5.dp, edge, shape).heightIn(min = FieldHeight).padding(start = 16.dp, end = if (trailing == null) 16.dp else 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = if (maxLines == 1) Alignment.CenterVertically else Alignment.Top,
            ) {
                leading?.invoke()
                Box(Modifier.weight(1f).padding(vertical = if (maxLines == 1) 8.dp else 14.dp)) {
                    if (value.isEmpty()) Text(placeholder, style = style, color = Palette.Muted, maxLines = if (maxLines == 1) 1 else maxLines)
                    inner()
                }
                trailing?.invoke()
            }
        }
    }
}

@Composable
private fun FieldButton(label: String, glyph: Glyph, onClick: () -> Unit) {
    Box(Modifier.press(Corner.pill, onClick = onClick).semantics { contentDescription = label }.padding(11.dp)) { Icon(glyph, size = 20.dp, tint = Palette.Ink2) }
}

internal val FieldHeight: Dp = 52.dp
private val Selection = androidx.compose.foundation.text.selection.TextSelectionColors(Palette.Ink, Palette.Sky2)
