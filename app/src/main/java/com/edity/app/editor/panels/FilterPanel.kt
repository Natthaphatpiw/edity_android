package com.edity.app.editor.panels

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.edity.app.design.Corner
import com.edity.app.design.Palette
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.design.press
import com.edity.app.design.semibold
import com.edity.app.editor.EditorCatalog
import com.edity.app.editor.engine.isMedia
import com.edity.app.editor.engine.look
import com.edity.app.editor.engine.main
import com.edity.app.editor.export.LookSamples
import com.edity.app.editor.room.EditorModel
import com.edity.app.editor.room.applyLook

/** Every look on the picture that would get it */
@Composable
internal fun FilterPanel(model: EditorModel) {
    val media = model.project.clips.filter { it.isMedia }
    val here = media.filter { it.start <= model.time && model.time < it.start + it.duration }
    // the picked picture, or the one under the playhead
    val clip = model.clip?.takeIf { it.isMedia } ?: here.firstOrNull { it.trackId == model.project.main.id } ?: here.firstOrNull() ?: media.firstOrNull()
    val samples = remember(clip?.id) { mutableStateMapOf<String, Bitmap>() }
    LaunchedEffect(clip?.id) { if (clip != null) LookSamples.filters(clip, model.project, model.time) { id, b -> samples[id] = b } }
    val now = clip?.look?.preset?.ifEmpty { "none" }
    ToolPanel("ฟิลเตอร์", model) {
        PanelHint(if (model.picked.none { it.isMedia }) "ยังไม่ได้เลือกคลิป จะใช้กับวิดีโอทั้งหมด" else "ใช้กับคลิปที่เลือก")
        PanelGrid(EditorCatalog.looks, 100.dp, gap = 8.dp, rowGap = 12.dp) { l, mod ->
            val on = l.id == now
            Column(mod.press(Corner.field, role = Role.RadioButton) { model.buzz(); model.applyLook(l) }.semantics { selected = on }) {
                Box(Modifier.fillMaxWidth().border(2.dp, if (on) Palette.Ink else Palette.Card, Corner.inner).padding(4.dp).aspectRatio(1.15f).clip(Corner.field).background(Palette.N200)) {
                    samples[l.id]?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
                }
                Text(l.label, Modifier.padding(horizontal = 6.dp), style = if (on) Type.Sm.semibold else Type.Sm.medium)
                Text(l.desc, Modifier.padding(start = 6.dp, end = 6.dp, bottom = 4.dp), style = Type.Xs, color = Palette.Ink2)
            }
        }
    }
}
