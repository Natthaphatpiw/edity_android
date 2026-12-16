package com.edity.app.editor.chat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.edity.app.design.Corner
import com.edity.app.design.Glyph
import com.edity.app.design.Icon
import com.edity.app.design.Palette
import com.edity.app.design.Star
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.floatShadow
import com.edity.app.design.kept
import com.edity.app.design.press
import com.edity.app.editor.room.EditorModel
import com.edity.app.editor.room.EditorPanel
import kotlin.math.max
import kotlin.math.roundToInt

private val Side = 64.dp

/** น้อง Edity over the picture: a tap opens the conversation, a drag puts it elsewhere. Now and then it tells one thing worth knowing; [quiet] while the picture is looked at closely */
@Composable
internal fun ChatCall(model: EditorModel, chat: EditorChat, exported: Boolean, quiet: Boolean, modifier: Modifier = Modifier) {
    val tips = remember(model) { EditorTips() }
    val sent by rememberUpdatedState(exported)
    LaunchedEffect(tips, EditorTips.off) { if (!EditorTips.off) tips.run(model, chat) { sent } }
    if (model.panel == EditorPanel.Chat || model.playing && !chat.busy) return
    // shares of the room left, from the lower right corner
    var x by rememberSaveable { mutableFloatStateOf(0f) }
    var y by rememberSaveable { mutableFloatStateOf(0f) }
    BoxWithConstraints(modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val (w, h) = with(density) { max(1f, (maxWidth - Side).toPx()) to max(1f, (maxHeight - Side).toPx()) }
        val high = y > 0.5f
        Box(Modifier.align(Alignment.BottomEnd).offset { IntOffset((-x * w).roundToInt(), (-y * h).roundToInt()) }) {
            Call(chat, Modifier.pointerInput(w, h) { detectDragGestures { c, d -> c.consume(); x = (x - d.x / w).coerceIn(0f, 1f); y = (y - d.y / h).coerceIn(0f, 1f) } }) { model.panel = EditorPanel.Chat }
        }
        val tip = tips.now?.takeIf { !model.playing && !chat.busy && !quiet && model.panel == EditorPanel.Timeline }
        val shown = kept(tip)
        AnimatedVisibility(
            tip != null, Modifier.align(if (high) Alignment.TopEnd else Alignment.BottomEnd).offset { IntOffset(0, ((if (high) 1 - y else -y) * h).roundToInt() + (if (high) 1 else -1) * Side.roundToPx()) }.padding(end = 4.dp),
            enter = fadeIn() + slideInVertically { it / 8 }, exit = fadeOut(),
        ) { if (shown != null) Bubble(shown, tips::close) { EditorTips.turn(true) } }
    }
}

@Composable
private fun Call(chat: EditorChat, modifier: Modifier, onOpen: () -> Unit) = Box(
    modifier.size(Side).press(Corner.pill, onClick = onOpen)
        .semantics { contentDescription = "น้อง Edity ผู้ช่วยตัดต่อ กดเพื่อเปิดแชต"; if (chat.busy) stateDescription = if (chat.questions == null) "กำลังทำตามที่ขอ" else "มีคำถาม" }
        .then(if (!chat.busy) Modifier else Modifier.padding(4.dp).floatShadow(Corner.pill).background(Palette.Card, Corner.pill).drawWithContent {
            drawContent()
            val line = 3.dp.toPx()
            drawArc(Palette.SkyDeep, -90f, 360f * max(0.03f, chat.shown), false, Offset(line / 2, line / 2), Size(size.width - line, size.height - line), style = Stroke(line, cap = StrokeCap.Round))
        }),
    contentAlignment = Alignment.Center,
) { Star(size = if (chat.busy) 40.dp else 50.dp) }

@Composable
private fun Bubble(text: String, onClose: () -> Unit, onNever: () -> Unit) = Row(Modifier.widthIn(max = 280.dp).floatShadow(Corner.inner).background(Palette.Card, Corner.inner).padding(start = 14.dp), verticalAlignment = Alignment.Top) {
    Column(Modifier.weight(1f, fill = false).padding(top = 12.dp), Arrangement.spacedBy(0.dp)) {
        Text(text, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = Type.Sm)
        Text("ไม่ต้องแสดงเกร็ดอีก", Modifier.press(Corner.tag, onClick = onNever).padding(vertical = 14.dp), style = Type.Xs.copy(textDecoration = TextDecoration.Underline), color = Palette.Ink2)
    }
    Box(Modifier.size(48.dp).press(Corner.pill, onClick = onClose).semantics { contentDescription = "ปิดเกร็ดนี้" }, contentAlignment = Alignment.Center) { Icon(Glyph.Close, size = 14.dp, tint = Palette.Ink2) }
}
