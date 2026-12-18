package com.edity.app.make.styles

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.edity.app.core.generated.CreatorVideo
import com.edity.app.core.state.PagedList
import com.edity.app.design.Corner
import com.edity.app.design.LinkButton
import com.edity.app.design.Loaded
import com.edity.app.design.NetImage
import com.edity.app.design.Palette
import com.edity.app.design.SideScroll
import com.edity.app.design.Skeleton
import com.edity.app.design.Text
import com.edity.app.design.Tick
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.design.moreRows
import com.edity.app.design.press
import com.edity.app.nav.HubRoute
import com.edity.app.nav.LocalNav

/** the clips of the video library in a row, one of them picked; [value] is its address */
@Composable
internal fun ClipStrip(title: String, help: String?, clips: PagedList<CreatorVideo, Unit>, value: String, onPick: (String) -> Unit) = Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    val nav = LocalNav.current
    Column {
        Text(title, style = Type.Sm.medium)
        if (help != null) Text(help, style = Type.Sm, color = Palette.Ink2)
    }
    Loaded(clips, skeleton = { Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { repeat(4) { Skeleton(Modifier.size(76.dp, 135.dp), Corner.tile) } } }) { page ->
        if (page.items.isEmpty()) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("ยังไม่มีคลิปใน", style = Type.Sm, color = Palette.Ink2)
            LinkButton("คลังวิดีโอ", { nav.open(HubRoute.Videos) })
        }
        else SideScroll(gap = 10.dp) {
            items(page.items, key = { it.id }) { v ->
                val on = value == v.url
                Box(
                    Modifier.size(76.dp, 135.dp).then(if (on) Modifier.border(2.dp, Palette.Ink, Corner.field) else Modifier).padding(if (on) 4.dp else 0.dp).clip(Corner.tile).background(Palette.Ink)
                        .press(Corner.tile, label = v.title, role = Role.RadioButton) { onPick(if (on) "" else v.url) }.semantics { selected = on; contentDescription = v.title },
                ) {
                    val thumb = v.thumb
                    if (thumb.isNullOrEmpty()) SampleFace(v.url, Modifier.fillMaxSize()) else NetImage(thumb, Modifier.fillMaxSize(), shape = RectangleShape)
                    if (on) Tick(Modifier.align(Alignment.TopEnd).padding(6.dp))
                }
            }
            moreRows(clips, Modifier.height(135.dp))
        }
    }
}
