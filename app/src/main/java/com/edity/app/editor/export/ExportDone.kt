package com.edity.app.editor.export

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.fileSize
import com.edity.app.core.net.ApiException
import com.edity.app.core.state.action
import com.edity.app.design.ButtonSize
import com.edity.app.design.Corner
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityCard
import com.edity.app.design.Hairline
import com.edity.app.design.ListRow
import com.edity.app.design.NumberText
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.Spinner
import com.edity.app.design.Toasts
import com.edity.app.design.Type
import com.edity.app.design.Video
import com.edity.app.design.rememberVideo
import com.edity.app.editor.engine.frameOf
import com.edity.app.nav.HubRoute
import com.edity.app.nav.LocalNav
import com.edity.app.shared.CallError
import com.edity.app.shared.ClipLibrary
import com.edity.app.shared.keepInGallery
import com.edity.app.shared.share
import java.io.File

/** The finished file: watch it, save it to the gallery, share it, keep it in the video library */
@Composable
internal fun ExportDone(task: ExportTask, file: File) {
    val context = LocalContext.current
    val nav = LocalNav.current
    val p = task.project ?: return
    val save = action("gallery")
    val keep = action("library")
    var part by remember { mutableFloatStateOf(0f) }
    var kept by rememberSaveable(file.path) { mutableStateOf<String?>(null) }
    val (w, h) = task.size
    Box(Modifier.fillMaxWidth().height(400.dp), contentAlignment = Alignment.Center) {
        val (fw, fh) = frameOf(p.aspectRatio)
        Box(Modifier.aspectRatio(fw.toFloat() / fh, matchHeightConstraintsFirst = fh >= fw)) { Video(rememberVideo(Uri.fromFile(file).toString()), Modifier.fillMaxSize(), poster = task.poster, shape = Corner.card) }
    }
    Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp), Alignment.CenterHorizontally) {
        NumberText("${fileSize(file.length().toDouble())} MP4 $w×$h", style = Type.Sm, color = Palette.Ink2)
        PillButton("บันทึกลงแกลเลอรี", { save.run { try { context.keepInGallery(file, "video/mp4") } catch (e: ApiException) { Toasts.show(e.message) } } }, Modifier.fillMaxWidth(), size = ButtonSize.Large, busy = save.busy)
    }
    EdityCard {
        ListRow("แชร์ไฟล์วิดีโอ", icon = DuoIcon.Send, onClick = { context.share(file, "video/mp4", p.name) })
        Hairline()
        val id = kept
        if (id != null) ListRow("เก็บแล้ว", sub = "เปิดในคลังวิดีโอ", icon = DuoIcon.Folder, onClick = { nav.open(HubRoute.VideoDetail(id)) })
        else ListRow(
            if (keep.busy) "กำลังเก็บ ${(part * 100).toInt()}%" else "เก็บเข้าคลังวิดีโอ", icon = DuoIcon.Folder, enabled = !keep.busy, trailing = if (keep.busy) ({ Spinner(size = 20.dp) }) else null,
            onClick = { nav.withAccount("เก็บคลิปเข้าคลังวิดีโอ") { keep.run { part = 0f; kept = ClipLibrary.save(file, p.name.ifBlank { "คลิปจาก Edity" }, p) { part = it }.id } } },
        )
    }
    CallError(keep.error)
}
