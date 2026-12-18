package com.edity.app.market.hire

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.count
import com.edity.app.core.generated.Labels
import com.edity.app.core.generated.PortfolioItem
import com.edity.app.core.media.openLink
import com.edity.app.design.Corner
import com.edity.app.design.Glyph
import com.edity.app.design.Icon
import com.edity.app.design.LinkButton
import com.edity.app.design.NetImage
import com.edity.app.design.Palette
import com.edity.app.design.PlatformIcon
import com.edity.app.design.SideScroll
import com.edity.app.design.Text
import com.edity.app.design.Toasts
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.design.press
import com.edity.app.market.ClipOverlay
import com.edity.app.market.order.post
import com.edity.app.shared.isSecureLink

/** One piece of work: a clip that plays when the creator keeps the file with Edity, else a cover and the way to the post */
@Composable
internal fun PortfolioTile(p: PortfolioItem, modifier: Modifier = Modifier, onPlay: (String) -> Unit) {
    val context = LocalContext.current
    val clip = p.videoUrl?.ifEmpty { null }
    val post = p.url?.takeIf { it.isSecureLink }
    fun visit() { if (post != null && !context.openLink(post)) Toasts.show("เปิดลิงก์นี้ไม่ได้") }
    Column(modifier) {
        val said = if (clip != null) "เล่นคลิป ${p.title}" else if (post != null) "เปิดโพสต์ ${p.title}" else p.title
        Box(
            Modifier.fillMaxWidth().aspectRatio(9f / 16f).press(Corner.field, enabled = clip != null || post != null) { if (clip != null) onPlay(clip) else visit() }.semantics { contentDescription = said },
            contentAlignment = Alignment.Center,
        ) {
            if (p.thumb.isEmpty()) Box(Modifier.fillMaxSize().background(Palette.N100, Corner.field), contentAlignment = Alignment.Center) { PlatformIcon(p.platform, size = 28.dp) }
            else NetImage(p.thumb, Modifier.fillMaxSize(), shape = Corner.field)
            if (clip != null) Box(Modifier.size(48.dp).background(Palette.Card, Corner.pill), contentAlignment = Alignment.Center) { Icon(Glyph.Play, size = 20.dp) }
        }
        Text(p.title, Modifier.padding(top = 8.dp), style = Type.Sm.medium, maxLines = 2)
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
            PlatformIcon(p.platform, size = 13.dp)
            Text(if (p.views > 0) "${count(p.views)} ครั้ง" else Labels.platforms[p.platform].orEmpty(), style = Type.Xs, color = Palette.Ink2, maxLines = 1)
        }
        p.brand?.ifEmpty { null }?.let { Text(it, style = Type.Xs, color = Palette.Ink2, maxLines = 1) }
        if (post != null && clip != null) LinkButton("ดูโพสต์จริง", ::visit, Modifier.offset(x = (-8).dp))
    }
}

/** pieces of work in a row that runs sideways out to the edge of the card */
@Composable
internal fun PortfolioStrip(items: List<PortfolioItem>, modifier: Modifier = Modifier) {
    var playing by rememberSaveable { mutableStateOf<String?>(null) }
    SideScroll(modifier) { itemsIndexed(items) { _, p -> PortfolioTile(p, Modifier.width(132.dp)) { playing = it } } }
    ClipOverlay(playing) { playing = null }
}

/** every piece, three side by side */
@Composable
internal fun PortfolioGrid(items: List<PortfolioItem>, modifier: Modifier = Modifier) {
    var playing by rememberSaveable { mutableStateOf<String?>(null) }
    TileGrid(items, modifier, narrow = 96.dp) { p, m -> PortfolioTile(p, m) { playing = it } }
    ClipOverlay(playing) { playing = null }
}

/** tiles of one width, as many side by side as fit without being narrower than [narrow] */
@Composable
internal fun <T> TileGrid(items: List<T>, modifier: Modifier = Modifier, narrow: Dp, tile: @Composable (T, Modifier) -> Unit) {
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val across = ((maxWidth + 12.dp) / (narrow + 12.dp)).toInt().coerceIn(2, 5)
        Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
            items.chunked(across).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { tile(it, Modifier.weight(1f)) }
                    repeat(across - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}
