package com.edity.app.editor.export

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.fileSize
import com.edity.app.design.Chip
import com.edity.app.design.Corner
import com.edity.app.design.EdityCard
import com.edity.app.design.Notice
import com.edity.app.design.NoticeTone
import com.edity.app.design.NumberText
import com.edity.app.design.Palette
import com.edity.app.design.ProgressBar
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.cardShadow
import com.edity.app.design.medium
import com.edity.app.editor.engine.TimeScale
import com.edity.app.editor.engine.frameOf
import com.edity.app.editor.panels.ChipWrap

/** How the file should be made, and about how large it will be */
@Composable
internal fun ExportSetup(task: ExportTask) {
    val p = task.project ?: return
    ExportLook(task, 280.dp)
    EdityCard {
        Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(16.dp)) {
            Part("ความละเอียด") { listOf(1080, 720).forEach { v -> Chip("${v}p", task.height == v, { task.height = v }) } }
            Part("เฟรมเรต") { listOf(24, 30, 60).forEach { v -> Chip("$v fps", task.fps == v, { task.fps = v }) } }
            Part("คุณภาพ") {
                Chip("สูง (แนะนำสำหรับ TikTok)", !task.small, { task.small = false })
                Chip("ไฟล์เล็ก", task.small, { task.small = true })
            }
            val (w, h) = task.size
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                NumberText("$w×$h (${p.aspectRatio}) ยาว ${TimeScale.clock(task.seconds)} ไฟล์ราว ${fileSize(task.bytes)}", style = Type.Sm, color = Palette.Ink2)
                Text("สร้างไฟล์ในเครื่องของคุณ ไม่อัปโหลดไฟล์", style = Type.Sm, color = Palette.Ink2)
            }
        }
    }
    if (task.missing > 0) Notice("ไม่พบไฟล์ ${task.missing} ไฟล์ในเครื่องนี้ ส่วนที่ใช้ไฟล์นั้นจะว่างในวิดีโอ", tone = NoticeTone.Warn)
}

@Composable
private fun Part(label: String, chips: @Composable () -> Unit) = Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Text(label, style = Type.Sm, color = Palette.Ink2)
    ChipWrap(chips)
}

@Composable
internal fun ExportWorking(task: ExportTask) {
    ExportLook(task, 380.dp)
    EdityCard {
        Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) {
            NumberText("กำลังส่งออก ${(task.done * 100).toInt()}%", style = Type.Lg.medium)
            ProgressBar(task.done, label = "ส่งออกไปแล้ว")
            Text("เปิดแอปค้างไว้จนกว่าจะเสร็จ${task.left?.let { " เหลืออีกราว ${if (it < 60) "${it.coerceAtLeast(1)} วินาที" else "${(it + 30) / 60} นาที"}" }.orEmpty()}", style = Type.Sm, color = Palette.Ink2)
        }
    }
}

/** a moment of the project as it will come out */
@Composable
private fun ExportLook(task: ExportTask, height: Dp) = Box(Modifier.fillMaxWidth().height(height), contentAlignment = Alignment.Center) {
    val (w, h) = frameOf(task.project?.aspectRatio ?: "9:16")
    Box(Modifier.aspectRatio(w.toFloat() / h, matchHeightConstraintsFirst = h >= w).cardShadow(Corner.card).clip(Corner.card).background(Palette.N200)) {
        task.look?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
    }
}
