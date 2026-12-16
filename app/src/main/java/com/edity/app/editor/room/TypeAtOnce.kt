package com.edity.app.editor.room

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester

/** A question with one field: the keyboard is there when it opens */
@Composable
internal fun Modifier.typeAtOnce(): Modifier {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        // the window of the question needs a moment before it takes the focus
        repeat(3) { withFrameNanos { } }
        runCatching { focus.requestFocus() }
    }
    return focusRequester(focus)
}
