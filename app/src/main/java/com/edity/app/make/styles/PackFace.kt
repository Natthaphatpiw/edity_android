package com.edity.app.make.styles

import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.edity.app.core.Hosts
import com.edity.app.core.generated.StylePack
import com.edity.app.core.media.frameAt
import com.edity.app.design.Corner
import com.edity.app.design.Duo
import com.edity.app.design.DuoIcon
import com.edity.app.design.Glyph
import com.edity.app.design.Icon
import com.edity.app.design.NetImage
import com.edity.app.design.Palette
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.press
import com.edity.app.design.raised
import com.edity.app.make.cut.plainWords

private val Clip = Regex("\\.(mp4|mov|webm|m4v)(\\?|$)", RegexOption.IGNORE_CASE)
internal fun isClip(url: String) = Clip.containsMatchIn(url)

/** how clips look with a style, beside what the clip was before it. [onPlay] turns clips into buttons */
@Composable
internal fun PackFace(pack: StylePack, modifier: Modifier = Modifier, large: Boolean = false, onPlay: ((String) -> Unit)? = null) {
    val after = pack.sampleAfter.orEmpty()
    val before = pack.sampleBefore.orEmpty()
    if (after.isEmpty()) Column(
        modifier.raised(Corner.field, Palette.Card).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically), horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Duo(DuoIcon.Filter, size = 34.dp)
        Text(plainWords(pack.summary.orEmpty()).ifBlank { "ยังไม่มีคลิปตัวอย่าง" }, style = Type.Sm, color = Palette.Ink2, align = TextAlign.Center, maxLines = if (large) Int.MAX_VALUE else 6)
    }
    else Row(modifier.clip(Corner.field), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        if (before.isNotEmpty()) Half(before, "ก่อน", Modifier.weight(1f), onPlay)
        Half(after, if (before.isEmpty()) null else "หลัง", Modifier.weight(1f), onPlay)
    }
}

@Composable
private fun Half(url: String, name: String?, modifier: Modifier, onPlay: ((String) -> Unit)?) {
    val plays = onPlay != null && isClip(url)
    Box(modifier.fillMaxHeight().background(Palette.Ink).then(if (plays) Modifier.press(Corner.field, label = "เล่นคลิปตัวอย่าง ${name.orEmpty()}") { onPlay?.invoke(url) } else Modifier)) {
        SampleFace(url, Modifier.fillMaxSize())
        if (name != null) Text(name, Modifier.align(Alignment.BottomStart).padding(8.dp).background(Palette.Ink.copy(alpha = 0.75f), Corner.pill).padding(horizontal = 10.dp, vertical = 2.dp), style = Type.Xs, color = Palette.Card)
        if (plays) Box(Modifier.align(Alignment.Center).size(52.dp).background(Palette.Card, Corner.pill), contentAlignment = Alignment.Center) { Icon(Glyph.Play, size = 24.dp) }
    }
}

/** the first moments of a clip, or a picture */
@Composable
internal fun SampleFace(url: String, modifier: Modifier = Modifier) {
    if (!isClip(url)) return NetImage(url, modifier, shape = RectangleShape)
    val still by produceState<ImageBitmap?>(Stills[url], url) {
        if (value == null) value = frameAt(Hosts.absolute(url).toUri(), 0.5, 720)?.asImageBitmap()?.also { Stills.put(url, it) }
    }
    Box(modifier.background(Palette.Ink)) { still?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) } }
}

private val Stills = LruCache<String, ImageBitmap>(24)
