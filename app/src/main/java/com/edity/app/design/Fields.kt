package com.edity.app.design

import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.InteractionSource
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
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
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
 *
 * [check] says what is wrong with a text, null when nothing is. Nobody is told off while they begin to type: it speaks
 * up once the field was left with something in it, and from then on while typing. [asked] is for after the button was
 * pressed: then it speaks at once, about an empty field too. The rules live in `shared/Checks.kt`. [error] is for what
 * only the server or the rest of the form can know, and wins.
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
    check: ((String) -> String?)? = null,
    asked: Boolean = false,
) {
    val secret = keyboard == KeyboardType.Password || keyboard == KeyboardType.NumberPassword
    var open by rememberSaveable { mutableStateOf(false) }
    val judge = rememberJudge(value)
    val wrong = error ?: judge.of(value, check, asked)
    Labelled(label, modifier.then(judge.watch), help, wrong) {
        FieldBox(
            value, { onChange(it.take(maxLength)) }, label ?: placeholder, placeholder, wrong, enabled,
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

/** calls [onLeft] when the last of the fields inside loses the cursor: for a rule that two of them share */
@Composable
internal fun Modifier.leaves(onLeft: () -> Unit): Modifier {
    val inside = remember { booleanArrayOf(false) }
    return onFocusChanged { f -> if (inside[0] && !f.hasFocus) onLeft(); inside[0] = f.hasFocus }
}

/** when a field may speak up about what is in it. Plain, so that it can be tested */
internal fun speaksUp(value: String, left: Boolean, asked: Boolean) = asked || left && value.isNotBlank()

/** remembers that a field was left with something in it */
private class Judge(private val left: MutableState<Boolean>, now: () -> String) {
    private var inside = false
    val watch = Modifier.onFocusChanged { f ->
        if (inside && !f.hasFocus && now().isNotBlank()) left.value = true
        inside = f.hasFocus
    }

    fun of(value: String, check: ((String) -> String?)?, asked: Boolean) = if (check != null && speaksUp(value, left.value, asked)) check(value) else null
}

@Composable
private fun rememberJudge(value: String): Judge {
    val left = rememberSaveable { mutableStateOf(false) }
    val now by rememberUpdatedState(value)
    return remember { Judge(left) { now } }
}

/** Several lines of text. With [maxLength] the count shows under the field. [check] and [asked] as in [EdityTextField] */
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
    check: ((String) -> String?)? = null,
    asked: Boolean = false,
) {
    val count = if (maxLength == Int.MAX_VALUE) null else "${value.length}/$maxLength"
    val judge = rememberJudge(value)
    val wrong = error ?: judge.of(value, check, asked)
    Labelled(label, modifier.then(judge.watch), help, wrong, count) {
        FieldBox(
            value, { onChange(it.take(maxLength)) }, label ?: placeholder, placeholder, wrong, enabled,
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
fun Labelled(label: String?, modifier: Modifier = Modifier, help: String? = null, error: String? = null, count: String? = null, content: @Composable () -> Unit) {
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
                Modifier.raised(shape).focusEdge(source, shape, wrong = error != null).heightIn(min = FieldHeight).padding(start = 16.dp, end = if (trailing == null) 16.dp else 6.dp),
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

/** the edge of the field that is being typed in, red when something is wrong with it. For the few fields that are drawn by themselves as well */
@Composable
internal fun Modifier.focusEdge(source: InteractionSource, shape: Shape, wrong: Boolean = false): Modifier {
    val focused by source.collectIsFocusedAsState()
    return border(1.5.dp, if (wrong) Palette.Bad else if (focused) Palette.Ink else Color.Transparent, shape)
}

@Composable
private fun FieldButton(label: String, glyph: Glyph, onClick: () -> Unit) {
    Box(Modifier.press(Corner.pill, onClick = onClick).semantics { contentDescription = label }.padding(11.dp)) { Icon(glyph, size = 20.dp, tint = Palette.Ink2) }
}

internal val FieldHeight: Dp = 52.dp
private val Selection = androidx.compose.foundation.text.selection.TextSelectionColors(Palette.Ink, Palette.Sky2)
