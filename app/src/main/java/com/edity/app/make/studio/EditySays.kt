package com.edity.app.make.studio

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.edity.app.design.Heading
import com.edity.app.design.Palette
import com.edity.app.design.Star
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.design.raiseShadow

/** น้อง Edity behind the edge of the sheet, saying one line */
@Composable
internal fun EditySays(words: String, modifier: Modifier = Modifier) {
    val star = if (LocalDensity.current.fontScale > 1.15f || LocalConfiguration.current.screenHeightDp < 480) 112.dp else 156.dp
    Box(modifier.fillMaxWidth().heightIn(min = star * 0.82f)) {
        Star(Modifier.align(Alignment.BottomEnd).offset(x = 8.dp, y = star * 0.16f), size = star)
        Box(
            Modifier.padding(end = star - 10.dp, bottom = 26.dp, top = 4.dp).widthIn(max = 260.dp).raiseShadow(Bubble).background(Palette.Card, Bubble).padding(horizontal = 18.dp, vertical = 14.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
        ) { Heading(words, style = Type.Lg.medium) }
    }
}

private val Bubble = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomEnd = 6.dp, bottomStart = 24.dp)
