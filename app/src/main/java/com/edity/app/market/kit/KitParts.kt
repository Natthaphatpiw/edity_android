package com.edity.app.market.kit

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.baht
import com.edity.app.core.format.count
import com.edity.app.core.format.whole
import com.edity.app.core.generated.Labels
import com.edity.app.core.generated.PlatformStat
import com.edity.app.core.generated.PortfolioItem
import com.edity.app.core.generated.ServiceCard
import com.edity.app.core.media.openLink
import com.edity.app.design.Corner
import com.edity.app.design.Glyph
import com.edity.app.design.Icon
import com.edity.app.design.LocalKitTheme
import com.edity.app.design.NetImage
import com.edity.app.design.NumberText
import com.edity.app.design.Palette
import com.edity.app.design.PlatformIcon
import com.edity.app.design.Text
import com.edity.app.design.Toasts
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.design.press
import com.edity.app.design.pressRow
import com.edity.app.design.semibold
import com.edity.app.market.ClipOverlay
import com.edity.app.market.order.post
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MarketRoute
import com.edity.app.shared.Facts
import com.edity.app.shared.isSecureLink
import kotlinx.coroutines.flow.drop

/** upright clips, the first one large when the creator chose that layout */
@Composable
internal fun KitClips(clips: List<PortfolioItem>, big: Boolean, use: KitUse, onCount: (String, String?) -> Unit) {
    var playing by rememberSaveable { mutableStateOf<String?>(null) }
    val lead = big && use != KitUse.Paper
    val rest = if (lead) clips.drop(1) else clips
    val across = if (use == KitUse.Paper) 6 else if (rest.size == 3) 3 else 2
    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        if (lead) KitClip(clips[0], Modifier, use, onCount) { playing = it }
        rest.chunked(across).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { c -> KitClip(c, Modifier.weight(1f), use, onCount) { playing = it } }
                repeat(across - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
    if (use == KitUse.Live) ClipOverlay(playing) { playing = null }
}

@Composable
private fun KitClip(c: PortfolioItem, modifier: Modifier, use: KitUse, onCount: (String, String?) -> Unit, onPlay: (String) -> Unit) {
    val context = LocalContext.current
    val theme = LocalKitTheme.current
    val clip = c.videoUrl?.ifEmpty { null }
    val post = c.url?.takeIf { it.isSecureLink }
    val opens = use == KitUse.Live && (clip != null || post != null)
    val said = if (clip != null) "เล่นคลิป ${c.title}" else if (post != null) "เปิดโพสต์ ${c.title}" else c.title
    fun open() {
        c.id?.let { onCount("clip", it) }
        if (clip != null) onPlay(clip) else if (post != null && !context.openLink(post)) Toasts.show("เปิดลิงก์นี้ไม่ได้")
    }
    Column(modifier) {
        Box(
            Modifier.fillMaxWidth().aspectRatio(9f / 16f).press(Corner.field, enabled = opens, onInk = true, onClick = ::open).background(Palette.N800).semantics { contentDescription = said },
            contentAlignment = Alignment.Center,
        ) {
            if (c.thumb.isEmpty()) Text(c.title, Modifier.padding(12.dp).clearAndSetSemantics { }, style = Type.Sm.medium, color = Palette.Card, align = TextAlign.Center, maxLines = 4)
            else NetImage(c.thumb, Modifier.fillMaxSize(), fill = Palette.N800)
            if (use != KitUse.Paper && (clip != null || post != null)) Box(Modifier.size(46.dp).background(Palette.Ink.copy(alpha = 0.7f), Corner.pill), contentAlignment = Alignment.Center) {
                Icon(if (clip != null) Glyph.Play else Glyph.External, size = 20.dp, tint = Palette.Card)
            }
        }
        Text(c.title, Modifier.padding(top = 8.dp), style = Type.Sm.medium, maxLines = 2)
        Facts(Labels.platforms[c.platform], if (c.views > 0) "${count(c.views)} วิว" else null, style = Type.Xs, color = theme.soft)
        c.brand?.ifEmpty { null }?.let { Text(it, style = Type.Xs, color = theme.soft, maxLines = 1) }
    }
}

/** what can be hired: prices at a glance, the packages when opened (always open on paper) */
@Composable
internal fun KitRates(services: List<ServiceCard>, demo: Boolean, use: KitUse, onCount: (String, String?) -> Unit) {
    val theme = LocalKitTheme.current
    val paper = use == KitUse.Paper
    var open by rememberSaveable { mutableStateOf(services.singleOrNull()?.id) }
    services.forEachIndexed { i, s ->
        val on = paper || open == s.id
        if (i > 0) KitLine()
        Row(
            (if (paper) Modifier.fillMaxWidth() else Modifier.pressRow(label = if (on) "ปิดแพ็กเกจ" else "ดูแพ็กเกจ") { if (!on) onCount("ratecard", null); open = if (on) null else s.id })
                .semantics(mergeDescendants = true) { if (!paper) stateDescription = if (on) "เปิดอยู่" else "ปิดอยู่" }.heightIn(min = 54.dp).padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(s.title, Modifier.weight(1f), style = Type.Base.medium)
            if (s.packages.size > 1) Text("เริ่ม", style = Type.Sm, color = theme.soft)
            NumberText(baht(s.startingPrice), style = Type.Lg.semibold)
            if (!paper) Icon(if (on) Glyph.Up else Glyph.Down, size = 18.dp, tint = theme.soft)
        }
        if (on) KitPackages(s, canHire = !demo && use == KitUse.Live)
    }
}

@Composable
private fun KitPackages(s: ServiceCard, canHire: Boolean) {
    val nav = LocalNav.current
    val theme = LocalKitTheme.current
    Column(Modifier.padding(bottom = 10.dp)) {
        Column(Modifier.background(theme.plate, Corner.inner).padding(horizontal = 16.dp)) {
            s.packages.forEachIndexed { i, p ->
                if (i > 0) KitLine()
                Row(Modifier.padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(p.name, style = Type.Base.medium)
                        Text(p.deliverables.joinToString(", "), style = Type.Sm, color = theme.soft)
                        Text("ส่งภายใน ${p.days.whole} วัน แก้ได้ ${p.revisions.whole} ครั้ง" + if (p.usageRights.isEmpty()) "" else " ยิงโฆษณา: ${p.usageRights}", style = Type.Sm, color = theme.soft)
                    }
                    NumberText(baht(p.price))
                }
            }
        }
        if (canHire) Box(Modifier.press(Corner.pill) { nav.open(MarketRoute.ServiceDetail(s.id)) }.heightIn(min = 48.dp).padding(horizontal = 4.dp), contentAlignment = Alignment.CenterStart) {
            Text("จ้างผ่าน Edity เงินพักไว้จนงานเสร็จ", style = Type.Sm.medium.copy(textDecoration = TextDecoration.Underline))
        }
    }
}

/** where the audience is, the largest channel as the full bar */
@Composable
internal fun KitChannels(platforms: List<PlatformStat>, figures: Boolean, use: KitUse) {
    val context = LocalContext.current
    val theme = LocalKitTheme.current
    val most = platforms.maxOf { it.followers }
    val bars = figures && platforms.count { it.followers > 0 } > 1
    platforms.forEachIndexed { i, p ->
        val link = p.url?.takeIf { it.isSecureLink && use == KitUse.Live }
        if (i > 0) KitLine()
        Row(
            (if (link != null) Modifier.pressRow(label = "เปิดช่อง") { if (!context.openLink(link)) Toasts.show("เปิดลิงก์นี้ไม่ได้") } else Modifier.fillMaxWidth())
                .semantics(mergeDescendants = true) {}.heightIn(min = 60.dp).padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically,
        ) {
            PlatformIcon(p.platform, size = 24.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(Labels.platforms[p.platform].orEmpty(), Modifier.weight(1f).alignByBaseline(), style = Type.Base.medium)
                    if (figures && p.followers > 0) {
                        Text("ผู้ติดตาม", Modifier.alignByBaseline(), style = Type.Sm, color = theme.soft)
                        NumberText(count(p.followers), Modifier.alignByBaseline())
                    }
                }
                if (bars) Box(Modifier.fillMaxWidth().height(8.dp).background(theme.plate, Corner.pill)) { Spacer(Modifier.fillMaxWidth((p.followers / most).toFloat().coerceIn(0.02f, 1f)).height(8.dp).background(theme.accent, Corner.pill)) }
            }
            if (link != null) Icon(Glyph.External, size = 17.dp, tint = theme.soft)
        }
    }
}
