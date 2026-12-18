package com.edity.app.editor.panels

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.CopyButton
import com.edity.app.design.Hairline
import com.edity.app.design.Heading
import com.edity.app.design.LinkButton
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.semibold
import com.edity.app.editor.room.EditorModel
import com.edity.app.editor.room.EditorPanel

/** A tool in the timeline's place: its name, เสร็จ, and what it offers. [scrolls] false when the content is a list of its own */
@Composable
internal fun ToolPanel(title: String, model: EditorModel, scrolls: Boolean = true, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(start = 18.dp, end = 12.dp, top = 8.dp, bottom = 2.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
            Heading(title, Modifier.weight(1f), style = Type.Lg.semibold, maxLines = 1)
            PillButton("เสร็จ", { model.endGesture(); model.panel = EditorPanel.Timeline }, size = ButtonSize.Small)
        }
        if (scrolls) Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 28.dp), Arrangement.spacedBy(14.dp), content = content)
        else content()
    }
}

/** One subject inside a tool, with one small action at its right, or a button that [copies]. No title when the tool's own name says it */
@Composable
internal fun PanelPart(title: String = "", action: String? = null, onAction: () -> Unit = {}, copies: (() -> String)? = null, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
        if (title.isNotEmpty()) Row(Modifier.fillMaxWidth().heightIn(min = 44.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
            Heading(title, Modifier.weight(1f), style = Type.Base.semibold)
            if (action != null) LinkButton(action, onAction)
            if (copies != null) CopyButton("คัดลอก", copies, kind = ButtonKind.Quiet, size = ButtonSize.Small, label = "คัดลอก$title")
        }
        content()
        Hairline(Modifier.padding(top = 8.dp))
    }
}

@Composable
internal fun PanelHint(text: String, modifier: Modifier = Modifier) = Text(text, modifier, style = Type.Sm, color = Palette.Ink2)
