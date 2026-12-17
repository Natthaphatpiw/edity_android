package com.edity.app.make.studio

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.edity.app.core.Core
import com.edity.app.core.format.fileSize
import com.edity.app.core.format.whole
import com.edity.app.core.media.videoInfo
import com.edity.app.core.net.ApiException
import com.edity.app.core.session.Session
import com.edity.app.core.state.Action
import com.edity.app.core.state.action
import com.edity.app.core.state.retain
import com.edity.app.design.AskDialog
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.ChipRow
import com.edity.app.design.Corner
import com.edity.app.design.DuoIcon
import com.edity.app.design.Glyph
import com.edity.app.design.Hairline
import com.edity.app.design.Heading
import com.edity.app.design.ListRow
import com.edity.app.design.Motion
import com.edity.app.design.Notice
import com.edity.app.design.NoticeTone
import com.edity.app.design.NumberText
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.ProgressBar
import com.edity.app.design.RoundIconButton
import com.edity.app.design.Spinner
import com.edity.app.design.Star
import com.edity.app.design.Text
import com.edity.app.design.TextArea
import com.edity.app.design.Toasts
import com.edity.app.design.Type
import com.edity.app.design.Video
import com.edity.app.design.kept
import com.edity.app.design.medium
import com.edity.app.design.playUnasked
import com.edity.app.design.press
import com.edity.app.design.raiseShadow
import com.edity.app.design.rememberVideo
import com.edity.app.design.windowHeightDp
import com.edity.app.editor.engine.length
import com.edity.app.editor.openEditor
import com.edity.app.make.cut.Ai
import com.edity.app.make.cut.Cut
import com.edity.app.make.cut.Made
import com.edity.app.make.cut.credits
import com.edity.app.make.cut.freeAi
import com.edity.app.make.cut.plainWords
import com.edity.app.make.cut.sellsHere
import com.edity.app.make.cut.withoutPictographs
import com.edity.app.nav.AccountRoute
import com.edity.app.nav.HubRoute
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MarketRoute
import com.edity.app.shared.CallError
import com.edity.app.shared.ClipLibrary
import com.edity.app.shared.keepInGallery
import com.edity.app.shared.share
import java.io.File

private val Fixes = listOf("ซับใหญ่ขึ้นอีกนิด", "เฮดไลน์เล็กลง ขยับมาตรงกลาง", "เพลงเบาลงหน่อย", "ขอสั้นลงเหลือ 30 วิ")

/** The finished clip: watch it, have it changed with a sentence, take it along */
@Composable
internal fun CutResult() {
    val nav = LocalNav.current
    val context = LocalContext.current
    val file = kept(Cut.file) ?: return
    val keep = action("gallery")
    val made = Cut.made
    val scroll = rememberScrollState()
    // a change is followed on the clip, where its progress and its way out are
    LaunchedEffect(Cut.busy) { if (Cut.busy) scroll.animateScrollTo(0, Motion.normal()) }
    SheetPage(
        state = scroll,
        title = if (Cut.preview) "ตัวอย่าง 15 วินาทีแรก" else "คลิปพร้อมโพสต์แล้ว",
        bar = {
            RoundIconButton("กลับ", { nav.back() }, Modifier.align(Alignment.CenterStart), glyph = Glyph.Back)
            if (!Cut.preview) RoundIconButton("บันทึกลงเครื่อง", {
                keep.run { try { context.keepInGallery(file, "video/mp4") } catch (e: ApiException) { Toasts.show(e.message) } }
            }, Modifier.align(Alignment.CenterEnd), glyph = Glyph.Download, enabled = !keep.busy && !Cut.busy)
        },
        head = { ResultPlayer(file) },
        bottom = if (Cut.preview) null else ({
            PillButton("แก้ละเอียดใน Editor", { Cut.project?.let { nav.openEditor(it.id) } }, Modifier.fillMaxWidth(), size = ButtonSize.Large, icon = DuoIcon.Scissors, enabled = !Cut.busy)
        }),
        gap = 22.dp,
    ) {
        if (Cut.preview) { WholeClip(); return@SheetPage }
        ChangeWish()
        KeepRows(file)
        if (made != null) {
            if (made.fallbacks.isNotEmpty() && !made.plain) PlainStoodIn(made)
            if (made.warnings.isNotEmpty()) Notice(plainWords(made.warnings.take(4).joinToString("\n")), tone = NoticeTone.Warn)
            CutFacts(made.stats, Cut.project?.credits.orEmpty())
        }
        Cut.style?.let { KeepStyle(it, Cut.order?.reference?.name ?: "คลิปตัวอย่าง", remembered = Cut.order?.style != null) }
    }
}

/** plays by itself, over and over, without sound until it is asked for */
@Composable
private fun ResultPlayer(file: File) {
    val video = rememberVideo(Uri.fromFile(file).toString())
    var loud by rememberSaveable { mutableStateOf(false) }
    val busy = Cut.busy
    val shape = Cut.project?.aspectRatio?.split(":")?.mapNotNull { it.toFloatOrNull() }?.takeIf { it.size == 2 }?.let { it[0] / it[1] } ?: (9f / 16)
    LaunchedEffect(video, busy) { if (busy) video.pause() else video.playUnasked(still = true) }
    val tall = (windowHeightDp * 0.56f).dp
    BoxWithConstraints(Modifier.fillMaxWidth().padding(bottom = 20.dp), contentAlignment = Alignment.Center) {
        val height = tall.coerceAtMost(maxWidth / shape)
        Box(Modifier.size(height * shape, height).raiseShadow(Corner.card)) {
            Video(video, Modifier.fillMaxSize(), shape = Corner.card, loop = true, muted = !loud)
            if (!busy) Box(Modifier.align(Alignment.BottomEnd).padding(10.dp).background(Palette.Ink.copy(alpha = 0.6f), Corner.pill).press(Corner.pill, onInk = true) { loud = !loud; video.play() }.heightIn(min = 48.dp).padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
                Text(if (loud) "ปิดเสียง" else "เปิดเสียง", style = Type.Sm.medium, color = Palette.Card)
            }
            else Changing()
        }
    }
}

/** over the player while a change is being made */
@Composable
private fun BoxScope.Changing() {
    Column(
        Modifier.matchParentSize().background(Palette.Ink.copy(alpha = 0.94f), Corner.card).pointerInput(Unit) { detectTapGestures { } }.padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Star(size = 92.dp, bob = true)
        Text("กำลังแก้คลิปตามที่ขอ", style = Type.Base.medium, color = Palette.Card, align = TextAlign.Center)
        NumberText("${(Cut.shown * 100).toInt()}%", style = Type.Sm, color = Palette.Card)
        ProgressBar(Cut.shown)
        Box(Modifier.press(Corner.pill, onInk = true, onClick = Cut::cancel).heightIn(min = 48.dp).padding(horizontal = 20.dp), contentAlignment = Alignment.Center) { Text("ยกเลิก", style = Type.Sm.medium, color = Palette.Card) }
    }
}

/** under the free look: the whole clip is one press away */
@Composable
private fun WholeClip() {
    val nav = LocalNav.current
    val user = Session.user
    val typical = Ai.typical?.clip?.takeIf { it > 0 }?.whole
    val pays = Session.freeAi || (user?.credits ?: 0.0) > 0
    fun cutAll() { Cut.order?.let { Cut.start(it) } }
    var buying by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(pays) { if (buying && pays) cutAll() }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Heading("ชอบแนวนี้ไหม ตัดทั้งคลิปต่อได้เลย")
        Text("คลิปเต็มไม่มีลายน้ำ แก้ต่อได้ทุกชิ้น ${typical?.let { "ใช้ราว $it เครดิต " }.orEmpty()}คลิปที่เลือกไว้ยังอยู่ครบ", style = Type.Sm, color = Palette.Ink2)
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (pays || sellsHere) PillButton("ตัดทั้งคลิป", { if (pays) cutAll() else { buying = true; nav.open(AccountRoute.Credits) } }, Modifier.fillMaxWidth(), size = ButtonSize.Large)
        PillButton("ตัดคลิปใหม่", Cut::reset, Modifier.fillMaxWidth(), kind = ButtonKind.Line, size = ButtonSize.Large)
    }
}

/** what Edity says about the clip, and the box to ask for a change */
@Composable
private fun ChangeWish() {
    var wish by rememberSaveable { mutableStateOf("") }
    val keyboard = LocalSoftwareKeyboardController.current
    val said = withoutPictographs(plainWords(Cut.reply ?: Cut.made?.summary.orEmpty()))
    fun send(text: String) {
        if (text.isBlank()) return
        keyboard?.hide()
        wish = ""
        Cut.change(text)
    }
    Column(Modifier.alpha(if (Cut.busy) 0.5f else 1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (said.isNotEmpty()) Text(said)
        Text("อยากแก้ตรงไหน บอก Edity ได้เลย", style = Type.Base.medium)
        ChipRow(Fixes.map { it to it }, null, { if (!Cut.busy) send(it) })
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
            TextArea(wish, { wish = it }, Modifier.weight(1f), placeholder = "เช่น คำว่า น้ำหอมคุณภาพ ให้เล็กลงแล้วขยับมากลางจอ", enabled = !Cut.busy, minLines = 1, maxLines = 5)
            PillButton("ส่ง", { send(wish) }, Modifier.heightIn(min = 52.dp), enabled = wish.isNotBlank() && !Cut.busy)
        }
    }
}

/** into the library, to another app, or a new clip */
@Composable
private fun KeepRows(file: File) {
    val nav = LocalNav.current
    val context = LocalContext.current
    val order = Cut.order?.orderId
    var saved by rememberSaveable(file.name) { mutableStateOf<String?>(null) }
    var sent by remember { mutableFloatStateOf(0f) }
    var again by rememberSaveable { mutableStateOf(false) }
    val save = retain("save", file.name) { Action(Core.scope) }
    val info by produceState("", file) { value = "${fileSize(file.length().toDouble())} MP4" + videoInfo(Uri.fromFile(file))?.let { " ${it.width}×${it.height}" }.orEmpty() }
    Column {
        val id = saved
        if (id != null) ListRow("เก็บแล้ว", sub = if (order == null) "เปิดในคลังวิดีโอ" else "ส่งให้แบรนด์ตรวจ", icon = DuoIcon.Folder, onClick = { nav.open(if (order == null) HubRoute.VideoDetail(id) else MarketRoute.OrderRoom(order)) })
        else ListRow(if (save.busy) "กำลังเก็บ ${(sent * 100).toInt()}%" else "เก็บเข้าคลังวิดีโอ", icon = DuoIcon.Folder, chevron = false, enabled = !Cut.busy && !save.busy, onClick = {
            nav.withAccount("เก็บคลิปเข้าคลังวิดีโอ") {
                save.run { saved = ClipLibrary.save(file, Cut.project?.name.orEmpty(), Cut.project) { sent = it }.id }
            }
        }, trailing = if (save.busy) ({ Spinner(size = 20.dp) }) else null)
        CallError(save.error, Modifier.padding(vertical = 8.dp))
        Hairline()
        ListRow("แชร์ไฟล์วิดีโอ", sub = info, icon = DuoIcon.Send, chevron = false, enabled = !Cut.busy, onClick = { context.share(file, "video/mp4", Cut.project?.name) })
        Hairline()
        ListRow("ตัดคลิปใหม่", icon = DuoIcon.Scissors, chevron = false, enabled = !Cut.busy, onClick = { again = true })
    }
    AskDialog(again, { again = false }, "เริ่มตัดคลิปใหม่ไหม", "ตัดคลิปใหม่", { again = false; Cut.reset() }, text = "คลิปนี้ยังอยู่ในโปรเจกต์ของคุณ", cancel = "อยู่หน้านี้ต่อ")
}

private val Crowded = Regex("หนาแน่น|high demand|503|429", RegexOption.IGNORE_CASE)

/** a stage of the AI did not work and the plain way stood in for it */
@Composable
private fun PlainStoodIn(made: Made) = Notice(
    if (made.fallbacks.any { Crowded.containsMatchIn(it) }) "ตอนนี้คนใช้เยอะ Edity เลยตัดแบบด่วนให้ก่อน" else "บางขั้นตอนไม่สำเร็จ Edity เลยตัดแบบด่วนให้ก่อน",
    action = if (Cut.busy) null else "ตัดใหม่อีกรอบให้ละเอียดขึ้น", onAction = Cut::redo,
)
