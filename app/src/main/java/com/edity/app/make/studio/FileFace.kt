package com.edity.app.make.studio

import android.net.Uri
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.core.net.toUri
import com.edity.app.core.generated.MediaAsset
import com.edity.app.core.media.frameAt
import com.edity.app.design.Corner
import com.edity.app.design.NetImage
import com.edity.app.design.Palette
import com.edity.app.editor.Editor
import kotlin.math.min

/** what a file on this phone looks like: the picture itself, or a moment of the video */
@Composable
internal fun FileFace(file: MediaAsset, modifier: Modifier = Modifier, shape: Shape = Corner.tile) {
    val address = remember(file.id) { file.thumbnail?.takeIf { it.isNotEmpty() } ?: Editor.file(file.id)?.let { Uri.fromFile(it).toString() } ?: file.url }
    if (file.kind != "video" || file.thumbnail != null) return NetImage(address, modifier, shape = shape)
    val frame by produceState(faces[file.id], file.id) { if (value == null) value = frameAt(address.toUri(), min(1.0, file.duration / 4), 480)?.asImageBitmap()?.also { faces.put(file.id, it) } }
    Box(modifier.clip(shape).background(Palette.N200)) { frame?.let { Image(it, null, Modifier.matchParentSize(), contentScale = ContentScale.Crop) } }
}

private val faces = LruCache<String, ImageBitmap>(24)
