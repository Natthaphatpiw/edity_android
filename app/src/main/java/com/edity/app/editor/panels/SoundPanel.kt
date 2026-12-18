package com.edity.app.editor.panels

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.edity.app.core.generated.Sound
import com.edity.app.core.media.forResult
import com.edity.app.core.media.pickFiles
import com.edity.app.core.state.pages
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.ChipRow
import com.edity.app.design.Corner
import com.edity.app.design.DuoIcon
import com.edity.app.design.Glyph
import com.edity.app.design.Icon
import com.edity.app.design.LinkButton
import com.edity.app.design.Notice
import com.edity.app.design.NoticeTone
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.SearchField
import com.edity.app.design.Segmented
import com.edity.app.design.Spinner
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.design.moreRows
import com.edity.app.design.press
import com.edity.app.design.tabular
import com.edity.app.editor.ShelfSound
import com.edity.app.editor.engine.TimeScale
import com.edity.app.editor.room.EditorModel
import com.edity.app.editor.room.add
import com.edity.app.editor.room.bring
import java.util.Locale
import kotlinx.coroutines.delay

/** The shelf of sounds: the ones in the app, then the ones online, one's own files and one's own voice */
@Composable
internal fun SoundPanel(model: EditorModel) {
    var kind by rememberSaveable { mutableStateOf("music") }
    var words by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable(kind) { mutableStateOf("") }
    val ear = remember { SoundTaste() }
    val voice = remember(model) { VoiceRecorder(model) }
    LaunchedEffect(kind) { ear.stop() }
    LaunchedEffect(model.playing) { if (model.playing) ear.stop() }
    DisposableEffect(Unit) { onDispose { ear.stop(); voice.stop() } }

    val needle = words.trim().lowercase(Locale.ROOT)
    val online = pages("sounds", kind, key = Sound::id) { soundsPage(it, kind, category, needle) }
    var asked by remember(kind) { mutableStateOf(category to needle) }
    LaunchedEffect(category, needle) {
        if (asked == category to needle) return@LaunchedEffect
        delay(280)
        asked = category to needle
        online.restart()
    }
    val inApp = remember(kind) { SoundLine.inApp(kind) }
    val used = SoundLine.groups.getValue(kind).filter { g -> g.first in online.data?.extra.orEmpty() || inApp.any { it.category == g.first } }
    val own = inApp.filter { (category.isEmpty() || it.category == category) && it.fits(needle) }
    val found = remember(online.data) { online.items.map(SoundLine::of) }
    val shown = own + found

    ToolPanel("เสียง", model, scrolls = false) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item(key = "own") { OwnSounds(model, voice) { ear.stop() } }
            item(key = "head") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    PanelHint("ใช้ในคลิปขายของได้ ไม่ต้องให้เครดิต กดบวกเพื่อวางลงไทม์ไลน์")
                    Segmented(listOf("music" to "เพลงประกอบ", "sfx" to "เสียงเอฟเฟกต์"), kind, { kind = it })
                    SearchField(words, { words = it }, placeholder = if (kind == "music") "ค้นหาเพลง เช่น ชิล, piano" else "ค้นหาเสียง เช่น ป๊อป, coin")
                    if (used.size > 1) ChipRow(listOf("" to "ทั้งหมด") + used, category, { category = if (category == it) "" else it })
                    if (online.data != null && shown.isNotEmpty()) PanelHint("${own.size + online.total} เสียง")
                }
            }
            items(shown, key = { "${kind}-${it.sound.id}" }) { l ->
                SoundRow(l, ear.playing == l.sound.id, onPlay = { model.pause(); ear.toggle(l.sound) }) { model.buzz(); ear.stop(); model.add(l.sound) }
            }
            moreRows(online)
            item(key = "foot") {
                val failed = online.error != null && !online.loading
                val waits = online.data == null && !failed
                Column {
                    if (shown.isEmpty() && !waits && !failed) PanelHint("ไม่พบเสียงที่ตรงกับที่ค้นหา ลองคำอื่นหรือเลือกหมวดอื่น")
                    if (waits) Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { Spinner(size = 16.dp); PanelHint("กำลังโหลดคลังเสียงเพิ่มเติม") }
                    if (failed) {
                        PanelHint("โหลดคลังเสียงเพิ่มเติมไม่ได้ ตอนนี้แสดงเฉพาะเสียงที่มากับแอป")
                        LinkButton("ลองอีกครั้ง", { online.reload() })
                    }
                }
            }
        }
    }
}

@Composable
private fun SoundRow(l: SoundLine, playing: Boolean, onPlay: () -> Unit, onAdd: () -> Unit) = Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
    val s = l.sound
    Round(if (playing) "หยุด ${s.label}" else "ฟังตัวอย่าง ${s.label}", if (playing) Glyph.Pause else Glyph.Play, if (playing) Palette.Ink else Palette.TrackSound, if (playing) Color.White else Palette.SkyInk, onPlay)
    Column(Modifier.weight(1f).semantics(mergeDescendants = true) { }) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(s.label, Modifier.weight(1f, fill = false), style = Type.Base.medium, maxLines = 1)
            Text(lengthOf(s), style = Type.Xs.tabular, color = Palette.Ink2, maxLines = 1)
        }
        Text(l.note, style = Type.Xs, color = Palette.Ink2, maxLines = 1)
    }
    Round("เพิ่ม ${s.label}", Glyph.Plus, Palette.N100, Palette.Ink, onAdd)
}

private fun lengthOf(s: ShelfSound) = s.bpm?.let { "${it.toInt()} BPM" } ?: if (s.isMusic) TimeScale.clock(s.duration) else String.format(Locale.US, "%.1f วิ", s.duration)

@Composable
private fun Round(label: String, glyph: Glyph, fill: Color, ink: Color, onClick: () -> Unit) =
    Box(Modifier.size(48.dp).background(fill, Corner.pill).press(Corner.pill, onInk = ink == Color.White, onClick = onClick).semantics { contentDescription = label }, contentAlignment = Alignment.Center) { Icon(glyph, size = 20.dp, tint = ink) }

/** files of the phone, and the microphone */
@Composable
private fun OwnSounds(model: EditorModel, voice: VoiceRecorder, onBegin: () -> Unit) {
    val context = LocalContext.current
    val files = pickFiles("audio/*", several = true) { picked -> model.bring(picked) { model.add(it) } }
    val ask = forResult(ActivityResultContracts.RequestPermission()) { if (it) voice.start() else voice.trouble = "ยังไม่ได้อนุญาตให้ใช้ไมโครโฟน เปิดได้ในการตั้งค่าของเครื่อง" }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (voice.recording) Row(Modifier.fillMaxWidth().background(Palette.BadTint, Corner.inner).heightIn(min = 64.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            Box(Modifier.size(56.dp), contentAlignment = Alignment.Center) { Spacer(Modifier.size(18.dp).scale(1f + voice.level * 1.2f).background(Palette.Bad, Corner.pill)) }
            Text("กำลังอัดเสียง ${TimeScale.clock(voice.seconds, 1)}", Modifier.weight(1f), style = Type.Base.medium.tabular)
            PillButton("หยุดอัด", voice::stop, size = ButtonSize.Small)
            Spacer(Modifier.size(2.dp))
        } else Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
            PillButton("อัดเสียงพากย์", {
                onBegin()
                if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) voice.start() else ask.launch(Manifest.permission.RECORD_AUDIO)
            }, Modifier.weight(1f), kind = ButtonKind.Line, busy = voice.keeping, icon = DuoIcon.Mic)
            PillButton("ไฟล์ในเครื่อง", files, Modifier.weight(1f), kind = ButtonKind.Line, busy = model.bringing > 0, icon = DuoIcon.Folder)
        }
        if (voice.recording) PanelHint("ภาพเล่นไปด้วยโดยปิดเสียงคลิปไว้ เสียงที่อัดจะวางตรงจุดที่เริ่ม")
        voice.trouble?.let { Notice(it, tone = NoticeTone.Bad) }
        model.refused.distinct().forEach { Notice(it, tone = NoticeTone.Bad) }
    }
}
