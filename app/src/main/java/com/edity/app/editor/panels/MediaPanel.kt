package com.edity.app.editor.panels

import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.edity.app.core.generated.MediaAsset
import com.edity.app.core.media.pickFiles
import com.edity.app.core.media.pickMedia
import com.edity.app.design.ButtonKind
import com.edity.app.design.Corner
import com.edity.app.design.Duo
import com.edity.app.design.DuoIcon
import com.edity.app.design.Glyph
import com.edity.app.design.Icon
import com.edity.app.design.Notice
import com.edity.app.design.NoticeTone
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.press
import com.edity.app.design.raiseShadow
import com.edity.app.design.tabular
import com.edity.app.editor.Editor
import com.edity.app.editor.engine.TimeScale
import com.edity.app.editor.engine.clipsOn
import com.edity.app.editor.engine.isAudio
import com.edity.app.editor.engine.isImage
import com.edity.app.editor.engine.isVideo
import com.edity.app.editor.engine.main
import com.edity.app.editor.room.EditorModel
import com.edity.app.editor.room.add
import com.edity.app.editor.room.addLayer
import com.edity.app.editor.room.bring
import com.edity.app.editor.room.take

/** The files of this project: bring new ones, put one on the timeline, say where a picture should go. As [layer] a file lands over the main clip */
@Composable
internal fun MediaPanel(model: EditorModel, layer: Boolean) {
    fun take(files: List<com.edity.app.core.media.Picked>) = model.bring(files) { model.take(listOf(it)) }
    val fromGallery = pickMedia(PickVisualMedia.ImageAndVideo, most = 20, onPicked = ::take)
    val fromFiles = if (layer) pickFiles("video/*", "image/*", several = true, onPicked = ::take) else pickFiles("video/*", "image/*", "audio/*", several = true, onPicked = ::take)
    var asking by rememberSaveable { mutableStateOf<String?>(null) }
    var told by remember { mutableStateOf(false) }
    val files = model.project.assets.filter { it.source == "upload" && !(layer && it.isAudio) }
    val onMain = model.project.clipsOn(model.project.main.id).mapNotNullTo(HashSet()) { if (it.isVideo) it.assetId else null }
    val findAgain = findAgain(model)

    ToolPanel(if (layer) "ซ้อนคลิป" else "คลิปของฉัน", model) {
        PanelHint(if (layer) "เลือกรูปหรือวิดีโอมาวางทับคลิปหลักตรงหัวอ่าน" else "วิดีโอ เสียง หรือรูป แนะนำแนวตั้ง 9:16 ไฟล์อยู่ในเครื่องคุณ")
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
            PillButton(if (model.bringing > 0) "กำลังนำเข้า" else "จากแกลเลอรี", fromGallery, Modifier.weight(1f), busy = model.bringing > 0)
            PillButton("จากไฟล์", fromFiles, Modifier.weight(1f), kind = ButtonKind.Line, enabled = model.bringing == 0)
        }
        model.refused.distinct().forEach { Notice(it, tone = NoticeTone.Bad) }
        if (told) Notice("บันทึกคำสั่งแล้ว พิมพ์บอกน้อง Edity ว่า “วางรูปที่สั่งไว้ให้หน่อย” แล้ว AI จะวางให้ตามที่บอก")
        PanelGrid(files, 104.dp, gap = 10.dp, rowGap = 14.dp) { a, mod ->
            val gone = a.id in model.missing
            AssetTile(model, a, gone, canAsk = a.isImage || a.isVideo && a.id !in onMain, mod, onAsk = { asking = a.id }) { if (gone) findAgain(a) else { model.buzz(); if (layer) model.addLayer(a) else model.add(a) } }
        }
    }
    PlacingNote(files.find { it.id == asking }, { asking = null }) { id, words ->
        model.commit { p -> p.copy(assets = p.assets.map { if (it.id == id) it.copy(userPrompt = words.ifEmpty { null }) else it }) }
        told = words.isNotEmpty()
        asking = null
    }
}

@Composable
private fun AssetTile(model: EditorModel, a: MediaAsset, gone: Boolean, canAsk: Boolean, modifier: Modifier, onAsk: () -> Unit, onAdd: () -> Unit) = Column(modifier) {
    Box(Modifier.fillMaxWidth().aspectRatio(1.2f)) {
        Box(Modifier.fillMaxSize().clip(Corner.field).press(Corner.field, onClick = onAdd).clearAndSetSemantics { contentDescription = if (gone) "ไม่พบไฟล์ ${a.name} กดเพื่อเลือกไฟล์นี้อีกครั้ง" else "เพิ่ม ${a.name} ลงไทม์ไลน์" }) {
            AssetFace(a, gone, Modifier.fillMaxSize())
            Box(Modifier.align(Alignment.TopEnd).padding(6.dp).size(30.dp).background(Palette.Ink, Corner.pill), contentAlignment = Alignment.Center) { Icon(if (gone) Glyph.Search else Glyph.Plus, size = 16.dp, tint = Color.White) }
        }
        if (canAsk && !gone) Box(
            Modifier.align(Alignment.BottomStart).size(48.dp).press(Corner.pill, onClick = onAsk).semantics { contentDescription = if (a.userPrompt == null) "บอก AI ว่าจะวาง ${a.name} ตรงไหน" else "แก้คำสั่งวาง ${a.name}" },
            contentAlignment = Alignment.Center,
        ) {
            val asked = a.userPrompt != null
            Box(Modifier.size(34.dp).raiseShadow(Corner.pill).background(if (asked) Palette.SkyDeep else Palette.Card, Corner.pill), contentAlignment = Alignment.Center) { Duo(DuoIcon.Chat, size = 20.dp, invert = asked) }
        }
    }
    Text(a.name, Modifier.padding(top = 4.dp), style = Type.Xs, maxLines = 1)
    Sign(model, a, gone, Modifier.padding(vertical = 2.dp))
    if (a.duration > 0 && !a.isImage) Text(TimeScale.clock(a.duration), style = Type.Xs.tabular, color = Palette.Ink2)
}

/** what is wrong with a file, if anything */
@Composable
private fun Sign(model: EditorModel, a: MediaAsset, gone: Boolean, modifier: Modifier) {
    val heard = model.sounds[a.id]
    val issue by produceState<String?>(if (a.hasAudio == false) "no-audio" else null, a.id, heard) { if (a.isVideo && heard != null) value = Editor.signals(a).issue }
    val (text, said) = when {
        gone -> "ไม่พบไฟล์" to "ไม่พบไฟล์นี้ในเครื่อง"
        !a.isVideo -> return
        issue == "no-audio" -> "ไม่มีเสียง" to "ไฟล์ต้นฉบับนี้ไม่มีเสียงหรือเสียงเงียบสนิท กรุณาตรวจสอบไฟล์"
        issue == "too-quiet" -> "เสียงเบามาก" to "เสียงต้นฉบับเบาผิดปกติ แนะนำให้ตรวจสอบไฟล์ต้นฉบับ"
        else -> return
    }
    Text(text, modifier.background(Palette.WarnTint, Corner.tag).padding(horizontal = 7.dp, vertical = 2.dp).semantics { contentDescription = said }, style = Type.Xs, color = Palette.Warn, maxLines = 1)
}
