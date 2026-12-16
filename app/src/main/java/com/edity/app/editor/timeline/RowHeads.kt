package com.edity.app.editor.timeline

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.edity.app.core.generated.TimelineTrack
import com.edity.app.design.Corner
import com.edity.app.design.Duo
import com.edity.app.design.DuoIcon
import com.edity.app.design.Glyph
import com.edity.app.design.Icon
import com.edity.app.design.Menu
import com.edity.app.design.MenuItem
import com.edity.app.design.Palette
import com.edity.app.design.press
import com.edity.app.editor.engine.TimelineOps
import com.edity.app.editor.room.EditorModel
import com.edity.app.editor.room.addRow
import com.edity.app.editor.room.changeRow
import kotlin.math.roundToInt

/** The buttons at the left of the rows: what a row holds, and muting, hiding and locking it */
@Composable
internal fun RowHeads(model: EditorModel, state: TimelineState, modifier: Modifier = Modifier) {
    val dp = LocalDensity.current.density
    val plan = TimelinePlan(model.project, dp)
    Box(modifier.width(TimelinePlan.HEADS.dp).fillMaxHeight().background(Brush.horizontalGradient(0.8f to Color.White, 1f to Color.White.copy(alpha = 0f)))) {
        Box(Modifier.padding(top = TimelinePlan.RULER.dp).fillMaxHeight().width(TimelinePlan.HEADS.dp).clipToBounds()) {
            plan.rows.forEach { r ->
                key(r.id) { Box(Modifier.offset { IntOffset(0, (r.y - plan.gap / 2 - state.lift).roundToInt()) }.height(((r.height + plan.gap) / dp).dp)) { RowHead(model, r) } }
            }
        }
        NewRow(model)
    }
}

@Composable
private fun NewRow(model: EditorModel) {
    var open by remember { mutableStateOf(false) }
    Box(Modifier.background(Color.White)) {
        Box(Modifier.press(Corner.tile, label = "เพิ่มแถว") { open = true }.size(TimelinePlan.HEADS.dp, TimelinePlan.RULER.dp).semantics { contentDescription = "เพิ่มแถว" }, contentAlignment = Alignment.Center) {
            Icon(Glyph.Plus, size = 18.dp, tint = Palette.Ink2)
        }
        Menu(open, { open = false }, listOf("overlay" to "เพิ่มแถวภาพหรือวิดีโอซ้อน", "text" to "เพิ่มแถวข้อความ", "audio" to "เพิ่มแถวเสียง", "effect" to "เพิ่มแถวเอฟเฟกต์").map { (kind, label) -> MenuItem(label) { model.addRow(kind) } })
    }
}

@Composable
private fun RowHead(model: EditorModel, r: TimelinePlan.Row) {
    var open by remember { mutableStateOf(false) }
    val t = r.track
    val state = listOfNotNull("ปิดเสียงอยู่".takeIf { t.muted }, "ซ่อนอยู่".takeIf { t.hidden }, "ล็อกอยู่".takeIf { t.locked }).joinToString(" ")
    Box(Modifier.press(Corner.tile) { open = true }.semantics { contentDescription = "แถว ${t.name} $state" }.width(TimelinePlan.HEADS.dp).fillMaxHeight(), contentAlignment = Alignment.Center) {
        Box(Modifier.size(32.dp).background(if (state.isEmpty()) Color.Transparent else Palette.N200, Corner.pill), contentAlignment = Alignment.Center) {
            when {
                t.locked -> ActionIcon(ActionGlyph.Lock, Palette.Ink, size = 18.dp)
                t.hidden -> Icon(Glyph.EyeOff, size = 18.dp)
                t.muted -> ActionIcon(ActionGlyph.Mute, Palette.Ink, size = 18.dp)
                else -> Duo(t.kind.icon, size = 20.dp)
            }
        }
        Menu(open, { open = false }, choices(model, r))
    }
}

private val String.icon get() = when (this) { "video" -> DuoIcon.Video; "overlay" -> DuoIcon.Overlay; "text" -> DuoIcon.Text; "audio" -> DuoIcon.Music; else -> DuoIcon.Effects }

private fun choices(model: EditorModel, r: TimelinePlan.Row): List<MenuItem> {
    val t = r.track
    fun change(edit: (TimelineTrack) -> TimelineTrack) = model.changeRow(t.id, edit)
    return listOfNotNull(
        if (r.isEmpty || t.kind !in listOf("video", "overlay", "audio")) null else MenuItem(if (t.muted) "เปิดเสียงแถวนี้" else "ปิดเสียงแถวนี้") { change { it.copy(muted = !it.muted) } },
        if (r.isEmpty || t.kind == "audio") null else MenuItem(if (t.hidden) "แสดงแถวนี้" else "ซ่อนแถวนี้", glyph = if (t.hidden) Glyph.Eye else Glyph.EyeOff) { change { it.copy(hidden = !it.hidden) } },
        MenuItem(if (t.locked) "ปลดล็อกแถวนี้" else "ล็อกแถวนี้") { change { it.copy(locked = !it.locked) } },
        if (!r.isEmpty || r.isMain) null else MenuItem("ลบแถวว่าง", glyph = Glyph.Trash, danger = true) { model.commit { TimelineOps.removeTrack(it, t.id) } },
    )
}
