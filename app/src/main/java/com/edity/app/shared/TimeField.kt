package com.edity.app.shared

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import com.edity.app.core.upload.text
import com.edity.app.design.BottomSheet
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.Corner
import com.edity.app.design.Labelled
import com.edity.app.design.NumberText
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.Text
import com.edity.app.design.Type
import kotlinx.coroutines.launch

/** A time of day, "18:30"; can be left empty */
@Composable
fun TimeField(label: String, time: String?, onPick: (String?) -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    var open by rememberSaveable { mutableStateOf(false) }
    Labelled(label, modifier = modifier) { FieldFace(time.orEmpty(), { open = true }, label, empty = "ไม่ระบุ", enabled = enabled) }
    BottomSheet(
        open, { open = false }, label,
        bottom = if (time == null) null else ({ PillButton("ไม่ระบุเวลา", { open = false; onPick(null) }, Modifier.fillMaxWidth(), kind = ButtonKind.Line) }),
    ) {
        val start = remember(open) { (time ?: "18:00").split(":").mapNotNull { it.toIntOrNull() }.takeIf { it.size >= 2 } ?: listOf(18, 0) }
        val hour = rememberWheel(start[0], 24)
        val minute = rememberWheel(start[1] / 5, 12)
        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Wheel("ชั่วโมง", hour, 24) { it.toString().padStart(2, '0') }
            Text(":", Modifier.padding(horizontal = 10.dp), style = Type.Xl2)
            Wheel("นาที", minute, 12) { (it * 5).toString().padStart(2, '0') }
        }
        PillButton("ตกลง", {
            open = false
            onPick("${hour.firstVisibleItemIndex.toString().padStart(2, '0')}:${(minute.firstVisibleItemIndex * 5).toString().padStart(2, '0')}")
        }, Modifier.fillMaxWidth().padding(top = 14.dp), size = ButtonSize.Large)
    }
}

@Composable
private fun rememberWheel(at: Int, count: Int) = rememberLazyListState(at.coerceIn(0, count - 1))

/** figures that roll past a grey band and stop on one */
@Composable
private fun Wheel(label: String, state: LazyListState, count: Int, text: (Int) -> String) {
    val scope = rememberCoroutineScope()
    Box(
        Modifier.width(104.dp).height(WheelRow * 3).semantics {
            contentDescription = label
            stateDescription = text(state.firstVisibleItemIndex)
            customActions = listOf(
                CustomAccessibilityAction("เพิ่ม$label") { scope.launch { state.animateScrollToItem((state.firstVisibleItemIndex + 1).coerceAtMost(count - 1)) }; true },
                CustomAccessibilityAction("ลด$label") { scope.launch { state.animateScrollToItem((state.firstVisibleItemIndex - 1).coerceAtLeast(0)) }; true },
            )
        },
        contentAlignment = Alignment.Center,
    ) {
        Spacer(Modifier.fillMaxWidth().height(WheelRow).background(Palette.N100, Corner.field))
        LazyColumn(Modifier.fillMaxSize(), state, contentPadding = PaddingValues(vertical = WheelRow), flingBehavior = rememberSnapFlingBehavior(state)) {
            items(count) { i ->
                val on by remember(state, i) { derivedStateOf { i == state.firstVisibleItemIndex } }
                Box(Modifier.fillMaxWidth().height(WheelRow).clickable(null, null) { scope.launch { state.animateScrollToItem(i) } }.clearAndSetSemantics { }, contentAlignment = Alignment.Center) {
                    NumberText(text(i), style = if (on) Type.Xl2 else Type.Lg, color = if (on) Palette.Ink else Palette.N400)
                }
            }
        }
    }
}

private val WheelRow = 56.dp
