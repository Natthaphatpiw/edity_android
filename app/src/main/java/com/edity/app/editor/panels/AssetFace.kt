package com.edity.app.editor.panels

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.edity.app.core.generated.MediaAsset
import com.edity.app.design.Duo
import com.edity.app.design.DuoIcon
import com.edity.app.design.Palette
import com.edity.app.editor.engine.isAudio
import com.edity.app.editor.engine.isImage
import com.edity.app.editor.media.Filmstrips

/** What a file of the project looks like: a moment of the video, the picture, or the sign of a sound */
@Composable
internal fun AssetFace(a: MediaAsset, gone: Boolean, modifier: Modifier = Modifier, scale: ContentScale = ContentScale.Crop) {
    val art by produceState<ImageBitmap?>(null, a.id, gone) { if (!a.isAudio && !gone) value = Filmstrips.one(a)?.asImageBitmap() }
    Box(modifier.background(if (a.isAudio) Palette.TrackSound else Palette.N100), contentAlignment = Alignment.Center) {
        art?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = scale) } ?: Duo(if (a.isAudio) DuoIcon.Music else if (a.isImage) DuoIcon.Image else DuoIcon.Video, size = 26.dp)
    }
}
