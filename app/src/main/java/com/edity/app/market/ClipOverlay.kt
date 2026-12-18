package com.edity.app.market

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.edity.app.design.BackHandler
import com.edity.app.design.Corner
import com.edity.app.design.Glyph
import com.edity.app.design.InOverlay
import com.edity.app.design.Palette
import com.edity.app.design.RoundIconButton
import com.edity.app.design.Space
import com.edity.app.design.Video
import com.edity.app.design.VideoBar
import com.edity.app.design.WhiteBarMarks
import com.edity.app.design.rememberVideo

/** a clip over the whole screen, playing at once; [url] null closes it */
@Composable
internal fun ClipOverlay(url: String?, onClose: () -> Unit) {
    if (url == null) return
    InOverlay {
        val video = rememberVideo(url)
        BackHandler(onBack = onClose)
        WhiteBarMarks()
        LaunchedEffect(video) { video.play() }
        Box(Modifier.fillMaxSize().background(Palette.Ink).pointerInput(Unit) { detectTapGestures { } }) {
            Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                Row(Modifier.fillMaxWidth().padding(horizontal = Space.screen, vertical = 8.dp)) { RoundIconButton("ปิด", onClose, glyph = Glyph.Close) }
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { Video(video, Modifier.fillMaxSize(), shape = RectangleShape) }
                Box(Modifier.padding(horizontal = Space.screen, vertical = 8.dp).background(Palette.Card, Corner.pill).padding(horizontal = 14.dp)) { VideoBar(video) }
            }
        }
    }
}
