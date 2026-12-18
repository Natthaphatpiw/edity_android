package com.edity.app.design

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.number
import com.edity.app.core.state.GoesOn
import kotlinx.coroutines.flow.first

/**
 * The end of a list that comes in pages: reads the next page when it is less than a screen away, shows that it is
 * loading, and after a failure a button to go on. Nothing once every row is here.
 *
 * It stands after the rows anywhere: in a card, a sheet, a form. In a list of its own, use [moreRows].
 */
@Composable
fun MoreRows(list: GoesOn, modifier: Modifier = Modifier) {
    if (list.next == null) return
    var near by remember { mutableStateOf(false) }
    val window = LocalWindowInfo.current.containerSize
    val ahead = with(LocalDensity.current) { 600.dp.toPx() }
    LaunchedEffect(list, list.next, list.loading, list.stuck) {
        if (list.loading || list.stuck != null) return@LaunchedEffect
        withFrameNanos { } // the rows that just came have pushed this down
        snapshotFlow { near }.first { it }
        list.more()
    }
    Box(
        modifier.fillMaxWidth().widthIn(min = 64.dp).heightIn(min = 56.dp).onGloballyPositioned {
            val at = it.positionInWindow()
            // not once somebody went past it: rows that come above them would push away what they look at
            near = at.y < window.height + ahead && at.x < window.width + ahead && at.y + it.size.height > 0 && at.x + it.size.width > 0
        },
        contentAlignment = Alignment.Center,
    ) {
        if (list.stuck != null) PillButton("โหลดต่อไม่ได้ ลองใหม่", { list.more() }, Modifier.padding(vertical = 4.dp), kind = ButtonKind.Line, glyph = Glyph.Refresh)
        else if (list.adding) Spinner(Modifier.semantics { contentDescription = "กำลังโหลดเพิ่ม" })
    }
}

/** how many there are in the whole list, above its first row */
@Composable
fun HowMany(n: Int, unit: String, modifier: Modifier = Modifier) {
    if (n > 0) NumberText("${number(n.toDouble())} $unit", modifier.padding(horizontal = 4.dp), style = Type.Sm, color = Palette.Ink2)
}

/** [MoreRows] as the last item of a list that scrolls by itself */
fun LazyListScope.moreRows(list: GoesOn, modifier: Modifier = Modifier, key: Any = "more") {
    if (list.next != null) item(key = key, contentType = "more") { MoreRows(list, modifier) }
}
