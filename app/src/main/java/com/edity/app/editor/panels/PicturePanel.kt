package com.edity.app.editor.panels

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.edity.app.core.generated.ImageCredit
import com.edity.app.core.generated.Labels
import com.edity.app.core.net.ApiException
import com.edity.app.core.session.Session
import com.edity.app.core.store.Store
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.Chip
import com.edity.app.design.Corner
import com.edity.app.design.NetImage
import com.edity.app.design.Notice
import com.edity.app.design.NoticeTone
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.Segmented
import com.edity.app.design.Spinner
import com.edity.app.design.Text
import com.edity.app.design.TextArea
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.design.press
import com.edity.app.design.semibold
import com.edity.app.design.tabular
import com.edity.app.editor.engine.TimeScale
import com.edity.app.editor.engine.asset
import com.edity.app.editor.engine.end
import com.edity.app.editor.engine.isImage
import com.edity.app.editor.engine.isText
import com.edity.app.editor.room.EditorModel
import com.edity.app.editor.room.addPicture
import com.edity.app.make.cut.Ai
import com.edity.app.make.cut.ToolStopped
import com.edity.app.make.cut.secondsSince
import com.edity.app.make.studio.line
import com.edity.app.shared.copyText

/** the editor remembers its own source: picking an AI here must not switch on AI pictures for studio runs */
private object PictureSource { var saved by Store.text("editor.image.source", "library") }

private val sources = listOf("library" to "คลังภาพฟรี", "gemini" to "Gemini", "openai" to "OpenAI")
private val drawnLooks = listOf("photo-cutout", "cartoon", "3d", "flat-icon", "realistic", "painting")
private val foundLooks = listOf("realistic", "cartoon")

/** from the free library: its credit belongs under the post */
private val ImageCredit.owed get() = source != "gemini" && source != "openai"
private fun short(t: String, n: Int = 28) = if (t.length > n) t.take(n - 1) + "…" else t

/** A picture for the clip from a few words: found in the free library or drawn by an AI, placed at the playhead */
@Composable
internal fun PicturePanel(model: EditorModel, maker: PictureMaker) {
    var saved by remember { mutableStateOf(PictureSource.saved) }
    var look by rememberSaveable { mutableStateOf("photo-cutout") }
    var words by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(Unit) { try { Ai.load() } catch (_: ApiException) { } }

    fun can(id: String) = when (id) { "gemini" -> Ai.status?.images?.gemini == true; "openai" -> Ai.status?.images?.openai == true; else -> true }
    val source = if (can(saved)) saved else "library"
    val drawn = source != "library"
    val looks = if (drawn) drawnLooks else foundLooks
    val now = if (look in looks) look else looks[0]
    // the picked picture can be swapped for a new one in its place
    val picked = model.clip?.takeIf { it.isImage && it.fit == "contain" }
    val query = picked?.let { model.project.asset(it.assetId)?.credit?.query }

    fun make(swap: Boolean) {
        val text = words.trim().ifEmpty { if (swap) query.orEmpty() else "" }
        if (text.isEmpty()) { maker.trouble = "พิมพ์ก่อนว่าอยากได้ภาพอะไร"; return }
        maker.trouble = null
        maker.tool.begin(PictureMaker.Ask(text, now, source, model.time, if (swap) picked?.id else null))
    }

    ToolPanel("ภาพประกอบ", model) {
        // one from last time comes first, the choices below it are for the next one
        if (Session.signedIn && maker.tool.resumed) Making(maker)
        PanelHint("พิมพ์ว่าอยากได้ภาพอะไร ภาพจะวางที่ ${TimeScale.clock(model.time)} แล้วลากย้ายได้")
        TextArea(words, { words = it }, label = "อยากได้ภาพอะไร", placeholder = query?.let { "เช่น ${short(it, 24)}" } ?: "เช่น ขวดน้ำหอมสีชมพู, ดอกกุหลาบ", minLines = 2, maxLines = 4, maxLength = 200)
        val said = onScreen(model)
        if (said.isNotEmpty()) Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            PanelHint("คำบนจอตอนนี้")
            ChipWrap { said.forEach { t -> Chip(short(t), words == t, { words = t }) } }
        }
        PanelPart("ใครหาภาพ") {
            Segmented(sources.filter { can(it.first) }, source, { saved = it; PictureSource.saved = it; maker.trouble = null })
            PanelHint(if (drawn) "AI วาดใหม่ตามคำที่พิมพ์ ใช้โควตา AI ทุกภาพ ราว 10 วินาทีต่อภาพ" else "ภาพถ่ายและภาพวาดที่ใช้ได้ฟรี ไม่ใช้โควตา ภาพจากคลังต้องใส่เครดิตใต้โพสต์")
        }
        PanelPart("แนวภาพ") { PanelGrid(looks, 96.dp, gap = 10.dp, rowGap = 12.dp) { l, mod -> LookTile(source, l, l == now, mod) { model.buzz(); look = l } } }
        AiNotice("การทำภาพประกอบ")
        if (Session.signedIn) {
            if (!maker.tool.resumed) Making(maker)
            if (!maker.tool.busy) Act(drawn, swaps = picked != null, onMake = ::make)
        }
        maker.trouble?.let { Notice(it, tone = NoticeTone.Bad) }
        Made(model)
        Credits(model)
    }
}

@Composable
private fun LookTile(source: String, look: String, on: Boolean, modifier: Modifier, onPick: () -> Unit) {
    val plain = if (look == "cartoon" || look == "flat-icon") "cartoon" else "realistic"
    Column(modifier.press(Corner.field, role = Role.RadioButton, onClick = onPick).semantics { selected = on }, Arrangement.spacedBy(4.dp), Alignment.CenterHorizontally) {
        NetImage("/illustrations/$source-${if (source == "library") plain else look}.webp", Modifier.fillMaxWidth().aspectRatio(1f).clip(Corner.field).background(Palette.N100).border(if (on) 2.5.dp else 0.dp, if (on) Palette.Ink else Color.Transparent, Corner.field), scale = ContentScale.Fit)
        Text(Labels.lookNames[look].orEmpty(), style = if (on) Type.Xs.semibold else Type.Xs, align = TextAlign.Center)
    }
}

@Composable
private fun Act(drawn: Boolean, swaps: Boolean, onMake: (swap: Boolean) -> Unit) = Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    PillButton(if (drawn) "วาดแล้ววางลงคลิป" else "หาภาพแล้ววางลงคลิป", { onMake(false) }, Modifier.fillMaxWidth())
    if (swaps) PillButton("แทนภาพที่เลือกอยู่", { onMake(true) }, Modifier.fillMaxWidth(), kind = ButtonKind.Line)
}

/** a picture that is being made, or that could not be */
@Composable
private fun Making(maker: PictureMaker) {
    val began = maker.tool.began
    if (began != null) {
        val drawn = maker.tool.ask?.source != "library"
        Row(Modifier.fillMaxWidth().background(Palette.N100, Corner.field).heightIn(min = 56.dp).padding(start = 16.dp, end = 8.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            Spinner(size = 20.dp)
            Text("${if (maker.tool.resumed) "ทำภาพที่ค้างไว้ต่อ" else if (drawn) "กำลังวาด" else "กำลังหาภาพ"}… ${secondsSince(began)} วิ", Modifier.weight(1f), style = Type.Sm.tabular)
            PillButton("ยกเลิก", maker.tool::giveUp, kind = ButtonKind.Line, size = ButtonSize.Small)
        }
        if (drawn && Ai.status?.resume == true) PanelHint("ปิด Editor หรือปิดแอปไปก่อนได้ เปิดงานนี้อีกครั้งแล้วภาพจะวางให้เอง")
    }
    ToolStopped(maker.tool) { it.words }
}

@Composable
private fun Made(model: EditorModel) {
    val all = model.project.assets.filter { it.isImage && it.credit != null }.asReversed().take(18)
    if (all.isEmpty()) return
    PanelPart("ภาพในงานนี้ กดเพื่อวางที่ ${TimeScale.clock(model.time)}") {
        PanelGrid(all, 96.dp, gap = 10.dp) { a, mod ->
            Box(mod.aspectRatio(1f).clip(Corner.field).press(Corner.field) { model.buzz(); model.addPicture(a, a.credit?.look.orEmpty()) }.clearAndSetSemantics { role = Role.Button; contentDescription = "วาง ${a.credit?.query ?: a.name}" }) {
                AssetFace(a, a.id in model.missing, Modifier.fillMaxSize(), ContentScale.Fit)
                Text(if (a.credit?.owed == true) "ฟรี" else "AI", Modifier.padding(6.dp).background(Palette.Ink, Corner.tag).padding(horizontal = 7.dp, vertical = 2.dp), style = Type.Xs.medium, color = Color.White)
            }
        }
    }
}

@Composable
private fun Credits(model: EditorModel) {
    val context = LocalContext.current
    val used = model.project.clips.mapNotNullTo(HashSet()) { if (it.isImage) it.assetId else null }
    val lines = model.project.assets.filter { it.id in used }.mapNotNull { a -> a.credit?.takeIf { it.owed }?.line }.distinct()
    if (lines.isEmpty()) return
    PanelPart("เครดิตภาพจากคลัง", action = "คัดลอก", onAction = { context.copyText(lines.joinToString("\n"), "คัดลอกแล้ว") }) {
        PanelHint("วางไว้ใต้โพสต์ ตามเงื่อนไขของผู้ถ่ายภาพ")
        lines.forEach { Text(it, style = Type.Sm, color = Palette.N700) }
    }
}

/** words on screen at the playhead, as prompts */
private fun onScreen(model: EditorModel): List<String> = model.project.clips.asSequence().filter { it.isText && model.time >= it.start && model.time < it.end }
    .map { it.text.orEmpty().trim().replace(Regex("\\s+"), " ") }.filter { it.length >= 2 }.distinct().take(3).toList()
