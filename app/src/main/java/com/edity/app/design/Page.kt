package com.edity.app.design

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.tappableElement
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp

/**
 * What the place a page is shown in gives it. A pushed page gets [onBack] and a top bar with a centred title.
 * A tab's root has no way back: it gets a large title that scrolls along, and the room the tabs take: [below] under
 * the bar of a phone, or [beside] for the rail at the left of a wide window.
 */
class PageFrame(val onBack: (() -> Unit)? = null, val below: Dp = 0.dp, val beside: Dp = 0.dp)

val LocalPageFrame = compositionLocalOf { PageFrame() }

/**
 * A page of cards. It draws the sky, the bar or the large title, keeps clear of the system bars and the
 * keyboard, and holds [content] to a readable width on wide screens. Items sit 16dp from the sides.
 *
 * [bottom]    the page's main action, fixed at the bottom: usually one large ink [PillButton]
 * [onRefresh] turns on pull to refresh; return when the new data is there
 * [wide]      in a wide window there is room for cards side by side: see WidePage.kt
 */
@Composable
fun Page(
    title: String,
    modifier: Modifier = Modifier,
    sub: String? = null,
    sky: Sky = Sky.Short,
    onBack: (() -> Unit)? = LocalPageFrame.current.onBack,
    actions: (@Composable () -> Unit)? = null,
    bottom: (@Composable ColumnScope.() -> Unit)? = null,
    onRefresh: (suspend () -> Unit)? = null,
    state: LazyListState = rememberLazyListState(),
    gap: Dp = Space.cards,
    wide: Boolean = false,
    content: LazyListScope.() -> Unit,
) {
    val open = wide && windowWidthDp >= WIDE
    PageShell(title, sub, modifier, sky, onBack, actions, bottom, onRefresh, atTop = { !state.canScrollBackward }, most = if (open) Space.page else Space.reading) { pad, head ->
        LazyColumn(Modifier.fillMaxSize(), state, pad, verticalArrangement = Arrangement.spacedBy(gap)) {
            if (head != null) item(key = "page-head") { head() }
            if (open) ReadingItems(this).content() else content()
        }
    }
}

/** The same page for a form or a text: everything is laid out at once, and the field being typed in stays above the keyboard */
@Composable
fun FormPage(
    title: String,
    modifier: Modifier = Modifier,
    sub: String? = null,
    sky: Sky = Sky.Short,
    onBack: (() -> Unit)? = LocalPageFrame.current.onBack,
    actions: (@Composable () -> Unit)? = null,
    bottom: (@Composable ColumnScope.() -> Unit)? = null,
    onRefresh: (suspend () -> Unit)? = null,
    gap: Dp = Space.cards,
    content: @Composable ColumnScope.() -> Unit,
) {
    val state = rememberScrollState()
    PageShell(title, sub, modifier, sky, onBack, actions, bottom, onRefresh, atTop = { state.value == 0 }) { pad, head ->
        Column(Modifier.fillMaxSize().verticalScroll(state).padding(pad), verticalArrangement = Arrangement.spacedBy(gap)) {
            head?.invoke()
            content()
        }
    }
}

@Composable
private fun PageShell(
    title: String,
    sub: String?,
    modifier: Modifier,
    sky: Sky,
    onBack: (() -> Unit)?,
    actions: (@Composable () -> Unit)?,
    bottom: (@Composable ColumnScope.() -> Unit)?,
    onRefresh: (suspend () -> Unit)?,
    atTop: () -> Boolean,
    most: Dp = Space.reading,
    body: @Composable (PaddingValues, head: (@Composable () -> Unit)?) -> Unit,
) {
    val frame = LocalPageFrame.current
    val top = WindowInsets.statusBars.union(WindowInsets.displayCutout).asPaddingValues().calculateTopPadding()
    val nav = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val veil by animateFloatAsState(if (atTop()) 0f else 1f, Motion.quick())
    // a title in large text can take two lines: the page starts under the bar as it is
    var tall by remember { mutableStateOf(TopBarHeight) }
    val density = LocalDensity.current
    Box(modifier.fillMaxSize().sky(sky)) {
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.ime).windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)).padding(start = frame.beside)) {
            BoxWithConstraints(Modifier.weight(1f)) {
                val side = ((maxWidth - most) / 2).coerceAtLeast(0.dp) + Space.screen
                val bar = if (onBack != null) tall else 0.dp
                val pad = PaddingValues(
                    start = side, end = side,
                    top = top + bar + if (onBack != null) 8.dp else 6.dp,
                    bottom = if (bottom != null) 24.dp else nav + frame.below + 24.dp,
                )
                CompositionLocalProvider(LocalSide provides Space.screen) {
                    RefreshBox(onRefresh, atTop, top + bar) { body(pad, if (onBack == null && title.isNotEmpty()) ({ RootHead(title, sub, actions) }) else null) }
                }
                Box(Modifier.fillMaxWidth().skyVeil(sky) { veil }.semantics { isTraversalGroup = true; traversalIndex = -1f }) {
                    // on a wide screen the buttons stay beside the page they belong to
                    if (onBack != null) TopBar(title, onBack, Modifier.padding(start = side - Space.screen, end = side - Space.screen, top = top, bottom = 4.dp).onSizeChanged { tall = with(density) { it.height.toDp() } }, sub, actions)
                    else Spacer(Modifier.height(top + 6.dp))
                }
            }
            if (bottom != null) BottomAction(bottom)
        }
        if (bottom == null && frame.below == 0.dp) SystemButtonsVeil(Modifier.align(Alignment.BottomCenter))
    }
}

/** Phones set to the three buttons draw them over the page. The words underneath fade out there; with gestures there is nothing to read past, so nothing is drawn */
@Composable
internal fun SystemButtonsVeil(modifier: Modifier = Modifier) {
    val buttons = WindowInsets.tappableElement.asPaddingValues().calculateBottomPadding()
    if (buttons > 0.dp) Spacer(modifier.fillMaxWidth().height(buttons + 16.dp).background(Brush.verticalGradient(0f to Palette.Desk.copy(alpha = 0f), 0.35f to Palette.Desk.copy(alpha = 0.9f), 1f to Palette.Desk)))
}

/** the large title of a tab's root, with one or two round buttons at the right */
@Composable
fun RootHead(title: String, sub: String? = null, actions: (@Composable () -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(start = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Heading(title, style = Type.Xl3)
            if (sub != null) Text(sub, style = Type.Sm, color = Palette.N700)
        }
        actions?.invoke()
    }
}

/** a section's heading on the ground, above its cards */
@Composable
fun SectionHead(title: String, modifier: Modifier = Modifier, action: (@Composable () -> Unit)? = null) {
    Row(modifier.fillMaxWidth().heightIn(min = 44.dp).padding(start = 4.dp, top = Space.section), verticalAlignment = Alignment.CenterVertically) {
        Heading(title, Modifier.weight(1f))
        action?.invoke()
    }
}

@Composable
private fun BottomAction(content: @Composable ColumnScope.() -> Unit) {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier
                .widthIn(max = Space.reading)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(start = Space.screen, end = Space.screen, top = 4.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = content,
        )
        // the content above fades out instead of being cut
        Spacer(Modifier.fillMaxWidth().offset(y = (-20).dp).height(20.dp).background(Brush.verticalGradient(listOf(Palette.Desk.copy(alpha = 0f), Palette.Desk))))
    }
}
