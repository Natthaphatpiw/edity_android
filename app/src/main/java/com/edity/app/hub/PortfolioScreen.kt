package com.edity.app.hub

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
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
import com.edity.app.core.format.count
import com.edity.app.core.generated.CreatorVideo
import com.edity.app.core.generated.HubProfile
import com.edity.app.core.generated.Labels
import com.edity.app.core.generated.PortfolioItem
import com.edity.app.core.media.openLink
import com.edity.app.core.net.Api
import com.edity.app.core.net.ApiException
import com.edity.app.core.net.asJson
import com.edity.app.core.net.json
import com.edity.app.core.state.Changes
import com.edity.app.core.state.action
import com.edity.app.core.state.resource
import com.edity.app.core.state.retain
import com.edity.app.design.ButtonSize
import com.edity.app.design.CardHead
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityCard
import com.edity.app.design.EmptyState
import com.edity.app.design.Glyph
import com.edity.app.design.Hairline
import com.edity.app.design.LinkButton
import com.edity.app.design.Menu
import com.edity.app.design.MenuItem
import com.edity.app.design.Notice
import com.edity.app.design.NoticeTone
import com.edity.app.design.Page
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.PlatformIcon
import com.edity.app.design.RoundIconButton
import com.edity.app.design.SkeletonRows
import com.edity.app.design.Text
import com.edity.app.design.Toasts
import com.edity.app.design.Type
import com.edity.app.design.Undo
import com.edity.app.design.loaded
import com.edity.app.design.medium
import com.edity.app.hub.deals.message
import com.edity.app.hub.planner.open
import com.edity.app.hub.profile.PieceCover
import com.edity.app.hub.profile.PortfolioDraft
import com.edity.app.hub.profile.PortfolioForm
import com.edity.app.market.safeLink
import com.edity.app.nav.HubRoute
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MakeRoute
import com.edity.app.shared.Facts
import com.edity.app.shared.jsonSaver
import kotlinx.serialization.Serializable

private const val Most = 12

@Serializable
private data class ClipOnly(val video: CreatorVideo)

/** The pieces an employer opens first, in the order the creator wants them seen. The whole list goes back each time: it is short, and the order is part of it */
@Composable
fun PortfolioScreen(route: HubRoute.Portfolio) {
    val nav = LocalNav.current
    val profile = resource("profile", on = "profile") { Api.get<HubProfile>("/v1/hub/profile") }
    /** off the list, and not yet at the server: it may still come back */
    var leaving by retain("leaving") { mutableStateOf<PortfolioItem?>(null) }
    val items = profile.data?.creator?.portfolio.orEmpty() - setOfNotNull(leaving)
    var draft by rememberSaveable(stateSaver = jsonSaver()) { mutableStateOf(PortfolioDraft()) }
    var adding by rememberSaveable { mutableStateOf(false) }
    var given by rememberSaveable { mutableStateOf(false) }
    val keep = action("order of pieces")
    /** the new list goes without a piece that was just taken off, so that one is gone for good first */
    fun add(d: PortfolioDraft) { Undo.settle(); draft = d; adding = true }
    val start = { add(PortfolioDraft()) }

    suspend fun save(next: List<PortfolioItem>) {
        profile.data = Api.put<HubProfile>("/v1/hub/portfolio", json("items" to next.asJson()))
        Changes.tell("profile")
    }
    /** shows the change at once and takes it back if the server refuses */
    fun put(next: List<PortfolioItem>) {
        // the new list goes without the piece that was taken off, so that cannot come back any more
        Undo.settle()
        val old = profile.data ?: return
        profile.data = old.copy(creator = old.creator?.copy(portfolio = next))
        keep.run { try { Undo.settled(); save(next) } catch (e: ApiException) { profile.data = old; throw e } }
    }
    fun drop(piece: PortfolioItem) {
        // the one before it goes first
        Undo.settle()
        leaving = piece
        nav.offerUndo("เอาออกจากโปรไฟล์แล้ว", { leaving = null }) {
            val old = profile.data ?: return@offerUndo
            val rest = old.creator?.portfolio.orEmpty() - piece
            profile.data = old.copy(creator = old.creator?.copy(portfolio = rest))
            leaving = null
            try { save(rest) } catch (e: ApiException) { profile.data = old; Toasts.show("เอาออกไม่สำเร็จ จึงใส่กลับให้แล้ว (${e.message})") }
        }
    }
    fun move(i: Int, to: Int) = put(items.toMutableList().apply { add(to, removeAt(i)) })

    LaunchedEffect(profile.data != null) {
        val id = route.videoId ?: return@LaunchedEffect
        if (given || profile.data == null) return@LaunchedEffect
        given = true
        val v = try { Api.get<ClipOnly>("/v1/hub/videos/$id").video } catch (_: ApiException) { return@LaunchedEffect }
        if (items.size < Most && items.none { it.videoUrl == v.url }) add(PortfolioDraft().take(v))
    }

    Page(
        "ผลงานที่โชว์", sub = "สิ่งแรกที่นายจ้างเปิดดูในโปรไฟล์และมีเดียคิท", onRefresh = { profile.refresh() },
        bottom = if (items.isEmpty() || items.size >= Most) null else ({ PillButton("เพิ่มผลงาน", start, Modifier.fillMaxWidth(), size = ButtonSize.Large) }),
    ) {
        loaded(profile, { EdityCard { SkeletonRows(4) } }) {
            if (items.isEmpty()) item("none") {
                EdityCard {
                    EmptyState("ยังไม่มีผลงานในโปรไฟล์", text = "แปะลิงก์คลิปที่เคยลงได้เลย ใส่ 3 ถึง 6 ชิ้นก็พอ", icon = DuoIcon.Star, action = "เพิ่มผลงานแรก", onAction = start)
                    Hairline(Modifier.padding(vertical = 14.dp))
                    Text("ยังไม่เคยรับงาน? หยิบของที่ใช้จริงมาถ่าย 30 วินาที แล้วให้ Edity ตัดเป็นคลิปโชว์ฝีมือ เก็บเข้าคลังวิดีโอแล้วนำมาโชว์ที่นี่", style = Type.Sm, color = Palette.Ink2)
                    LinkButton("ให้ Edity ตัดคลิป", { nav.open(MakeRoute.Studio()) }, Modifier.offset(x = (-8).dp))
                }
            } else item("pieces") {
                EdityCard {
                    CardHead("ในโปรไฟล์ตอนนี้ ${items.size}/$Most", sub = "ใส่ชิ้นที่ใกล้กับงานที่อยากได้ที่สุดไว้บนสุด")
                    keep.error?.let { Notice(it.message, Modifier.padding(top = 10.dp), NoticeTone.Bad) }
                    items.forEachIndexed { i, it ->
                        key(it.id ?: "$i") {
                            if (i > 0) Hairline()
                            PieceRow(it, buildList {
                                if (i > 0) { add(MenuItem("ย้ายไปบนสุด", glyph = Glyph.Up) { move(i, 0) }); add(MenuItem("เลื่อนขึ้น", glyph = Glyph.Up) { move(i, i - 1) }) }
                                if (i < items.lastIndex) add(MenuItem("เลื่อนลง", glyph = Glyph.Down) { move(i, i + 1) })
                                add(MenuItem("เอาออกจากโปรไฟล์", glyph = Glyph.Trash, danger = true) { drop(it) })
                            }, enabled = !keep.busy)
                        }
                    }
                }
            }
        }
    }
    PortfolioForm(adding, draft, { draft = it }, { adding = false }) { Undo.settled(); save(listOf(it) + items); Toasts.show("เพิ่มในโปรไฟล์แล้ว") }
}

@Composable
private fun PieceRow(piece: PortfolioItem, menu: List<MenuItem>, enabled: Boolean) {
    val context = LocalContext.current
    var open by remember { mutableStateOf(false) }
    Row(Modifier.padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
        PieceCover(piece, Modifier.size(60.dp, 106.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(piece.title, style = Type.Base.medium, maxLines = 3)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                PlatformIcon(piece.platform, size = 16.dp, named = false)
                Text(Labels.platforms[piece.platform].orEmpty(), style = Type.Sm, color = Palette.Ink2)
            }
            Facts(piece.brand, if (piece.views > 0) "${count(piece.views)} ครั้ง" else null, if (piece.videoUrl.isNullOrEmpty()) null else "เล่นได้ในโปรไฟล์")
            safeLink(piece.url)?.let { u -> LinkButton("ลิงก์โพสต์", { context.openLink(u) }, Modifier.offset(x = (-8).dp), style = Type.Sm.medium) }
        }
        Box {
            RoundIconButton("ตัวเลือกของ ${piece.title}", { open = true }, glyph = Glyph.MoreVertical, enabled = enabled)
            Menu(open, { open = false }, menu)
        }
    }
}
