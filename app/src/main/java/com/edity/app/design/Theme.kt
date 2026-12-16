package com.edity.app.design

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider

/** Wraps the whole app once. There is one look: light, whatever the system theme says */
@Composable
fun EdityTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalIndication provides InkPress.OnLight,
        LocalTextSelectionColors provides TextSelectionColors(Palette.Ink, Palette.Sky2),
        content = content,
    )
}
