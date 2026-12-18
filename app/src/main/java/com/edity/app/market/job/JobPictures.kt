package com.edity.app.market.job

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.edity.app.design.Corner
import com.edity.app.design.Glyph
import com.edity.app.design.Icon
import com.edity.app.design.NetImage
import com.edity.app.design.Palette
import com.edity.app.design.Spinner
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.design.press
import kotlinx.serialization.Serializable

/** A picture of a post being written: [local] as it was chosen, [url] once it is stored, [error] when it would not go */
@Serializable
internal data class PostPicture(val key: String, val local: String, val name: String, val url: String? = null, val error: String? = null)

/** the chosen pictures in the order of the post; each is sent on its own, and can be taken out or tried again */
@Composable
internal fun PictureRow(pictures: List<PostPicture>, onDrop: (PostPicture) -> Unit, onAgain: (PostPicture) -> Unit) {
    if (pictures.isEmpty()) return
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            pictures.forEachIndexed { i, p ->
                Box(Modifier.weight(1f).aspectRatio(1f)) {
                    NetImage(p.local, Modifier.fillMaxSize().alpha(if (p.url == null) 0.5f else 1f), description = "รูปที่ ${i + 1}", shape = Corner.tile, fill = Palette.N100)
                    if (p.url == null && p.error == null) Box(Modifier.fillMaxSize().semantics { contentDescription = "กำลังอัปโหลดรูปที่ ${i + 1}"; liveRegion = LiveRegionMode.Polite }, contentAlignment = Alignment.Center) { Spinner() }
                    if (p.error != null) Box(Modifier.fillMaxSize().press(Corner.tile) { onAgain(p) }, contentAlignment = Alignment.BottomCenter) {
                        Text("ลองใหม่", Modifier.padding(6.dp).background(Palette.Card, Corner.pill).padding(horizontal = 10.dp, vertical = 2.dp), style = Type.Xs.medium, maxLines = 1)
                    }
                    Box(Modifier.align(Alignment.TopEnd).size(48.dp).press(Corner.pill) { onDrop(p) }.semantics { contentDescription = "เอารูปที่ ${i + 1} ออก" }, contentAlignment = Alignment.TopEnd) {
                        Box(Modifier.padding(6.dp).size(26.dp).background(Palette.Ink.copy(alpha = 0.7f), Corner.pill), contentAlignment = Alignment.Center) { Icon(Glyph.Close, size = 14.dp, tint = Color.White, weight = 2.6f) }
                    }
                }
            }
            // always as wide as a row of four, so a first picture does not fill the form
            repeat(JobForm.MaxPictures - pictures.size) { Spacer(Modifier.weight(1f)) }
        }
        pictures.firstNotNullOfOrNull { it.error }?.let { Text(it, Modifier.padding(top = 6.dp).semantics { liveRegion = LiveRegionMode.Polite }, style = Type.Sm, color = Palette.Bad) }
    }
}
