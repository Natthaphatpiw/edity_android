package com.edity.app.hub

import android.net.Uri
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import com.edity.app.core.Core
import com.edity.app.core.format.fileSize
import com.edity.app.core.generated.CreatorVideo
import com.edity.app.core.generated.PlanIds
import com.edity.app.core.generated.PlanState
import com.edity.app.core.generated.ReviewLink
import com.edity.app.core.media.Picked
import com.edity.app.core.media.pickFiles
import com.edity.app.core.media.pickMedia
import com.edity.app.core.media.videoInfo
import com.edity.app.core.net.Api
import com.edity.app.core.net.ApiException
import com.edity.app.core.state.Changes
import com.edity.app.core.state.Resource
import com.edity.app.core.state.action
import com.edity.app.core.state.page
import com.edity.app.core.state.pages
import com.edity.app.core.state.resource
import com.edity.app.core.state.retain
import com.edity.app.design.AskDialog
import com.edity.app.design.BottomSheet
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.CardHead
import com.edity.app.design.Corner
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityCard
import com.edity.app.design.EmptyState
import com.edity.app.design.Glyph
import com.edity.app.design.Hairline
import com.edity.app.design.HoldButton
import com.edity.app.design.HoldPlace
import com.edity.app.design.LinkButton
import com.edity.app.design.ListRow
import com.edity.app.design.MoreRows
import com.edity.app.design.Notice
import com.edity.app.design.NoticeTone
import com.edity.app.design.NumberText
import com.edity.app.design.Page
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.ProgressBar
import com.edity.app.design.Segmented
import com.edity.app.design.Skeleton
import com.edity.app.design.SkeletonRows
import com.edity.app.design.SwipeAction
import com.edity.app.design.SwipeRow
import com.edity.app.design.Text
import com.edity.app.design.Toasts
import com.edity.app.design.Type
import com.edity.app.design.WIDE
import com.edity.app.design.coversAcross
import com.edity.app.design.kept
import com.edity.app.design.loaded
import com.edity.app.design.moreRows
import com.edity.app.design.tabular
import com.edity.app.design.whole
import com.edity.app.design.windowWidthDp
import com.edity.app.employer.campaign.name
import com.edity.app.hub.deals.message
import com.edity.app.hub.planner.open
import com.edity.app.hub.video.ReviewLinkRow
import com.edity.app.market.LongWork
import com.edity.app.market.WorkProgress
import com.edity.app.nav.HubRoute
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MakeRoute
import com.edity.app.nav.MarketRoute
import com.edity.app.shared.CallError
import com.edity.app.shared.ClipLibrary
import com.edity.app.shared.ClipTile
import com.edity.app.shared.KeepScreenOn
import com.edity.app.shared.TilesSkeleton
import com.edity.app.shared.tiles
import com.edity.app.shared.tilesAcross
import java.io.File
import kotlin.math.abs
import kotlin.math.ln
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonElement

/** every clip kept in Edity, and the links clients check drafts with */
@Composable
fun VideosScreen(links: Boolean = false, orderId: String? = null) {
    val nav = LocalNav.current
    var showLinks by rememberSaveable { mutableStateOf(links) }
    val clips = pages("clips", key = CreatorVideo::id, on = "videos") { page<CreatorVideo>(it, "/v1/hub/videos") }
    val reviews = pages("links", key = ReviewLink::id, on = "reviews") { page<ReviewLink>(it, "/v1/reviews/mine") }
    val plan = resource("plan", on = "videos") { Api.get<PlanState>("/v1/hub/plan") }
    val work = retain("upload") { LongWork(it) }
    KeepScreenOn(work.busy)
    var from by rememberSaveable { mutableStateOf(false) }
    var more by rememberSaveable { mutableStateOf<String?>(null) }
    var deleting by rememberSaveable { mutableStateOf<String?>(null) }
    val across = coversAcross(narrow = tilesAcross(), gap = 14.dp)
    val wide = windowWidthDp >= WIDE
    val place = rememberLazyListState()
    HoldPlace(place, across, if (showLinks) emptyList() else clips.items.map { it.id })
    val gone = action("delete held clip")
    /** the finger held it: no more questions, and the tile goes when the file has gone */
    fun delete(v: CreatorVideo) = gone.run { try { deleteClip(v) } catch (e: ApiException) { Toasts.show("ลบ “${v.title}” ไม่สำเร็จ (${e.message})") } }
    val sendLabel = if (orderId == null) "ส่งลิงก์ให้ลูกค้าตรวจ" else "ส่งร่างให้ผู้จ้างตรวจ"
    fun sendLink(v: CreatorVideo) = nav.open(HubRoute.ReviewLinkNew(v.id, orderId = orderId))

    fun send(files: List<Picked>) = files.firstOrNull()?.let { f -> work.run("กำลังอัปโหลด ${f.name}") { step -> upload(f, plan.data, step); showLinks = false } }
    val photos = pickMedia(ActivityResultContracts.PickVisualMedia.VideoOnly) { send(it) }
    val files = pickFiles("video/mp4", "video/quicktime", "video/webm") { send(it) }

    Page(
        "คลังวิดีโอ", state = place, wide = true,
        onRefresh = { coroutineScope { launch { reviews.refresh() }; launch { plan.refresh() }; clips.refresh() } },
        bottom = {
            if (work.busy) { WorkProgress(work); Text("เปิดแอปค้างไว้จนเสร็จ", style = Type.Sm, color = Palette.Ink2) } else {
                CallError(work.error)
                PillButton("อัปโหลดคลิป", { from = true }, Modifier.fillMaxWidth(), size = ButtonSize.Large)
            }
        },
    ) {
        if (orderId != null) item("order") {
            EdityCard {
                CardHead("กำลังส่งร่างให้งานที่รับไว้", sub = "เลือกคลิปที่จะส่งให้ผู้จ้างตรวจ")
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PillButton("ดูรายละเอียดงาน", { nav.open(MarketRoute.OrderRoom(orderId)) }, Modifier.weight(1f), kind = ButtonKind.Line)
                    PillButton("ยกเลิก", { nav.replace(HubRoute.Videos) }, Modifier.weight(1f), kind = ButtonKind.Line)
                }
            }
        }
        item("storage") { StorageCard(plan) }
        item("side") { Segmented(listOf(false to counted("คลิป", clips.total), true to counted("ลิงก์ตรวจงาน", reviews.total)), showLinks, { showLinks = it }) }
        if (!showLinks) whole.loaded(clips, { TilesSkeleton(across) }) { page ->
            if (page.items.isEmpty()) this@Page.item("none") {
                EdityCard { EmptyState("ยังไม่มีคลิปในคลัง", text = "ตัดคลิปเสร็จแล้วกด “เก็บเข้าคลังวิดีโอ” หรืออัปโหลดคลิปที่มีอยู่แล้ว", icon = DuoIcon.Video, action = "ตัดคลิปแรก", onAction = { nav.open(MakeRoute.Studio()) }) }
            }
            tiles(page.items, across, { it.id }) { v, m ->
                // a wide page has no room between the tiles to pull one aside: holding it opens the same commands
                SwipeRow(if (wide) emptyList() else listOf(
                    SwipeAction("ลิงก์ตรวจงาน", Glyph.Link, label = sendLabel) { sendLink(v) },
                    SwipeAction("กดค้างเพื่อลบ", Glyph.Trash, label = "ลบคลิปนี้", danger = true, onHeld = { delete(v) }) { deleting = v.id },
                ), m, stacked = true) { offers -> ClipTile(v, offers, onLong = { more = v.id }) { nav.open(HubRoute.VideoDetail(v.id, orderId)) } }
            }
            moreRows(clips)
        } else loaded(reviews, { EdityCard { SkeletonRows(4) } }) { page ->
            item("links") {
                EdityCard(padding = PaddingValues(horizontal = 18.dp, vertical = 6.dp)) {
                    if (page.items.isEmpty()) EmptyState("ยังไม่มีลิงก์ตรวจงาน", text = "เปิดคลิปในคลังแล้วกด “ส่งลิงก์ให้ลูกค้าตรวจ”", icon = DuoIcon.Link)
                    page.items.forEachIndexed { i, l -> key(l.id) { if (i > 0) Hairline(); ReviewLinkRow(l) } }
                    MoreRows(reviews)
                }
            }
        }
    }

    BottomSheet(from, { from = false }, "อัปโหลดคลิปจากไหน") {
        ListRow("แกลเลอรีในเครื่อง", icon = DuoIcon.Image, onClick = { from = false; photos() })
        Hairline()
        ListRow("ไฟล์", sub = "MP4 MOV หรือ WebM", icon = DuoIcon.Folder, onClick = { from = false; files() })
    }
    val v = kept(clips.items.firstOrNull { it.id == more })
    BottomSheet(more != null && v != null, { more = null }, v?.title) {
        if (v == null) return@BottomSheet
        ListRow(sendLabel, icon = DuoIcon.ChatCheck, onClick = { more = null; sendLink(v) })
        Hairline()
        ListRow("โชว์ในโปรไฟล์", icon = DuoIcon.Star, onClick = { more = null; nav.open(HubRoute.Portfolio(v.id)) })
        HoldButton("กดค้างเพื่อลบคลิปนี้", "ลบคลิปนี้", { more = null; deleting = v.id }, Modifier.fillMaxWidth().padding(top = 12.dp)) { more = null; delete(v) }
    }
    DeleteClip(clips.items.firstOrNull { it.id == deleting }, { deleting = null })
}

private fun counted(name: String, n: Int) = if (n > 0) "$name $n" else name

/** says why not before any byte is sent */
private suspend fun upload(f: Picked, plan: PlanState?, step: (Float) -> Unit) {
    if (f.type !in setOf("video/mp4", "video/quicktime", "video/webm") && f.name.substringAfterLast('.').lowercase() !in setOf("mp4", "m4v", "mov", "webm")) throw ApiException(400, "ใช้ได้เฉพาะไฟล์ MP4 MOV หรือ WebM")
    if (plan != null && f.size > 0) {
        val most = plan.plans[plan.plan]?.maxVideoBytes ?: 0.0
        if (most > 0 && f.size > most) throw ApiException(400, "ไฟล์นี้ ${fileSize(f.size.toDouble())} แพ็กเกจของคุณเก็บได้ไฟล์ละไม่เกิน ${fileSize(most)}")
        val left = plan.storage.limitBytes - plan.storage.usedBytes
        if (plan.storage.limitBytes > 0 && f.size > left) throw ApiException(400, "พื้นที่เหลือ ${fileSize(left.coerceAtLeast(0.0))} ไม่พอสำหรับไฟล์นี้ ลบคลิปที่ไม่ใช้ก่อน")
    }
    val copy = File(Core.context.cacheDir, "upload-${System.currentTimeMillis()}.${f.name.substringAfterLast('.', "mp4")}")
    try {
        f.copyTo(copy)
        val info = videoInfo(Uri.fromFile(copy))
        ClipLibrary.save(copy, f.name.substringBeforeLast('.'), shape = info?.let { nearestShape(it.width, it.height) }, source = "upload", onProgress = step)
    } finally {
        copy.delete()
    }
    Toasts.show("เก็บเข้าคลังแล้ว")
}

/** the frame shape of the editor closest to a file's own */
private fun nearestShape(w: Int, h: Int): String {
    if (w <= 0 || h <= 0) return "9:16"
    return mapOf("9:16" to 9 / 16.0, "3:4" to 0.75, "1:1" to 1.0, "4:5" to 0.8, "16:9" to 16 / 9.0).minBy { abs(ln(it.value) - ln(w.toDouble() / h)) }.key
}

/** what is used of the plan's space, and more of it when it runs out */
@Composable
private fun StorageCard(plan: Resource<PlanState>) {
    val nav = LocalNav.current
    val p = plan.data ?: return if (plan.error == null) Skeleton(Modifier.fillMaxWidth().height(96.dp), Corner.card) else Unit
    val s = p.storage
    val used = if (s.limitBytes > 0) (s.usedBytes / s.limitBytes).coerceIn(0.0, 1.0) else 0.0
    val most = s.maxVideos?.takeIf { it > 0 }
    EdityCard {
        Row(verticalAlignment = Alignment.Bottom) {
            NumberText(if (s.usedBytes > 0) fileSize(s.usedBytes) else "0 MB", Modifier.weight(1f).alignByBaseline(), style = Type.Xl2)
            Text("จาก ${fileSize(s.limitBytes)}", Modifier.alignByBaseline(), style = Type.Sm.tabular, color = Palette.Ink2)
        }
        ProgressBar(used.toFloat(), Modifier.padding(vertical = 8.dp), label = "พื้นที่ที่ใช้ไป")
        if (most != null) Text("เก็บแล้ว ${s.videos.toInt()} จาก ${most.toInt()} คลิป", style = Type.Sm.tabular, color = Palette.Ink2)
        if (p.plan != PlanIds.PRO && (used > 0.7 || most != null && s.videos >= most - 1)) LinkButton("เพิ่มพื้นที่", { nav.open(HubRoute.HubPlan) }, Modifier.offset(x = (-8).dp))
    }
}

/** the file goes for good */
internal suspend fun deleteClip(v: CreatorVideo) {
    Api.delete<JsonElement>("/v1/hub/videos/${v.id}")
    Changes.tell("videos")
}

/** asks before a clip goes for good, for everybody who cannot hold a button; [then] runs once it is gone */
@Composable
internal fun DeleteClip(v: CreatorVideo?, onClose: () -> Unit, then: () -> Unit = {}) {
    val act = action("delete clip")
    val clip = kept(v) ?: return
    val close = { act.error = null; onClose() }
    AskDialog(
        v != null, close, "ลบคลิปนี้", "ลบคลิป", { act.run { deleteClip(clip); close(); then() } },
        text = "“${clip.title}” ลบไฟล์นี้ถาวร กู้คืนไม่ได้", kind = ButtonKind.Delete, cancel = "ไม่ลบ", busy = act.busy,
    ) { act.error?.let { Notice(it.message, tone = NoticeTone.Bad) } }
}
