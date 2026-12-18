package com.edity.app.hub.planner

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.edity.app.core.media.activity
import com.edity.app.core.store.Store
import com.edity.app.design.BackHandler
import com.edity.app.design.Corner
import com.edity.app.design.Glyph
import com.edity.app.design.Icon
import com.edity.app.design.InOverlay
import com.edity.app.design.Palette
import com.edity.app.design.Space
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.WhiteBarMarks
import com.edity.app.design.medium
import com.edity.app.design.press
import com.edity.app.design.semibold
import com.edity.app.design.tabular
import kotlinx.coroutines.delay

private var prompterSpeed by Store.number("prompter.speed", 5)
private var prompterSize by Store.number("prompter.size", 36)
private var prompterMirror by Store.flag("prompter.mirror", false)

/** The script in large letters over the whole screen, moving by itself while the creator films. The phone does not go dark meanwhile */
@Composable
fun Teleprompter(paragraphs: List<String>, onClose: () -> Unit) = InOverlay {
    BackHandler(onBack = onClose)
    FilmingWindow()
    WhiteBarMarks()
    var speed by remember { mutableIntStateOf(prompterSpeed.toInt()) }
    var size by remember { mutableIntStateOf(prompterSize.toInt()) }
    var mirror by remember { mutableStateOf(prompterMirror) }
    var running by remember { mutableStateOf(false) }
    var count by remember { mutableIntStateOf(0) }
    /** how far the text has moved, in pixels */
    var place by remember { mutableFloatStateOf(0f) }
    var height by remember { mutableIntStateOf(0) }
    var held by remember { mutableStateOf(false) }
    val density = LocalDensity.current
    val moving = running && count == 0 && !held

    LaunchedEffect(running) { if (running) { count = 3; while (count > 0) { delay(1000); count-- } } else count = 0 }
    LaunchedEffect(moving, speed, size) {
        if (!moving) return@LaunchedEffect
        // letters a second, near how fast a Thai review is spoken
        val rate = with(density) { (speed * size * 0.16f).dp.toPx() }
        var last = withFrameNanos { it }
        while (true) withFrameNanos { now ->
            place += (now - last) / 1e9f * rate
            last = now
            if (place >= height) { place = height.toFloat(); running = false }
        }
    }
    fun toggle() { if (!running && place >= height) place = 0f; running = !running }
    fun grow(to: Int) {
        val next = to.coerceIn(20, 80)
        // the same words stay at the reading line
        place *= next.toFloat() * next / (size * size)
        size = next
        prompterSize = next.toLong()
    }

    Column(Modifier.fillMaxSize().background(Palette.Ink)) {
        BoxWithConstraints(
            Modifier.weight(1f).fillMaxWidth().clipToBounds()
                .draggable(rememberDraggableState { place = (place - it).coerceIn(0f, height.toFloat()) }, Orientation.Vertical, onDragStarted = { held = true }, onDragStopped = { held = false })
                .clickable(null, null, onClickLabel = if (running) "หยุด" else "เริ่ม", onClick = ::toggle),
            contentAlignment = Alignment.TopCenter,
        ) {
            val start = constraints.maxHeight * 0.28f
            val letters = Type.Xl3.copy(fontSize = with(density) { size.dp.toSp() }, lineHeight = with(density) { (size * 1.45f).dp.toSp() })
            Column(
                Modifier.wrapContentHeight(Alignment.Top, unbounded = true).widthIn(max = 860.dp).fillMaxWidth().padding(horizontal = 24.dp)
                    .onSizeChanged { height = it.height }.graphicsLayer { translationY = start - place; scaleX = if (mirror) -1f else 1f },
                verticalArrangement = Arrangement.spacedBy((size * 0.9f).dp),
            ) { paragraphs.forEach { Text(it, Modifier.fillMaxWidth(), style = letters, color = Palette.Card, align = TextAlign.Center) } }
            if (count > 0) Box(Modifier.matchParentSize().background(Palette.Ink.copy(alpha = 0.6f)), contentAlignment = Alignment.Center) { Text("$count", style = Type.Xl3.copy(fontSize = with(density) { 112.dp.toSp() }, lineHeight = with(density) { 140.dp.toSp() }), color = Palette.Card) }
            PrompterButton("ปิด", Glyph.Close, Modifier.align(Alignment.TopEnd).windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.End)).padding(12.dp), onClick = onClose)
        }
        Column(
            Modifier.align(Alignment.CenterHorizontally).windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)).widthIn(max = Space.reading).padding(horizontal = Space.screen, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                PrompterButton("กลับไปต้นบท", Glyph.Refresh) { running = false; place = 0f }
                Row(
                    Modifier.weight(1f).background(Palette.Card, Corner.pill).press(Corner.pill, onClick = ::toggle).heightIn(min = 56.dp).padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically,
                ) { Icon(if (running) Glyph.Pause else Glyph.Play, size = 20.dp); Text(if (running) "หยุด" else "เริ่ม", style = Type.Lg.semibold) }
                Text(
                    "กลับด้าน", Modifier.background(if (mirror) Palette.Card else Palette.N700, Corner.pill).press(Corner.pill, label = "กลับด้านสำหรับกระจก", onInk = !mirror) { mirror = !mirror; prompterMirror = mirror }
                        .semantics { selected = mirror }.heightIn(min = 48.dp).wrapContentHeight().padding(horizontal = 14.dp),
                    style = Type.Sm.medium, color = if (mirror) Palette.Ink else Palette.Card,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PrompterStep("ความเร็ว", speed, Modifier.weight(1f)) { speed = (speed + it).coerceIn(1, 14); prompterSpeed = speed.toLong() }
                PrompterStep("ตัวหนังสือ", size, Modifier.weight(1f)) { grow(size + it * 4) }
            }
        }
    }
}

@Composable
private fun PrompterButton(label: String, glyph: Glyph, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(modifier.size(48.dp).background(Palette.N700, Corner.pill).press(Corner.pill, onInk = true, onClick = onClick).semantics { contentDescription = label }, contentAlignment = Alignment.Center) { Icon(glyph, size = 20.dp, tint = Palette.Card) }
}

@Composable
private fun PrompterStep(title: String, value: Int, modifier: Modifier, by: (Int) -> Unit) {
    Row(modifier.background(Palette.N700, Corner.pill).heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) {
        PrompterButton("ลด$title", Glyph.Minus) { by(-1) }
        Column(Modifier.weight(1f).semantics(mergeDescendants = true) { }, horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, style = Type.Xs, color = Palette.N300, maxLines = 1)
            Text("$value", style = Type.Base.semibold.tabular, color = Palette.Card)
        }
        PrompterButton("เพิ่ม$title", Glyph.Plus) { by(1) }
    }
}

/** screen on, status bar away, for as long as this is shown */
@Composable
private fun FilmingWindow() {
    val view = LocalView.current
    val window = LocalContext.current.activity.window
    DisposableEffect(view) {
        view.keepScreenOn = true
        val bars = WindowCompat.getInsetsController(window, view)
        bars.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        bars.hide(WindowInsetsCompat.Type.statusBars())
        onDispose { view.keepScreenOn = false; bars.show(WindowInsetsCompat.Type.statusBars()) }
    }
}
