package com.edity.app.editor.room

import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.clock
import com.edity.app.core.generated.MediaAsset
import com.edity.app.core.media.Picked
import com.edity.app.core.media.pickFiles
import com.edity.app.core.media.pickMedia
import com.edity.app.core.net.ApiException
import com.edity.app.design.BottomSheet
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.Corner
import com.edity.app.design.DuoIcon
import com.edity.app.design.Glyph
import com.edity.app.design.Hairline
import com.edity.app.design.Icon
import com.edity.app.design.Menu
import com.edity.app.design.MenuItem
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.ProgressBar
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.design.raiseShadow
import com.edity.app.editor.Editor
import com.edity.app.editor.cloud.MobileDataRow
import com.edity.app.editor.cloud.sameFile
import com.edity.app.editor.cloud.whatWasUsed
import com.edity.app.editor.engine.asset
import com.edity.app.editor.engine.isAudio
import com.edity.app.editor.engine.isImage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Puts files the person picks in the place of ones that are not on this phone. The cut is whole either way, so it stays as it is */
@Stable
internal class GapFiller(private val scope: CoroutineScope, private val model: EditorModel) {
    /** ids being copied in, and what was wrong with a file that was picked, by the id it was meant for */
    var busy by mutableStateOf(emptySet<String>())
        private set
    var wrong by mutableStateOf(emptyMap<String, String>())
        private set

    fun fill(gap: MediaAsset, file: Picked) {
        if (gap.id in busy) return
        busy = busy + gap.id
        wrong = wrong - gap.id
        scope.launch {
            try {
                // it is looked at beside the project first: the wrong one leaves no trace
                val found = Editor.take(file)
                if (!sameFile(gap, found)) {
                    Editor.discard(listOf(found.id))
                    throw ApiException(400, "ไฟล์นี้ไม่ตรงกับที่ใช้ในโปรเจกต์ ของเดิม ${whatWasUsed(gap)}")
                }
                model.shelf.media.move(found.id, gap.id)
                model.found(gap.id)
                model.shelf.count()
                // the account may be waiting for this file
                if (model.shelf.line(model.project.id)?.keepFiles == true) model.shelf.sync.go()
            } catch (e: ApiException) {
                wrong = wrong + (gap.id to e.message)
            } finally {
                busy = busy - gap.id
            }
        }
    }
}

/** Over the picture: files this project uses that are not on this phone. They are on their way from the account, or to be picked here by the person who has them */
@Composable
internal fun GapNote(model: EditorModel, modifier: Modifier = Modifier) {
    val lost = model.project.assets.filter { it.id in model.missing }
    if (lost.isEmpty()) return
    val busy = model.shelf.sync.files.busy[model.project.id]?.takeIf { !it.up }
    Box(modifier.padding(8.dp).widthIn(max = 460.dp).fillMaxWidth().raiseShadow(Corner.inner).background(Palette.Card, Corner.inner).padding(start = 16.dp, end = 10.dp, top = 8.dp, bottom = 8.dp)) {
        if (busy != null) Column(Modifier.padding(end = 6.dp, top = 4.dp, bottom = 6.dp), Arrangement.spacedBy(8.dp)) {
            Text("กำลังโหลดไฟล์จากบัญชี เหลือ ${lost.size} ไฟล์", style = Type.Sm, maxLines = 2)
            ProgressBar(busy.pct / 100f, label = "กำลังโหลดไฟล์จากบัญชี")
        } else Row(Modifier.heightIn(min = 48.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
            val waits = model.project.id in model.shelf.sync.files.waiting
            // the picture under this is small when the letters are large
            val short = LocalDensity.current.fontScale > 1.3f
            Text(
                if (waits) "รอ Wi-Fi" + (if (short) "" else " เพื่อโหลดไฟล์ ${lost.size} ไฟล์จากบัญชี") else if (short) "ขาด ${lost.size} ไฟล์" else "ไฟล์ของโปรเจกต์นี้ไม่อยู่ในเครื่อง ${lost.size} ไฟล์ ช่วงที่ใช้จะเห็นเป็นจอว่าง",
                Modifier.weight(1f), style = Type.Sm,
            )
            PillButton("ใส่ไฟล์", { model.pause(); model.filling = true }, kind = ButtonKind.Line, size = ButtonSize.Small)
        }
    }
}

@Composable
internal fun GapSheet(model: EditorModel, filler: GapFiller) {
    // the ones that were missing when it opened: a filled one stays in the list with a tick
    var asked by rememberSaveable(model.filling) { mutableStateOf(model.project.assets.filter { it.id in model.missing }.map { it.id }) }
    var wanted by rememberSaveable { mutableStateOf<String?>(null) }
    fun back(files: List<Picked>) { model.project.asset(wanted)?.let { a -> files.firstOrNull()?.let { filler.fill(a, it) } } }
    val pictures = pickMedia(PickVisualMedia.ImageOnly, onPicked = ::back)
    val videos = pickMedia(PickVisualMedia.VideoOnly, onPicked = ::back)
    val imageFiles = pickFiles("image/*", onPicked = ::back)
    val videoFiles = pickFiles("video/*", onPicked = ::back)
    val soundFiles = pickFiles("audio/*", onPicked = ::back)

    val id = model.project.id
    val files = model.shelf.sync.files
    val rows = asked.mapNotNull { model.project.asset(it) }
    BottomSheet(
        model.filling, { model.filling = false }, "ใส่ไฟล์ที่ขาด", help = "เลือกไฟล์เดิมจากเครื่องนี้ จุดตัดและเอฟเฟกต์ยังอยู่ครบ",
        bottom = {
            val busy = files.busy[id]?.takeIf { !it.up }
            if (busy != null) ProgressBar(busy.pct / 100f, label = "กำลังโหลดไฟล์จากบัญชี")
            else if (rows.any { it.id in model.missing && it.id in files.offered }) PillButton("โหลดจากบัญชี", { files.bring(id) }, Modifier.fillMaxWidth(), kind = ButtonKind.Line, size = ButtonSize.Large)
            PillButton("เสร็จแล้ว", { model.filling = false }, Modifier.fillMaxWidth(), size = ButtonSize.Large)
        },
    ) {
        rows.forEachIndexed { i, a ->
            if (i > 0) Hairline()
            Column(Modifier.padding(vertical = 10.dp), Arrangement.spacedBy(4.dp)) {
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(a.name, style = Type.Base.medium, maxLines = 2)
                        Text(whatItIs(a), style = Type.Sm, color = Palette.Ink2)
                    }
                    if (a.id !in model.missing) {
                        Icon(Glyph.Check, size = 16.dp, tint = Palette.Good)
                        Text("ใส่แล้ว", style = Type.Sm.medium, color = Palette.Good)
                    } else if (a.source != "upload") PillButton("โหลดอีกครั้ง", { model.found(a.id) }, kind = ButtonKind.Line, size = ButtonSize.Small)
                    else Box {
                        var menu by remember { mutableStateOf(false) }
                        PillButton("เลือกไฟล์", { wanted = a.id; if (a.isAudio) soundFiles() else menu = true }, kind = ButtonKind.Line, size = ButtonSize.Small, busy = a.id in filler.busy)
                        Menu(menu, { menu = false }, listOf(
                            MenuItem("จากแกลเลอรี", icon = DuoIcon.Image) { if (a.isImage) pictures() else videos() },
                            MenuItem("จากไฟล์", icon = DuoIcon.Folder) { if (a.isImage) imageFiles() else videoFiles() },
                        ))
                    }
                }
                filler.wrong[a.id]?.let { Text(it, style = Type.Sm, color = Palette.Bad) }
            }
        }
        if (id in files.waiting) MobileDataRow()
    }
}

private fun whatItIs(a: MediaAsset): String = when {
    a.isImage -> "รูป" + (a.width?.takeIf { it > 0 }?.let { " ${it.toInt()} x ${(a.height ?: 0.0).toInt()}" } ?: "")
    else -> (if (a.isAudio) "เสียง" else "วิดีโอ") + if (a.duration > 0) " ยาว ${clock(a.duration)}" else ""
}
