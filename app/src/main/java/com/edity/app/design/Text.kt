package com.edity.app.design

import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.text.modifiers.TextAutoSizeLayoutScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.isSpecified

/** the colour text and icons take when none is named: white inside an ink button */
val LocalTint = compositionLocalOf { Palette.Ink }

/** Text in our scale. Pass a step of [Type]; colour falls back to the surface's own */
@Composable
fun Text(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = Type.Base,
    color: Color = Color.Unspecified,
    align: TextAlign? = null,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
) = Text(AnnotatedString(text), modifier, style, color, align, maxLines, minLines)

@Composable
fun Text(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    style: TextStyle = Type.Base,
    color: Color = Color.Unspecified,
    align: TextAlign? = null,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    shrink: TextAutoSize? = null,
) = BasicText(
    text = text,
    modifier = modifier,
    style = style.copy(
        color = color.takeOrElse { LocalTint.current },
        textAlign = align ?: TextAlign.Unspecified,
        lineBreak = if (maxLines == 1) LineBreak.Simple else LineBreak.Paragraph,
    ),
    maxLines = maxLines,
    minLines = minLines,
    overflow = if (maxLines == Int.MAX_VALUE) TextOverflow.Visible else TextOverflow.Ellipsis,
    autoSize = shrink,
)

/** a heading: the same text, and TalkBack can jump to it */
@Composable
fun Heading(text: String, modifier: Modifier = Modifier, style: TextStyle = Type.Xl, align: TextAlign? = null, maxLines: Int = Int.MAX_VALUE) =
    Text(text, modifier.semantics { heading() }, style.copy(lineBreak = LineBreak.Heading), align = align, maxLines = maxLines)

/** figures that keep their width: prices, counts, clocks. A long one shrinks, since half an amount is a wrong amount */
@Composable
fun NumberText(text: String, modifier: Modifier = Modifier, style: TextStyle = Type.Base.semibold, color: Color = Color.Unspecified, align: TextAlign? = null) =
    Text(AnnotatedString(text), modifier, style.tabular, color, align, maxLines = 1, shrink = if (style.fontSize.isSpecified) Shrink(style.fontSize) else null)

/**
 * The full size when it fits, which costs one measure; otherwise down in steps to 60%, the same floor as the iPhone app.
 * Past 1.3x text the floor drops with it: a figure already twice its size can give some of that back before it is cut.
 */
private data class Shrink(val full: TextUnit) : TextAutoSize {
    override fun TextAutoSizeLayoutScope.getFontSize(constraints: Constraints, text: AnnotatedString): TextUnit {
        val least = (60 / (fontScale / 1.3f).coerceAtLeast(1f)).toInt()
        for (part in 100 downTo least step 5) {
            val size = full * (part / 100f)
            val laid = performLayout(constraints, text, size)
            if (!laid.isLineEllipsized(0) && !laid.didOverflowWidth) return size
        }
        return full * (least / 100f)
    }
}
