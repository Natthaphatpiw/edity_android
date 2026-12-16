package com.edity.app.editor.timeline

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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** The signs of cutting and moving, on the same 24 grid and with the same line as the app's `Glyph` */
internal enum class ActionGlyph(val d: String) {
    Settings("M4 7H13M17 7H20M4 12H7M11 12H20M4 17H14M18 17H20M15 5A2 2 0 0 1 15 9A2 2 0 0 1 15 5M9 10A2 2 0 0 1 9 14A2 2 0 0 1 9 10M16 15A2 2 0 0 1 16 19A2 2 0 0 1 16 15"),
    Split("M12 3.5V20.5M8.5 7H5.5A1.5 1.5 0 0 0 4 8.5V15.5A1.5 1.5 0 0 0 5.5 17H8.5M15.5 7H18.5A1.5 1.5 0 0 1 20 8.5V15.5A1.5 1.5 0 0 1 18.5 17H15.5"),
    Trash("M4.5 7H19.5M9.5 7V4.5H14.5V7M6.5 7L7.4 19.5H16.6L17.5 7M10.3 10.5V16M13.7 10.5V16"),
    Twice("M9 9H19.5V19.5H9ZM15 9V4.5H4.5V15H9M14.2 11.8V16.7M11.8 14.2H16.7"),
    Speed("M5.2 17.5A8.5 8.5 0 1 1 18.8 17.5M12 13.5L15.8 9.2M12 13.4V13.6"),
    CutLeft("M6 4.5V19.5M20 12H10.5M14 8L10 12L14 16"),
    CutRight("M18 4.5V19.5M4 12H13.5M10 8L14 12L10 16"),
    Mute("M4.5 9.5V14.5H8L12.5 18.5V5.5L8 9.5ZM16 9.5L21 14.5M21 9.5L16 14.5"),
    Freeze("M12 3.5V20.5M4.6 7.8L19.4 16.2M4.6 16.2L19.4 7.8M9.5 4.5L12 7L14.5 4.5M9.5 19.5L12 17L14.5 19.5"),
    Rotate("M18.5 12.5A6.8 6.8 0 1 1 15.6 7M12.5 7H16V3.5"),
    Mirror("M12 3.5V20.5M9 7.5V16.5H3.5ZM15 7.5V16.5H20.5Z"),
    Crop("M7 3V17H21M3 7H17V21"),
    Flag("M6 20.5V4.5H17.5L15 8.5L17.5 12.5H6"),
    Copy("M9 9H19.5V19.5H9ZM15 9V4.5H4.5V15H9"),
    CutOut("M6.5 15A2.5 2.5 0 1 0 6.5 20A2.5 2.5 0 1 0 6.5 15M17.5 15A2.5 2.5 0 1 0 17.5 20A2.5 2.5 0 1 0 17.5 15M8 15.5L16 4M16 15.5L8 4"),
    Paste("M8.5 5.5H6V20H18V5.5H15.5M9 4H15V7.5H9ZM12 10.5V16M9.5 13.7L12 16.2L14.5 13.7"),
    Several("M4.5 5H10V10.5H4.5ZM4.5 14H10V19.5H4.5ZM14 8L16 10L20 5.5M14 17L16 19L20 14.5"),
    Blade("M5 19L16.5 4.5L19.5 7L11 17.5H8M5 19L8 17.5"),
    Magnet("M5.5 4.5V12A6.5 6.5 0 0 0 18.5 12V4.5H14.5V12A2.5 2.5 0 0 1 9.5 12V4.5ZM5.5 8.5H9.5M14.5 8.5H18.5"),
    Close("M3.5 7H8.5V17H3.5ZM15.5 7H20.5V17H15.5ZM10.5 12H13.5M12 4V8M12 16V20"),
    FrameBack("M17.5 5.5V18.5L8.5 12ZM6 5.5V18.5"),
    FrameOn("M6.5 5.5V18.5L15.5 12ZM18 5.5V18.5"),
    EdgeBack("M5 4.5V19.5M20 12H9M13 8L9 12L13 16"),
    EdgeOn("M19 4.5V19.5M4 12H15M11 8L15 12L11 16"),
    Fit("M4 5V19M20 5V19M7 12H17M9.5 9.5L7 12L9.5 14.5M14.5 9.5L17 12L14.5 14.5"),
    Ruler("M3.5 8.5H20.5V15.5H3.5ZM7 8.5V11.5M10.5 8.5V12.5M14 8.5V11.5M17.5 8.5V12.5"),
    List("M5 4.5H19V19.5H5ZM8.5 9H8.6M8.5 12H8.6M8.5 15H8.6M11.5 9H16M11.5 12H16M11.5 15H16"),
    Lock("M6.5 10.5H17.5V19.5H6.5ZM9 10.5V8A3 3 0 0 1 15 8V10.5"),
    Whole("M4.5 9V4.5H9M15 4.5H19.5V9M19.5 15V19.5H15M9 19.5H4.5V15"),
    Small("M9 4.5V9H4.5M19.5 9H15V4.5M15 19.5V15H19.5M4.5 15H9V19.5"),
}

@Composable
internal fun ActionIcon(glyph: ActionGlyph, colour: Color, modifier: Modifier = Modifier, size: Dp = 22.dp) {
    val path = remember(glyph) { PathParser().parsePathString(glyph.d).toPath() }
    Spacer(modifier.size(size).drawWithCache {
        val k = this.size.width / 24f
        val style = Stroke(1.8f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        onDrawBehind { scale(k, k, Offset.Zero) { drawPath(path, colour, style = style) } }
    })
}
