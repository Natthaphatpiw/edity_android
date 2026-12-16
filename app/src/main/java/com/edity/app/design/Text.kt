package com.edity.app.design

import androidx.compose.foundation.text.BasicText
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
)

/** a heading: the same text, and TalkBack can jump to it */
@Composable
fun Heading(text: String, modifier: Modifier = Modifier, style: TextStyle = Type.Xl, align: TextAlign? = null, maxLines: Int = Int.MAX_VALUE) =
    Text(text, modifier.semantics { heading() }, style.copy(lineBreak = LineBreak.Heading), align = align, maxLines = maxLines)

/** figures that keep their width: prices, counts, clocks */
@Composable
fun NumberText(text: String, modifier: Modifier = Modifier, style: TextStyle = Type.Base.semibold, color: Color = Color.Unspecified, align: TextAlign? = null) =
    Text(text, modifier, style.tabular, color, align, maxLines = 1)
