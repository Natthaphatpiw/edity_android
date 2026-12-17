package com.edity.app.design

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

internal val TopBarHeight = 64.dp

/** the bar of a pushed screen: round back, centred title, one action. [Page] draws it; use it alone only on a full-screen tool */
@Composable
fun TopBar(title: String, onBack: () -> Unit, modifier: Modifier = Modifier, sub: String? = null, action: (@Composable () -> Unit)? = null, close: Boolean = false) {
    Box(modifier.fillMaxWidth().heightIn(min = TopBarHeight).padding(horizontal = Space.screen).semantics { isTraversalGroup = true }, contentAlignment = Alignment.Center) {
        RoundIconButton(if (close) "ปิด" else "กลับ", onBack, Modifier.align(Alignment.CenterStart), glyph = if (close) Glyph.Close else Glyph.Back)
        // two lines of large text make the bar taller; [Page] measures it
        Column(Modifier.padding(horizontal = 58.dp, vertical = 6.dp).widthIn(max = 420.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Heading(title, style = Type.Lg.semibold, align = TextAlign.Center, maxLines = 2)
            if (sub != null) Text(sub, style = Type.Xs, color = Palette.N700, align = TextAlign.Center, maxLines = 2)
        }
        if (action != null) Row(Modifier.align(Alignment.CenterEnd), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { action() }
    }
}
