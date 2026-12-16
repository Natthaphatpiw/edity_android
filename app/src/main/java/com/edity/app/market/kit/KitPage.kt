package com.edity.app.market.kit

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.edity.app.core.generated.Labels
import com.edity.app.core.generated.MediaKitConfig
import com.edity.app.core.generated.PublicMediaKit
import com.edity.app.core.state.action
import com.edity.app.design.Corner
import com.edity.app.design.Heading
import com.edity.app.design.KitTheme
import com.edity.app.design.LocalKitTheme
import com.edity.app.design.LocalTint
import com.edity.app.design.Space
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.press
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MarketRoute

/** where a kit is shown: to a visitor, to its owner while they design it, or on paper */
enum class KitUse { Live, Preview, Paper }

/** the same as the server's, for a page that was never changed */
val StandardKit = MediaKitConfig(theme = "clean", accent = KitTheme.Accents[0], layout = "grid", showRateCard = true, showStats = true, showInquiry = true)

val PublicMediaKit.config get() = creator.mediaKit ?: StandardKit
val MediaKitConfig.colours get() = KitTheme.of(theme, accent)

/**
 * A creator's public page as it looks, also the live preview while they design it. It only shows what the server
 * worked out: a number that is not there is left out, never filled in. [onCount] tells the radar what was opened.
 */
@Composable
fun KitPage(kit: PublicMediaKit, modifier: Modifier = Modifier, use: KitUse = KitUse.Live, onCount: (action: String, target: String?) -> Unit = { _, _ -> }) {
    val cr = kit.creator
    val config = kit.config
    val theme = if (use == KitUse.Paper) config.colours.onPaper() else config.colours
    CompositionLocalProvider(LocalKitTheme provides theme, LocalTint provides theme.ink) {
        Column(modifier, verticalArrangement = Arrangement.spacedBy(Space.cards)) {
            KitHeader(kit, config)
            if (kit.topClips.isNotEmpty()) KitBlock("ผลงาน") { KitClips(kit.topClips, big = config.layout == "spotlight", use, onCount) }
            if (kit.services.isNotEmpty()) KitBlock("เรตการ์ด") { KitRates(kit.services, cr.demo, use, onCount) }
            if (cr.platforms.isNotEmpty()) KitBlock("ช่องทาง") { KitChannels(cr.platforms, config.showStats, use) }
            if (cr.bio.isNotEmpty() || cr.dealTypes.isNotEmpty()) KitBlock("เกี่ยวกับงานที่รับ") {
                if (cr.bio.isNotEmpty()) Text(cr.bio)
                if (cr.dealTypes.isNotEmpty()) Text("รับงานแบบ ${cr.dealTypes.mapNotNull { Labels.dealTypes[it] }.joinToString(", ")}", Modifier.padding(top = 6.dp), style = Type.Sm, color = theme.soft)
            }
            if (!kit.hideBranding) Branding(use)
        }
    }
}

@Composable
private fun Branding(use: KitUse) {
    val nav = LocalNav.current
    val line = buildAnnotatedString {
        append("ทำมีเดียคิทของคุณฟรีที่ ")
        withStyle(SpanStyle(textDecoration = if (use == KitUse.Live) TextDecoration.Underline else null)) { append("Edity") }
    }
    Box(
        Modifier.fillMaxWidth().then(if (use == KitUse.Live) Modifier.press(Corner.field) { nav.open(MarketRoute.ForCreators) } else Modifier).heightIn(min = 48.dp),
        contentAlignment = Alignment.Center,
    ) { Text(line, style = Type.Sm, color = LocalKitTheme.current.soft, align = TextAlign.Center) }
}

/** one part of the page on a plate of its own */
@Composable
internal fun KitBlock(title: String?, content: @Composable ColumnScope.() -> Unit) {
    val theme = LocalKitTheme.current
    Column(Modifier.fillMaxWidth().background(theme.fill, Corner.card).border(1.dp, theme.line, Corner.card).padding(Space.card)) {
        if (title != null) Heading(title, Modifier.padding(bottom = 12.dp))
        content()
    }
}

@Composable
internal fun KitLine(modifier: Modifier = Modifier) = Spacer(modifier.fillMaxWidth().height(1.dp).background(LocalKitTheme.current.line))
