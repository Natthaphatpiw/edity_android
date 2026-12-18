package com.edity.app.editor.room

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.edity.app.core.media.activity
import com.edity.app.core.session.Session
import com.edity.app.core.state.retain
import com.edity.app.design.BackHandler
import com.edity.app.design.Corner
import com.edity.app.design.Ground
import com.edity.app.design.LocalGround
import com.edity.app.design.Palette
import com.edity.app.design.Sky
import com.edity.app.design.WhiteBarMarks
import com.edity.app.design.cardShadow
import com.edity.app.design.sky
import com.edity.app.editor.chat.ChatCall
import com.edity.app.editor.chat.EditorChat
import com.edity.app.editor.panels.PictureMaker
import com.edity.app.editor.stage.Stage
import com.edity.app.editor.stage.StageState
import com.edity.app.editor.timeline.ClipActions
import com.edity.app.editor.timeline.TimelineBox
import com.edity.app.editor.timeline.TimelineState
import com.edity.app.nav.EditorRoute
import com.edity.app.nav.LocalNav
import com.edity.app.shared.KeepScreenOn
import kotlinx.coroutines.launch

/** The room itself: the picture, the timeline or a tool, and the tools along the bottom. Wide screens put the picture beside the timeline */
@Composable
internal fun EditorRoom(model: EditorModel, words: String?) {
    val nav = LocalNav.current
    val view = LocalView.current
    val stage = remember(model) { StageState() }
    val timeline = remember(model) { TimelineState() }
    val chat = retain("editor-chat", model) { EditorChat(it, model) }
    val maker = retain("editor-pictures", model) { PictureMaker(it, model) }
    val filler = retain("editor-gaps", model) { GapFiller(it, model) }
    val dock = rememberScrollState()
    var full by rememberSaveable { mutableStateOf(false) }
    var told by rememberSaveable { mutableStateOf(false) }
    var exported by rememberSaveable { mutableStateOf(false) }

    DisposableEffect(model, view) {
        model.buzz = { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
        onDispose { model.buzz = {} }
    }
    LaunchedEffect(Unit) {
        if (told) return@LaunchedEffect
        told = true
        if (!words.isNullOrBlank()) { chat.draft = words; model.panel = EditorPanel.Chat }
    }
    // what น้อง Edity was doing on this project goes on
    LaunchedEffect(chat) { model.catchUp(); chat.goOn() }
    LaunchedEffect(maker, Session.user?.id) { maker.goOn() }
    SoundBreaks(model)
    GapSheet(model, filler)
    KeepScreenOn(model.playing || chat.busy)
    WholeScreen(full)
    BackHandler(model.panel != EditorPanel.Timeline) { model.endGesture(); model.panel = EditorPanel.Timeline }
    BackHandler(full) { full = false }

    val ime = WindowInsets.ime
    val density = LocalDensity.current
    val keyboard by remember(ime, density) { derivedStateOf { ime.getBottom(density) > 0 } }
    // the keyboard leaves little: the picture and the tool keep it
    val tight = keyboard && !full && model.panel != EditorPanel.Timeline

    val toExport = { model.pause(); exported = true; model.scope.launch { model.saved(); nav.open(EditorRoute.Export(model.project.id)) }; Unit }
    BoxWithConstraints(Modifier.fillMaxSize().editorKeys(model, stage, timeline, { full = !full }, toExport).then(if (full) Modifier.background(Palette.Ink) else Modifier.sky(Sky.Short))) {
        val (w, h) = maxWidth to maxHeight
        val wide = w > h || w >= 700.dp
        Column(Modifier.fillMaxSize().then(if (full) Modifier else Modifier.windowInsetsPadding(WindowInsets.safeDrawing))) {
            if (!full && !tight) EditorTopBar(
                model,
                // the list takes this room's place: a project is never open twice, nor deleted while it is open
                onProjects = { if (nav.behind?.route == EditorRoute.Projects) nav.back() else nav.replace(EditorRoute.Projects) },
                onExport = toExport,
                onClose = { nav.back() },
            )
            val picture: @Composable (Modifier) -> Unit = { mod ->
                Column(mod) {
                    Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = if (full) 0.dp else 12.dp, vertical = if (full) 0.dp else 4.dp)) {
                        Stage(model, stage, full, Modifier.fillMaxSize())
                        if (!full && !tight) ChatCall(model, chat, exported, quiet = !stage.fits)
                        if (!full) GapNote(model, Modifier.align(Alignment.TopCenter))
                    }
                    if (!tight) PlayerBar(model, full, { full = it })
                }
            }
            val lower: @Composable (Modifier, Modifier) -> Unit = { mod, card -> LowerHalf(model, timeline, chat, maker, dock, tight, mod, card) }
            when {
                full -> picture(Modifier.weight(1f))
                wide -> Row(Modifier.weight(1f)) {
                    picture(Modifier.weight(0.46f).fillMaxHeight())
                    lower(Modifier.weight(0.54f).fillMaxHeight().padding(top = 4.dp), Modifier.weight(1f))
                }
                else -> {
                    picture(Modifier.weight(1f))
                    lower(Modifier, if (tight) Modifier.weight(1.5f) else Modifier.height(cardHeight(model.panel, h)))
                }
            }
        }
    }
}

private fun cardHeight(panel: EditorPanel, screen: Dp): Dp = when (panel) {
    EditorPanel.Timeline -> (screen * 0.39f).coerceIn(230.dp, 420.dp)
    EditorPanel.Chat -> (screen * 0.46f).coerceIn(260.dp, 480.dp)
    else -> (screen * 0.41f).coerceIn(256.dp, 460.dp)
}

@Composable
private fun LowerHalf(model: EditorModel, timeline: TimelineState, chat: EditorChat, maker: PictureMaker, dock: ScrollState, tight: Boolean, modifier: Modifier, card: Modifier) = Column(modifier.padding(horizontal = 8.dp).padding(bottom = 4.dp), Arrangement.spacedBy(8.dp)) {
    val tool = model.panel != EditorPanel.Timeline
    if (tool && !tight) ScrubLine(model, Modifier.padding(horizontal = 12.dp))
    Box(card.fillMaxWidth().cardShadow(Corner.card).background(Palette.Card, Corner.card).clip(Corner.card)) {
        CompositionLocalProvider(LocalGround provides Ground.Card) {
            if (tool) EditorTool(model, chat, maker)
            else Column(Modifier.fillMaxSize().padding(top = 4.dp, bottom = 10.dp), Arrangement.spacedBy(8.dp)) {
                TimelineBox(model, timeline, Modifier.weight(1f).fillMaxWidth())
                ClipActions(model, timeline)
            }
        }
    }
    if (!tight) EditorDock(model, dock)
}

/** no bars over the picture while it has the whole screen */
@Composable
private fun WholeScreen(on: Boolean) {
    if (on) WhiteBarMarks()
    val view = LocalView.current
    val window = LocalContext.current.activity.window
    DisposableEffect(on) {
        val bars = WindowCompat.getInsetsController(window, view)
        if (on) {
            bars.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            bars.hide(WindowInsetsCompat.Type.systemBars())
        }
        onDispose { if (on) bars.show(WindowInsetsCompat.Type.systemBars()) }
    }
}
