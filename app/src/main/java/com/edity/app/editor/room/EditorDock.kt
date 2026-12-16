package com.edity.app.editor.room

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.edity.app.design.Duo
import com.edity.app.design.DuoIcon
import com.edity.app.design.Palette
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.cardShadow
import com.edity.app.design.medium
import com.edity.app.design.press
import com.edity.app.design.Corner

/** null opens the colour page of a clip instead of a panel */
private class Tool(val label: String, val icon: DuoIcon, val panel: EditorPanel?)

private val tools = listOf(
    Tool("คลิป", DuoIcon.Scissors, EditorPanel.Media), Tool("ข้อความ", DuoIcon.Text, EditorPanel.Text), Tool("ซับ", DuoIcon.Caption, EditorPanel.Captions), Tool("อัตโนมัติ", DuoIcon.Bolt, EditorPanel.Chat),
    Tool("เสียง", DuoIcon.Music, EditorPanel.Sound), Tool("ฟิลเตอร์", DuoIcon.Filter, EditorPanel.Filters), Tool("แก้สี", DuoIcon.Sliders, null), Tool("ขนาด", DuoIcon.Resize, EditorPanel.Size),
    Tool("สติกเกอร์", DuoIcon.Sticker, EditorPanel.Stickers), Tool("เอฟเฟกต์", DuoIcon.Effects, EditorPanel.Effects), Tool("ทรานสิชัน", DuoIcon.Transition, EditorPanel.Transitions), Tool("ซ้อนคลิป", DuoIcon.Overlay, EditorPanel.Overlay),
    Tool("พื้นหลัง", DuoIcon.Backdrop, EditorPanel.Backdrop), Tool("ภาพ AI", DuoIcon.Image, EditorPanel.Pictures),
)

/** Every tool along the bottom. The open one is ink; pressing it again brings the timeline back */
@Composable
internal fun EditorDock(model: EditorModel, scroll: ScrollState, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().cardShadow(Corner.card).background(Palette.Card, Corner.card).clip(Corner.card).horizontalScroll(scroll).selectableGroup().semantics { contentDescription = "เครื่องมือของห้องตัดต่อ" }.padding(6.dp),
        Arrangement.spacedBy(2.dp),
    ) {
        tools.forEach { t ->
            val on = if (t.panel == null) model.panel == EditorPanel.Clip && model.tab == ClipTab.Adjust else model.panel == t.panel
            val place = remember { BringIntoViewRequester() }
            LaunchedEffect(on) { if (on) place.bringIntoView() }
            Column(
                Modifier.bringIntoViewRequester(place).background(if (on) Palette.Ink else Color.Transparent, Corner.inner)
                    .press(Corner.inner, role = Role.Tab, onInk = on) {
                        model.endGesture()
                        when { on -> model.panel = EditorPanel.Timeline; t.panel != null -> model.panel = t.panel; else -> model.openColour() }
                    }
                    .semantics { selected = on }.defaultMinSize(68.dp, 58.dp).padding(horizontal = 6.dp, vertical = 6.dp),
                Arrangement.spacedBy(2.dp, Alignment.CenterVertically), Alignment.CenterHorizontally,
            ) {
                Duo(t.icon, size = 24.dp, invert = on)
                Text(t.label, style = Type.Xs.medium, color = if (on) Color.White else Palette.Ink, maxLines = 1)
            }
        }
    }
}
