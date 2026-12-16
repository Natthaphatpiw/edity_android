package com.edity.app.editor.panels

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Modifier
import com.edity.app.design.Corner
import com.edity.app.design.Palette
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.design.press
import com.edity.app.editor.engine.frameOf
import com.edity.app.editor.room.EditorModel
import com.edity.app.editor.room.FrameShape

/** The shape of the video */
@Composable
internal fun SizePanel(model: EditorModel) = ToolPanel("ขนาด", model) {
    PanelHint("คลิปบนไทม์ไลน์ปรับตามสัดส่วนที่เลือกทันที")
    ShapePick(model)
}

/** the frame shapes drawn to scale, so the choice is seen before it is read */
@Composable
internal fun ShapePick(model: EditorModel) = PanelGrid(FrameShape.all, 104.dp) { s, mod ->
    val on = model.project.aspectRatio == s.shape
    val (w, h) = frameOf(s.shape)
    val k = 34f / maxOf(w, h)
    val ink = if (on) Palette.Card else Palette.Ink
    Column(
        mod.background(if (on) Palette.Ink else Palette.N100, Corner.field).press(Corner.field, role = Role.RadioButton, onInk = on) { model.commit { it.copy(aspectRatio = s.shape) } }
            .semantics { selected = on }.heightIn(min = 108.dp).padding(10.dp),
        Arrangement.spacedBy(8.dp, Alignment.CenterVertically), Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) { Spacer(Modifier.size((w * k).dp, (h * k).dp).border(2.dp, ink, RoundedCornerShape(5.dp))) }
        Text(s.label, style = Type.Sm.medium, color = ink, align = TextAlign.Center)
    }
}
