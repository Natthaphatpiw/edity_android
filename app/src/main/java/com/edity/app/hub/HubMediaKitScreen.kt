package com.edity.app.hub

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.edity.app.core.generated.BrandViewRadar
import com.edity.app.core.generated.MediaKitConfig
import com.edity.app.core.generated.PublicMediaKit
import com.edity.app.core.net.Api
import com.edity.app.core.state.Changes
import com.edity.app.core.state.action
import com.edity.app.core.state.resource
import com.edity.app.design.BackHandler
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.Corner
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityCard
import com.edity.app.design.EmptyState
import com.edity.app.design.Glyph
import com.edity.app.design.Page
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.RoundIconButton
import com.edity.app.design.Segmented
import com.edity.app.design.Skeleton
import com.edity.app.design.SkeletonRows
import com.edity.app.design.Space
import com.edity.app.design.Text
import com.edity.app.design.Toasts
import com.edity.app.design.Type
import com.edity.app.design.loaded
import com.edity.app.design.semibold
import com.edity.app.hub.kit.KitDesign
import com.edity.app.hub.kit.KitLinkCard
import com.edity.app.hub.kit.featured
import com.edity.app.hub.kit.fields
import com.edity.app.hub.kit.kitRadar
import com.edity.app.hub.kit.loadKit
import com.edity.app.hub.kit.shown
import com.edity.app.hub.planner.open
import com.edity.app.market.kit.KitPage
import com.edity.app.market.kit.KitUse
import com.edity.app.market.kit.StandardKit
import com.edity.app.market.kit.colours
import com.edity.app.market.kit.config
import com.edity.app.nav.HubRoute
import com.edity.app.nav.LocalNav
import com.edity.app.shared.CallError
import com.edity.app.shared.askBeforeLeaving
import com.edity.app.shared.jsonSaver
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

@Serializable
private data class KitSaved(val mediaKit: MediaKitConfig)

/** Creator Hub's media kit: the link to put in a bio, how the page looks, and which brands came */
@Composable
fun HubMediaKitScreen(brands: Boolean = false) {
    val nav = LocalNav.current
    val source = resource("kit", on = "profile", load = ::loadKit)
    val radar = resource("radar", on = "plan") { Api.get<BrandViewRadar>("/v1/mediakit/hub/radar") }
    var showBrands by rememberSaveable { mutableStateOf(brands) }
    var draft by rememberSaveable(stateSaver = jsonSaver()) { mutableStateOf(StandardKit) }
    var saved by rememberSaveable(stateSaver = jsonSaver()) { mutableStateOf(StandardKit) }
    var previewing by rememberSaveable { mutableStateOf(false) }
    val s = source.data
    val dirty = draft != saved
    // coming back from another screen must not undo choices that are not saved yet
    LaunchedEffect(s) { if (s?.kit != null && !dirty) { saved = s.kit.config; draft = saved } }
    val leave = askBeforeLeaving(dirty && !previewing)
    val save = action("save kit")
    val fresh = radar.data?.inquiries.orEmpty().count { it.status == "new" }

    val preview = if (previewing) s?.shown(draft) else null
    if (preview != null) return KitPreview(preview) { previewing = false }

    Page(
        "มีเดียคิท", onBack = leave, onRefresh = { coroutineScope { launch { radar.refresh() }; source.refresh() } },
        bottom = if (s?.kit == null || showBrands) null else ({
            CallError(save.error)
            if (dirty) Text("หน้าจริงยังไม่เปลี่ยนจนกว่าจะบันทึก", style = Type.Sm, color = Palette.Ink2)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PillButton("ดูตัวอย่าง", { previewing = true }, Modifier.weight(1f), kind = ButtonKind.Line, size = ButtonSize.Large)
                PillButton(if (save.busy) "กำลังบันทึก" else "บันทึก", {
                    save.run {
                        draft = Api.put<KitSaved>("/v1/mediakit/hub/config", draft.fields(s.featured(draft))).mediaKit
                        saved = draft
                        Toasts.show("บันทึกแล้ว")
                        Changes.tell("profile")
                    }
                }, Modifier.weight(1f), size = ButtonSize.Large, enabled = dirty, busy = save.busy)
            }
        }),
    ) {
        loaded(source, { Column(verticalArrangement = Arrangement.spacedBy(Space.cards)) { Skeleton(Modifier.fillMaxWidth().height(190.dp), Corner.card); EdityCard { SkeletonRows(4) } } }) { k ->
            val creator = k.profile.creator
            if (creator == null) return@loaded item("none") {
                EdityCard { EmptyState("ต้องมีโปรไฟล์ครีเอเตอร์ก่อน", text = "มีเดียคิทใช้ชื่อ รูป ผลงาน และช่องทางจากโปรไฟล์ กรอกครั้งเดียวใช้ได้ทั้งสองที่", icon = DuoIcon.User, action = "ไปกรอกโปรไฟล์", onAction = { nav.open(HubRoute.HubProfile) }) }
            }
            item("link") { KitLinkCard(creator.handle, hidden = creator.status != "published") }
            item("side") { Segmented(listOf(false to "แต่งหน้า", true to if (fresh > 0) "แบรนด์ที่สนใจ ($fresh ใหม่)" else "แบรนด์ที่สนใจ"), showBrands, { showBrands = it }) }
            if (!showBrands) item("design") { KitDesign(k, draft) { draft = it } }
        }
        if (showBrands && s?.kit != null) kitRadar(radar, nav)
    }
}

/** the page itself with the choices of the form, before they are saved */
@Composable
private fun KitPreview(kit: PublicMediaKit, onClose: () -> Unit) {
    BackHandler(onBack = onClose)
    val theme = kit.config.colours
    Column(
        Modifier.fillMaxSize().background(theme.ground)
            .drawBehind { val h = 420.dp.toPx(); drawRect(Brush.verticalGradient(listOf(theme.accent.copy(alpha = 0.38f), theme.accent.copy(alpha = 0f)), endY = h), size = Size(size.width, h)) }
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = Space.screen, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("ตัวอย่าง", Modifier.weight(1f).semantics { heading() }, style = Type.Lg.semibold, color = theme.ink)
            RoundIconButton("ปิดตัวอย่าง", onClose, glyph = Glyph.Close)
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
            KitPage(kit, Modifier.widthIn(max = Space.reading).padding(horizontal = Space.screen, vertical = 12.dp), use = KitUse.Preview)
            Spacer(Modifier.navigationBarsPadding().height(12.dp))
        }
    }
}
