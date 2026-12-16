package com.edity.app.editor.clip

import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.edity.app.core.generated.Clip
import com.edity.app.core.media.pickMedia
import com.edity.app.design.Fill
import com.edity.app.design.Notice
import com.edity.app.design.NoticeTone
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.semibold
import com.edity.app.editor.engine.asset
import com.edity.app.editor.engine.cards
import com.edity.app.editor.engine.isCard
import com.edity.app.editor.room.EditorModel
import com.edity.app.editor.room.bring
import com.edity.app.editor.room.fillSlot

/** On an empty place of a template: what to film there, and the way to put one's own clip in */
@Composable
internal fun SlotFill(model: EditorModel, clip: Clip) {
    val a = model.project.asset(clip.assetId)?.takeIf { it.isCard } ?: return
    val pick = pickMedia(PickVisualMedia.ImageAndVideo) { files ->
        model.bring(files.take(1)) { f ->
            model.fillSlot(clip.id, f)
            // on to the next empty place
            val next = model.project.cards.firstOrNull()?.let { card -> model.project.clips.firstOrNull { it.assetId == card.id } }
            if (next != null) model.select(listOf(next.id), reveal = true) else { model.select(emptyList()); model.say("ใส่คลิปครบทุกช่องแล้ว") }
        }
    }
    Fill {
        Text("ช่องที่ ${(a.slot?.index ?: 0.0).toInt() + 1} เหลือช่องว่าง ${model.project.cards.size} ช่อง", style = Type.Sm, color = Palette.Ink2)
        Text(a.slot?.label.orEmpty(), style = Type.Lg.semibold)
        a.slot?.hint?.takeIf { it.isNotEmpty() }?.let { Text(it, style = Type.Sm, color = Palette.Ink2) }
        PillButton(if (model.bringing > 0) "กำลังใส่คลิป…" else "แทนที่ด้วยคลิปของฉัน", pick, Modifier.padding(top = 12.dp).fillMaxWidth(), busy = model.bringing > 0)
        model.refused.firstOrNull()?.let { Notice(it, Modifier.padding(top = 10.dp), NoticeTone.Bad) }
    }
}
