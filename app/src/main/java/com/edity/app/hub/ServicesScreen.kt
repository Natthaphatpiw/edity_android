package com.edity.app.hub

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.edity.app.core.AppConfig
import com.edity.app.core.format.baht
import com.edity.app.core.format.whole
import com.edity.app.core.generated.CreatorService
import com.edity.app.core.generated.HubOverview
import com.edity.app.core.generated.Labels
import com.edity.app.core.generated.PaymentCatalog
import com.edity.app.core.generated.PaymentKinds
import com.edity.app.core.media.shareText
import com.edity.app.core.net.Api
import com.edity.app.core.net.ApiException
import com.edity.app.core.net.Paged
import com.edity.app.core.net.json
import com.edity.app.core.session.Session
import com.edity.app.core.state.Action
import com.edity.app.core.state.Changes
import com.edity.app.core.state.action
import com.edity.app.core.state.resource
import com.edity.app.core.upload.text
import com.edity.app.design.AskDialog
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.CardHead
import com.edity.app.design.Corner
import com.edity.app.design.Duo
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityCard
import com.edity.app.design.EmptyState
import com.edity.app.design.Glyph
import com.edity.app.design.HoldPlace
import com.edity.app.design.Menu
import com.edity.app.design.MenuItem
import com.edity.app.design.NetImage
import com.edity.app.design.Notice
import com.edity.app.design.NoticeTone
import com.edity.app.design.NumberText
import com.edity.app.design.Page
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.RoundIconButton
import com.edity.app.design.SkeletonRows
import com.edity.app.design.SkyCard
import com.edity.app.design.Space
import com.edity.app.design.SwipeAction
import com.edity.app.design.SwipeRow
import com.edity.app.design.SwitchRow
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.Wrap
import com.edity.app.design.cards
import com.edity.app.design.cardsAcross
import com.edity.app.design.kept
import com.edity.app.design.loaded
import com.edity.app.design.medium
import com.edity.app.design.pressRow
import com.edity.app.design.semibold
import com.edity.app.hub.deals.message
import com.edity.app.hub.planner.open
import com.edity.app.market.fees
import com.edity.app.market.pct
import com.edity.app.nav.HubRoute
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MarketRoute
import com.edity.app.safety.RemovedNote
import com.edity.app.safety.RemovedTag
import com.edity.app.safety.removed
import com.edity.app.shared.Facts
import com.edity.app.shared.siteLink
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonElement

private const val Most = 12

/** what the creator sells: each service with its state, and one tap to open, pause or look at it as a buyer */
@Composable
fun ServicesScreen() {
    val nav = LocalNav.current
    val services = resource("services", on = "services") { Api.get<Paged<CreatorService>>("/v1/hub/services") }
    val overview = resource("overview", on = "profile") { Api.get<HubOverview>("/v1/hub/overview") }
    var leaving by rememberSaveable { mutableStateOf<String?>(null) }
    val items = services.data?.items.orEmpty()
    val status = overview.data?.profile?.status
    val open = status == "published"
    val fees = fees()
    val fee = if (Session.user?.plan == "pro") fees.creatorProPct else fees.creatorPct

    val place = rememberLazyListState()
    val across = cardsAcross()
    HoldPlace(place, across, items.map { it.id })

    Page(
        "บริการที่ขาย", state = place, wide = true, onRefresh = { coroutineScope { launch { overview.refresh() }; services.refresh() } },
        bottom = if (items.isEmpty() || items.size >= Most) null else ({ PillButton("ลงบริการใหม่", { nav.open(HubRoute.ServiceEdit(null)) }, Modifier.fillMaxWidth(), size = ButtonSize.Large) }),
    ) {
        if (status != null && !open) item("closed") { Notice("โปรไฟล์ของคุณยังเป็นฉบับร่าง บริการจะขึ้นให้นายจ้างเห็นเมื่อเปิดโปรไฟล์แล้ว", tone = NoticeTone.Warn, action = "ไปเปิดโปรไฟล์") { nav.open(HubRoute.HubProfile) } }
        loaded(services, { EdityCard { SkeletonRows(4) } }) {
            if (items.isEmpty()) item("none") {
                EdityCard { EmptyState("ยังไม่มีบริการ", text = "บริการคือสิ่งที่คุณรับทำเป็นประจำ เช่น รีวิวสินค้า 1 คลิป ตั้งราคาและวันส่งไว้ครั้งเดียว ไม่ต้องตอบคำถามเรื่องราคาซ้ำทุกครั้ง", icon = DuoIcon.Store, action = "ลงบริการแรก", onAction = { nav.open(HubRoute.ServiceEdit(null)) }) }
            }
            cards(items, across, key = { it.id }) { s, m -> OwnServiceCard(s, open, m, alone = across == 1) { leaving = s.id } }
            item("fee") {
                Column(Modifier.padding(horizontal = Space.text), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (items.size >= Most) Text("ลงบริการได้สูงสุด $Most รายการ ลบหรือรวมรายการที่ไม่ใช้ก่อนเพิ่มใหม่", style = Type.Sm, color = Palette.Ink2)
                    Text("นายจ้างสั่งได้เลยแล้วจ่ายผ่าน Safe Pay Edity หักค่าบริการ ${pct(fee)} จากยอดที่คุณตั้งเมื่องานจบ", style = Type.Sm, color = Palette.Ink2)
                }
            }
        }
        if (open && items.any { it.status == "published" && !it.removed }) item("boost") { ProfileBoost() }
    }
    DeleteService(items.firstOrNull { it.id == leaving }) { leaving = null }
}

private suspend fun delete(s: CreatorService) {
    Api.delete<JsonElement>("/v1/hub/services/${s.id}")
    Changes.tell("services")
}

@Composable
private fun DeleteService(s: CreatorService?, onClose: () -> Unit) {
    val act = action("delete service")
    val shown = kept(s) ?: return
    val close = { act.error = null; onClose() }
    AskDialog(
        s != null, close, "ลบบริการนี้?", "ลบ", { act.run { delete(shown); close() } },
        text = "“${shown.title}” จะหายไปจากรายการบริการของคุณ", kind = ButtonKind.Delete, cancel = "ไม่ลบ", busy = act.busy,
    ) { act.error?.let { Notice(it.message, tone = NoticeTone.Bad) } }
}

@Composable
private fun OwnServiceCard(s: CreatorService, open: Boolean, modifier: Modifier, alone: Boolean, onDelete: () -> Unit) {
    val nav = LocalNav.current
    val context = LocalContext.current
    // what was taken down cannot be edited: its card opens the page as it was
    val openIt = { if (s.removed) nav.open(MarketRoute.ServiceDetail(s.id)) else nav.open(HubRoute.ServiceEdit(s.id)) }
    var menu by remember { mutableStateOf(false) }
    val act = action("service ${s.id}")
    // shown before the server has it, and taken back when it says no
    var live by remember(s.status, s.removed) { mutableStateOf(s.status == "published" && !s.removed) }
    fun sell(on: Boolean) {
        if (act.busy) return
        live = on
        act.run(Action.WORD) {
            try { Api.put<JsonElement>("/v1/hub/services/${s.id}", if (on) json("publish" to true) else json("status" to "paused")) } catch (e: ApiException) { live = !on; throw e }
            Changes.tell("services")
        }
    }
    val canSell = !s.removed && (live || open)
    // a card beside another is not pulled aside: its menu has the same commands
    val swipes = if (!canSell || !alone) emptyList() else listOf(if (live) SwipeAction("พักขาย", Glyph.Pause, label = Pause) { sell(false) } else SwipeAction("เปิดขาย", Glyph.Play) { sell(true) })
    EdityCard(modifier) {
        SwipeRow(swipes) { offers ->
            Row(offers.pressRow(onClick = openIt), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(Modifier.size(96.dp, 72.dp).alpha(if (live) 1f else 0.7f).background(Palette.N100, Corner.tile), contentAlignment = Alignment.Center) {
                    if (s.cover.isEmpty()) Duo(DuoIcon.Store, size = 28.dp) else NetImage(s.cover, Modifier.fillMaxSize(), shape = Corner.tile)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(s.title, style = Type.Base.medium, maxLines = 3)
                    if (s.removed) RemovedTag()
                    Facts(Labels.marketCategories[s.category], if (s.orders > 0) "ขายแล้ว ${s.orders.toInt()} ครั้ง" else "ยังไม่มีออเดอร์")
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("เริ่มต้น", Modifier.alignByBaseline(), style = Type.Sm, color = Palette.Ink2)
                        NumberText(baht(s.packages.minOfOrNull { it.price } ?: 0.0), Modifier.alignByBaseline(), style = Type.Lg.semibold)
                    }
                }
            }
        }
        Spacer(Modifier.weight(1f))
        if (s.removed) RemovedNote("service", Modifier.padding(top = 14.dp))
        else SwitchRow(
            "เปิดขาย", live, ::sell, Modifier.padding(top = 8.dp), enabled = canSell, saved = act.done,
            sub = if (live) "นายจ้างเห็นและสั่งได้" else if (!open) "เปิดโปรไฟล์ก่อน แล้วค่อยเปิดขาย" else if (s.status == "draft") "ฉบับร่าง ยังไม่มีใครเห็น" else "พักอยู่ นายจ้างไม่เห็นบริการนี้",
        )
        Row(Modifier.padding(top = if (s.removed) 14.dp else 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Wrap(8.dp, Modifier.weight(1f), lineGap = 8.dp) {
                if (s.removed) PillButton("ดูบริการ", openIt, kind = ButtonKind.Line)
                else {
                    if (live) PillButton("ดูหน้าขาย", { nav.open(MarketRoute.ServiceDetail(s.id)) }, kind = ButtonKind.Line)
                    PillButton("แก้ไข", openIt, kind = ButtonKind.Line)
                }
            }
            if (canSell || s.orders == 0.0) Box {
                RoundIconButton("ตัวเลือกของ ${s.title}", { menu = true }, glyph = Glyph.MoreVertical, enabled = !act.busy)
                Menu(menu, { menu = false }, buildList {
                    if (canSell) add(if (live) MenuItem(Pause, glyph = Glyph.Pause) { sell(false) } else MenuItem("เปิดขาย", glyph = Glyph.Play) { sell(true) })
                    if (live) add(MenuItem("ส่งต่อหน้าขาย", glyph = Glyph.Share) { context.shareText(siteLink("/hire/services/${s.id}"), s.title) })
                    if (s.orders == 0.0) add(MenuItem("กดค้างเพื่อลบ", glyph = Glyph.Trash, danger = true, label = "ลบบริการนี้", onHeld = { act.run { delete(s) } }, onClick = onDelete))
                })
            }
        }
        act.error?.let { Notice(it.message, Modifier.padding(top = 12.dp), NoticeTone.Bad) }
    }
}

private const val Pause = "พักการขายชั่วคราว"

/** paid: the profile comes up first in search for a while. Shown only where it is sold */
@Composable
private fun ProfileBoost() {
    val nav = LocalNav.current
    if (!AppConfig.now.features.digitalSales) return
    val catalog = resource("pay catalog") { Api.get<PaymentCatalog>("/v1/payments/catalog") }
    val c = catalog.data?.takeIf { it.mode != "closed" } ?: return
    val a = c.addons.firstOrNull { it.kind == PaymentKinds.PROFILE_BOOST } ?: return
    SkyCard {
        CardHead("ให้นายจ้างเห็นโปรไฟล์ก่อน ${a.days.whole} วัน", sub = "โปรไฟล์ขึ้นก่อนในหน้าหาครีเอเตอร์ พร้อมป้าย โปรโมต ซื้อซ้ำระหว่างนั้นจะต่อวันให้")
        PillButton("ดันโปรไฟล์ ${baht(a.priceThb)}", { nav.open(MarketRoute.Checkout(a.kind, "")) }, Modifier.padding(top = 12.dp), kind = ButtonKind.Line)
    }
}
