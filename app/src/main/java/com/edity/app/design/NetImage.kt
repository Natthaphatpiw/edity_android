package com.edity.app.design

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import com.edity.app.core.image.Images

/**
 * A picture from the server, from a data: address or from this phone (content:, file:). Addresses that start with
 * "/" are put on the web host. It is read no larger than it is shown, and fades in. [fill] holds its place.
 * Give it a size through [modifier]. [description] null when the words beside it say the same. [onRead] gets the
 * picture, for a place that takes its shape.
 */
@Composable
fun NetImage(
    url: String?,
    modifier: Modifier = Modifier,
    description: String? = null,
    shape: Shape = RectangleShape,
    scale: ContentScale = ContentScale.Crop,
    fill: Color = Palette.N200,
    align: Alignment = Alignment.Center,
    onRead: (ImageBitmap) -> Unit = {},
) {
    // what is in memory shows in the first frame, even when it was read for another size
    val ready = remember(url) { Images.cached(url) }
    var bitmap by remember(url) { mutableStateOf(ready) }
    var size by remember { mutableStateOf(IntSize.Zero) }
    val read by rememberUpdatedState(onRead)
    LaunchedEffect(bitmap) { bitmap?.let { read(it) } }
    val shown = remember(url) { Animatable(if (ready != null) 1f else 0f) }
    LaunchedEffect(url, size) {
        if (size == IntSize.Zero) return@LaunchedEffect
        bitmap = Images.load(url, size.width, size.height) ?: bitmap
        if (bitmap != null) shown.animateTo(1f, Motion.normal())
    }
    Box(modifier.clip(shape).background(fill).onSizeChanged { size = it }) {
        bitmap?.let { Image(it, description, Modifier.matchParentSize().graphicsLayer { alpha = shown.value }, align, scale) }
    }
}
