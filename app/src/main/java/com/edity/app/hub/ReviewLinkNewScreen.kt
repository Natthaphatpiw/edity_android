package com.edity.app.hub

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.clock
import com.edity.app.core.generated.CreatorVideo
import com.edity.app.core.generated.Order
import com.edity.app.core.generated.OrderStatuss
import com.edity.app.core.generated.ReviewLink
import com.edity.app.core.media.shareText
import com.edity.app.core.net.Api
import com.edity.app.core.net.ApiException
import com.edity.app.core.net.json
import com.edity.app.core.session.Session
import com.edity.app.core.state.Changes
import com.edity.app.core.state.page
import com.edity.app.core.state.pages
import com.edity.app.core.state.resource
import com.edity.app.core.state.retain
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.Corner
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityCard
import com.edity.app.design.EdityTextField
import com.edity.app.design.EmptyState
import com.edity.app.design.FormPage
import com.edity.app.design.Glyph
import com.edity.app.design.Heading
import com.edity.app.design.Loaded
import com.edity.app.design.Page
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.SkeletonRows
import com.edity.app.design.SkyCard
import com.edity.app.design.Space
import com.edity.app.design.SwitchRow
import com.edity.app.design.Text
import com.edity.app.design.TextArea
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.hub.kit.fields
import com.edity.app.hub.planner.open
import com.edity.app.hub.video.LinkGate
import com.edity.app.hub.video.LinkGateFields
import com.edity.app.hub.video.roomAddress
import com.edity.app.market.LongWork
import com.edity.app.market.WorkProgress
import com.edity.app.market.order.OneVideo
import com.edity.app.market.order.OrderView
import com.edity.app.market.order.ordersPage
import com.edity.app.market.order.reviewCopy
import com.edity.app.nav.HubRoute
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MarketRoute
import com.edity.app.shared.CallError
import com.edity.app.shared.ClipCover
import com.edity.app.shared.Facts
import com.edity.app.shared.KeepScreenOn
import com.edity.app.shared.PickField
import com.edity.app.shared.askBeforeLeaving
import com.edity.app.shared.copyText
import com.edity.app.shared.jsonSaver
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

@Serializable
private data class MadeLink(val review: ReviewLink)

/**
 * The link a client checks a clip with: a new one, the next round of an old one, or the draft of an order.
 * The copy they see gets its watermark here on the phone before anything is sent.
 */
@Composable
fun ReviewLinkNewScreen(route: HubRoute.ReviewLinkNew) {
    val nav = LocalNav.current
    // a clip that is gone is an answer too: the list stays empty
    val clip = resource("clip", route.videoId) {
        try { listOf(Api.get<OneVideo>("/v1/hub/videos/${route.videoId}").video) } catch (e: ApiException) { if (e.status == 404) emptyList() else throw e }
    }
    // the links that can take another round
    val links = pages("links", key = ReviewLink::id, on = "reviews") { page<ReviewLink>(it, "/v1/reviews/mine", "open" to 1) }
    // the job this was opened for, or the jobs of this account at the step where a draft is expected
    val asked = route.orderId?.let { id -> resource("order", id, on = "orders") { Api.get<OrderView>("/v1/market/orders/$id", "messages" to 1) } }
    val jobs = if (asked != null) null else pages("orders", key = Order::id, on = "orders") { ordersPage(it, "side" to "creator", "state" to "drafting") }
    val work = retain("make link") { LongWork(it) }
    KeepScreenOn(work.busy)
    val v = clip.data?.firstOrNull()
    var order by rememberSaveable { mutableStateOf(route.orderId.orEmpty()) }
    var replace by rememberSaveable { mutableStateOf(route.replace.orEmpty()) }
    var title by rememberSaveable { mutableStateOf<String?>(null) }
    var gate by rememberSaveable(stateSaver = jsonSaver()) { mutableStateOf(LinkGate()) }
    var note by rememberSaveable { mutableStateOf("") }
    var protect by rememberSaveable { mutableStateOf(true) }
    var made by rememberSaveable(stateSaver = jsonSaver<ReviewLink?>()) { mutableStateOf(null) }
    val leave = askBeforeLeaving(work.busy, "งานนี้ยังไม่เสร็จ", "หยุดและปิด", "ทำต่อ")

    val selected = if (asked == null) jobs?.items?.firstOrNull { it.id == order }
    else asked.data?.order?.takeIf { it.id == order && it.buyerId != Session.user?.id && it.status in setOf(OrderStatuss.IN_PROGRESS, OrderStatuss.REVISION_REQUESTED) }
    // the link this was opened to renew can be further down the list
    LaunchedEffect(links.data, replace) { if (replace.isNotEmpty() && links.items.none { it.id == replace }) links.more() }
    val canSend = order.isEmpty() || selected != null
    fun make(v: CreatorVideo) {
        if (!canSend || (route.orderId != null && order != route.orderId)) return
        if (order.isEmpty() && replace.isEmpty()) {
            gate = gate.copy(asked = true)
            if (!gate.ok(false)) return
        }
        work.run("กำลังเตรียมคลิป") { step ->
            val copy = if (protect) reviewCopy(v, work::say, step) else null
            work.say("กำลังสร้างลิงก์")
            val base = json("videoId" to v.id, "previewUrl" to copy, "unprotected" to if (protect) null else true, "note" to note.trim().ifEmpty { null })
            made = if (replace.isNotEmpty()) Api.post<MadeLink>("/v1/reviews/$replace/version", base, timeout = 60).review
            else Api.post<MadeLink>("/v1/reviews", JsonObject(base + json("title" to title?.trim()?.ifEmpty { null }.let { it ?: v.title }) + if (order.isEmpty()) gate.fields else json("orderId" to order)), timeout = 60).review
            Changes.tell("reviews", "orders")
        }
    }

    val done = made
    if (done != null) return Page("ส่งแล้ว", bottom = { PillButton("เสร็จแล้ว", { nav.back() }, Modifier.fillMaxWidth(), size = ButtonSize.Large) }) { item { LinkReady(done) } }
    FormPage(
        if (order.isEmpty()) "ส่งลิงก์ให้ลูกค้าตรวจ" else "ส่งร่างให้ผู้จ้างตรวจ", onBack = leave,
        bottom = if (v == null) null else ({
            if (work.busy) { WorkProgress(work); Text("เปิดหน้านี้ค้างไว้จนเสร็จ", style = Type.Sm, color = Palette.Ink2) } else {
                CallError(work.error)
                PillButton(if (order.isNotEmpty()) "ส่งร่างให้ตรวจ" else if (replace.isEmpty()) "สร้างลิงก์" else "อัปเดตลิงก์", { make(v) }, Modifier.fillMaxWidth(), size = ButtonSize.Large, enabled = canSend)
            }
        }),
    ) {
        Loaded(clip, skeleton = { EdityCard { SkeletonRows(3) } }) {
            if (v == null) return@Loaded EdityCard { EmptyState("ไม่พบคลิปนี้แล้ว", text = "อาจถูกลบออกจากคลังไปแล้ว", icon = DuoIcon.Video) }
            Column(verticalArrangement = Arrangement.spacedBy(Space.cards)) {
                EdityCard {
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        ClipCover(v, Modifier.size(54.dp, 96.dp), Corner.tile)
                        Column(Modifier.weight(1f)) { Text(v.title, style = Type.Base.medium); Facts(v.variantLabel, clock(v.duration)) }
                    }
                    if (asked != null) {
                        val text = when {
                            selected != null -> "ส่งให้งาน ${selected.title} (${selected.buyerName})"
                            asked.data != null || asked.error?.status in setOf(403, 404) -> "งานนี้ยังส่งร่างไม่ได้ หรือคุณไม่มีสิทธิ์ส่งร่างให้งานนี้"
                            asked.error != null -> "ตรวจสอบออเดอร์ไม่ได้ กรุณากลับไปแล้วลองอีกครั้ง"
                            else -> "กำลังตรวจสอบออเดอร์"
                        }
                        Text(text, modifier = Modifier.padding(top = 16.dp), style = Type.Base)
                    } else if (jobs != null && jobs.items.isNotEmpty()) PickField("ส่งให้งานไหน", listOf("" to "ไม่ผูกกับออเดอร์ ส่งลิงก์เอง") + jobs.items.map { it.id to "${it.title} (${it.buyerName})" }, order, { order = it; replace = "" }, Modifier.padding(top = 18.dp), enabled = !work.busy, more = jobs)
                    if (order.isNotEmpty()) TextArea(note, { note = it }, Modifier.padding(top = 18.dp), label = "ข้อความถึงผู้จ้าง", placeholder = "เช่น แก้ราคาและซับตามที่ขอแล้ว", enabled = !work.busy, minLines = 3, maxLines = 8, maxLength = 1000)
                    else if (links.items.isNotEmpty()) PickField("ลิงก์", listOf("" to "สร้างลิงก์ใหม่") + links.items.map { it.id to "อัปเดตลิงก์เดิม: ${it.title} (รอบที่ ${it.round.toInt() + 1})" }, replace, { replace = it }, Modifier.padding(top = 18.dp), enabled = !work.busy, more = links)
                }
                if (order.isEmpty() && replace.isEmpty()) EdityCard {
                    EdityTextField(title ?: v.title, { title = it }, Modifier.padding(bottom = 18.dp), label = "ชื่อที่ลูกค้าเห็น", enabled = !work.busy, maxLength = 120)
                    LinkGateFields(gate, { gate = it }, enabled = !work.busy)
                }
                EdityCard(padding = PaddingValues(horizontal = 18.dp, vertical = 8.dp)) {
                    SwitchRow(
                        "ใส่ลายน้ำในคลิปที่ลูกค้าเห็น", protect, { protect = it }, enabled = !work.busy,
                        sub = if (!protect) "ลูกค้าจะเห็นคลิปจริงแบบไม่มีลายน้ำ และอาจบันทึกไปใช้ได้" else if (order.isEmpty()) "ลูกค้าได้ไฟล์จริงเมื่อคุณกดปล่อยไฟล์ในห้องตรวจ แม้กดอนุมัติแล้วก็ตาม" else "แบรนด์ได้ไฟล์จริงเมื่อกดอนุมัติ",
                    )
                }
            }
        }
    }
}

/** the finished link: copy it, send it on, look at it as the client does */
@Composable
private fun LinkReady(link: ReviewLink) {
    val nav = LocalNav.current
    val context = LocalContext.current
    val order = link.orderId != null
    SkyCard {
        Heading(if (order) "ส่งร่างให้ผู้จ้างแล้ว" else if (link.round > 1) "อัปเดตเป็นรอบที่ ${link.round.toInt()} แล้ว ลิงก์เดิมใช้ได้เลย" else "ลิงก์พร้อมส่งแล้ว", style = Type.Xl)
        Box(Modifier.padding(vertical = 14.dp).fillMaxWidth().background(Palette.Card, Corner.field).padding(14.dp)) { SelectionContainer { Text(link.roomAddress, style = Type.Sm) } }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PillButton("ส่งต่อ", { context.shareText(link.roomAddress, link.title) }, glyph = Glyph.Share)
            PillButton("คัดลอกลิงก์", { context.copyText(link.roomAddress) }, kind = ButtonKind.Line, glyph = Glyph.Copy)
            PillButton("ดูแบบที่ลูกค้าเห็น", { nav.open(MarketRoute.ReviewRoom(link.token)) }, kind = ButtonKind.Line)
        }
        Text(
            if (order) "ผู้จ้างเปิดดูและอนุมัติในห้องตรวจงานได้เลย พออนุมัติแล้วไฟล์จริงจะเปิดให้ดาวน์โหลดเอง เพราะเงินอยู่ใน Safe Pay แล้ว"
            else "ลูกค้าปักคอมเมนต์ตามวินาทีได้โดยไม่ต้องสมัคร ได้รับเงินแล้วค่อยกดปล่อยไฟล์จริงในห้องตรวจงาน",
            Modifier.padding(top = 14.dp), style = Type.Sm, color = Palette.N700,
        )
    }
}
