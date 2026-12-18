package com.edity.app.nav

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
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
import com.edity.app.design.raiseShadow
import com.edity.app.design.rememberBump

/** how much of a tab's first screen lies under the bar */
internal val TabBarSpace = 84.dp

/** takes the bar away while [on], on a tab's first screen that needs the room (a clip is being cut) */
@Composable
fun HideTabBar(on: Boolean = true) {
    val nav = LocalNav.current
    if (on) DisposableEffect(nav) {
        nav.barHides++
        onDispose { nav.barHides-- }
    }
}

@Composable
internal fun TabBar(nav: Nav, modifier: Modifier = Modifier) {
    val ime = WindowInsets.ime
    val density = LocalDensity.current
    val typing by remember(ime, density) { derivedStateOf { ime.getBottom(density) > 0 } }
    AnimatedVisibility(
        nav.front.depth == 0 && nav.barHides == 0 && !typing,
        modifier,
        enter = fadeIn(Motion.normal()) + slideInVertically(Motion.normal()) { it / 2 },
        exit = fadeOut(Motion.quick()) + slideOutVertically(Motion.normal()) { it / 2 },
    ) {
        // what scrolls underneath fades out instead of showing between the system's buttons
        val fade = Brush.verticalGradient(0f to Palette.Desk.copy(alpha = 0f), 0.55f to Palette.Desk.copy(alpha = 0.86f), 1f to Palette.Desk)
        BoxWithConstraints(Modifier.fillMaxWidth().background(fade), contentAlignment = Alignment.TopCenter) { Capsule(nav, if (maxWidth < 390.dp) Narrow else Wide) }
    }
}

internal fun Tab.spoken(count: Int?) = if (count != null && count > 0) "$label รอคุณ $count รายการ" else label

/** how the capsule is laid out: a phone of 360dp has less room than one of 400 */
private class Fit(val round: Dp, val gap: Dp, val edge: Dp, val inside: Dp, val star: Dp)
private val Wide = Fit(round = 52.dp, gap = 6.dp, edge = 7.dp, inside = 18.dp, star = 32.dp)
private val Narrow = Fit(round = 48.dp, gap = 4.dp, edge = 6.dp, inside = 12.dp, star = 28.dp)

@Composable
private fun Capsule(nav: Nav, fit: Fit) {
    Row(
        Modifier
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(start = 8.dp, end = 8.dp, bottom = 8.dp, top = 4.dp)
            .floatShadow(Corner.pill)
            .background(Brush.verticalGradient(listOf(Palette.Card, Palette.N50)), Corner.pill)
            .border(1.5.dp, Color.White, Corner.pill)
            .selectableGroup()
            .padding(fit.edge),
        horizontalArrangement = Arrangement.spacedBy(fit.gap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Tab.entries.forEach { tab ->
            val current = tab == nav.tab
            // the round ones are measured first, the named one gets what is left
            Place(tab, current, if (tab == Tab.Chat) Waiting.orders else 0, fit, if (current) Modifier.weight(1f, fill = false) else Modifier) { nav.openTab(tab) }
        }
    }
}

@Composable
private fun Place(tab: Tab, current: Boolean, count: Int?, fit: Fit, modifier: Modifier, onClick: () -> Unit) {
    val fill by animateColorAsState(if (current) Palette.Ink else Palette.Card, Motion.normal())
    Box(modifier) {
        Row(
            Modifier
                .raiseShadow(Corner.pill)
                .background(fill, Corner.pill)
                .press(Corner.pill, role = Role.Tab, onInk = current, onClick = onClick)
                .semantics {
                    selected = current
                    contentDescription = tab.spoken(count)
                }
                .height(fit.round)
                .widthIn(min = fit.round)
                .animateContentSize(Motion.normal())
                .padding(horizontal = if (current) fit.inside else 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (tab.icon != null) Duo(tab.icon, size = 24.dp, invert = current) else Star(size = if (current) fit.star else 42.dp)
            // large system text: the name gets smaller before it is cut
            if (current) BasicText(
                tab.label, style = Type.Row.medium.copy(color = Color.White), maxLines = 1, softWrap = false,
                autoSize = TextAutoSize.StepBased(minFontSize = with(LocalDensity.current) { 10.dp.toSp() }, maxFontSize = Type.Row.fontSize, stepSize = 0.5.sp),
            )
        }
        CountBadge(count ?: 0, Modifier.align(Alignment.TopEnd).offset(x = 4.dp, y = (-5).dp), rememberBump(count))
    }
}
