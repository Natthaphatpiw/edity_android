package com.edity.app.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class TagTone(internal val fill: Color, internal val ink: Color) {
    Plain(Palette.N100, Palette.N700),
    /** on a grey plate or a sky card, where the plain one would disappear */
    White(Palette.Card, Palette.N700),
    Sky(Palette.NoteSky, Palette.SkyInk),
    Good(Palette.GoodTint, Palette.Good),
    Bad(Palette.BadTint, Palette.Bad),
    Warn(Palette.WarnTint, Palette.Warn),
    Ink(Palette.Ink, Color.White),
}

/** a small pill that names a state or a kind. It is not a button */
@Composable
fun Tag(text: String, modifier: Modifier = Modifier, tone: TagTone = TagTone.Plain) {
    Box(modifier.background(tone.fill, Corner.pill).heightIn(min = 24.dp).padding(horizontal = 10.dp, vertical = 2.dp), contentAlignment = Alignment.Center) {
        Text(text, style = Type.Xs.medium, color = tone.ink, maxLines = 1)
    }
}

/** on every seeded or illustrative item: a thing that is not real never goes without it */
@Composable
fun SampleTag(modifier: Modifier = Modifier) = Tag("ตัวอย่าง", modifier, if (LocalGround.current == Ground.Card) TagTone.Plain else TagTone.White)

/** tags side by side, wrapping onto the next line */
@Composable
fun TagFlow(tags: List<String>, modifier: Modifier = Modifier, tone: TagTone = TagTone.Plain) {
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        tags.forEach { Tag(it, tone = tone) }
    }
}
