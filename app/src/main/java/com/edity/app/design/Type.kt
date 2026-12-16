package com.edity.app.design

import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.edity.app.R

val NotoThai = FontFamily(
    Font(R.font.notosansthai_regular, FontWeight.Normal),
    Font(R.font.notosansthai_medium, FontWeight.Medium),
    Font(R.font.notosansthai_semibold, FontWeight.SemiBold),
)

/**
 * The one scale of the app (DESIGN.md, "Type"). 400 for body, `.medium` for names and labels,
 * `.semibold` for headings and prices, nothing heavier. The headings already carry 600.
 *
 * Thai stacks a vowel and a tone mark above the letter, so no line is set tighter than 1.45 and the
 * first and last line keep their full height. Do not copy a style with a smaller lineHeight.
 */
object Type {
    val Xs = style(12.sp, 1.5)
    val Sm = style(14.sp, 1.5)
    /** names in dense rows and tabs */
    val Row = style(15.sp, 1.5)
    val Base = style(16.sp, 1.55)
    val Lg = style(18.sp, 1.5)
    /** a card's heading, a section's heading */
    val Xl = style(20.sp, 1.5, FontWeight.SemiBold)
    val Xl2 = style(24.sp, 1.46, FontWeight.SemiBold)
    /** a page's heading */
    val Xl3 = style(30.sp, 1.45, FontWeight.SemiBold)

    private fun style(size: TextUnit, line: Double, weight: FontWeight = FontWeight.Normal) = TextStyle(
        fontFamily = NotoThai,
        fontSize = size,
        fontWeight = weight,
        lineHeight = line.em,
        color = Palette.Ink,
        platformStyle = PlatformTextStyle(includeFontPadding = false),
        lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
    )
}

val TextStyle.medium get() = copy(fontWeight = FontWeight.Medium)
val TextStyle.semibold get() = copy(fontWeight = FontWeight.SemiBold)

/** figures of one width, for prices, counts and clocks */
val TextStyle.tabular get() = copy(fontFeatureSettings = "tnum")
