package com.edity.app.make.studio

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import com.edity.app.design.Ground
import com.edity.app.design.Heading
import com.edity.app.design.LocalGround
import com.edity.app.design.LocalPageFrame
import com.edity.app.design.LocalSide
import com.edity.app.design.Motion
import com.edity.app.design.Palette
import com.edity.app.design.Sky
import com.edity.app.design.Space
import com.edity.app.design.SystemButtonsVeil
import com.edity.app.design.Type
import com.edity.app.design.semibold
import com.edity.app.design.sky
import com.edity.app.design.skyVeil
import com.edity.app.design.windowHeightDp

/**
 * The studio's page: the sky with what stands in it, and a white sheet that goes down to the end of the screen.
 * [bar] holds round buttons at the top. [bottom] is the one main action: fixed, or at the end of the sheet while
 * somebody types and on a phone held sideways, where it would cover what is being read.
 */
@Composable
internal fun SheetPage(
    head: @Composable ColumnScope.() -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    bar: (@Composable BoxScope.() -> Unit)? = null,
    bottom: (@Composable ColumnScope.() -> Unit)? = null,
    state: ScrollState = rememberScrollState(),
    gap: Dp = 20.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val top = WindowInsets.statusBars.union(WindowInsets.displayCutout).asPaddingValues().calculateTopPadding()
    val frame = LocalPageFrame.current
    val under = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + frame.below
    val low = typing() || windowHeightDp < 480
    // a camera at the side pushes the words in, the white goes on to the glass
    val sides = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal).asPaddingValues()
    val edge = max(sides.calculateLeftPadding(LayoutDirection.Ltr), sides.calculateRightPadding(LayoutDirection.Ltr))
    // a title on two lines makes the bar taller than its button
    var barTall by remember { mutableStateOf(0.dp) }
    val density = LocalDensity.current
    val veil by animateFloatAsState(if (state.value == 0) 0f else 1f, Motion.quick())
    Column(modifier.fillMaxSize().sky(Sky.Tall).windowInsetsPadding(WindowInsets.ime).padding(start = frame.beside)) {
        BoxWithConstraints(Modifier.weight(1f)) {
            val side = ((maxWidth - edge * 2 - Space.reading) / 2).coerceAtLeast(0.dp) + edge + Space.text
            Column(Modifier.fillMaxSize().verticalScroll(state)) {
                Column(Modifier.fillMaxWidth().padding(start = side, end = side, top = if (bar != null) (top + 68.dp).coerceAtLeast(barTall + 6.dp) else top + 10.dp), content = head)
                Column(
                    Modifier.fillMaxWidth().whiteDown().padding(start = side, end = side, top = 22.dp, bottom = 24.dp + if (bottom != null && !low) 0.dp else under),
                    verticalArrangement = Arrangement.spacedBy(gap),
                ) {
                    CompositionLocalProvider(LocalGround provides Ground.Card, LocalSide provides Space.text) {
                        content()
                        if (low) bottom?.invoke(this)
                    }
                }
            }
            if (bottom == null && frame.below == 0.dp) SystemButtonsVeil(Modifier.align(Alignment.BottomCenter))
            Box(Modifier.fillMaxWidth().onSizeChanged { barTall = with(density) { it.height.toDp() } }.skyVeil(Sky.Tall) { veil }.padding(top = top, bottom = 6.dp)) {
                if (bar != null) Box(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = side - Space.text + Space.screen), contentAlignment = Alignment.Center) {
                    if (title != null) Heading(title, Modifier.padding(horizontal = 58.dp), style = Type.Lg.semibold, align = TextAlign.Center, maxLines = 2)
                    bar()
                }
            }
        }
        if (bottom != null && !low) Box(Modifier.fillMaxWidth().background(Palette.Card), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier.widthIn(max = Space.reading).fillMaxWidth().padding(start = edge + Space.screen, end = edge + Space.screen, top = 2.dp, bottom = under + 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) { CompositionLocalProvider(LocalGround provides Ground.Card) { bottom() } }
            // what scrolls underneath fades out instead of being cut
            Spacer(Modifier.fillMaxWidth().offset(y = (-20).dp).height(20.dp).background(Brush.verticalGradient(listOf(Palette.Card.copy(alpha = 0f), Palette.Card))))
        }
    }
}

/** whether the keyboard is up */
@Composable
internal fun typing(): Boolean {
    val ime = WindowInsets.ime
    val density = LocalDensity.current
    return remember(ime, density) { derivedStateOf { ime.getBottom(density) > 0 } }.value
}

/** white with round upper corners, and white below it too when there is little on it */
private fun Modifier.whiteDown() = drawBehind {
    val r = 28.dp.toPx()
    drawRoundRect(Palette.Card, size = Size(size.width, size.height + 4000f), cornerRadius = CornerRadius(r, r))
}
