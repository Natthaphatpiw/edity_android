package com.edity.app.hub

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.clock
import com.edity.app.core.format.fileSize
import com.edity.app.core.format.thDate
import com.edity.app.core.generated.CreatorVideo
import com.edity.app.core.generated.HubProfile
import com.edity.app.core.generated.Project
import com.edity.app.core.generated.ReviewLink
import com.edity.app.core.net.Api
import com.edity.app.core.net.ApiException
import com.edity.app.core.net.AppJson
import com.edity.app.core.net.json
import com.edity.app.core.state.Changes
import com.edity.app.core.state.action
import com.edity.app.core.state.page
import com.edity.app.core.state.pages
import com.edity.app.core.state.resource
import com.edity.app.core.state.retain
import com.edity.app.design.BottomSheet
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.CardHead
import com.edity.app.design.Corner
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityCard
import com.edity.app.design.EdityTextField
import com.edity.app.design.Glyph
import com.edity.app.design.Hairline
import com.edity.app.design.ListRow
import com.edity.app.design.Menu
import com.edity.app.design.MenuItem
import com.edity.app.design.MoreRows
import com.edity.app.design.Page
import com.edity.app.design.PillButton
import com.edity.app.design.RoundIconButton
import com.edity.app.design.Skeleton
import com.edity.app.design.SkeletonRows
import com.edity.app.design.Toasts
import com.edity.app.design.Video
import com.edity.app.design.VideoBar
import com.edity.app.design.loaded
import com.edity.app.design.rememberVideo
import com.edity.app.editor.Editor
import com.edity.app.editor.openEditor
import com.edity.app.hub.deals.message
import com.edity.app.hub.kit.clips
import com.edity.app.hub.planner.open
import com.edity.app.hub.video.ReviewLinkRow
import com.edity.app.market.LongWork
import com.edity.app.market.WorkProgress
import com.edity.app.nav.HubRoute
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MakeRoute
import com.edity.app.shared.CallError
import com.edity.app.shared.ClipCover
import com.edity.app.shared.Facts
import com.edity.app.shared.KeepScreenOn
import com.edity.app.shared.clipFile
import com.edity.app.shared.keepInGallery
import com.edity.app.shared.share
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlin.math.roundToInt

@Serializable
private data class OneClip(val video: CreatorVideo)

/** one clip of the library: watch it, then choose the one thing to do with it next */
@Composable
fun VideoDetailScreen(route: HubRoute.VideoDetail) {
    val nav = LocalNav.current
    val context = LocalContext.current
    val clip = resource("clip", route.id, on = "videos") { Api.get<OneClip>("/v1/hub/videos/${route.id}").video }
    val reviews = pages("links", route.id, key = ReviewLink::id, on = "reviews") { page<ReviewLink>(it, "/v1/reviews/mine", "video" to route.id) }
    val profile = resource("profile", on = "profile") { Api.get<HubProfile>("/v1/hub/profile") }
    val work = retain("clip work") { LongWork(it) }
    KeepScreenOn(work.busy)
    var menu by remember { mutableStateOf(false) }
    var renaming by rememberSaveable { mutableStateOf(false) }
    var deleting by rememberSaveable { mutableStateOf(false) }
    val v = clip.data
    val gone = action("delete held clip")
    val left = { nav.back(); Toasts.show("ลบคลิปแล้ว") }
    // the clip this one was made from, and everything made from the same
    val root = v?.let { it.parentVideoId ?: it.id }
    val family = if (root == null) null else pages("family", root, key = CreatorVideo::id, on = "videos") { page<CreatorVideo>(it, "/v1/hub/videos", "family" to root) }

    Page(
        v?.title ?: "คลิป",
        onRefresh = { coroutineScope { launch { family?.refresh() }; launch { reviews.refresh() }; clip.refresh() } },
        actions = v?.let { c ->
            {
                Box {
                    RoundIconButton("ตัวเลือกของคลิป", { menu = true }, glyph = Glyph.MoreVertical, enabled = !gone.busy)
                    Menu(menu, { menu = false }, listOf(
                        MenuItem("แชร์ไฟล์คลิป", glyph = Glyph.Share) { work.run("กำลังโหลดคลิป") { step -> context.share(clipFile(c, step), "video/mp4", c.title) } },
                        MenuItem("เปลี่ยนชื่อ", glyph = Glyph.Edit) { renaming = true },
                        MenuItem("กดค้างเพื่อลบคลิปนี้", glyph = Glyph.Trash, danger = true, label = "ลบคลิปนี้", onHeld = { gone.run { try { deleteClip(c); left() } catch (e: ApiException) { Toasts.show("ลบไม่สำเร็จ (${e.message})") } } }) { deleting = true },
                    ))
                }
            }
        },
        bottom = v?.let { c ->
            {
                if (work.busy) WorkProgress(work) else {
                    CallError(work.error)
                    PillButton(if (route.orderId == null) "ส่งลิงก์ให้ลูกค้าตรวจ" else "ส่งร่างให้ผู้จ้างตรวจ", { nav.open(HubRoute.ReviewLinkNew(c.id, orderId = route.orderId)) }, Modifier.fillMaxWidth(), size = ButtonSize.Large)
                }
            }
        },
    ) {
        loaded(clip, { Column(verticalArrangement = Arrangement.spacedBy(14.dp)) { Skeleton(Modifier.fillMaxWidth().height(400.dp), Corner.card); EdityCard { SkeletonRows(3) } } }) { c ->
            item("player") { ClipPlayer(c) }
            item("use") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PillButton("แก้ใน Editor", { work.run("กำลังเปิดคลิป") { step -> nav.openEditor(editable(c, step)) } }, Modifier.weight(1f), kind = ButtonKind.Line, enabled = !work.busy)
                    PillButton("บันทึกลงเครื่อง", { work.run("กำลังโหลดคลิป") { step -> context.keepInGallery(clipFile(c, step), "video/mp4") } }, Modifier.weight(1f), kind = ButtonKind.Line, enabled = !work.busy)
                }
            }
            item("more") { ClipUses(c, shown = profile.data?.creator?.portfolio.orEmpty().any { it.videoUrl == c.url }) }
            if (reviews.items.isNotEmpty()) item("links") {
                EdityCard {
                    CardHead("ลิงก์ตรวจงาน")
                    reviews.items.forEachIndexed { i, l -> key(l.id) { if (i > 0) Hairline(); ReviewLinkRow(l) } }
                    MoreRows(reviews)
                }
            }
            val kin = family?.items.orEmpty().filter { it.id != c.id }.sortedBy { it.id != c.parentVideoId }
            if (kin.isNotEmpty()) item("family") {
                EdityCard {
                    CardHead("คลิปที่มาจากต้นฉบับเดียวกัน")
                    kin.forEachIndexed { i, k ->
                        if (i > 0) Hairline()
                        ListRow(
                            if (k.id == c.parentVideoId) "ต้นฉบับ: ${k.title}" else k.variantLabel?.ifEmpty { null } ?: k.title, sub = clock(k.duration),
                            media = { ClipCover(k, Modifier.size(40.dp, 64.dp), Corner.tag) }, onClick = { nav.open(HubRoute.VideoDetail(k.id, route.orderId)) },
                        )
                    }
                    if (family != null) MoreRows(family)
                }
            }
        }
    }
    if (v != null) RenameClip(renaming, v) { renaming = false }
    DeleteClip(v.takeIf { deleting }, { deleting = false }, left)
}

@Composable
private fun ClipPlayer(v: CreatorVideo) {
    val video = rememberVideo(v.url)
    // a clip without a still shows its own first picture
    LaunchedEffect(video) { if (v.thumb.isNullOrEmpty()) video.seek(0.0) }
    val shape = if (v.width > 0 && v.height > 0) (v.width / v.height).toFloat().coerceIn(9f / 16f, 16f / 9f) else 9f / 16f
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Video(video, (if (shape < 1) Modifier.height(440.dp) else Modifier.fillMaxWidth()).aspectRatio(shape, matchHeightConstraintsFirst = shape < 1), poster = v.thumb, shape = Corner.inner)
        VideoBar(video)
        Facts(v.variantLabel, "${v.duration.roundToInt()} วินาที", if (v.bytes > 0) fileSize(v.bytes) else null, thDate(v.createdAt))
    }
}

/** the versions made from a clip, and the profile it can be shown in */
@Composable
private fun ClipUses(v: CreatorVideo, shown: Boolean) {
    val nav = LocalNav.current
    EdityCard(padding = PaddingValues(horizontal = 18.dp, vertical = 6.dp)) {
        ListRow("ทำ 3 แบบเปิดไว้ยิงแอด", sub = "เปลี่ยนช่วงเปิด เนื้อคลิปเดิม ได้ 3 คลิปเต็ม", icon = DuoIcon.Layers, value = "8 เครดิต", onClick = { nav.open(MakeRoute.Openings(v.id)) })
        Hairline()
        if (v.aspectRatio != "3:4") {
            ListRow("ทำเวอร์ชัน Lemon8", sub = "คลิป 3:4 รูปปก และแคปชัน", icon = DuoIcon.Resize, value = "5 เครดิต", onClick = { nav.open(MakeRoute.Lemon8(v.id)) })
            Hairline()
        }
        ListRow(if (shown) "โชว์ในโปรไฟล์อยู่" else "โชว์ในโปรไฟล์", sub = "นายจ้างกดเล่นได้ในหน้าโปรไฟล์", icon = DuoIcon.Star, onClick = { nav.open(HubRoute.Portfolio(if (shown) null else v.id)) })
    }
}

/** The project to open: the one on this phone while it still is the clip's own, the clip's own beside it when every file of that can be had, else the finished clip as one piece */
private suspend fun editable(v: CreatorVideo, step: (Float) -> Unit): String {
    val p = v.projectJson?.let { runCatching { AppJson.decodeFromJsonElement<Project>(JsonObject(it)) }.getOrNull() }
    if (p != null && p.clips.isNotEmpty()) {
        if (Editor.stored(p) == Editor.Stored.Same || p.assets.all { it.url.isNotEmpty() || Editor.file(it.id) != null }) return Editor.openKept(p, step)
    }
    if (v.hasProject == true) {
        if (p == null || p.clips.isEmpty()) throw com.edity.app.core.net.ApiException(409, "เปิดไทม์ไลน์ไม่ได้ เก็บร่างต้นฉบับไว้แล้วลองอีกครั้ง")
        Toasts.show("เครื่องนี้ไม่มีสื่อต้นฉบับ เปิดวิดีโอเป็นคลิปเดียว")
    }
    return Editor.fromVideo(v.url, v.title, onProgress = step).id
}

@Composable
private fun RenameClip(open: Boolean, v: CreatorVideo, onClose: () -> Unit) {
    var title by rememberSaveable(v.title, open) { mutableStateOf(v.title) }
    val save = action("rename")
    fun go() = save.run {
        Api.patch<JsonElement>("/v1/hub/videos/${v.id}", json("title" to title.trim()))
        onClose()
        Changes.tell("videos")
    }
    BottomSheet(open, onClose, "เปลี่ยนชื่อคลิป", bottom = { PillButton(if (save.busy) "กำลังบันทึกชื่อ" else "บันทึก", ::go, Modifier.fillMaxWidth(), size = ButtonSize.Large, enabled = title.isNotBlank(), busy = save.busy) }) {
        EdityTextField(title, { title = it }, label = "ชื่อคลิป", error = save.error?.message, maxLength = 100, onIme = ::go)
    }
}
