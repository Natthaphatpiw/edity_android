package com.edity.app.design

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/**
 * A white card on the ground. It holds one subject; part things inside with [Hairline] or [Fill].
 * It fills the width it is given; in a row that scrolls give it a `width`. Never put a card inside a card. With [onClick] the whole card is the target.
 */
@Composable
fun EdityCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    label: String? = null,
    padding: PaddingValues = PaddingValues(Space.card),
    shape: Shape = Corner.card,
    content: @Composable ColumnScope.() -> Unit,
) = CardBox(modifier, listOf(Palette.Card, Palette.CardEnd), Ground.Card, onClick, label, padding, shape, content)

/** the same card going to sky blue: money, Safe Pay, or the one offer of a page. At most one on a screen */
@Composable
fun SkyCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    label: String? = null,
    padding: PaddingValues = PaddingValues(Space.card),
    content: @Composable ColumnScope.() -> Unit,
) = CardBox(modifier, listOf(Palette.Card, Palette.SkyCardEnd), Ground.SkyCard, onClick, label, padding, Corner.card, content)

@Composable
private fun CardBox(
    modifier: Modifier,
    fill: List<Color>,
    ground: Ground,
    onClick: (() -> Unit)?,
    label: String?,
    padding: PaddingValues,
    shape: Shape,
    content: @Composable ColumnScope.() -> Unit,
) {
    CompositionLocalProvider(LocalGround provides ground, LocalSide provides padding.calculateStartPadding(LayoutDirection.Ltr)) {
        Column(
            modifier
                .fillMaxWidth()
                .cardShadow(shape)
                .background(Brush.verticalGradient(fill), shape)
                .border(1.5.dp, Color.White, shape)
                .then(if (onClick != null) Modifier.press(shape, label = label, onClick = onClick) else Modifier)
                .padding(padding),
            content = content,
        )
    }
}

/** the first line of a card, or of a block on the ground: what it is, and one link or control at the right */
@Composable
fun CardHead(title: String, modifier: Modifier = Modifier, sub: String? = null, action: (@Composable () -> Unit)? = null) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Heading(title)
            if (sub != null) Text(sub, style = Type.Sm, color = Palette.Ink2)
        }
        action?.invoke()
    }
}

/** "ดูทั้งหมด" at the right of a [CardHead] */
@Composable
fun MoreLink(onClick: () -> Unit, text: String = "ดูทั้งหมด") = LinkButton(text, onClick, Modifier.offset(x = 8.dp)) // its room to press reaches past the edge, its words end on it

/** parts two things inside a card */
@Composable
fun Hairline(modifier: Modifier = Modifier) = Spacer(modifier.fillMaxWidth().height(1.dp).background(Palette.Line))

/** a quiet grey plate inside a card */
@Composable
fun Fill(modifier: Modifier = Modifier, padding: PaddingValues = PaddingValues(16.dp), content: @Composable ColumnScope.() -> Unit) =
    CompositionLocalProvider(LocalGround provides Ground.SkyCard) {
        Column(modifier.fillMaxWidth().background(Palette.N100, Corner.inner).padding(padding), content = content)
    }
