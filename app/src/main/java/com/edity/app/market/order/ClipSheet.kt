package com.edity.app.market.order

import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.edity.app.core.Core
import com.edity.app.core.Hosts
import com.edity.app.core.Waiting
import com.edity.app.core.format.clock
import com.edity.app.core.format.thDate
import com.edity.app.core.generated.CreatorVideo
import com.edity.app.core.generated.Order
import com.edity.app.core.media.Picked
import com.edity.app.core.media.pickMedia
import com.edity.app.core.net.Api
import com.edity.app.core.net.json
import com.edity.app.core.session.Session
import com.edity.app.core.state.Changes
import com.edity.app.core.state.PagedList
import com.edity.app.core.state.page
import com.edity.app.core.state.retain
import com.edity.app.core.upload.UploadFor
import com.edity.app.core.upload.Uploads
import com.edity.app.design.BottomSheet
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.Corner
import com.edity.app.design.DuoIcon
import com.edity.app.design.EmptyState
import com.edity.app.design.HowMany
import com.edity.app.design.Loaded
import com.edity.app.design.MoreRows
import com.edity.app.design.NetImage
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.SkeletonRows
import com.edity.app.design.SwitchRow
import com.edity.app.design.Text
import com.edity.app.design.TextArea
import com.edity.app.design.Tick
import com.edity.app.design.Toasts
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.design.press
import com.edity.app.editor.Editor
import com.edity.app.editor.ExportOptions
import com.edity.app.market.LongWork
import com.edity.app.market.WorkProgress
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MakeRoute
import com.edity.app.shared.CallError
import com.edity.app.shared.ClipLibrary
import com.edity.app.shared.Facts
import java.io.File
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonObject

/** A clip of the creator's library goes into the review room of this order: pick it, say a word, send */
@Composable
internal fun ClipSheet(desk: OrderDesk, o: Order) {
    val open = desk.sheet == OrderSheet.Clip
    val nav = LocalNav.current
    var picked by rememberSaveable { mutableStateOf<String?>(null) }
    var note by rememberSaveable { mutableStateOf("") }
    var protect by rememberSaveable { mutableStateOf(true) }
    val work = retain("clip to review") { LongWork(it) }
    val clips = retain("clips to send") { PagedList(it, CreatorVideo::id) { ask -> page<CreatorVideo>(ask, "/v1/hub/videos") } }
    LaunchedEffect(open) { if (open) clips.reload() }
    val add = pickMedia(ActivityResultContracts.PickVisualMedia.VideoOnly) { list ->
        list.firstOrNull()?.let { f ->
            work.run("กำลังอัปโหลด ${f.name}") { step ->
                val copy = f.copyTo(File(Core.context.cacheDir, "upload-${System.currentTimeMillis()}.${f.name.substringAfterLast('.', "mp4")}"))
                val file = File(checkNotNull(copy.uri.path))
                try {
                    picked = ClipLibrary.save(file, f.name.substringBeforeLast('.'), source = "upload", onProgress = step).id
                } finally {
                    file.delete()
                }
                clips.reload()
            }
        }
    }
    val clip = clips.items.firstOrNull { it.id == picked }

    fun send() = clip?.let { v ->
        work.run("กำลังเตรียมคลิป") { step ->
            val copy = if (protect) reviewCopy(v, work::say, step) else null
            work.say("กำลังสร้างลิงก์")
            Api.post<JsonObject>("/v1/reviews", json("videoId" to v.id, "previewUrl" to copy, "unprotected" to if (protect) null else true, "note" to note.trim().ifEmpty { null }, "title" to v.title, "orderId" to o.id))
            Toasts.show("ส่งร่างให้ผู้จ้างแล้ว")
            note = ""
            picked = null
            desk.close()
            Changes.tell("orders", "reviews")
            Waiting.refresh(now = true)
        }
    }

    BottomSheet(
        open, { if (!work.busy) desk.close() }, "เลือกคลิปที่จะส่งให้ผู้จ้างตรวจ",
        bottom = {
            if (work.busy) WorkProgress(work) else {
                work.error?.let { CallError(it) }
                PillButton("ส่งร่างให้ตรวจ", { send() }, Modifier.fillMaxWidth(), size = ButtonSize.Large, enabled = clip != null)
            }
        },
    ) {
        Loaded(clips, skeleton = { SkeletonRows(3) }) { page ->
            if (page.items.isEmpty()) EmptyState("ยังไม่มีคลิปในคลัง", icon = DuoIcon.Video, action = "ตัดคลิปแรก", onAction = { desk.close(); nav.open(MakeRoute.Studio(orderId = o.id)) })
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                HowMany(page.total, "คลิป")
                page.items.forEach { v -> ClipRow(v, v.id == picked, enabled = !work.busy) { picked = v.id } }
                // with a clip picked the next thing is the message below, so the list waits to be asked
                if (clip == null) MoreRows(clips) else if (clips.next != null && !work.busy) PillButton("ดูคลิปเพิ่ม", { clips.more() }, kind = ButtonKind.Line, busy = clips.adding)
                if (!work.busy) PillButton("อัปโหลดคลิป", add, kind = ButtonKind.Line, icon = DuoIcon.Upload)
            }
        }
        if (clip != null && !work.busy) Column(Modifier.padding(top = 18.dp, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            TextArea(note, { note = it }, label = "ข้อความถึงผู้จ้าง (ไม่บังคับ)", placeholder = "เช่น แก้ราคาและซับตามที่ขอแล้ว", minLines = 2, maxLength = 1000)
            SwitchRow("ใส่ลายน้ำในคลิปที่ลูกค้าเห็น", protect, { protect = it }, sub = if (protect) "แบรนด์ได้ไฟล์จริงเมื่อกดอนุมัติ" else "ลูกค้าจะเห็นคลิปจริงแบบไม่มีลายน้ำ และอาจบันทึกไปใช้ได้")
        }
    }
}

@Composable
private fun ClipRow(v: CreatorVideo, on: Boolean, enabled: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(if (on) Palette.SkyTint else Palette.N100, Corner.field).press(Corner.field, enabled, role = Role.RadioButton, onClick = onClick).semantics { selected = on }.padding(10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        NetImage(v.thumb.orEmpty(), Modifier.size(48.dp, 64.dp), shape = Corner.tile)
        Column(Modifier.weight(1f)) {
            Text(v.title, style = Type.Row.medium, maxLines = 2)
            Facts(clock(v.duration), thDate(v.createdAt))
        }
        if (on) Tick()
    }
}

/**
 * The copy a client checks: the clip with slanted words over it, made on this phone, so the real file never leaves the
 * library until it is released. Returns the address of the copy.
 */
internal suspend fun reviewCopy(v: CreatorVideo, say: (String) -> Unit, onProgress: (Float) -> Unit): String {
    say("กำลังโหลดคลิป")
    val project = Editor.fromVideo(Hosts.absolute(v.url), v.title, keep = false) { onProgress(it * 0.2f) }
    try {
        say("กำลังใส่ลายน้ำ")
        // Pro leaves our name off everything a client sees
        val mark = if (Session.user?.plan == "pro") "ตัวอย่างตรวจงาน" else "ตัวอย่างตรวจงาน Edity"
        val file = Editor.export(project, ExportOptions(height = 720, small = true, watermark = mark)) { onProgress(0.2f + it * 0.5f) }
        try {
            say("กำลังอัปโหลดตัวอย่าง")
            return Uploads.send(Picked.of(file, "video/mp4"), UploadFor.Preview) { onProgress(0.7f + it * 0.28f) }
        } finally {
            file.delete()
        }
    } finally {
        withContext(NonCancellable) { Editor.discard(project.assets.map { it.id }) }
    }
}
