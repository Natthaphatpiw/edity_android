package com.edity.app.design

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.drop

// A page that uses the room of a wide window: `Page("…", wide = true)`. Its cards stand side by side, and what is read
// or filled in on it keeps the reading column. Below WIDE none of this changes anything.

/** The items of a wide page keep the reading column, in the middle of it. [whole] is the way out for the cards */
internal class ReadingItems(val list: LazyListScope) : LazyListScope by list {
    override fun item(key: Any?, contentType: Any?, content: @Composable LazyItemScope.() -> Unit) = list.item(key, contentType) { Middle { content() } }

    override fun items(count: Int, key: ((index: Int) -> Any)?, contentType: (index: Int) -> Any?, itemContent: @Composable LazyItemScope.(index: Int) -> Unit) =
        list.items(count, key, contentType) { i -> Middle { itemContent(i) } }
}

@Composable
private fun Middle(content: @Composable () -> Unit) =
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) { Box(Modifier.widthIn(max = Space.reading - Space.screen * 2).fillMaxWidth()) { content() } }

/** the list of a page in its whole width: for cards side by side, and the line above them that belongs to them */
val LazyListScope.whole: LazyListScope get() = (this as? ReadingItems)?.list ?: this

/** how many parts of at least [least] stand in [room], [gap] apart */
internal fun fitting(room: Dp, least: Dp, gap: Dp): Int = ((room + gap) / (least + gap)).toInt().coerceAtLeast(1)

/** what a wide page has for its cards */
private val wideRoom: Dp
    @Composable get() {
        val edge = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal).asPaddingValues()
        val way = LocalLayoutDirection.current
        return (windowWidthDp.dp - edge.calculateStartPadding(way) - edge.calculateEndPadding(way) - LocalPageFrame.current.beside).coerceAtMost(Space.page) - Space.screen * 2
    }

/** how much more width a card needs for the reader's text; from 1.5 on its words take more lines instead */
internal val grown: Float
    @Composable get() = LocalDensity.current.fontScale.coerceIn(1f, 1.5f)

/** Cards in a row of a wide page: two or three, or one when the reader's text needs the width. One below [WIDE] */
@Composable
fun cardsAcross(): Int = if (windowWidthDp < WIDE) 1 else fitting(wideRoom, 300.dp * grown, Space.cards).coerceAtMost(3)

/** Upright covers in a row of a wide page, with [gap] between them; [narrow] is how many there are below [WIDE] */
@Composable
fun coversAcross(narrow: Int, gap: Dp): Int = if (windowWidthDp < WIDE) narrow else fitting(wideRoom, 180.dp * grown, gap).coerceAtLeast(2)

/** Cards of a page's list, [across] in a row and as tall as the tallest of it. Call it with the number from [cardsAcross] */
fun <T> LazyListScope.cards(items: List<T>, across: Int, key: (T) -> Any, contentType: (T) -> Any? = { null }, card: @Composable (T, Modifier) -> Unit) {
    if (across == 1) return items(items, key = { key(it) }, contentType = contentType) { card(it, Modifier) }
    whole.items(items.chunked(across), key = { key(it.first()) }, contentType = { contentType(it.first()) }) { row ->
        Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(Space.cards)) {
            row.forEach { card(it, Modifier.weight(1f).fillMaxHeight()) }
            repeat(across - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

/** the place of a list: the first thing in the row at its top, how many items stand before the rows, how many in a row */
private class Spot(var id: String?, var before: Int, var across: Int, var turned: Boolean)

/**
 * A window pulled wider puts more of the same things in a row. What stood at the top of [list] still does then.
 * [ids] are theirs in order, and a row has the one of its first as its key. [turned]: the page is laid out in its other way.
 */
@Composable
fun HoldPlace(list: LazyListState, across: Int, ids: List<String>, turned: Boolean = false) {
    val spot = rememberSaveable(saver = listSaver({ listOf(it.id, it.before, it.across, it.turned) }, { Spot(it[0] as String?, it[1] as Int, it[2] as Int, it[3] as Boolean) })) { Spot(null, 0, across, turned) }
    val now by rememberUpdatedState(ids)
    if (spot.across != across || spot.turned != turned) {
        val at = spot.id?.let(ids::indexOf) ?: -1
        SideEffect {
            spot.across = across
            spot.turned = turned
            if (at >= 0) list.requestScrollToItem(spot.before + at / across)
        }
    }
    // where a finger left it. The list itself moves too when the window changes, and that is not a place anybody chose
    LaunchedEffect(list) {
        snapshotFlow { list.isScrollInProgress }.drop(1).collect { moving ->
            if (moving) return@collect
            val top = list.layoutInfo.visibleItemsInfo.firstOrNull { it.offset + it.size > it.size / 2 }
            val at = now.indexOf(top?.key)
            spot.id = if (at >= 0) now[at] else null
            if (top != null && at >= 0) spot.before = top.index - at / spot.across
        }
    }
}
