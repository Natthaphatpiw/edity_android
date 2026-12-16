package com.edity.app.make.styles

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import com.edity.app.design.BottomSheet
import com.edity.app.design.Corner
import com.edity.app.design.Video
import com.edity.app.design.VideoBar
import com.edity.app.design.kept
import com.edity.app.design.rememberVideo

/** a sample clip played large, with its sound */
@Composable
internal fun WatchSample(url: String?, onClose: () -> Unit) {
    val clip = kept(url)
    BottomSheet(url != null, onClose, "คลิปตัวอย่าง") {
        if (clip == null) return@BottomSheet
        val video = rememberVideo(clip)
        LaunchedEffect(video) { video.play() }
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Video(video, Modifier.height((LocalConfiguration.current.screenHeightDp * 0.58f).dp).aspectRatio(9f / 16, matchHeightConstraintsFirst = true), shape = Corner.card)
            VideoBar(video)
        }
    }
}
