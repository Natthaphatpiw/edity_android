package com.edity.app.make.studio

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.edity.app.design.Corner
import com.edity.app.design.Glyph
import com.edity.app.design.Icon
import com.edity.app.design.LinkButton
import com.edity.app.design.Palette
import com.edity.app.design.Spinner
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.design.press

/** An empty place for a file: what goes here, and the two ways to fill it */
@Composable
internal fun DropBox(title: String, text: String, onPick: () -> Unit, onBrowse: () -> Unit, modifier: Modifier = Modifier, types: String = "MP4, MOV, M4V หรือ WebM", wrong: Boolean = false, busy: Boolean = false) {
    Column(modifier.fillMaxWidth().background(if (wrong) Palette.BadTint else Palette.N50, Corner.inner).dashed(if (wrong) Palette.Bad else Palette.Drop, 20.dp)) {
        Row(Modifier.fillMaxWidth().press(Corner.inner, enabled = !busy, onClick = onPick).padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(52.dp).background(Palette.Ink, Corner.pill), contentAlignment = Alignment.Center) {
                if (busy) Spinner(size = 22.dp, color = Palette.Card) else Icon(Glyph.Upload, size = 22.dp, tint = Palette.Card)
            }
            Column(Modifier.weight(1f)) {
                Text(if (busy) "กำลังเตรียมไฟล์" else title, style = Type.Base.medium)
                Text(text, style = Type.Sm, color = Palette.Ink2)
                Text(types, style = Type.Xs, color = Palette.Muted)
            }
        }
        LinkButton("เลือกจากแอปไฟล์", onBrowse, Modifier.padding(start = 76.dp, bottom = 8.dp).heightIn(min = 48.dp), enabled = !busy)
    }
}

/** the dashed edge of a place to put a file */
internal fun Modifier.dashed(color: Color, round: Dp) = drawBehind {
    val w = 1.5.dp.toPx()
    val r = round.toPx() - w / 2
    drawRoundRect(color, Offset(w / 2, w / 2), Size(size.width - w, size.height - w), CornerRadius(r, r), Stroke(w, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx()))))
}

/** "add one more" at the end of a row of files */
@Composable
internal fun AddTile(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier.background(Palette.N50, Corner.field).dashed(Palette.Drop, 16.dp).press(Corner.field, onClick = onClick).padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(Glyph.Plus, size = 22.dp)
        Text(text, style = Type.Sm.medium, align = TextAlign.Center)
    }
}

/** a small cross on a picture, with a full place to hit */
@Composable
internal fun RemoveMark(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(modifier.size(48.dp).press(Corner.pill, onClick = onClick).semantics { contentDescription = label }, contentAlignment = Alignment.Center) {
        Box(Modifier.size(26.dp).background(Palette.Ink.copy(alpha = 0.72f), Corner.pill), contentAlignment = Alignment.Center) { Icon(Glyph.Close, size = 13.dp, tint = Palette.Card, weight = 3f) }
    }
}
