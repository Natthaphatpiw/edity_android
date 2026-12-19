package com.edity.app.make.versions

import android.net.Uri
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.edity.app.core.Core
import com.edity.app.core.generated.CreatorVideo
import com.edity.app.core.generated.MediaAsset
import com.edity.app.core.media.frameAt
import com.edity.app.core.media.pickMedia
import com.edity.app.core.net.ApiException
import com.edity.app.core.session.Session
import com.edity.app.core.state.retain
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.Corner
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityCard
import com.edity.app.design.EdityTextField
import com.edity.app.design.FormPage
import com.edity.app.design.Glyph
import com.edity.app.design.Hairline
import com.edity.app.design.Icon
import com.edity.app.design.NumberText
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.RoundIconButton
import com.edity.app.design.SwitchRow
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.Video
import com.edity.app.design.medium
import com.edity.app.design.press
import com.edity.app.design.rememberVideo
import com.edity.app.editor.Editor
import com.edity.app.make.cut.quietly
import java.util.Locale
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private class Take(val number: Int, val clip: MediaAsset, from: Double, to: Double, headline: String = "") {
    var from by mutableDoubleStateOf(from)
    var to by mutableDoubleStateOf(to)
    var headline by mutableStateOf(headline)
}

/** what the page knows, kept while it is on the stack; the filmed takes go with it, unless their clips were asked for and are not made yet */
private class Filmed {
    /** the takes are from before the app was closed */
    var back by mutableStateOf(false)
    var takes by mutableStateOf<List<Take>>(emptyList())
    var bodyFrom by mutableDoubleStateOf(0.0)
    var subs by mutableStateOf(true)
    var made by mutableStateOf<List<CreatorVideo>>(emptyList())
    fun drop() {
        val ids = takes.map { it.clip.id }.distinct()
        takes = emptyList()
        if (ids.isNotEmpty()) Core.scope.launch { Editor.discard(ids) }
    }
}

/** three openings filmed for the clip, in one file or three; the body stays */
@Composable
internal fun OpeningsFilmed(video: CreatorVideo, job: ClipJob, desk: OpeningsDesk, onBack: () -> Unit, head: @Composable () -> Unit) {
    val state = retain("filmed") { scope -> Filmed().also { f -> scope.coroutineContext.job.invokeOnCompletion { Core.scope.launch { f.drop() } } } }
    // takes whose clips were asked for before the app was closed
    LaunchedEffect(desk.takes) {
        val k = desk.takes ?: return@LaunchedEffect
        if (state.takes.isNotEmpty() || job.busy) return@LaunchedEffect
        state.takes = k.list.map { Take(it.number, it.clip, it.from, it.to, it.headline) }
        state.bodyFrom = k.bodyFrom
        state.subs = k.subs
        state.back = true
    }
    val pick = pickMedia(ActivityResultContracts.PickVisualMedia.VideoOnly, most = 3) { files ->
        state.made = emptyList()
        job.run("กำลังอ่านไฟล์") { _ ->
            if (files.any { !it.isVideo }) throw ApiException(400, "ใช้ได้เฉพาะไฟล์วิดีโอ")
            val clips = files.map { Editor.take(it) }
            desk.film(null)
            state.back = false
            state.drop()
            state.takes = if (clips.size > 1) clips.mapIndexed { i, c -> Take(i + 1, c, 0.0, min(c.duration, 15.0)) } else ClipVersions.split(clips[0], video).mapIndexed { i, r -> Take(i + 1, clips[0], r.start, r.endInclusive) }
        }
    }

    fun build() {
        val all = state.takes
        if (state.bodyFrom > video.duration - 2) return job.fail("เนื้อคลิปต้องเหลืออย่างน้อย 2 วินาที")
        if (all.any { it.to - it.from < 0.5 || it.from < 0 || it.to > it.clip.duration + 0.1 }) return job.fail("ช่วงของเทคเปิดไม่ถูกต้อง ตรวจเวลาเริ่มและจบอีกครั้ง")
        state.made = emptyList()
        val bodyFrom = state.bodyFrom
        desk.film(OpeningsDesk.Takes(all.map { OpeningsDesk.Takes.One(it.number, it.clip, it.from, it.to, it.headline) }, bodyFrom, state.subs))
        job.run("กำลังเตรียมคลิป") { step ->
            val spoken = HashMap<String, List<SpokenLine>>()
            if (state.subs) {
                for (t in all) if (t.clip.id !in spoken) {
                    step("กำลังฟังเสียงเทคเปิด", 0.04f)
                    spoken[t.clip.id] = ClipHearing.speech(ClipHearing.keyOf(t.clip)) { t.clip }
                }
                quietly { Session.refresh() }
            }
            val clip = ClipVersions.footage(video, "body_${video.id}") { step("กำลังโหลดคลิป", 0.04f + it * 0.1f) }
            try {
                all.forEachIndexed { i, t ->
                    val name = "${video.title} เทคเปิด ${t.number}"
                    val words = t.headline.trim()
                    val p = ClipVersions.take(t.clip, t.from, t.to, words, spoken[t.clip.id].orEmpty(), clip, bodyFrom, name)
                    state.made += ClipVersions.keep(p, name, if (words.isEmpty()) "เทคเปิดที่ ${t.number}" else "เทคเปิด: ${words.take(40)}", video) { part, sending ->
                        step(if (sending) "กำลังเก็บแบบที่ ${i + 1}" else "กำลังทำแบบที่ ${i + 1} จาก ${all.size}", 0.14f + 0.86f * (i + part) / all.size)
                    }
                    // closed before the end: only the missing ones are made the next time
                    desk.takes?.let { k -> desk.film(k.copy(list = k.list.filter { it.number != t.number })) }
                }
                desk.film(null)
                state.back = false
            } finally {
                withContext(NonCancellable) { Editor.discard(listOf(clip.id)) }
            }
        }
    }

    FormPage("ทำ 3 แบบเปิด", onBack = onBack, bottom = {
        JobNote(job)
        if (!job.busy) {
            if (state.takes.isEmpty()) PillButton("เลือกไฟล์ช่วงเปิด", pick, Modifier.fillMaxWidth(), size = ButtonSize.Large, icon = DuoIcon.Upload)
            else {
                PillButton("สร้าง ${state.takes.size} คลิป", ::build, Modifier.fillMaxWidth(), size = ButtonSize.Large)
                PillButton("เลือกไฟล์ใหม่", pick, Modifier.fillMaxWidth(), kind = ButtonKind.Line)
            }
        }
    }) {
        head()
        if (state.made.isNotEmpty() && !job.busy) MadeVersions(state.made)
        EdityCard { Text("ถ่ายช่วงเปิดใหม่ 3 แบบ แบบละ 3 ถึง 5 วินาที จะอยู่ในไฟล์เดียวแล้วเว้นเงียบระหว่างเทค หรือแยก 3 ไฟล์ก็ได้ Edity ต่อเข้ากับเนื้อคลิปเดิมให้ครบ 3 คลิป", color = Palette.N700) }
        if (state.back && !job.busy) Column(Modifier.fillMaxWidth().background(Palette.NoteSky, Corner.field).padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp)) {
            Text("เทคที่ค้างไว้กลับมาแล้ว กดสร้างเพื่อทำต่อ เสียงที่ฟังไปแล้วไม่คิดเครดิตซ้ำ", style = Type.Sm)
            PillButton("ไม่ทำต่อ", { desk.film(null); state.back = false; state.drop(); job.error = null }, kind = ButtonKind.Quiet, size = ButtonSize.Small)
        }
        state.takes.forEach { TakeCard(it, !job.busy) }
        if (state.takes.isNotEmpty()) EdityCard {
            SecondsRow("เนื้อคลิปเดิมเริ่มที่วินาทีที่", state.bodyFrom, { state.bodyFrom = it }, 0.0..(video.duration - 2).coerceAtLeast(0.0), 0.5, !job.busy)
            Text("ข้ามช่วงเปิดเดิมได้ เช่น 3", style = Type.Sm, color = Palette.Ink2)
            Hairline(Modifier.padding(vertical = 10.dp))
            SwitchRow("ใส่ซับให้ช่วงเปิด", state.subs, { state.subs = it }, sub = "ใช้เครดิตเล็กน้อยตามความยาวเสียงพูด ปิดไว้ก็ได้ถ้าจะใส่ข้อความเอง", enabled = !job.busy)
        }
    }
}

@Composable
private fun TakeCard(t: Take, enabled: Boolean) = EdityCard {
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        TakePlayer(t)
        Column(Modifier.weight(1f)) {
            Text("แบบที่ ${t.number}", style = Type.Base.medium)
            SecondsRow("เริ่ม", t.from, { t.from = it }, 0.0..(t.to - 0.5).coerceAtLeast(0.0), 0.1, enabled)
            SecondsRow("จบ", t.to, { t.to = it }, (t.from + 0.5).coerceAtMost(t.clip.duration)..t.clip.duration, 0.1, enabled)
        }
    }
    EdityTextField(t.headline, { t.headline = it }, Modifier.padding(top = 12.dp), placeholder = "ข้อความขึ้นจอ ไม่ใส่ก็ได้", maxLength = 60, enabled = enabled, ime = ImeAction.Done)
}

/** plays just the part that is taken */
@Composable
private fun TakePlayer(t: Take) {
    val file = Editor.file(t.clip.id) ?: return
    val address = Uri.fromFile(file)
    var plays by remember { mutableStateOf(false) }
    val still by produceState<ImageBitmap?>(null, t.from) { delay(200); value = frameAt(address, t.from + 0.1, 480)?.asImageBitmap() ?: value }
    Box(Modifier.size(84.dp, 150.dp).clip(Corner.tile).background(Palette.Ink).press(Corner.tile, label = if (plays) "หยุด" else "เล่นช่วงนี้") { plays = !plays }, contentAlignment = Alignment.Center) {
        still?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
        if (plays) {
            val video = rememberVideo(address.toString())
            LaunchedEffect(video) {
                video.seek(t.from)
                video.play()
                while (video.playing && video.seconds < t.to) delay(60)
                plays = false
            }
            Video(video, Modifier.fillMaxSize(), shape = Corner.tile, crop = true)
        } else Box(Modifier.size(36.dp).background(Palette.Card, Corner.pill), contentAlignment = Alignment.Center) { Icon(Glyph.Play, size = 18.dp) }
    }
}

@Composable
private fun SecondsRow(label: String, value: Double, onChange: (Double) -> Unit, range: ClosedFloatingPointRange<Double>, step: Double, enabled: Boolean) {
    fun set(to: Double) = onChange((to.coerceIn(range) * 10).roundToInt() / 10.0)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(label, style = Type.Sm, color = Palette.Ink2)
            NumberText("${String.format(Locale.US, "%.1f", value)} วิ", style = Type.Base.medium)
        }
        RoundIconButton("ลด $label", { set(value - step) }, glyph = Glyph.Minus, enabled = enabled && value > range.start)
        RoundIconButton("เพิ่ม $label", { set(value + step) }, glyph = Glyph.Plus, enabled = enabled && value < range.endInclusive)
    }
}
