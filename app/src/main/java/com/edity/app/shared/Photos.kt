package com.edity.app.shared

import android.util.LruCache
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.edity.app.design.BackHandler
import com.edity.app.design.Corner
import com.edity.app.design.Glyph
import com.edity.app.design.InOverlay
import com.edity.app.design.NetImage
import com.edity.app.design.Palette
import com.edity.app.design.RoundIconButton
import com.edity.app.design.Space
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.WhiteBarMarks
import com.edity.app.design.press
import com.edity.app.design.tabular
import kotlinx.coroutines.launch

/** how wide a picture is for its height, kept while the app runs: a list that comes back does not jump when its pictures are read */
private val Ratios = LruCache<String, Float>(300)

/**
 * The pictures of a post, laid out the way people know from a feed: one in full, two side by side, one large with two
 * small, or two by two. Pressing one opens it over the whole screen. [still]: a preview, nothing in it can be pressed.
 */
@Composable
fun Photos(urls: List<String>, of: String, modifier: Modifier = Modifier, still: Boolean = false) {
    if (urls.isEmpty()) return
    var open by rememberSaveable { mutableStateOf<Int?>(null) }
    val n = urls.size

    @Composable
    fun Photo(i: Int, size: Modifier, onRatio: ((Float) -> Unit)? = null) = NetImage(
        urls[i], size.then(if (still) Modifier else Modifier.press(Corner.tile) { open = i }).semantics { contentDescription = if (still) "รูปที่ ${i + 1}" else "เปิดรูปที่ ${i + 1} จาก $n ของ $of" },
        fill = Palette.N100, onRead = { onRatio?.invoke(it.width / it.height.toFloat()) },
    )

    Box(modifier.fillMaxWidth().clip(Corner.inner)) {
        when (n) {
            1 -> {
                var ratio by remember(urls[0]) { mutableFloatStateOf(Ratios[urls[0]] ?: (4 / 3f)) }
                // a very tall picture is cut in the feed, and whole when it is opened
                Photo(0, Modifier.fillMaxWidth().aspectRatio(ratio.coerceIn(0.75f, 2.2f))) { ratio = it; Ratios.put(urls[0], it) }
            }
            3 -> Row(Modifier.fillMaxWidth().aspectRatio(4 / 3f), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Photo(0, Modifier.weight(1f).fillMaxHeight())
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) { for (i in 1..2) Photo(i, Modifier.weight(1f).fillMaxWidth()) }
            }
            else -> Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                urls.indices.chunked(2).forEach { row -> Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { row.forEach { Photo(it, Modifier.weight(1f).aspectRatio(1f)) } } }
            }
        }
    }
    open?.let { PhotoViewer(urls, of, it) { open = null } }
}

/** the pictures one at a time over the whole screen: swiped, with the buttons, or with the arrow keys */
@Composable
private fun PhotoViewer(urls: List<String>, of: String, start: Int, onClose: () -> Unit) = InOverlay {
    val pager = rememberPagerState(start.coerceIn(urls.indices)) { urls.size }
    val scope = rememberCoroutineScope()
    val focus = remember { FocusRequester() }
    fun go(to: Int): Boolean { if (to in urls.indices) scope.launch { pager.animateScrollToPage(to) }; return true }
    BackHandler(onBack = onClose)
    WhiteBarMarks()
    LaunchedEffect(Unit) { focus.requestFocus() }
    Box(
        Modifier.fillMaxSize().background(Palette.Ink).semantics { paneTitle = "รูปของ $of" }.focusRequester(focus)
            .onKeyEvent {
                if (it.type != KeyEventType.KeyDown) false else when (it.key) {
                    Key.DirectionLeft -> go(pager.currentPage - 1)
                    Key.DirectionRight -> go(pager.currentPage + 1)
                    else -> false
                }
            }.focusable(),
    ) {
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = Space.screen, vertical = 8.dp)) { RoundIconButton("ปิดรูป", onClose, glyph = Glyph.Close) }
            HorizontalPager(pager, Modifier.weight(1f).fillMaxWidth(), pageSpacing = 16.dp) { i ->
                NetImage(
                    urls[i], Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { onClose() } }, description = "รูปที่ ${i + 1} ของ $of",
                    scale = ContentScale.Fit, fill = Color.Transparent,
                )
            }
            if (urls.size > 1) Row(
                Modifier.fillMaxWidth().padding(horizontal = Space.screen, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
            ) {
                RoundIconButton("รูปก่อนหน้า", { go(pager.currentPage - 1) }, glyph = Glyph.Back, enabled = pager.currentPage > 0)
                Text("${pager.currentPage + 1} จาก ${urls.size}", Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = Type.Sm.tabular, color = Color.White, align = TextAlign.Center)
                RoundIconButton("รูปถัดไป", { go(pager.currentPage + 1) }, glyph = Glyph.Next, enabled = pager.currentPage < urls.lastIndex)
            }
        }
    }
}
