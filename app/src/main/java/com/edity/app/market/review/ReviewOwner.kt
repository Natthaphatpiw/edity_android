package com.edity.app.market.review

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.error
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.clock
import com.edity.app.core.generated.Labels
import com.edity.app.core.generated.ReviewComment
import com.edity.app.core.generated.ReviewLink
import com.edity.app.core.generated.ReviewRoomData
import com.edity.app.core.net.Api
import com.edity.app.core.net.ApiException
import com.edity.app.core.state.retain
import com.edity.app.core.upload.text
import com.edity.app.design.AskDialog
import com.edity.app.design.ButtonKind
import com.edity.app.design.CardHead
import com.edity.app.design.EdityCard
import com.edity.app.design.Notice
import com.edity.app.design.NoticeTone
import com.edity.app.design.PillButton
import com.edity.app.design.VideoState
import com.edity.app.editor.Editor
import com.edity.app.editor.openEditor
import com.edity.app.market.LongWork
import com.edity.app.market.WorkProgress
import com.edity.app.market.order.OneVideo
import com.edity.app.market.order.projectOf
import com.edity.app.nav.HubRoute
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MarketRoute
import com.edity.app.nav.Nav

/** The creator's side: what the client did with the link, and what to do about it */
@Composable
internal fun ReviewOwnerCard(desk: ReviewDesk, room: ReviewRoomData, review: ReviewLink, video: VideoState) {
    val nav = LocalNav.current
    val fix = retain("fix clip") { LongWork(it) }
    var asking by rememberSaveable { mutableStateOf(false) }
    val todo = desk.todo
    val approved = review.approvedAt != null
    val who = review.approvedBy?.ifEmpty { null } ?: "ลูกค้า"
    val state = when {
        review.released -> "ลูกค้าดาวน์โหลดไฟล์จริงได้แล้ว"
        approved -> "$who อนุมัติแล้ว"
        review.changesRequestedAt != null -> "ลูกค้าขอแก้" + if (todo.isEmpty()) "" else " ${todo.size} จุด"
        (review.openCount ?: 0.0) > 0 -> "ลูกค้าเปิดดูแล้ว รอความเห็น"
        else -> "ยังไม่มีใครเปิดลิงก์นี้"
    }
    val help = when {
        review.released -> "ไฟล์นี้ไม่มีลายน้ำ"
        approved && room.order == null -> "ได้รับเงินแล้วกดปล่อยไฟล์จริง ลูกค้าจะดาวน์โหลดจากลิงก์เดิม"
        review.watermarked -> "ลูกค้าเห็นคลิปที่มีลายน้ำ คุณเห็นคลิปจริง"
        else -> "ลิงก์นี้ไม่มีลายน้ำ ลูกค้าเห็นคลิปจริง"
    }
    EdityCard {
        CardHead(state, sub = help)
        Column(Modifier.padding(top = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (fix.busy) WorkProgress(fix) else FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (todo.isNotEmpty() && !review.released) PillButton("ให้ Edity ช่วยแก้ ${todo.size} จุด", {
                    video.pause()
                    fix.run("กำลังเปิดใน Editor") { step -> openForFixes(nav, review, todo, step) }
                }, kind = if (approved) ButtonKind.Line else ButtonKind.Ink)
                if (room.order == null) {
                    if (review.released) PillButton("หยุดปล่อยไฟล์จริง", { desk.release(false) }, kind = ButtonKind.Line, busy = desk.release.busy)
                    else PillButton("ปล่อยไฟล์จริง", { asking = true }, kind = if (approved) ButtonKind.Ink else ButtonKind.Line)
                }
                val clip = review.videoId
                if (!review.released && !clip.isNullOrEmpty()) PillButton("ส่งเวอร์ชันใหม่", { nav.open(if (room.order != null) MarketRoute.OrderRoom(room.order.id) else HubRoute.VideoDetail(clip)) }, kind = ButtonKind.Line)
                if (room.order != null) PillButton("เปิดหน้างาน", { nav.open(MarketRoute.OrderRoom(room.order.id)) }, kind = ButtonKind.Line)
            }
            (fix.error ?: desk.release.error.takeIf { !asking })?.let { Notice(it.message, tone = NoticeTone.Bad) }
        }
    }
    AskDialog(
        asking, { asking = false }, "ปล่อยไฟล์จริงให้ลูกค้า", "ปล่อยไฟล์", { desk.release(true) { asking = false } },
        text = "ทุกคนที่เปิดลิงก์นี้ได้จะดาวน์โหลดคลิปแบบไม่มีลายน้ำได้ทันที ควรทำหลังได้รับเงินครบแล้ว", cancel = "ยังก่อน", busy = desk.release.busy,
        content = desk.release.error?.let { e -> { Notice(e.message, tone = NoticeTone.Bad) } },
    )
}

/** opens the clip in the editor with what the client pinned as the first request to Edity */
private suspend fun openForFixes(nav: Nav, review: ReviewLink, todo: List<ReviewComment>, step: (Float) -> Unit) {
    val id = review.videoId?.ifEmpty { null } ?: throw ApiException(404, "ไม่พบคลิปของลิงก์นี้ในคลังวิดีโอ")
    val clip = Api.get<OneVideo>("/v1/hub/videos/$id").video
    // its own project, when every file it uses is on this phone or has an address
    val project = clip.projectJson?.let(::projectOf)?.takeIf { p -> p.assets.all { it.url.isNotEmpty() || Editor.file(it.id) != null } }
    val lines = todo.joinToString("\n") { c -> "- วินาทีที่ ${clock(c.timeSec)}${Labels.reviewTags[c.tag]?.let { " ($it)" }.orEmpty()}: ${c.text}" }
    val words = "แก้ตามที่ลูกค้าคอมเมนต์ ${todo.size} จุด\n$lines" + if (project == null) "\n(คลิปนี้เป็นไฟล์ที่เรนเดอร์แล้ว ข้อความเดิมอยู่ในภาพ)" else ""
    val ready = when {
        project == null -> Editor.fromVideo(clip.url, clip.title, step).id
        // what was changed on this phone since stays
        Editor.projects.any { it.id == project.id } -> project.id
        else -> Editor.adopt(project, onProgress = step).id
    }
    nav.openEditor(ready, words)
}
