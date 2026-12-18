package com.edity.app.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Ink    the one main action of a page or a sheet
 * Line   second rank: white on the ground, grey inside a card (the card decides)
 * Quiet  an action in passing, no shape
 * Sky    an offer from น้อง Edity
 * Danger takes something away; Delete is the final step of that
 */
enum class ButtonKind { Ink, Line, Quiet, Sky, Danger, Delete }

enum class ButtonSize(internal val height: Dp, internal val side: Dp, internal val style: TextStyle) {
    Large(56.dp, 28.dp, Type.Base.semibold),
    Medium(48.dp, 22.dp, Type.Base.semibold),
    Small(40.dp, 16.dp, Type.Sm.semibold),
}

/**
 * A pill. Add `Modifier.fillMaxWidth()` for a page's main action. [busy] shows a turning ring and holds further taps:
 * change the words as well ("กำลังบันทึก"). [done] is the moment after it went well: a tick and [doneText], for a
 * button that stays on the screen. A page that closes by itself says it in a toast instead.
 */
@Composable
fun PillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    kind: ButtonKind = ButtonKind.Ink,
    size: ButtonSize = ButtonSize.Medium,
    enabled: Boolean = true,
    busy: Boolean = false,
    icon: DuoIcon? = null,
    glyph: Glyph? = null,
    leading: (@Composable () -> Unit)? = null,
    done: Boolean = false,
    doneText: String = "บันทึกแล้ว",
) {
    Pill(
        if (done) doneText else text, modifier, kind, size, enabled || done, busy,
        press = Modifier.press(Corner.pill, enabled = enabled && !busy && !done, onInk = kind.dark, onClick = onClick)
            .then(if (done) Modifier.semantics { liveRegion = LiveRegionMode.Polite } else Modifier),
        mark = when {
            done -> ({ Icon(Glyph.Check, size = if (size == ButtonSize.Small) 18.dp else 20.dp, weight = 2.6f) })
            leading != null -> leading
            icon != null -> ({ Duo(icon, size = if (size == ButtonSize.Small) 18.dp else 22.dp, invert = kind.dark) })
            glyph != null -> ({ Icon(glyph, size = if (size == ButtonSize.Small) 18.dp else 20.dp) })
            else -> null
        },
    )
}

/** How every pill looks, whatever pressing it means. One that will say [instead] for a moment ([swapped]) is as wide as the longer of the two all the time */
@Composable
internal fun Pill(
    text: String, modifier: Modifier, kind: ButtonKind, size: ButtonSize, enabled: Boolean, busy: Boolean, press: Modifier, mark: (@Composable () -> Unit)?,
    instead: String? = null, swapped: Boolean = false,
) {
    val off = !enabled && kind == ButtonKind.Ink
    val tint = if (off) Palette.Muted else kind.tint
    val fill = kind.fill
    Row(
        modifier
            .then(if (!enabled && kind != ButtonKind.Ink) Modifier.alpha(0.45f) else Modifier)
            .then(
                when {
                    off -> Modifier.background(Palette.N200, Corner.pill)
                    kind == ButtonKind.Line -> Modifier.raised(Corner.pill)
                    fill != null -> Modifier.background(fill, Corner.pill)
                    else -> Modifier
                },
            )
            .then(press)
            .then(if (busy) Modifier.semantics { stateDescription = "กำลังทำ" } else Modifier)
            .heightIn(min = size.height)
            .padding(horizontal = size.side, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(LocalTint provides tint) {
            if (busy) Spinner(size = 18.dp, color = tint) else mark?.invoke()
            val style = if (kind.dark || kind == ButtonKind.Sky) size.style else size.style.medium
            if (instead == null) Text(text, style = style, maxLines = 2, align = TextAlign.Center)
            else Box(contentAlignment = Alignment.Center) {
                val away = Modifier.alpha(0f).clearAndSetSemantics { }
                Text(text, if (swapped) away else Modifier, style = style, maxLines = 2, align = TextAlign.Center)
                Text(instead, if (swapped) Modifier else away, style = style, maxLines = 1, align = TextAlign.Center)
            }
        }
    }
}

internal val ButtonKind.dark get() = this == ButtonKind.Ink || this == ButtonKind.Delete

private val ButtonKind.fill: Color?
    get() = when (this) {
        ButtonKind.Ink -> Palette.Ink
        ButtonKind.Sky -> Palette.NoteSky
        ButtonKind.Danger -> Palette.BadTint
        ButtonKind.Delete -> Palette.Alert
        ButtonKind.Line, ButtonKind.Quiet -> null
    }

private val ButtonKind.tint: Color
    get() = when (this) {
        ButtonKind.Ink, ButtonKind.Delete -> Color.White
        ButtonKind.Sky -> Palette.SkyInk
        ButtonKind.Danger -> Palette.Bad
        ButtonKind.Line -> Palette.Ink
        ButtonKind.Quiet -> Palette.N700
    }

/** words that act or lead somewhere, without a shape: "ดูทั้งหมด", "ลืมรหัสผ่าน" */
@Composable
fun LinkButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, style: TextStyle = Type.Sm, enabled: Boolean = true) {
    Box(
        modifier.press(Corner.pill, enabled = enabled, onClick = onClick).heightIn(min = 48.dp).padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = style, color = if (enabled) Palette.SkyDeep else Palette.Muted)
    }
}

/**
 * The round 48dp button of the top bar and of tools. [label] is what TalkBack reads; [badge] is a waiting count, null
 * while it is not known yet. When the count goes up the badge jumps, and a bell tips over once
 */
@Composable
fun RoundIconButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    glyph: Glyph? = null,
    icon: DuoIcon? = null,
    ink: Boolean = false,
    enabled: Boolean = true,
    size: Dp = 48.dp,
    badge: Int? = 0,
) {
    val bump = rememberBump(badge)
    Box(modifier.then(if (enabled) Modifier else Modifier.alpha(0.45f))) {
        Box(
            (if (ink) Modifier.raiseShadow(Corner.pill).background(Palette.Ink, Corner.pill) else Modifier.raised(Corner.pill))
                .press(Corner.pill, enabled = enabled, onInk = ink, onClick = onClick)
                .semantics { contentDescription = if (badge != null && badge > 0) "$label มี $badge เรื่องรอคุณ" else label }
                .size(size),
            contentAlignment = Alignment.Center,
        ) {
            Box(if (icon == DuoIcon.Bell) Modifier.graphicsLayer { rotationZ = bump.tilt } else Modifier) {
                if (icon != null) Duo(icon, size = size * 0.46f, invert = ink)
                else if (glyph != null) Icon(glyph, size = size * 0.46f, tint = if (ink) Color.White else Palette.Ink)
            }
        }
        CountBadge(badge ?: 0, Modifier.align(Alignment.TopEnd), bump)
    }
}
