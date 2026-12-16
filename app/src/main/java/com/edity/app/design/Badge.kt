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
    val side = with(LocalDensity.current) { 19.sp.toDp() } // grows with the number, so it stays round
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
        Text(if (count > 9) "9+" else "$count", style = Type.Xs.semibold.tabular, color = Color.White)
    }
}

/** the same count in a row of text */
@Composable
fun CountMark(count: Int, modifier: Modifier = Modifier) {
    if (count <= 0) return
    Box(modifier.background(Palette.Alert, Corner.pill).sizeIn(minWidth = 22.dp, minHeight = 22.dp).padding(horizontal = 6.dp), contentAlignment = Alignment.Center) {
        Text(if (count > 99) "99+" else "$count", style = Type.Xs.semibold.tabular, color = Color.White)
    }
}
