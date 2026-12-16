package com.edity.app.shared

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.whole
import com.edity.app.core.generated.Labels
import com.edity.app.design.NumberText
import com.edity.app.design.Palette
import com.edity.app.design.PlatformIcon
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.semibold
import com.edity.app.design.tabular
import java.util.Locale

/** the marks of several channels side by side */
@Composable
fun PlatformMarks(platforms: List<String>, modifier: Modifier = Modifier, size: Dp = 18.dp) {
    if (platforms.isEmpty()) return
    Row(modifier.semantics(mergeDescendants = true) { contentDescription = platforms.joinToString(" ") { Labels.platforms[it] ?: it } }, horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
        platforms.forEach { PlatformIcon(it, size = size) }
    }
}

/** "4.8 (12 รีวิว)" with one star, or that nobody has reviewed them yet */
@Composable
fun RatingText(value: Double, count: Double, modifier: Modifier = Modifier) {
    if (count <= 0) return Text("ยังไม่มีรีวิว", modifier, style = Type.Sm, color = Palette.Ink2)
    val stars = String.format(Locale.US, "%.1f", value)
    Row(modifier.semantics(mergeDescendants = true) { contentDescription = "$stars ดาว จาก ${count.whole} รีวิว" }, horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        RatingStar(size = 15.dp)
        NumberText(stars, Modifier.clearAndSetSemantics { }, style = Type.Sm.semibold)
        NumberText("(${count.whole} รีวิว)", Modifier.clearAndSetSemantics { }, style = Type.Sm, color = Palette.Ink2)
    }
}

/** one star, filled from the left by [fill] */
@Composable
fun RatingStar(modifier: Modifier = Modifier, size: Dp = 16.dp, fill: Float = 1f) {
    Spacer(
        modifier.size(size).drawWithCache {
            val path = PathParser().parsePathString("M12 2.6L14.9 8.6L21.5 9.5L16.7 14.1L17.9 20.7L12 17.5L6.1 20.7L7.3 14.1L2.5 9.5L9.1 8.6Z").toPath()
            val k = this.size.width / 24f
            onDrawBehind {
                scale(k, k, pivot = Offset.Zero) {
                    drawPath(path, Palette.N300)
                    if (fill > 0f) clipRect(right = 24f * fill) { drawPath(path, Palette.Star) }
                }
            }
        },
    )
}

/** short facts in one line that wraps, parted by space alone. Empty ones are left out */
@Composable
fun Facts(vararg facts: String?, modifier: Modifier = Modifier, style: TextStyle = Type.Sm, color: Color = Palette.Ink2) {
    val shown = facts.filterNot { it.isNullOrBlank() }
    if (shown.isEmpty()) return
    FlowRow(modifier.semantics(mergeDescendants = true) { }, horizontalArrangement = Arrangement.spacedBy(10.dp)) { shown.forEach { Text(it!!, style = style.tabular, color = color) } }
}
