package com.edity.app.make.studio

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.clock
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.Corner
import com.edity.app.design.Glyph
import com.edity.app.design.Ground
import com.edity.app.design.LocalGround
import com.edity.app.design.Motion
import com.edity.app.design.NumberText
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.ProgressBar
import com.edity.app.design.RoundIconButton
import com.edity.app.design.Spinner
import com.edity.app.design.Text
import com.edity.app.design.Tick
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.make.cut.Cut
import com.edity.app.make.cut.CutLine
import com.edity.app.make.cut.StepState
import kotlin.random.Random
import kotlinx.coroutines.delay

/** the wait: how far it is, what is being done, a tip to read */
@Composable
internal fun CuttingView() = CutStage(bob = true) {
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        NumberText("กำลังตัดคลิปให้ ${(Cut.shown * 100).toInt()}%", Modifier.weight(1f).alignByBaseline(), style = Type.Xl2)
        Elapsed(Modifier.alignByBaseline())
    }
    val wait = if (Cut.resumed) "ทำต่อจากที่ค้างไว้ ขั้นที่เสร็จแล้วไม่คิดเครดิตซ้ำ" else if (Cut.keeping) "ใช้เวลาราว 1 ถึง 3 นาที ถ้าปิดแอปไปก่อน เปิดใหม่แล้ว Edity ทำต่อให้" else "ใช้เวลาราว 1 ถึง 3 นาที ปิดหน้านี้ไปใช้ส่วนอื่นของแอปได้ แต่อย่าเพิ่งปิดแอป"
    Text(wait, Modifier.padding(top = 4.dp, bottom = 14.dp), style = Type.Sm, color = Palette.Ink2)
    ProgressBar(Cut.shown)
    Column(Modifier.padding(vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { Cut.lines.forEach { StepLine(it) } }
    TipCard(Cut.run)
    PillButton("ยกเลิก", Cut::cancel, Modifier.fillMaxWidth().padding(top = 14.dp), kind = ButtonKind.Line, size = ButtonSize.Large)
}

@Composable
private fun StepLine(line: CutLine) {
    val waits = line.state == StepState.Waiting
    Row(
        Modifier.semantics(mergeDescendants = true) { stateDescription = when (line.state) { StepState.Done -> "เสร็จแล้ว"; StepState.Running -> "กำลังทำ"; StepState.Waiting -> "รอ" } },
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) { if (line.state == StepState.Running) Spinner(size = 20.dp) else Tick(done = !waits) }
        Text(line.text, style = if (waits) Type.Base else Type.Base.medium, color = if (waits) Palette.Ink2 else Palette.Ink)
    }
}

@Composable
private fun Elapsed(modifier: Modifier) {
    val began = Cut.startedAt
    val seconds by produceState(0.0, began) { while (true) { value = ((System.currentTimeMillis() - began) / 1000.0).coerceAtLeast(0.0); delay(500) } }
    NumberText(clock(seconds), modifier.clearAndSetSemantics { }, style = Type.Sm, color = Palette.Ink2)
}

/** One tip at a time. A press goes to the next, else it changes by itself after twenty seconds */
@Composable
private fun TipCard(run: Int) {
    val tips = remember(run) { CutTips.shuffled().take(Random.nextInt(3, 5)) }
    var at by remember(run) { mutableIntStateOf(0) }
    LaunchedEffect(run, at) { delay(20_000); at = (at + 1) % tips.size }
    Row(Modifier.fillMaxWidth().background(Palette.N100, Corner.inner).padding(start = 16.dp, end = 10.dp, top = 10.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            NumberText("เกร็ดระหว่างรอ ${at + 1}/${tips.size}", style = Type.Sm, color = Palette.Ink2)
            Crossfade(at, animationSpec = Motion.normal()) { Text(tips[it].replace(" ๆ", "\u00A0ๆ"), Modifier.fillMaxWidth(), minLines = 2) }
        }
        CompositionLocalProvider(LocalGround provides Ground.Desk) { RoundIconButton("เกร็ดถัดไป", { at = (at + 1) % tips.size }, glyph = Glyph.Next) }
    }
}
