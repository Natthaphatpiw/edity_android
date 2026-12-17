package com.edity.app.market.review

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.whole
import com.edity.app.core.generated.ReviewLink
import com.edity.app.core.generated.ReviewRoomData
import com.edity.app.core.media.shareText
import com.edity.app.core.session.Session
import com.edity.app.core.state.Changes
import com.edity.app.core.state.retain
import com.edity.app.design.BottomSheet
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.Corner
import com.edity.app.design.Duo
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityCard
import com.edity.app.design.EdityTextField
import com.edity.app.design.EmptyState
import com.edity.app.design.FormPage
import com.edity.app.design.Glyph
import com.edity.app.design.Heading
import com.edity.app.design.Menu
import com.edity.app.design.MenuItem
import com.edity.app.design.Notice
import com.edity.app.design.NoticeTone
import com.edity.app.design.Page
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.RoundIconButton
import com.edity.app.design.Skeleton
import com.edity.app.design.Space
import com.edity.app.design.Text
import com.edity.app.design.TextArea
import com.edity.app.design.Type
import com.edity.app.design.fitsTwoColumns
import com.edity.app.design.kept
import com.edity.app.design.rememberVideo
import com.edity.app.design.semibold
import com.edity.app.design.windowHeightDp
import com.edity.app.market.KeepFresh
import com.edity.app.market.RoomFrame
import com.edity.app.market.order.revisionsLeft
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MarketRoute
import com.edity.app.shared.copyText
import com.edity.app.shared.siteLink

/** A draft behind a review link: watch it, pin comments to moments, approve it or ask for changes. The creator sees the same room from the other side */
@Composable
fun ReviewRoomScreen(route: MarketRoute.ReviewRoom) {
    // what may be seen depends on who is looking
    val desk = retain("review", route.token, Session.user?.id) { ReviewDesk(route.token, it) }
    LaunchedEffect(desk) { desk.watch() }
    KeepFresh(desk.room)
    val room = desk.data
    val review = room?.review
    when {
        room == null -> Page("ตรวจคลิป", onRefresh = desk.room::refresh) {
            val e = desk.room.error
            item {
                if (e != null) EdityCard { EmptyState("เปิดลิงก์ตรวจงานไม่ได้", text = e.message, icon = DuoIcon.Link, action = "ลองใหม่", onAction = desk.room::reload) }
                else Column(verticalArrangement = Arrangement.spacedBy(Space.cards)) {
                    Skeleton(Modifier.fillMaxWidth().height(360.dp).semantics { contentDescription = "กำลังเปิดคลิป" }, Corner.card)
                    Skeleton(Modifier.fillMaxWidth().height(140.dp), Corner.card)
                }
            }
        }
        room.locked != null || review == null -> ReviewGate(desk, room)
        else -> Room(desk, room, review)
    }
}

/** what stands before the room opens */
@Composable
private fun ReviewGate(desk: ReviewDesk, room: ReviewRoomData) {
    val nav = LocalNav.current
    FormPage("ตรวจคลิป", onRefresh = desk.room::refresh) {
        EdityCard {
            when (room.locked) {
                "expired" -> EmptyState("ลิงก์นี้หมดอายุแล้ว", text = "ขอลิงก์ใหม่จาก ${room.ownerName} ได้เลย", icon = DuoIcon.Clock)
                "signin" -> EmptyState("${room.ownerName} ส่งคลิปให้ตรวจ", text = "ลิงก์นี้เปิดได้เฉพาะอีเมลที่เจ้าของเลือกไว้ เข้าสู่ระบบด้วยอีเมลที่ได้รับเชิญ", icon = DuoIcon.User, action = "เข้าสู่ระบบ", onAction = { nav.withAccount("เปิดคลิปนี้") {} })
                "forbidden" -> EmptyState("บัญชีนี้ยังไม่ได้รับเชิญ", text = "เข้าสู่ระบบด้วยอีเมลที่ได้รับเชิญ หรือขอให้ ${room.ownerName} เพิ่มอีเมลของคุณ", icon = DuoIcon.User)
                else -> PasswordGate(desk, room.ownerName)
            }
        }
    }
}

@Composable
private fun PasswordGate(desk: ReviewDesk, owner: String) {
    var password by remember { mutableStateOf("") }
    fun go() { if (password.isNotEmpty()) desk.unlock(password) }
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Duo(DuoIcon.Shield, size = 36.dp)
        Heading("$owner ส่งคลิปให้ตรวจ")
        EdityTextField(password, { password = it; desk.unlocking.error = null }, label = "รหัสผ่าน", help = "ขอจากคนที่ส่งลิงก์ให้คุณ", error = desk.unlocking.error?.message, keyboard = KeyboardType.Password, ime = ImeAction.Go, onIme = ::go)
        PillButton("เปิดดูคลิป", ::go, Modifier.fillMaxWidth(), size = ButtonSize.Large, enabled = password.isNotEmpty(), busy = desk.unlocking.busy)
    }
}

internal enum class Verdict { Approve, Changes }

@Composable
private fun Room(desk: ReviewDesk, room: ReviewRoomData, review: ReviewLink) {
    val owner = room.role == "owner"
    val order = room.order
    // the two answers are still open to this person
    val judges = !owner && !review.released && review.approvedAt == null && (order == null || room.role == "buyer" && order.status == "draft_submitted")
    val video = rememberVideo(desk.stream.orEmpty())
    val list = rememberLazyListState()
    var writing by remember { mutableStateOf(false) }
    var asking by rememberSaveable { mutableStateOf<Verdict?>(null) }
    // held sideways there is no room for a clip that stays
    val both = fitsTwoColumns
    val flat = windowHeightDp < 520 && !both
    val tall = if (writing) 150.dp else (windowHeightDp * 0.36f).dp.coerceIn(150.dp, 340.dp)
    RoomFrame(
        head = {
            ReviewHead(room, review, owner)
            if (!flat && !both) ReviewPlayer(desk, video, tall)
        },
        foot = {
            if (judges && !writing) {
                val pins = desk.current.count { it.authorRole == "client" }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PillButton("ขอแก้" + if (pins > 0) " $pins จุด" else "", { asking = Verdict.Changes }, Modifier.weight(1f), kind = ButtonKind.Line, size = ButtonSize.Large)
                    PillButton("อนุมัติ", { asking = Verdict.Approve }, Modifier.weight(1f), size = ButtonSize.Large)
                }
            }
            if (desk.canWrite) CommentBar(desk, video, owner) { writing = it }
        },
        atTop = { !list.canScrollBackward },
        onRefresh = desk.room::refresh,
        // the clip stands still at its full height, what is said about it beside it
        beside = if (both) ({ pad -> BoxWithConstraints(Modifier.fillMaxSize().navigationBarsPadding().padding(pad)) { ReviewPlayer(desk, video, (maxHeight - if (desk.current.isEmpty()) 54.dp else 108.dp).coerceAtLeast(120.dp)) } }) else null,
        besideFirst = true,
    ) { pad ->
        LazyColumn(Modifier.fillMaxSize(), list, pad, verticalArrangement = Arrangement.spacedBy(Space.cards)) {
            if (flat) item(key = "clip") { ReviewPlayer(desk, video, tall) }
            item(key = "state") { if (owner) ReviewOwnerCard(desk, room, review, video) else ReviewViewerCard(room, review) }
            item(key = "comments") { ReviewComments(desk, owner) { video.pause(); video.seek(it) } }
        }
    }
    VerdictSheet(desk, room, asking) { asking = null }
}

@Composable
private fun ReviewHead(room: ReviewRoomData, review: ReviewLink, owner: Boolean) {
    val nav = LocalNav.current
    val context = LocalContext.current
    val link = siteLink("/review/${review.token}")
    var sharing by remember { mutableStateOf(false) }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        RoundIconButton("กลับ", { nav.back() }, glyph = Glyph.Back)
        Column(Modifier.weight(1f)) {
            Heading(review.title, style = Type.Lg.semibold, maxLines = 1)
            Text("โดย ${room.ownerName}" + if (review.round > 1) " รอบที่ ${review.round.whole}" else "", style = Type.Sm, color = Palette.N700, maxLines = 1)
        }
        if (owner) Box {
            RoundIconButton("ส่งลิงก์", { sharing = true }, glyph = Glyph.Share)
            Menu(sharing, { sharing = false }, listOf(MenuItem("ส่งลิงก์ให้ลูกค้า", glyph = Glyph.Share) { context.shareText(link) }, MenuItem("คัดลอกลิงก์", glyph = Glyph.Copy) { context.copyText(link) }))
        }
    }
}

/** Approving, or sending the pinned comments back, said in full before it happens */
@Composable
private fun VerdictSheet(desk: ReviewDesk, room: ReviewRoomData, asking: Verdict?, onClose: () -> Unit) {
    var note by rememberSaveable { mutableStateOf("") }
    val verdict = kept(asking) ?: return
    val approve = verdict == Verdict.Approve
    val pins = desk.current.count { it.authorRole == "client" }
    val needsName = approve && !Session.signedIn
    val ready = if (approve) !needsName || desk.name.isNotBlank() else pins > 0 || note.trim().length >= 5
    BottomSheet(
        asking != null, onClose, if (approve) "อนุมัติคลิปนี้" else "ส่งให้แก้",
        bottom = {
            desk.verdict.error?.let { Notice(it.message, tone = NoticeTone.Bad) }
            PillButton(if (approve) "อนุมัติ" else "ส่งให้แก้", { if (approve) desk.approve(onClose) else desk.askChanges(note.trim()) { note = ""; onClose() } }, Modifier.fillMaxWidth(), size = ButtonSize.Large, enabled = ready, busy = desk.verdict.busy)
            PillButton("ยังก่อน", onClose, Modifier.fillMaxWidth(), kind = ButtonKind.Line, size = ButtonSize.Large)
        },
    ) {
        Column(Modifier.padding(bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(
                if (approve) { if (room.order != null) "อนุมัติแล้วไฟล์จริงจะเปิดให้ดาวน์โหลดทันที และงานไปขั้นถัดไป อนุมัติแล้วขอแก้เพิ่มในงานนี้ไม่ได้" else "แจ้ง ${room.ownerName} ว่าคลิปนี้ผ่าน ไฟล์จริงจะเปิดเมื่อเจ้าของคลิปได้รับเงินตามที่ตกลงกัน" }
                else (if (pins > 0) "คอมเมนต์ที่ปักไว้ $pins จุดจะส่งไปพร้อมกัน" else "ยังไม่ได้ปักคอมเมนต์ในคลิป เขียนสิ่งที่อยากให้แก้ตรงนี้ได้") + room.order?.let { " งานนี้ขอแก้ได้อีก ${it.revisionsLeft.whole} ครั้ง" }.orEmpty(),
                color = Palette.N700,
            )
            if (!approve) TextArea(note, { note = it }, label = "สรุปถึงครีเอเตอร์" + if (pins > 0) " (ไม่บังคับ)" else "", maxLength = 600)
            if (needsName) EdityTextField(desk.name, { desk.name = it }, label = "ชื่อของคุณ", maxLength = 60, ime = ImeAction.Done, autofill = ContentType.PersonFullName)
        }
    }
}
