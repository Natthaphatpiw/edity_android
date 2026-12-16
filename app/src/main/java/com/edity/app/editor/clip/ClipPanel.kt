package com.edity.app.editor.clip

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.edity.app.core.generated.Clip
import com.edity.app.design.Chip
import com.edity.app.design.Corner
import com.edity.app.design.Palette
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.editor.engine.isImage
import com.edity.app.editor.panels.ToolPanel
import com.edity.app.editor.room.ClipTab
import com.edity.app.editor.room.EditorModel

private fun kindOf(c: Clip) = when (c.type) { "video" -> "วิดีโอ"; "image" -> "รูปภาพ"; "text" -> "ข้อความ"; "audio" -> "เสียง"; "sticker" -> "สติกเกอร์"; else -> "เอฟเฟกต์" }

/** The settings of the picked clip */
@Composable
internal fun ClipPanel(model: EditorModel) {
    val c = model.clip ?: return
    val tabs = ClipTab.of(c)
    val tab = if (model.tab in tabs) model.tab else tabs[0]
    ToolPanel(kindOf(c), model, scrolls = false) {
        if (tabs.size > 1) Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 4.dp), Arrangement.spacedBy(8.dp)) {
            tabs.forEach { t ->
                val place = remember { BringIntoViewRequester() }
                LaunchedEffect(tab) { if (t == tab) place.bringIntoView() }
                Box(Modifier.bringIntoViewRequester(place)) { Chip(t.label, t == tab, { model.tab = t }) }
            }
        }
        key(c.id, tab) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp), Arrangement.spacedBy(16.dp)) {
                if (c.isImage) SlotFill(model, c)
                c.aiNote?.let { Text("น้อง Edity ใส่ให้: $it", Modifier.fillMaxWidth().background(Palette.NoteSky, Corner.field).padding(14.dp), style = Type.Sm, color = Palette.SkyInk) }
                when (tab) {
                    ClipTab.Basic -> BasicTab(model, c)
                    ClipTab.Text -> TextTab(model, c)
                    ClipTab.Audio -> AudioTab(model, c)
                    ClipTab.Speed -> SpeedTab(model, c)
                    ClipTab.Animation -> AnimationTab(model, c)
                    ClipTab.Adjust -> AdjustTab(model, c)
                }
            }
        }
    }
}
