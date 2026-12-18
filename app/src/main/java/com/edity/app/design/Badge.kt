package com.edity.app.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** the red waiting count on a round button or a tab. Nothing is drawn at zero; the button's label says the number to TalkBack */
@Composable
fun CountBadge(count: Int, modifier: Modifier = Modifier) {
    if (count <= 0) return
    // grows with the reader's text, but not so far that it hides the icon it sits on; the label says the number
    val density = LocalDensity.current
    val size = with(density) { minOf(Type.Xs.fontSize.toDp(), 15.dp) }
    val side = size * 1.58f
    Box(
        modifier
            .offset(x = 3.dp, y = (-3).dp)
            .background(Color.White, Corner.pill)
            .padding(2.dp)
            .background(Palette.Alert, Corner.pill)
            .sizeIn(minWidth = side, minHeight = side)
            .padding(horizontal = 5.dp)
            .clearAndSetSemantics { },
        contentAlignment = Alignment.Center,
    ) {
        Text(if (count > 9) "9+" else "$count", style = Type.Xs.semibold.tabular.copy(fontSize = with(density) { size.toSp() }, lineHeight = with(density) { (size * 1.5f).toSp() }), color = Color.White)
    }
}

/** the same count in a row of text. [orMore] when only so many could be counted: "30+" */
@Composable
fun CountMark(count: Int, modifier: Modifier = Modifier, orMore: Boolean = false) {
    if (count <= 0) return
    val side = maxOf(22.dp, with(LocalDensity.current) { 19.sp.toDp() }) // stays round in large text
    Box(modifier.background(Palette.Alert, Corner.pill).sizeIn(minWidth = side, minHeight = side).padding(horizontal = 6.dp), contentAlignment = Alignment.Center) {
        Text(if (count > 99) "99+" else if (orMore) "$count+" else "$count", style = Type.Xs.semibold.tabular, color = Color.White)
    }
}
