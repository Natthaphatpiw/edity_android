package com.edity.app.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/** Nothing here yet: what will be here, and one thing to do about it. [star] only when it is about Edity itself */
@Composable
fun EmptyState(title: String, modifier: Modifier = Modifier, text: String? = null, icon: DuoIcon? = null, star: Boolean = false, action: String? = null, onAction: () -> Unit = {}) {
    Column(modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        if (star) Star(Modifier.padding(bottom = 14.dp), size = 112.dp)
        else if (icon != null) Duo(icon, Modifier.padding(bottom = 12.dp), size = 36.dp)
        Text(title, style = Type.Lg.semibold, align = TextAlign.Center)
        if (text != null) Text(text, Modifier.padding(top = 4.dp).widthIn(max = 340.dp), color = Palette.Ink2, align = TextAlign.Center)
        if (action != null) PillButton(action, onAction, Modifier.padding(top = 18.dp), kind = ButtonKind.Line)
    }
}

/** It did not load: what happened, and "ลองใหม่" */
@Composable
fun ErrorState(message: String, onRetry: (() -> Unit)?, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 24.dp).semantics { liveRegion = LiveRegionMode.Polite }, horizontalAlignment = Alignment.CenterHorizontally) {
        Text("โหลดไม่สำเร็จ", style = Type.Lg.semibold, align = TextAlign.Center)
        Text(message, Modifier.padding(top = 4.dp).widthIn(max = 340.dp), color = Palette.Ink2, align = TextAlign.Center)
        if (onRetry != null) PillButton("ลองใหม่", onRetry, Modifier.padding(top = 18.dp), kind = ButtonKind.Line, glyph = Glyph.Refresh)
    }
}

enum class NoticeTone(internal val fill: Color, internal val ink: Color) {
    Sky(Palette.NoteSky, Palette.SkyInk),
    Good(Palette.GoodTint, Palette.Good),
    Bad(Palette.BadTint, Palette.Bad),
    Warn(Palette.WarnTint, Palette.Warn),
}

/** a tinted slip in the flow of a page: a tip, a thing to know before going on, an error of a whole form */
@Composable
fun Notice(text: String, modifier: Modifier = Modifier, tone: NoticeTone = NoticeTone.Sky, action: String? = null, onAction: () -> Unit = {}) {
    Row(
        modifier.fillMaxWidth().background(tone.fill, Corner.field).padding(start = 16.dp, end = if (action == null) 16.dp else 6.dp, top = 6.dp, bottom = 6.dp)
            .then(if (tone == NoticeTone.Bad) Modifier.semantics { liveRegion = LiveRegionMode.Assertive } else Modifier),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, Modifier.weight(1f).padding(vertical = 6.dp), style = Type.Sm, color = if (tone == NoticeTone.Sky) Palette.Ink else tone.ink)
        if (action != null) LinkButton(action, onAction, style = Type.Sm.medium)
    }
}
