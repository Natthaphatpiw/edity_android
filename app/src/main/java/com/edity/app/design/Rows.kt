package com.edity.app.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * One line of a list inside a card: an icon tile or a picture, the name, one line of help, and a value or
 * control at the right. With [onClick] the whole row is the target and ends in a chevron.
 * Put a [Hairline] between two rows.
 */
@Composable
fun ListRow(
    title: String,
    modifier: Modifier = Modifier,
    sub: String? = null,
    icon: DuoIcon? = null,
    media: (@Composable () -> Unit)? = null,
    value: String? = null,
    badge: Int? = 0,
    chevron: Boolean? = null,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.pressRow(enabled, onClick = onClick) else Modifier.semantics(mergeDescendants = true) {})
            .heightIn(min = 60.dp)
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (media != null) media() else if (icon != null) IconTile(icon)
        Column(Modifier.weight(1f)) {
            Text(title, style = Type.Base.medium)
            if (sub != null) Text(sub, style = Type.Sm, color = Palette.Ink2)
        }
        if (value != null) Text(value, Modifier.widthIn(max = 160.dp), style = Type.Sm.tabular, color = Palette.Ink2)
        CountMark(badge)
        trailing?.invoke()
        if (chevron ?: (onClick != null && trailing == null)) Icon(Glyph.Next, size = 18.dp, tint = Palette.N400)
    }
}

/** a two-tone icon on its quiet square */
@Composable
fun IconTile(icon: DuoIcon, modifier: Modifier = Modifier, size: Dp = 44.dp) {
    val fill = if (LocalGround.current == Ground.Card) Palette.N100 else Palette.Card
    Box(modifier.size(size).background(fill, Corner.tile), contentAlignment = Alignment.Center) { Duo(icon, size = size * 0.52f) }
}

/** name on the left, value on the right: prices, a summary read back. [strong] for the total */
@Composable
fun PairRow(name: String, value: String, modifier: Modifier = Modifier, strong: Boolean = false) {
    Row(modifier.fillMaxWidth().semantics(mergeDescendants = true) {}.padding(vertical = 7.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        val style = if (strong) Type.Base else Type.Sm
        Text(name, Modifier.weight(1f).alignByBaseline(), style = if (strong) style.medium else style, color = if (strong) Palette.Ink else Palette.Ink2)
        NumberText(value, Modifier.alignByBaseline(), style = if (strong) style.semibold else style.medium)
    }
}
