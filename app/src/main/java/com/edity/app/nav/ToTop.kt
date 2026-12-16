package com.edity.app.nav

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

/** On a tab's first screen: a tap on the tab that is already open scrolls [list] to the top */
@Composable
fun ToTopOnTap(list: LazyListState) {
    val taps = LocalNav.current.homeTaps
    var seen by remember { mutableIntStateOf(taps) }
    LaunchedEffect(taps) {
        if (taps != seen) list.animateScrollToItem(0)
        seen = taps
    }
}
