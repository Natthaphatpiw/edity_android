package com.edity.app.make.studio

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.clock
import com.edity.app.core.generated.MediaAsset
import com.edity.app.core.media.pickFiles
import com.edity.app.design.Corner
import com.edity.app.design.NumberText
import com.edity.app.design.Palette
import com.edity.app.design.SideScroll
import com.edity.app.design.Spinner
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.design.semibold
import com.edity.app.make.cut.CutDesk
import com.edity.app.make.cut.CutOrder

/** the clips to cut, in their order */
@Composable
internal fun ClipsPart(onPick: () -> Unit) {
    val clips = CutDesk.order.clips
    val coming = CutDesk.coming("clips")
    val browse = pickFiles("video/*", several = true) { CutDesk.addClips(it) }
    if (clips.isEmpty()) {
        DropBox("คลิปของคุณ", "คลิปที่ต้องการตัดต่อ ใส่ได้สูงสุด ${CutOrder.CLIPS} คลิป", onPick, browse, wrong = CutDesk.nudge == CutOrder.Missing.Clips, busy = coming > 0)
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("คลิปของคุณ", style = Type.Base.medium)
        SideScroll(gap = 10.dp) {
            itemsIndexed(clips, key = { _, c -> c.id }) { i, c -> ClipTile(c, if (clips.size > 1) i + 1 else null, Modifier.animateItem()) { CutDesk.remove(c) } }
            items(coming) { Box(Modifier.size(96.dp, 170.dp).background(Palette.N100, Corner.field), contentAlignment = Alignment.Center) { Spinner() } }
            if (clips.size + coming < CutOrder.CLIPS) item { AddTile("เพิ่มคลิป", onPick, Modifier.size(96.dp, 170.dp)) }
        }
    }
}

@Composable
private fun ClipTile(clip: MediaAsset, number: Int?, modifier: Modifier, onRemove: () -> Unit) {
    Column(modifier.width(96.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(Modifier.size(96.dp, 170.dp)) {
            FileFace(clip, Modifier.fillMaxSize(), shape = Corner.field)
            if (number != null) Box(Modifier.padding(8.dp).sizeIn(minWidth = 24.dp, minHeight = 24.dp).background(Palette.Card, Corner.pill), contentAlignment = Alignment.Center) { NumberText("$number", style = Type.Xs.semibold) }
            Length(clip.duration, Modifier.align(Alignment.BottomEnd).padding(7.dp))
            RemoveMark("เอาคลิป ${clip.name} ออก", onRemove, Modifier.align(Alignment.TopEnd))
        }
        Text(clip.name.substringBeforeLast('.'), style = Type.Xs, color = Palette.Ink2, maxLines = 1)
    }
}

/** minutes and seconds on a picture */
@Composable
internal fun Length(seconds: Double, modifier: Modifier = Modifier) {
    Box(modifier.background(Palette.Ink.copy(alpha = 0.7f), Corner.pill).padding(horizontal = 7.dp, vertical = 1.dp)) { NumberText(clock(seconds), style = Type.Xs.medium, color = Palette.Card) }
}
