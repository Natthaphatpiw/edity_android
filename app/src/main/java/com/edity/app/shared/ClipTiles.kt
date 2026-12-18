package com.edity.app.shared

import android.graphics.Bitmap
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.edity.app.core.Hosts
import com.edity.app.core.format.clock
import com.edity.app.core.format.thDate
import com.edity.app.core.generated.CreatorVideo
import com.edity.app.core.media.frameAt
import com.edity.app.core.state.page
import com.edity.app.core.state.pages
import com.edity.app.design.BottomSheet
import com.edity.app.design.Corner
import com.edity.app.design.DuoIcon
import com.edity.app.design.EmptyState
import com.edity.app.design.HowMany
import com.edity.app.design.InkPress
import com.edity.app.design.Loaded
import com.edity.app.design.MoreRows
import com.edity.app.design.NetImage
import com.edity.app.design.NumberText
import com.edity.app.design.Palette
import com.edity.app.design.Skeleton
import com.edity.app.design.Space
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.design.windowWidthDp
import kotlin.math.min

private val frames = LruCache<String, Bitmap>(24)

/** the cover of a library clip: its poster, or a frame read from the clip when it has none */
@Composable
fun ClipCover(v: CreatorVideo, modifier: Modifier = Modifier, shape: Shape = Corner.inner) {
    if (!v.thumb.isNullOrEmpty()) return NetImage(v.thumb, modifier, shape = shape, scale = ContentScale.Fit, fill = Palette.Ink)
    var frame by remember(v.id) { mutableStateOf(frames[v.id]) }
    LaunchedEffect(v.id) {
        if (frame == null && v.url.isNotEmpty()) frame = runCatching { frameAt(Hosts.absolute(v.url).toUri(), min(0.5, v.duration / 4), 720) }.getOrNull()?.also { frames.put(v.id, it) }
    }
    Box(modifier.clip(shape).background(Palette.Ink)) { frame?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit) } }
}

@Composable
fun ClipTile(v: CreatorVideo, modifier: Modifier = Modifier, onLong: (() -> Unit)? = null, onClick: () -> Unit) {
    Column(
        modifier.clip(Corner.inner).combinedClickable(null, InkPress.OnLight, role = Role.Button, onLongClickLabel = if (onLong != null) "ตัวเลือกอื่น" else null, onLongClick = onLong, onClick = onClick)
            .semantics(mergeDescendants = true) { }.padding(bottom = 6.dp),
    ) {
        Box {
            ClipCover(v, Modifier.fillMaxWidth().aspectRatio(9f / 16f))
            if (v.duration > 0) Box(Modifier.align(Alignment.BottomEnd).padding(10.dp).background(Palette.Ink.copy(alpha = 0.75f), Corner.pill).padding(horizontal = 9.dp, vertical = 2.dp)) { NumberText(clock(v.duration), style = Type.Xs.medium, color = Palette.Card) }
        }
        Text(v.title, Modifier.padding(top = 8.dp, start = 4.dp, end = 4.dp), style = Type.Row.medium, maxLines = 1)
        Text(v.variantLabel?.ifEmpty { null } ?: thDate(v.createdAt), Modifier.padding(horizontal = 4.dp), style = Type.Sm, color = Palette.Ink2, maxLines = 1)
    }
}

/** tiles side by side in a page's list, as many as fit. Call it with the number from [tilesAcross] */
fun <T> LazyListScope.tiles(items: List<T>, across: Int, key: (T) -> Any, tile: @Composable (T, Modifier) -> Unit) {
    items(items.chunked(across), key = { key(it.first()) }) { row ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            row.forEach { tile(it, Modifier.weight(1f)) }
            repeat(across - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

@Composable
fun tilesAcross(width: Dp = 150.dp): Int {
    val room = min(windowWidthDp, Space.reading.value.toInt()) - 2 * Space.screen.value.toInt()
    return ((room + 14) / (width.value.toInt() + 14)).coerceAtLeast(2)
}

@Composable
fun TilesSkeleton(across: Int) = Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) { repeat(across) { Skeleton(Modifier.weight(1f).aspectRatio(9f / 16f), Corner.inner) } }

/** one clip out of the library, in a sheet */
@Composable
fun ClipPicker(open: Boolean, onClose: () -> Unit, title: String, pick: (CreatorVideo) -> Unit) {
    BottomSheet(open, onClose, title) {
        val clips = pages("clip picker", key = CreatorVideo::id, on = "videos") { page<CreatorVideo>(it, "/v1/hub/videos") }
        val across = tilesAcross()
        Loaded(clips, skeleton = { TilesSkeleton(across) }) { page ->
            if (page.items.isEmpty()) EmptyState("ยังไม่มีคลิปในคลัง", text = "อัปโหลดหรือตัดคลิปก่อน แล้วกลับมาเลือกที่นี่", icon = DuoIcon.Video)
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                HowMany(page.total, "คลิป")
                page.items.chunked(across).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        row.forEach { v -> ClipTile(v, Modifier.weight(1f)) { onClose(); pick(v) } }
                        repeat(across - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
                MoreRows(clips)
            }
        }
    }
}
