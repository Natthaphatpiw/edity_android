package com.edity.app.market.kit

import android.content.Context
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.error
import androidx.compose.ui.unit.dp
import com.edity.app.core.generated.PublicMediaKit
import com.edity.app.core.media.shareText
import com.edity.app.core.net.Api
import com.edity.app.core.net.ApiException
import com.edity.app.core.net.json
import com.edity.app.core.state.action
import com.edity.app.core.state.resource
import com.edity.app.design.Corner
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityCard
import com.edity.app.design.EmptyState
import com.edity.app.design.Glyph
import com.edity.app.design.KitTheme
import com.edity.app.design.LinkButton
import com.edity.app.design.Menu
import com.edity.app.design.MenuItem
import com.edity.app.design.Page
import com.edity.app.design.Palette
import com.edity.app.design.RefreshBox
import com.edity.app.design.RoundIconButton
import com.edity.app.design.Space
import com.edity.app.design.Spinner
import com.edity.app.design.Text
import com.edity.app.design.Toasts
import com.edity.app.design.Type
import com.edity.app.design.loaded
import com.edity.app.design.press
import com.edity.app.design.semibold
import com.edity.app.market.order.path
import com.edity.app.market.order.post
import com.edity.app.market.paperOf
import com.edity.app.market.top
import com.edity.app.market.work.CardSkeletons
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MarketRoute
import com.edity.app.shared.share
import com.edity.app.shared.siteLink
import java.io.File
import kotlinx.coroutines.launch

/** A creator's public media kit, opened from their link: in the colours they chose, with the way to ask for a price */
@Composable
fun MediaKitScreen(route: MarketRoute.MediaKit) {
    val nav = LocalNav.current
    val path = "/v1/mediakit/${Uri.encode(route.handle)}"
    val page = resource("media kit", route.handle) { Api.get<PublicMediaKit>(path) }
    val scope = rememberCoroutineScope()
    /** counting never gets in the visitor's way: a failed count is dropped */
    fun count(action: String, target: String?) { scope.launch { try { Api.post<Unit>("$path/event", json("action" to action, "targetId" to target)) } catch (_: ApiException) { } } }
    val kit = page.data
    if (kit == null) return Page("มีเดียคิท") {
        val e = page.error
        if (e == null) loaded(page, skeleton = { CardSkeletons(220.dp) }) { }
        else item {
            EdityCard {
                EmptyState("เปิดหน้านี้ไม่ได้", text = "${e.message} ลองตรวจลิงก์อีกครั้ง หรือหน้านี้อาจยังไม่เปิดให้คนอื่นดู", icon = DuoIcon.Link, action = "ลองใหม่", onAction = page::reload)
                LinkButton("ดูครีเอเตอร์คนอื่น", { nav.open(MarketRoute.Work(hire = true)) }, Modifier.align(Alignment.CenterHorizontally))
            }
        }
    }
    var counted by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) { if (!counted) { counted = true; count("view", null) } }
    Kit(kit, path, page::refresh, ::count)
}

@Composable
private fun Kit(kit: PublicMediaKit, path: String, onRefresh: suspend () -> Unit, onCount: (String, String?) -> Unit) {
    val theme = kit.config.colours
    val scroll = rememberScrollState()
    var asking by rememberSaveable { mutableStateOf(false) }
    val top = WindowInsets.statusBars.union(WindowInsets.displayCutout).asPaddingValues().calculateTopPadding()
    Box(
        Modifier.fillMaxSize().background(theme.ground)
            .drawBehind { val h = 420.dp.toPx(); drawRect(Brush.verticalGradient(listOf(theme.accent.copy(alpha = 0.38f), theme.accent.copy(alpha = 0f)), endY = h), size = Size(size.width, h)) }
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
        contentAlignment = Alignment.TopCenter,
    ) {
        RefreshBox(onRefresh, { scroll.value == 0 }, top + 64.dp) {
            Column(Modifier.fillMaxSize().verticalScroll(scroll), horizontalAlignment = Alignment.CenterHorizontally) {
                KitPage(kit, Modifier.padding(top = top + 72.dp, bottom = 12.dp).widthIn(max = Space.reading + Space.screen * 2).padding(horizontal = Space.screen), onCount = onCount)
                Spacer(Modifier.navigationBarsPadding().height(if (kit.asks) 92.dp else 12.dp))
            }
        }
        // what scrolls up goes under the bar, and down under the button, as on every other page
        Spacer(Modifier.fillMaxWidth().height(top + 72.dp).drawBehind { if (scroll.value > 0) drawRect(Brush.verticalGradient(0f to theme.sky(0f), 0.8f to theme.sky(0.14f), 1f to theme.sky(0.17f).copy(alpha = 0f))) })
        KitBar(kit, Modifier.padding(top = top))
        if (kit.asks) Spacer(
            // wider than the page, so it also runs beside the camera of a phone on its side
            Modifier.align(Alignment.BottomCenter).drawBehind { drawRect(Brush.verticalGradient(0f to theme.ground.copy(alpha = 0f), 0.3f to theme.ground, 1f to theme.ground), Offset(-size.width, 0f), Size(size.width * 3, size.height)) }
                .navigationBarsPadding().height(88.dp).fillMaxWidth(),
        )
        if (kit.asks) Box(
            Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(start = Space.screen, end = Space.screen, bottom = 16.dp).widthIn(max = Space.reading).fillMaxWidth()
                .press(Corner.pill, onInk = theme.onAccent != Palette.Ink) { asking = true }.background(theme.accent).heightIn(min = 56.dp),
            contentAlignment = Alignment.Center,
        ) { Text("ขอใบเสนอราคา", style = Type.Base.semibold, color = theme.onAccent) }
    }
    InquirySheet(asking, path, kit.creator.name) { asking = false }
}

private val PublicMediaKit.asks get() = config.showInquiry && !creator.demo

@Composable
private fun KitBar(kit: PublicMediaKit, modifier: Modifier) {
    val nav = LocalNav.current
    val context = LocalContext.current
    val paper = action("kit paper")
    var more by remember { mutableStateOf(false) }
    Row(modifier.widthIn(max = Space.reading + Space.screen * 2).fillMaxWidth().padding(horizontal = Space.screen, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        RoundIconButton("กลับ", { nav.back() }, glyph = Glyph.Back)
        Spacer(Modifier.weight(1f))
        RoundIconButton("ส่งต่อลิงก์", { context.shareText(siteLink("/m/${kit.creator.handle}")) }, glyph = Glyph.Share)
        Box {
            if (paper.busy) Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) { Spinner() }
            else RoundIconButton("เพิ่มเติม", { more = true }, glyph = Glyph.MoreVertical)
            Menu(more, { more = false }, listOf(MenuItem("บันทึกเป็น PDF", glyph = Glyph.Download) {
                paper.run { context.share(kitPaper(context, kit), "application/pdf", "มีเดียคิท ${kit.creator.name}") }
            }))
        }
    }
    LaunchedEffect(paper.error) { if (paper.error != null) Toasts.show("บันทึกเป็น PDF ไม่สำเร็จ ลองอีกครั้ง") }
}

/** the kit on one long page of A4 width, for an email or a meeting. Pictures from the web need a moment to arrive */
suspend fun kitPaper(context: Context, kit: PublicMediaKit): File {
    val pictures = !kit.creator.avatar.isNullOrEmpty() || kit.topClips.any { it.thumb.isNotEmpty() }
    return paperOf(context, "media-kit-${kit.creator.handle}.pdf", wait = if (pictures) 1500 else 0) { KitPage(kit, use = KitUse.Paper) }
}

/** the ground's colour at that part of its height: the accent runs out to nothing from the top */
private fun KitTheme.sky(at: Float) = accent.copy(alpha = 0.38f * (1 - at)).compositeOver(ground)
