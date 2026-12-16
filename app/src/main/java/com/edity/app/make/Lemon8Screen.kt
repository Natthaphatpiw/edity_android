package com.edity.app.make

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.edity.app.core.Core
import com.edity.app.core.generated.CreatorVideo
import com.edity.app.core.generated.Lemon8Copy
import com.edity.app.core.generated.MediaAsset
import com.edity.app.core.media.jpeg
import com.edity.app.core.net.Api
import com.edity.app.core.net.ApiException
import com.edity.app.core.net.json
import com.edity.app.core.session.Session
import com.edity.app.core.state.action
import com.edity.app.core.state.resource
import com.edity.app.core.state.retain
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.CardHead
import com.edity.app.design.Corner
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityCard
import com.edity.app.design.EdityTextField
import com.edity.app.design.FormPage
import com.edity.app.design.Glyph
import com.edity.app.design.Page
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.Slider
import com.edity.app.design.Spinner
import com.edity.app.design.Text
import com.edity.app.design.Toasts
import com.edity.app.design.loaded
import com.edity.app.editor.Editor
import com.edity.app.make.cut.quietly
import com.edity.app.make.versions.ClipJob
import com.edity.app.make.versions.ClipVersions
import com.edity.app.make.versions.JobNote
import com.edity.app.make.versions.askBeforeStopping
import com.edity.app.make.versions.captions
import com.edity.app.make.versions.saveClip
import com.edity.app.nav.MakeRoute
import com.edity.app.shared.copyText
import com.edity.app.shared.keepInGallery
import com.edity.app.shared.share
import com.edity.app.shared.shareFile
import java.io.File
import java.util.Locale
import kotlin.math.min
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val CREDITS = 5

/** what the page knows, kept while it is on the stack; the clip's file goes with it */
private class Lemon8 : AutoCloseable {
    var product by mutableStateOf("")
    var words by mutableStateOf<Lemon8Copy?>(null)
    var made by mutableStateOf<CreatorVideo?>(null)
    var title by mutableStateOf("")
    var at by mutableFloatStateOf(0f)
    var footage by mutableStateOf<MediaAsset?>(null)
    var cover by mutableStateOf<Bitmap?>(null)
    override fun close() { footage?.let { Core.scope.launch { Editor.discard(listOf(it.id)) } } }
}

/** The 3:4 version of a clip for Lemon8, with its cover picture and the words to post with it */
@Composable
fun Lemon8Screen(route: MakeRoute.Lemon8) {
    val page = resource("video", route.videoId) { Api.get<OneVideo>("/v1/hub/videos/${route.videoId}").video }
    val job = retain("job") { ClipJob(it) }
    val s = retain("lemon8") { _ -> Lemon8() }
    val back = askBeforeStopping(job)
    val context = LocalContext.current
    val video = page.data ?: return Page("ทำเวอร์ชัน Lemon8", onRefresh = page::refresh) { loaded(page) { } }

    fun make() = job.run("กำลังเขียนข้อความ") { step ->
        if (s.words == null) {
            val script = video.captions().joinToString(" ") { it.text }.take(4000)
            val w = Api.post<Lemon8Copy>("/v1/ai-tools/lemon8", json("title" to video.title, "product" to s.product.trim(), "script" to script), timeout = 120)
            s.words = w
            s.title = w.coverTitle
            s.at = min(1.0, video.duration / 2).toFloat()
            quietly { Session.refresh() }
        }
        step("กำลังจัดคลิปเป็น 3:4", 0.08f)
        val clip = s.footage ?: ClipVersions.footage(video).also { s.footage = it }
        val name = "${video.title} Lemon8"
        val p = ClipVersions.lemon8(clip, ClipVersions.editable(video), name)
        s.made = ClipVersions.keep(p, name, "Lemon8 3:4", video) { part, sending -> step(if (sending) "กำลังเก็บเข้าคลัง" else "กำลังจัดคลิปเป็น 3:4", 0.08f + part * 0.92f) }
    }

    val made = s.made
    val words = s.words
    val done = made != null && words != null
    FormPage("ทำเวอร์ชัน Lemon8", onBack = back, bottom = {
        JobNote(job)
        if (!job.busy) when {
            made != null && done -> PillButton("ดาวน์โหลดคลิป 3:4", { job.run("กำลังโหลดคลิป") { step -> saveClip(context, made) { step("กำลังโหลดคลิป", it) } } }, Modifier.fillMaxWidth(), size = ButtonSize.Large, icon = DuoIcon.Download)
            else -> PillButton(if (words != null) "ทำคลิปต่อ" else "ทำเวอร์ชัน Lemon8 ใช้ $CREDITS เครดิต", ::make, Modifier.fillMaxWidth(), size = ButtonSize.Large)
        }
    }) {
        if (!done) EdityCard {
            Text("ได้คลิป 3:4 ที่ข้อความไม่หลุดกรอบ รูปปกพร้อมหัวเรื่อง และแคปชันสำหรับ Lemon8 เก็บแยกเป็นคลิปใหม่ ของเดิมไม่เปลี่ยน", color = Palette.N700)
            EdityTextField(s.product, { s.product = it }, Modifier.padding(top = 16.dp), label = "สินค้าหรือเรื่องในคลิป (ไม่บังคับ)", placeholder = "เช่น เซรั่มวิตามินซี", maxLength = 160, enabled = !job.busy, ime = ImeAction.Done)
        }
        else if (words != null) {
            CoverCard(s, video)
            CaptionCard(words)
        }
    }
}

@Composable
private fun CoverCard(s: Lemon8, video: CreatorVideo) = EdityCard {
    val context = LocalContext.current
    val send = action("cover")
    // the cover follows the words and the moment, a little after the last change
    LaunchedEffect(s.title, s.at, s.footage) {
        if (s.cover != null) delay(350)
        val clip = s.footage ?: return@LaunchedEffect
        try { ClipVersions.cover(clip, s.at.toDouble(), s.title)?.let { s.cover = it } } catch (e: ApiException) { Toasts.show(e.message) }
    }
    fun file(then: suspend (File) -> Unit) = send.run {
        val art = s.cover ?: return@run
        try { then(withContext(Dispatchers.IO) { shareFile("${video.title}-cover.jpg").apply { writeBytes(art.jpeg(92)) } }) } catch (e: ApiException) { Toasts.show(e.message) }
    }
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Box(Modifier.align(Alignment.CenterHorizontally).widthIn(max = 260.dp).fillMaxWidth().aspectRatio(0.75f).clip(Corner.inner).background(Palette.N100), contentAlignment = Alignment.Center) {
            val art = s.cover
            if (art == null) Spinner() else Image(art.asImageBitmap(), "รูปปก ${s.title}", Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        }
        EdityTextField(s.title, { s.title = it }, label = "ข้อความบนปก", maxLength = 40, ime = ImeAction.Done)
        Slider(s.at, { s.at = it }, "ภาพปกจากวินาทีที่", range = 0f..(video.duration - 0.2).coerceAtLeast(0.5).toFloat(), step = 0.1f, valueText = String.format(Locale.US, "%.1f", s.at))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PillButton("ดาวน์โหลดรูปปก", { file { context.keepInGallery(it, "image/jpeg") } }, kind = ButtonKind.Line, enabled = s.cover != null && !send.busy, glyph = Glyph.Download)
            PillButton("แชร์", { file { context.share(it, "image/jpeg", s.title) } }, kind = ButtonKind.Line, enabled = s.cover != null && !send.busy, glyph = Glyph.Share)
        }
    }
}

@Composable
private fun CaptionCard(w: Lemon8Copy) = EdityCard {
    val context = LocalContext.current
    val caption = w.caption + "\n\n" + w.tags.joinToString(" ") { "#" + it.filterNot(Char::isWhitespace) }
    CardHead("แคปชัน")
    SelectionContainer { Text(caption, Modifier.padding(vertical = 12.dp)) }
    PillButton("คัดลอกแคปชัน", { context.copyText(caption, "คัดลอกแคปชันแล้ว") }, kind = ButtonKind.Line, glyph = Glyph.Copy)
}
