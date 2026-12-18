package com.edity.app.market.order

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.error
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import com.edity.app.core.Hosts
import com.edity.app.core.format.fileSize
import com.edity.app.core.format.thDate
import com.edity.app.core.generated.CreatorVideo
import com.edity.app.core.generated.Project
import com.edity.app.core.generated.UploadStatus
import com.edity.app.core.media.Picked
import com.edity.app.core.net.Api
import com.edity.app.core.net.ApiException
import com.edity.app.core.net.AppJson
import com.edity.app.core.state.PagedList
import com.edity.app.core.state.page
import com.edity.app.core.state.retain
import com.edity.app.core.upload.UploadFor
import com.edity.app.core.upload.Uploads
import com.edity.app.design.AskDialog
import com.edity.app.design.BottomSheet
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.DuoIcon
import com.edity.app.design.EmptyState
import com.edity.app.design.MoreRows
import com.edity.app.design.Notice
import com.edity.app.design.NoticeTone
import com.edity.app.design.OptionCard
import com.edity.app.design.PillButton
import com.edity.app.design.SkeletonRows
import com.edity.app.design.Toasts
import com.edity.app.editor.Editor
import com.edity.app.editor.openEditor
import com.edity.app.market.LongWork
import com.edity.app.market.WorkProgress
import com.edity.app.market.safeLink
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MakeRoute
import java.time.Instant
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.encodeToJsonElement

/** leaves nothing out, or a clip at second 0 would lose its place */
private val Whole = Json(AppJson) { encodeDefaults = true }

/**
 * Gets a project ready to be handed over with an order. The footage lives only on the creator's phone, so every file the
 * project uses goes up to the order's folder first and the project then points at those files.
 */
internal suspend fun packProject(p: Project, orderId: String, onProgress: (Float) -> Unit): JsonElement {
    val store = Api.get<UploadStatus>("/v1/uploads/status")
    if (!store.ready) throw ApiException(503, "ที่เก็บไฟล์ยังไม่พร้อม ลองใหม่ในอีกสักครู่")
    // files left in the media bin but on no layer stay with the creator
    val uses = Whole.encodeToString(p.copy(assets = emptyList()))
    val used = p.assets.filter { it.id in uses }
    val files = used.filter { it.source == "upload" }.associate { a ->
        if (Editor.file(a.id) == null && safeLink(Hosts.absolute(a.url)) != null && a.url.isNotEmpty()) Editor.fetch(a)
        val file = Editor.file(a.id) ?: throw ApiException(404, "ฟุตเทจต้นฉบับของโปรเจกต์นี้ไม่ได้อยู่ในเครื่องนี้ เปิดหน้านี้ในเครื่องที่ใช้ตัดคลิปแล้วลองใหม่")
        if (store.maxBytes > 0 && file.length() > store.maxBytes) throw ApiException(413, "ไฟล์ ${a.name} ใหญ่เกิน ${fileSize(store.maxBytes)} ตัดให้สั้นลงแล้วลองใหม่")
        a.id to file
    }
    val total = files.values.sumOf { it.length() }.coerceAtLeast(1).toFloat()
    var sent = 0f
    val out = used.map { a ->
        // left out of the stored project: the preview picture and the AI's own copy of the file
        val bare = a.copy(thumbnail = null, gemini = null)
        val file = files[a.id] ?: return@map bare
        val before = sent
        val named = if ('.' in a.name) a.name else "${a.name}.${file.extension}"
        val url = Uploads.send(Picked.of(file).copy(name = named), UploadFor.Order(orderId)) { onProgress((before + file.length() * it) / total) }
        sent += file.length()
        bare.copy(url = url)
    }
    return Whole.encodeToJsonElement(p.copy(assets = out))
}

/** Picks the project to hand over with the order, sends its footage and attaches it */
@Composable
internal fun HandoffSheet(desk: OrderDesk, orderId: String) {
    val open = desk.sheet == OrderSheet.Handoff
    val nav = LocalNav.current
    val work = retain("handoff") { LongWork(it) }
    val clips = retain("projects in library") { PagedList(it, CreatorVideo::id) { ask -> page<CreatorVideo>(ask, "/v1/hub/videos", "project" to 1) } }
    var pick by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(open) { if (open) clips.reload() }
    val here = if (open) Editor.projects.take(8) else emptyList()
    val library = clips.items

    fun send(choice: String) = work.run("กำลังส่งฟุตเทจ") { step ->
        val lost = ApiException(404, "ไม่พบโปรเจกต์ที่เลือก ลองเลือกใหม่")
        val project = if (choice.startsWith("here:")) Editor.project(choice.removePrefix("here:")) ?: throw lost
        else Api.get<OneVideo>("/v1/hub/videos/${choice.removePrefix("library:")}").video.projectJson?.let { projectOf(it) } ?: throw lost
        desk.act("handoff_project", "editableProject" to packProject(project, orderId, step))
        Toasts.show("แนบโปรเจกต์แล้ว")
        pick = null
    }

    val empty = here.isEmpty() && library.isEmpty()
    BottomSheet(
        open, { if (!work.busy) desk.close() }, "แนบโปรเจกต์ให้แบรนด์", "เลือกโปรเจกต์ที่ใช้ทำคลิปของงานนี้ เฉพาะไฟล์ที่อยู่บนไทม์ไลน์จะถูกส่งไป",
        bottom = if (empty) null else ({
            if (work.busy) WorkProgress(work) else {
                work.error?.let { Notice(it.message, tone = NoticeTone.Bad) }
                PillButton("แนบโปรเจกต์นี้", { pick?.let(::send) }, Modifier.fillMaxWidth(), size = ButtonSize.Large, enabled = pick != null)
            }
        }),
    ) {
        if (empty && clips.loading) SkeletonRows(2)
        else if (empty) EmptyState("ยังไม่มีโปรเจกต์ให้แนบ", text = "โปรเจกต์มาจากคลิปที่ตัดใน Edity แล้วบันทึกเข้าคลังวิดีโอ", icon = DuoIcon.Folder, action = "ตัดคลิปสำหรับงานนี้", onAction = { desk.close(); nav.open(MakeRoute.Studio(orderId = orderId)) })
        Column(Modifier.padding(bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            here.forEach { p -> OptionCard(p.name.ifEmpty { "โปรเจกต์ใน Editor" }, pick == "here:${p.id}", { pick = "here:${p.id}" }, text = "อยู่ใน Editor ของเครื่องนี้ แก้ล่าสุด ${thDate(Instant.ofEpochMilli(p.changed).toString())}", enabled = !work.busy) }
            library.forEach { v -> OptionCard(v.title, pick == "library:${v.id}", { pick = "library:${v.id}" }, text = "คลังวิดีโอ บันทึกเมื่อ ${thDate(v.createdAt)}", enabled = !work.busy) }
            MoreRows(clips)
        }
    }
}

@Serializable
internal class OneVideo(val video: CreatorVideo = CreatorVideo())

internal fun projectOf(raw: Map<String, JsonElement>): Project? = runCatching { AppJson.decodeFromJsonElement<Project>(JsonObject(raw)) }.getOrNull()?.takeIf { it.id.isNotEmpty() && it.clips.isNotEmpty() }

/** Opens a project the creator handed over: its footage first, then the editor */
@Composable
internal fun OpenProject(raw: Map<String, JsonElement>, modifier: Modifier = Modifier) {
    val nav = LocalNav.current
    val work = retain("open project") { LongWork(it) }
    var asking by rememberSaveable { mutableStateOf(false) }
    val project = remember(raw) { projectOf(raw) }
    fun open() = work.run("กำลังโหลดฟุตเทจ") { step ->
        val p = project ?: throw ApiException(400, "เปิดโปรเจกต์นี้ไม่ได้ ลองอัปเดตแอปแล้วเปิดใหม่")
        nav.openEditor(Editor.adopt(p, onProgress = step).id)
    }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // opened before: what was changed since stays, unless the person wants the creator's version again
        if (work.busy) WorkProgress(work) else PillButton("เปิดโปรเจกต์ใน Edity", { if (Editor.projects.any { it.id == project?.id }) asking = true else open() })
        work.error?.let { Notice(it.message, tone = NoticeTone.Bad) }
    }
    AskDialog(
        asking, { asking = false }, "โปรเจกต์นี้อยู่ในเครื่องแล้ว", "เปิดอันที่อยู่ในเครื่อง", { asking = false; project?.let { nav.openEditor(it.id) } },
        text = "ถ้าเอามาแทน สิ่งที่คุณแก้ไว้ในเครื่องนี้จะหายไป", cancel = "ยังก่อน",
    ) { PillButton("เอาฉบับที่ครีเอเตอร์ส่งมาแทน", { asking = false; open() }, Modifier.fillMaxWidth(), kind = ButtonKind.Danger, size = ButtonSize.Large) }
}
