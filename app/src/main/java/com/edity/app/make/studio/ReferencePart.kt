package com.edity.app.make.studio

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.edity.app.core.generated.StyleProfile
import com.edity.app.core.media.pickFiles
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.ChipRow
import com.edity.app.design.Corner
import com.edity.app.design.Glyph
import com.edity.app.design.Ground
import com.edity.app.design.Icon
import com.edity.app.design.LinkButton
import com.edity.app.design.LocalGround
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.make.cut.CutDesk
import com.edity.app.make.cut.CutOrder
import com.edity.app.make.cut.highlights
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MakeRoute
import kotlinx.coroutines.flow.first

/** the clip, or the remembered style, to follow */
@Composable
internal fun ReferencePart(onPick: () -> Unit) {
    val nav = LocalNav.current
    val order = CutDesk.order
    val browse = pickFiles("video/*") { CutDesk.follow(it.first()) }
    val coming = CutDesk.coming("reference") > 0
    val style = order.style
    val clip = order.reference
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        if (CutDesk.styles.isNotEmpty()) Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("สไตล์ที่ Edity จำไว้", Modifier.weight(1f), style = Type.Sm.medium)
                LinkButton("จัดการ", { nav.open(MakeRoute.MyStyles) })
            }
            ChipRow(CutDesk.styles.map { it.id to it.name }, style?.id, { id -> CutDesk.follow(CutDesk.styles.firstOrNull { it.id == id && it.id != style?.id }) })
        }
        when {
            style != null -> {
                Column(Modifier.fillMaxWidth().background(Palette.Ink, Corner.inner).padding(18.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("สไตล์ที่บันทึกไว้", style = Type.Sm, color = Palette.N300)
                    Text(style.name, style = Type.Xl, color = Palette.Card)
                    CompositionLocalProvider(LocalGround provides Ground.Desk) { PillButton("เอาออก", { CutDesk.follow(null as StyleProfile?) }, Modifier.padding(top = 8.dp), kind = ButtonKind.Line, size = ButtonSize.Small) }
                }
                StyleLines("Edity จำไว้ว่าคุณตัดแบบนี้", style.dna.highlights.take(5))
            }
            clip != null -> {
                Row(Modifier.fillMaxWidth().background(Palette.N100, Corner.inner).padding(12.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(96.dp, 170.dp)) {
                        FileFace(clip, Modifier.fillMaxSize(), shape = Corner.tile)
                        Length(clip.duration, Modifier.align(Alignment.BottomEnd).padding(7.dp))
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("คลิปต้นแบบ", style = Type.Base.medium)
                        Text(clip.name, style = Type.Sm, color = Palette.Ink2, maxLines = 1)
                        CompositionLocalProvider(LocalGround provides Ground.Desk) {
                            FlowRow(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                PillButton("เปลี่ยนคลิป", onPick, kind = ButtonKind.Line, size = ButtonSize.Small, busy = coming)
                                PillButton("เอาออก", { CutDesk.remove(clip) }, kind = ButtonKind.Quiet, size = ButtonSize.Small)
                            }
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Edity จะอ่านจากคลิปของคุณ", style = Type.Sm.medium)
                    listOf("เฮดไลน์และซับวางตรงไหน", "ฟอนต์ สี และตัวหนังสือขยับยังไง", "จังหวะตัด ช็อตยาวแค่ไหน", "ภาพประกอบ เพลง เสียงป๊อป").forEach {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Glyph.Check, size = 16.dp, tint = Palette.SkyDeep, weight = 2.6f)
                            Text(it, style = Type.Sm)
                        }
                    }
                }
            }
            else -> {
                DropBox("คลิปต้นแบบ", "คลิปตัวอย่างที่อยากให้ทำตาม 1 คลิป", onPick, browse, wrong = CutDesk.nudge == CutOrder.Missing.Reference, busy = coming)
                SampleReading()
            }
        }
    }
}

/** a style in short notes */
@Composable
internal fun StyleLines(title: String?, lines: List<String>) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (title != null) Text(title, style = Type.Sm.medium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            lines.forEach { Text(it, Modifier.background(Palette.NoteSky, Corner.tile).padding(horizontal = 12.dp, vertical = 7.dp), style = Type.Sm) }
        }
    }
}
