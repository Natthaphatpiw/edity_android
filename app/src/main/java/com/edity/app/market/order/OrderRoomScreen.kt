package com.edity.app.market.order

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.edity.app.core.generated.Labels
import com.edity.app.core.generated.Order
import com.edity.app.core.session.Session
import com.edity.app.core.state.Changes
import com.edity.app.core.state.retain
import com.edity.app.design.BackHandler
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.Corner
import com.edity.app.design.DuoIcon
import com.edity.app.design.Glyph
import com.edity.app.design.Heading
import com.edity.app.design.LocalPageFrame
import com.edity.app.design.Motion
import com.edity.app.design.Notice
import com.edity.app.design.NoticeTone
import com.edity.app.design.Page
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.RoundIconButton
import com.edity.app.design.Skeleton
import com.edity.app.design.SwitchRow
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.fitsTwoColumns
import com.edity.app.design.loaded
import com.edity.app.design.medium
import com.edity.app.design.press
import com.edity.app.design.semibold
import com.edity.app.market.ClipOverlay
import com.edity.app.market.Composer
import com.edity.app.market.RoomFrame
import com.edity.app.market.chats.ChatReads
import com.edity.app.market.fees
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MarketRoute
import com.edity.app.safety.Reportable
import com.edity.app.safety.SafetyMenu
import com.edity.app.safety.blockable
import com.edity.app.safety.closed
import com.edity.app.safety.pastEdge
import com.edity.app.safety.them
import kotlinx.coroutines.delay

/** What was being written, by account and order: in a wide window another chat is one tap away, and the words wait here */
private val unsent = HashMap<List<String?>, String>()

/**
 * One order, for both sides: the conversation with everything that happened in it, the deal behind it, and the next
 * step always at the foot of the screen.
 */
@Composable
fun OrderRoomScreen(route: MarketRoute.OrderRoom) {
    val desk = retain("order room", Session.user?.id) { OrderDesk(route.id, it) }
    val d = desk.d
    // beside the list of chats there is nowhere to go back to
    val back = LocalPageFrame.current.onBack
    if (d == null) return Page(if (back == null) "" else "ออเดอร์", onRefresh = desk.room::refresh) { loaded(desk.room, skeleton = { ChatBones() }) {} }

    fees()
    val version = Changes["orders"]
    LaunchedEffect(desk, version) { desk.look() }
    // a message half written is still there after the system closed the app behind another one
    var half by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(desk) {
        val key = listOf(Session.user?.id, route.id)
        if (desk.words.isEmpty()) desk.words = half.ifEmpty { if (back == null) unsent[key].orEmpty() else "" }
        snapshotFlow { desk.words }.collect { half = it; if (it.isEmpty()) unsent.remove(key) else unsent[key] = it }
    }
    LaunchedEffect(desk) { while (true) { delay(45_000); desk.look() } }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { desk.lookSoon() }
    LaunchedEffect(d.order.messages.lastOrNull()?.id) { ChatReads.read(d.order) }

    val chat = rememberLazyListState()
    val details = rememberLazyListState()
    BackHandler(desk.details) { desk.details = false }
    LaunchedEffect(desk.said) { if (desk.said > 0) chat.animateScrollToItem(0) }
    val both = fitsTwoColumns
    LaunchedEffect(both) { if (both) desk.details = false }
    RoomFrame(
        head = { OrderHead(d, desk.details, both) { desk.details = it } },
        foot = { OrderFoot(desk, d) },
        atTop = { if (desk.details) !details.canScrollBackward else !chat.canScrollForward },
        onRefresh = desk::look,
        beside = if (both) ({ OrderDetails(desk, d, it, details, step = false) }) else null,
    ) { pad -> if (desk.details) OrderDetails(desk, d, pad, details) else OrderChat(desk, d, pad, chat) }

    OrderSheets(desk, d)
    ClipOverlay(desk.clip) { desk.clip = null }
}

/** Who it is with, what it is about, how far it is; and the way to the deal behind the conversation */
@Composable
private fun OrderHead(d: OrderView, details: Boolean, both: Boolean, onDetails: (Boolean) -> Unit) {
    val nav = LocalNav.current
    val o = d.order
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        LocalPageFrame.current.onBack?.let { RoundIconButton("กลับ", it, glyph = Glyph.Back) }
        val who = d.creator.takeIf { d.isBuyer }
        Column(
            Modifier.weight(1f).then(if (who == null) Modifier else Modifier.press(Corner.field, label = "เปิดโปรไฟล์ครีเอเตอร์") { nav.open(MarketRoute.CreatorDetail(who.handle)) }).heightIn(min = 48.dp).padding(horizontal = 4.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            Heading(d.other, style = Type.Lg.semibold, maxLines = 1)
            Text(o.title, style = Type.Sm, color = Palette.N700, maxLines = 1)
        }
        // in large text the words would take the room of the name
        if (both) Unit
        else if (LocalDensity.current.fontScale > 1.2f) RoundIconButton(if (details) "แชท" else "รายละเอียด", { onDetails(!details) }, icon = if (details) DuoIcon.Chat else DuoIcon.Receipt)
        else PillButton(if (details) "แชท" else "รายละเอียด", { onDetails(!details) }, kind = ButtonKind.Line, size = ButtonSize.Small)
        if (d.party != null) {
            val them = d.them
            SafetyMenu(Reportable("user", them.id, them.name, o.id), "รายงาน ${them.name}", if (o.blockId == null) d.blockable else null, Modifier.pastEdge(), raised = false)
        }
    }
    OrderProgress(o)
}

/** done steps in ink, this one in sky, the rest grey; the status in words beside them */
@Composable
private fun OrderProgress(o: Order) {
    val at = o.stage
    val name = Labels.orderStatus[o.status].orEmpty()
    Row(
        Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = name + if (at == null) "" else " ขั้นที่ ${at + 1} จาก ${o.path.size}" },
        horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        if (at != null) Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            o.path.indices.forEach { i ->
                val fill by animateColorAsState(if (i < at || o.status == "completed") Palette.Ink else if (i == at) Palette.Sky else Palette.N300, Motion.normal())
                Spacer(Modifier.weight(1f).height(6.dp).background(fill, Corner.pill))
            }
        }
        Text(name, style = Type.Sm.medium, color = if (o.status == "disputed") Palette.Bad else Palette.Ink, maxLines = 1)
    }
}

/** The buttons of the next step, and under them the line to write in */
@Composable
private fun OrderFoot(desk: OrderDesk, d: OrderView) {
    var writing by remember { mutableStateOf(false) }
    val demo = d.actingAsDemoCreator
    if (!writing || desk.details) StepButtons(desk, d)
    if (desk.details || d.order.closed) return
    desk.talk.error?.let { Notice(it.message, tone = NoticeTone.Bad) }
    if (writing && !d.order.contactUnlocked) Text("เบอร์และ LINE แลกได้หลังชำระเงิน", Modifier.padding(horizontal = 4.dp), style = Type.Sm, color = Palette.Ink2)
    if (writing && demo) SwitchRow("ตอบในนามครีเอเตอร์ตัวอย่าง", desk.asCreator, { desk.asCreator = it })
    Composer(desk.words, { desk.words = it }, if (demo && desk.asCreator) "ตอบแทนครีเอเตอร์" else "พิมพ์ข้อความ", desk::say, busy = desk.talk.busy) { writing = it }
}

@Composable
private fun StepButtons(desk: OrderDesk, d: OrderView) {
    val nav = LocalNav.current
    val context = LocalContext.current
    val step = stepOf(d, desk.checking, desk.skipsParcel)
    val main = step.main ?: return
    if (desk.sheet == null) desk.press.error?.let { Notice(it.message, tone = NoticeTone.Bad) }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        step.beside?.let { PillButton(it.title, { desk.run(it.act, nav, context) }, kind = ButtonKind.Line, size = ButtonSize.Large, enabled = !it.off && !desk.press.busy) }
        PillButton(
            main.title, { desk.run(main.act, nav, context) }, Modifier.weight(1f), kind = if (step.quiet) ButtonKind.Line else ButtonKind.Ink,
            size = ButtonSize.Large, enabled = !main.off, busy = desk.press.busy && desk.sheet == null,
        )
    }
}

@Composable
private fun ChatBones() {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Skeleton(Modifier.fillMaxWidth().height(150.dp), Corner.card)
        Skeleton(Modifier.size(220.dp, 48.dp))
        Skeleton(Modifier.align(Alignment.End).size(180.dp, 48.dp))
        Skeleton(Modifier.size(250.dp, 72.dp))
    }
}
