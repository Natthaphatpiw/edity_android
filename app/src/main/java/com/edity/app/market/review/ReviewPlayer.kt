package com.edity.app.market.review

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.clock
import com.edity.app.core.generated.ReviewComment
import com.edity.app.core.upload.text
import com.edity.app.design.ButtonKind
import com.edity.app.design.Corner
import com.edity.app.design.Glyph
import com.edity.app.design.Motion
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.RoundIconButton
import com.edity.app.design.Slider
import com.edity.app.design.Spinner
import com.edity.app.design.Video
import com.edity.app.design.VideoState
import com.edity.app.design.press
import kotlin.math.max

/** The clip with its time line, and on it the moments that have a comment. It stays in sight while comments are read and written */
@Composable
internal fun ReviewPlayer(desk: ReviewDesk, video: VideoState, tall: Dp) {
    val height by animateDpAsState(tall, Motion.normal())
    val stream = desk.stream
    // the first picture is there before anybody presses play
    LaunchedEffect(stream) { if (stream != null && video.length == 0.0) video.seek(video.seconds) }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.fillMaxWidth().height(height), contentAlignment = Alignment.Center) {
            Video(video, Modifier.fillMaxSize())
            if (video.playing && video.length == 0.0) Spinner(size = 32.dp, color = Palette.Card)
            if (video.failed) PillButton("โหลดใหม่", desk::reloadClip, Modifier.align(Alignment.BottomCenter).padding(12.dp), kind = ButtonKind.Line)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            RoundIconButton(if (video.playing) "หยุดคลิป" else "เล่นคลิป", video::toggle, glyph = if (video.playing) Glyph.Pause else Glyph.Play)
            Column(Modifier.weight(1f)) {
                Slider(video.seconds.toFloat(), { video.seek(it.toDouble()) }, "ตำแหน่งในคลิป", range = 0f..video.length.toFloat().coerceAtLeast(0.1f), step = 0f, valueText = "${clock(video.seconds)} / ${clock(video.length)}", showLabel = false)
            }
        }
        if (video.length > 0 && desk.current.isNotEmpty()) Pins(desk.current, video)
    }
}

/** one mark for each comment, where it belongs in the clip. Marks that would cover each other are pushed apart */
@Composable
private fun Pins(comments: List<ReviewComment>, video: VideoState) {
    BoxWithConstraints(Modifier.fillMaxWidth().height(40.dp).semantics { contentDescription = "จุดที่มีคอมเมนต์" }) {
        val wide = 40.dp
        val room = maxWidth - wide
        Spacer(Modifier.align(Alignment.Center).fillMaxWidth().height(3.dp).background(Palette.N300, Corner.pill))
        var free = -wide
        comments.forEach { c ->
            val x = max(free.value, (room * (c.timeSec / video.length).toFloat().coerceIn(0f, 1f)).value).dp
            if (x > room) return@forEach
            free = x + 18.dp
            Box(
                Modifier.offset(x = x).size(wide).press(Corner.pill) { video.pause(); video.seek(c.timeSec) }.semantics { contentDescription = "ไปที่ ${clock(c.timeSec)} ${c.text}" },
                contentAlignment = Alignment.Center,
            ) { Spacer(Modifier.size(18.dp).background(Palette.Card, Corner.pill).padding(3.dp).background(if (c.resolved) Palette.Good else Palette.SkyDeep, Corner.pill)) }
        }
    }
}
