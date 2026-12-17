package com.edity.app.make.studio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.edity.app.design.EdityCard
import com.edity.app.design.Glyph
import com.edity.app.design.Heading
import com.edity.app.design.Palette
import com.edity.app.design.RoundIconButton
import com.edity.app.design.Sky
import com.edity.app.design.SkyBackground
import com.edity.app.design.Space
import com.edity.app.design.Star
import com.edity.app.design.SystemButtonsVeil
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.nav.LocalNav

/** One subject under a big น้อง Edity: working, sign in, credits, what went wrong. Leaving it stops nothing */
@Composable
internal fun CutStage(bob: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    val nav = LocalNav.current
    val top = WindowInsets.statusBars.union(WindowInsets.displayCutout).asPaddingValues().calculateTopPadding()
    val under = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    SkyBackground(Sky.Tall) {
        BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))) {
            val tall = maxHeight
            val room = tall - top - under - 16.dp
            val wide = maxWidth > maxHeight && maxHeight < 520.dp
            if (wide) Row(Modifier.fillMaxSize().padding(start = 24.dp, end = Space.screen), horizontalArrangement = Arrangement.spacedBy(24.dp), verticalAlignment = Alignment.CenterVertically) {
                Star(size = (tall * 0.56f).coerceAtMost(220.dp), bob = bob)
                Box(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()).padding(top = top + 64.dp, bottom = under + 16.dp), contentAlignment = Alignment.Center) { EdityCard(Modifier.widthIn(max = 520.dp), content = content) }
            } else Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = top, bottom = under + 16.dp, start = Space.screen, end = Space.screen).heightIn(min = room),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                // a short screen, or large words: the star gives way before the words and the buttons do
                val density = LocalDensity.current
                var card by remember { mutableStateOf(0.dp) }
                val full = if (tall < 720.dp || density.fontScale > 1.2f) tall * 0.15f else (tall * 0.27f).coerceAtMost(240.dp)
                val fits = full + 72.dp + card <= room
                val star = if (fits) full else (room - card - 28.dp).coerceIn(84.dp.coerceAtMost(full), full)
                Box(Modifier.padding(top = if (star < 130.dp || !fits) 12.dp else 56.dp, bottom = 16.dp)) { Star(size = star, bob = bob) }
                EdityCard(Modifier.widthIn(max = 520.dp).fillMaxWidth().onSizeChanged { card = with(density) { it.height.toDp() } }, padding = PaddingValues(22.dp), content = content)
            }
            SystemButtonsVeil(Modifier.align(Alignment.BottomCenter))
            RoundIconButton("ปิดหน้านี้", { nav.back() }, Modifier.align(Alignment.TopEnd).padding(top = top + 8.dp, end = Space.screen), glyph = Glyph.Close)
        }
    }
}

@Composable
internal fun StageWords(title: String, text: String?) {
    Heading(title, style = Type.Xl2)
    if (text != null) Text(text, Modifier.padding(top = 4.dp), style = Type.Sm, color = Palette.Ink2)
}

/** the buttons of a stage, one under the other */
@Composable
internal fun StageActions(content: @Composable ColumnScope.() -> Unit) =
    Column(Modifier.fillMaxWidth().padding(top = 18.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
