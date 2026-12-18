package com.edity.app.market

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.edity.app.core.media.openLink
import com.edity.app.design.CardHead
import com.edity.app.design.EdityCard
import com.edity.app.design.Glyph
import com.edity.app.design.Icon
import com.edity.app.design.LinkButton
import com.edity.app.design.Motion
import com.edity.app.design.Palette
import com.edity.app.design.Text
import com.edity.app.design.Toasts
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.design.pressRow

/** one part of a form: a heading and its fields */
@Composable
internal fun FormCard(title: String, modifier: Modifier = Modifier, sub: String? = null, content: @Composable ColumnScope.() -> Unit) {
    EdityCard(modifier) {
        CardHead(title, sub = sub)
        Column(Modifier.padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(18.dp), content = content)
    }
}

/** A part that opens when its name is pressed */
@Composable
internal fun Folded(title: String, modifier: Modifier = Modifier, sub: String? = null, open: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    var shown by rememberSaveable { mutableStateOf(open) }
    Folded(title, shown, { shown = it }, modifier, sub, content = content)
}

/** the same where the page opens it too, to show what is wrong inside */
@Composable
internal fun Folded(title: String, shown: Boolean, onShown: (Boolean) -> Unit, modifier: Modifier = Modifier, sub: String? = null, style: TextStyle = Type.Base.medium, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier) {
        Row(
            Modifier.fillMaxWidth().pressRow { onShown(!shown) }.semantics { stateDescription = if (shown) "เปิดอยู่" else "ปิดอยู่" }.heightIn(min = 48.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f).padding(vertical = 6.dp)) {
                Text(title, style = style)
                if (sub != null) Text(sub, style = Type.Sm, color = Palette.Ink2)
            }
            Icon(if (shown) Glyph.Up else Glyph.Down, size = 18.dp, tint = Palette.Ink2)
        }
        AnimatedVisibility(shown, enter = expandVertically(Motion.normal()) + fadeIn(Motion.normal()), exit = shrinkVertically(Motion.normal()) + fadeOut(Motion.quick())) { Column(content = content) }
    }
}

/** a web address somebody gave, opened in the browser */
@Composable
internal fun WebLink(url: String, modifier: Modifier = Modifier, before: String = "") {
    val context = LocalContext.current
    LinkButton(before + shortLink(url), { if (!context.openLink(url)) Toasts.show("เปิดลิงก์นี้ไม่ได้") }, modifier.offset(x = (-8).dp), style = Type.Base.medium)
}
