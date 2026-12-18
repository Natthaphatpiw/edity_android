package com.edity.app.design

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Thin line icons on a 24 grid, for plain controls only: back, close, plus, search. A thing or a place
 * gets a [DuoIcon]. `solid` ones are filled (play, pause).
 */
enum class Glyph(internal val d: String, internal val solid: Boolean = false) {
    Back("M14.5 5.5L8 12L14.5 18.5"),
    Next("M9.5 5.5L16 12L9.5 18.5"),
    Down("M5.5 9.5L12 16L18.5 9.5"),
    Up("M5.5 14.5L12 8L18.5 14.5"),
    Close("M6 6L18 18M18 6L6 18"),
    Plus("M12 5V19M5 12H19"),
    Minus("M5 12H19"),
    Check("M5 12.5L10 17.5L19 7"),
    Search("M11 4.5A6.5 6.5 0 1 0 11 17.5A6.5 6.5 0 1 0 11 4.5M15.8 15.8L20 20"),
    More("M5.5 12H5.51M12 12H12.01M18.5 12H18.51"),
    MoreVertical("M12 5.5V5.51M12 12V12.01M12 18.5V18.51"),
    Undo("M8.5 5L4 9.5L8.5 14M4.5 9.5H14.5A5 5 0 0 1 14.5 19.5H10"),
    Redo("M15.5 5L20 9.5L15.5 14M19.5 9.5H9.5A5 5 0 0 0 9.5 19.5H14"),
    Trash("M4.5 7H19.5M9.5 7V4.5H14.5V7M6.5 7L7.3 19.5H16.7L17.5 7M10.3 10.8V15.7M13.7 10.8V15.7"),
    Edit("M4.5 19.5L5.6 15.4L16 5A2.1 2.1 0 0 1 19 8L8.6 18.4Z"),
    Copy("M9 9H19.5V19.5H9ZM15 9V4.5H4.5V15H9"),
    Link("M10 14A4 4 0 0 0 15.7 14L18.6 11A4 4 0 0 0 13 5.4L11.8 6.6M14 10A4 4 0 0 0 8.3 10L5.4 13A4 4 0 0 0 11 18.6L12.2 17.4"),
    Share("M12 15V4M7.5 8L12 3.8L16.5 8M5 13V19.5H19V13"),
    Download("M12 4V15M7.5 11L12 15.2L16.5 11M5 19.5H19"),
    Upload("M12 15.5V4.5M7.5 8.7L12 4.3L16.5 8.7M5 19.5H19"),
    Filter("M4 7H20M7 12H17M10 17H14"),
    Eye("M2.8 12C5 8 8.2 6 12 6C15.8 6 19 8 21.2 12C19 16 15.8 18 12 18C8.2 18 5 16 2.8 12ZM12 9.2A2.8 2.8 0 1 0 12 14.8A2.8 2.8 0 1 0 12 9.2"),
    EyeOff("M4 4L20 20M9.8 6.3A9.6 9.6 0 0 1 12 6C15.8 6 19 8 21.2 12A15.6 15.6 0 0 1 18.4 15.4M14.8 17.6A9.4 9.4 0 0 1 12 18C8.2 18 5 16 2.8 12A15.4 15.4 0 0 1 6.6 7.7M10 10.1A2.8 2.8 0 0 0 13.9 14"),
    Flag("M6 20.5V4.5M6 5H18L15.2 9.2L18 13.4H6"),
    Ban("M12 3.8A8.2 8.2 0 1 0 12 20.2A8.2 8.2 0 1 0 12 3.8M6.3 6.3L17.7 17.7"),
    Info("M12 3.8A8.2 8.2 0 1 0 12 20.2A8.2 8.2 0 1 0 12 3.8M12 11.2V16M12 8V8.01"),
    Refresh("M19.5 12A7.5 7.5 0 1 1 17 6.4L19.5 8.7M19.5 4.5V8.7H15.3"),
    External("M13.5 4.5H19.5V10.5M19.3 4.7L11 13M17 14V19.5H4.5V7H10"),
    Play("M8 5.2C8 4.3 9 3.8 9.7 4.3L19 10.9C19.8 11.4 19.8 12.6 19 13.1L9.7 19.7C9 20.2 8 19.7 8 18.8Z", solid = true),
    Pause("M7 5.5C7 4.9 7.4 4.5 8 4.5H9.5C10.1 4.5 10.5 4.9 10.5 5.5V18.5C10.5 19.1 10.1 19.5 9.5 19.5H8C7.4 19.5 7 19.1 7 18.5ZM13.5 5.5C13.5 4.9 13.9 4.5 14.5 4.5H16C16.6 4.5 17 4.9 17 5.5V18.5C17 19.1 16.6 19.5 16 19.5H14.5C13.9 19.5 13.5 19.1 13.5 18.5Z", solid = true),
}

@Composable
fun Icon(glyph: Glyph, modifier: Modifier = Modifier, size: Dp = 22.dp, tint: Color = Color.Unspecified, weight: Float = 2f) {
    val path = remember(glyph) { PathParser().parsePathString(glyph.d).toPath() }
    val ink = tint.takeOrElse { LocalTint.current }
    // the three dots are strokes of no length: only their round ends show
    val wide = if (glyph == Glyph.More || glyph == Glyph.MoreVertical) 2.8f else weight
    Spacer(
        modifier.size(size).drawWithCache {
            val k = this.size.width / 24f
            val style = if (glyph.solid) Fill else Stroke(wide, cap = StrokeCap.Round, join = StrokeJoin.Round)
            onDrawBehind { scale(k, k, pivot = Offset.Zero) { drawPath(path, ink, style = style) } }
        },
    )
}
