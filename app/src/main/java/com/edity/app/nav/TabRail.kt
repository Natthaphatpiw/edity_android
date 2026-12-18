package com.edity.app.nav

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.edity.app.core.Waiting
import com.edity.app.design.Corner
import com.edity.app.design.CountBadge
import com.edity.app.design.Duo
import com.edity.app.design.Motion
import com.edity.app.design.Palette
import com.edity.app.design.Star
import com.edity.app.design.Type
import com.edity.app.design.floatShadow
import com.edity.app.design.medium
import com.edity.app.design.press
import com.edity.app.design.rememberBump

/** how much of a tab's first screen the rail takes at the left */
internal val RailSpace = 104.dp

/** The same five tabs as [TabBar], down the left edge of a wide window. It covers nothing, so it stays while somebody types */
@Composable
internal fun TabRail(nav: Nav, wide: Boolean, modifier: Modifier = Modifier) {
    if (wide) AnimatedVisibility(
        nav.top.depth == 0 && nav.barHides == 0,
        // read before the page it belongs to
        modifier.semantics { isTraversalGroup = true; traversalIndex = -2f },
        enter = fadeIn(Motion.normal()) + slideInHorizontally(Motion.normal()) { -it / 2 },
        exit = fadeOut(Motion.quick()) + slideOutHorizontally(Motion.normal()) { -it / 2 },
    ) {
        Column(
            Modifier
                .windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout))
                .padding(start = 12.dp, top = 8.dp, bottom = 8.dp)
                .floatShadow(Corner.card)
                .background(Brush.verticalGradient(listOf(Palette.Card, Palette.N50)), Corner.card)
                .border(1.5.dp, Color.White, Corner.card)
                .clip(Corner.card)
                .selectableGroup()
                .verticalScroll(rememberScrollState())
                .padding(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) { Tab.entries.forEach { tab -> Place(tab, tab == nav.tab, if (tab == Tab.Chat) Waiting.orders else 0) { nav.openTab(tab) } } }
    }
}

@Composable
private fun Place(tab: Tab, current: Boolean, count: Int?, onClick: () -> Unit) {
    val fill by animateColorAsState(if (current) Palette.Ink else Palette.Ink.copy(alpha = 0f), Motion.normal())
    Column(
        Modifier
            .width(72.dp)
            .heightIn(min = 60.dp)
            .background(fill, Corner.inner)
            .press(Corner.inner, role = Role.Tab, onInk = current, onClick = onClick)
            .semantics { selected = current; contentDescription = tab.spoken(count) }
            .padding(horizontal = 4.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(Modifier.size(30.dp), contentAlignment = Alignment.Center) {
            if (tab.icon != null) Duo(tab.icon, size = 24.dp, invert = current) else Star(size = 30.dp)
            CountBadge(count ?: 0, Modifier.align(Alignment.TopEnd).offset(x = 8.dp, y = (-4).dp), rememberBump(count))
        }
        // large system text: the name gets no wider than its place
        BasicText(
            tab.label, Modifier.clearAndSetSemantics { }, style = Type.Xs.medium.copy(color = if (current) Color.White else Palette.Ink), maxLines = 1, softWrap = false,
            autoSize = TextAutoSize.StepBased(minFontSize = with(LocalDensity.current) { 12.dp.toSp() }, maxFontSize = Type.Xs.fontSize, stepSize = 0.5.sp),
        )
    }
}
