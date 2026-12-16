package com.edity.app.gallery

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.edity.app.design.Corner
import com.edity.app.design.Duo
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityCard
import com.edity.app.design.Glyph
import com.edity.app.design.Icon
import com.edity.app.design.Logo
import com.edity.app.design.Palette
import com.edity.app.design.Star
import com.edity.app.design.Text
import com.edity.app.design.Type

fun LazyListScope.icons() {
    item {
        EdityCard {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                DuoIcon.entries.forEach { icon ->
                    Column(Modifier.width(70.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Duo(icon, size = 30.dp)
                        Text(icon.name, style = Type.Xs, maxLines = 1)
                    }
                }
            }
        }
    }
    item {
        FlowRow(Modifier.background(Palette.Ink, Corner.card).padding(18.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            DuoIcon.entries.forEach { Duo(it, invert = true) }
            Glyph.entries.forEach { Icon(it, tint = Color.White) }
        }
    }
    item { EdityCard { FlowRow(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) { Glyph.entries.forEach { Icon(it) } } } }
    item { Box { Star(size = 120.dp, bob = true) } }
    item { Logo() }
}
