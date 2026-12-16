package com.edity.app.hub.video

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.dateTime
import com.edity.app.core.format.thDate
import com.edity.app.core.generated.ReviewAccessModes
import com.edity.app.core.generated.ReviewLink
import com.edity.app.core.media.shareText
import com.edity.app.core.net.Api
import com.edity.app.core.net.json
import com.edity.app.core.state.Changes
import com.edity.app.core.state.action
import com.edity.app.design.AskDialog
import com.edity.app.design.BottomSheet
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityTextField
import com.edity.app.design.Glyph
import com.edity.app.design.Menu
import com.edity.app.design.MenuItem
import com.edity.app.design.Notice
import com.edity.app.design.NoticeTone
import com.edity.app.design.PillButton
import com.edity.app.design.RoundIconButton
import com.edity.app.design.Tag
import com.edity.app.design.TagTone
import com.edity.app.design.Text
import com.edity.app.design.Toasts
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.design.pressRow
import com.edity.app.employer.campaign.ended
import com.edity.app.hub.deals.message
import com.edity.app.hub.kit.fields
import com.edity.app.hub.planner.open
import com.edity.app.nav.HubRoute
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MarketRoute
import com.edity.app.shared.CallError
import com.edity.app.shared.ClipPicker
import com.edity.app.shared.Facts
import com.edity.app.shared.copyText
import com.edity.app.shared.jsonSaver
import com.edity.app.shared.siteLink
import java.time.ZonedDateTime
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

private val ReviewLink.ended get() = dateTime(expiresAt)?.isBefore(ZonedDateTime.now()) == true

/** what the client did last, in words */
private val ReviewLink.state: Pair<String, TagTone>
    get() = when {
        released -> "ปล่อยไฟล์จริงแล้ว" to TagTone.Good
        approvedAt != null -> "${approvedBy?.ifEmpty { null } ?: "ลูกค้า"} อนุมัติแล้ว" to TagTone.Good
        ended -> "หมดอายุแล้ว" to TagTone.Plain
        changesRequestedAt != null -> "ลูกค้าขอแก้" to TagTone.Warn
        else -> (if ((openCount ?: 0.0) > 0) "เปิดดูแล้ว รอความเห็น" else "ยังไม่มีคนเปิด") to TagTone.Plain
    }

val ReviewLink.roomAddress get() = siteLink("/review/$token")

private enum class Asking { Delete, Release, Edit, Round }

/** One link: its state, and behind the menu all that can be done with it. A press opens the review room */
@Composable
internal fun ReviewLinkRow(link: ReviewLink) {
    val nav = LocalNav.current
    val context = LocalContext.current
    var menu by remember { mutableStateOf(false) }
    var asking by rememberSaveable { mutableStateOf<Asking?>(null) }
    val act = action("link ${link.id}")
    val close = { act.error = null; asking = null }

    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).pressRow { nav.open(MarketRoute.ReviewRoom(link.token)) }.padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(link.title, style = Type.Base.medium, maxLines = 2)
            val (text, tone) = link.state
            Tag(text, tone = tone)
            Facts("รอบที่ ${link.round.toInt()}", if (link.orderId != null) "ผูกกับออเดอร์" else LinkAccess.firstOrNull { it.first == link.accessMode }?.second, link.expiresAt?.let { "ถึง ${thDate(it)}" }, link.openCount?.takeIf { it > 0 }?.let { "เปิดดู ${it.toInt()} ครั้ง" })
            link.commentCount?.takeIf { it > 0 }?.let { Text("${it.toInt()} จุดที่ยังไม่แก้", style = Type.Sm.medium) }
        }
        RoundIconButton("คัดลอกลิงก์ ${link.title}", { context.copyText(link.roomAddress) }, Modifier.padding(start = 8.dp), glyph = Glyph.Copy)
        Box {
            RoundIconButton("ตัวเลือกของ ${link.title}", { menu = true }, Modifier.padding(start = 6.dp), glyph = Glyph.MoreVertical)
            Menu(menu, { menu = false }, buildList {
                add(MenuItem("ส่งต่อลิงก์", glyph = Glyph.Share) { context.shareText(link.roomAddress, link.title) })
                if (link.orderId != null) add(MenuItem("ดูรายละเอียดงาน", DuoIcon.Briefcase) { nav.open(MarketRoute.OrderRoom(link.orderId)) }) else {
                    if (!link.released) add(MenuItem("ส่งคลิปรอบใหม่", glyph = Glyph.Refresh) { asking = Asking.Round })
                    add(MenuItem("แก้ชื่อและคนที่เปิดได้", glyph = Glyph.Edit) { asking = Asking.Edit })
                    if (link.released) add(MenuItem("หยุดปล่อยไฟล์จริง", glyph = Glyph.Close) { act.run { release(link, false); Toasts.show("หยุดปล่อยไฟล์จริงแล้ว") } })
                    else add(MenuItem("ปล่อยไฟล์จริง", glyph = Glyph.Download) { asking = Asking.Release })
                }
                add(MenuItem("ลบลิงก์", glyph = Glyph.Trash, danger = true) { asking = Asking.Delete })
            })
        }
    }
    if (asking == null) act.error?.let { Notice(it.message, Modifier.padding(bottom = 10.dp), NoticeTone.Bad) }

    AskDialog(
        asking == Asking.Delete, close, "ลบลิงก์ตรวจงานนี้", "ลบลิงก์", { act.run { Api.delete<JsonElement>("/v1/reviews/${link.id}"); close(); Changes.tell("reviews") } },
        text = "ลูกค้าจะเปิด “${link.title}” ไม่ได้อีก และคอมเมนต์ในลิงก์นี้หายไปด้วย คลิปในคลังยังอยู่", kind = ButtonKind.Delete, cancel = "ไม่ลบ", busy = act.busy,
    ) { act.error?.let { Notice(it.message, tone = NoticeTone.Bad) } }
    AskDialog(
        asking == Asking.Release, close, "ปล่อยไฟล์จริงให้ลูกค้า", "ปล่อยไฟล์", { act.run { release(link, true); close() } },
        text = "ทุกคนที่เปิดลิงก์นี้ได้จะดาวน์โหลดคลิปแบบไม่มีลายน้ำได้ทันที ควรทำหลังได้รับเงินครบแล้ว", cancel = "ยังก่อน", busy = act.busy,
    ) { act.error?.let { Notice(it.message, tone = NoticeTone.Bad) } }
    ReviewLinkEdit(asking == Asking.Edit, link, close)
    ClipPicker(asking == Asking.Round, close, "เลือกคลิปรอบใหม่") { nav.open(HubRoute.ReviewLinkNew(it.id, link.id)) }
}

private suspend fun release(link: ReviewLink, on: Boolean) {
    Api.post<JsonElement>("/v1/reviews/${link.id}/release", json("released" to on))
    Changes.tell("reviews")
}

/** name, access and end date of a link that is already out */
@Composable
private fun ReviewLinkEdit(open: Boolean, link: ReviewLink, onClose: () -> Unit) {
    val keeps = link.accessMode == ReviewAccessModes.PASSWORD
    var title by rememberSaveable(link.title) { mutableStateOf(link.title) }
    var gate by rememberSaveable(link.accessMode, link.expiresAt, stateSaver = jsonSaver()) { mutableStateOf(LinkGate(link.accessMode, emails = link.allowedEmails.joinToString(" "), days = null)) }
    val save = action("edit link ${link.id}")
    BottomSheet(
        open, { if (!save.busy) onClose() }, "แก้ลิงก์ตรวจงาน",
        bottom = {
            CallError(save.error)
            PillButton(if (save.busy) "กำลังบันทึก" else "บันทึก", {
                gate = gate.copy(asked = true)
                if (gate.ok(keeps)) save.run {
                    Api.patch<JsonElement>("/v1/reviews/${link.id}", JsonObject(gate.fields + json("title" to title.trim())))
                    Changes.tell("reviews")
                    Toasts.show("บันทึกแล้ว")
                    onClose()
                }
            }, Modifier.fillMaxWidth(), size = ButtonSize.Large, enabled = title.isNotBlank(), busy = save.busy)
        },
    ) {
        EdityTextField(title, { title = it }, Modifier.padding(bottom = 18.dp), label = "ชื่อที่ลูกค้าเห็น", maxLength = 120)
        LinkGateFields(gate, { gate = it }, until = link.expiresAt.orEmpty(), keeps = keeps)
    }
}
