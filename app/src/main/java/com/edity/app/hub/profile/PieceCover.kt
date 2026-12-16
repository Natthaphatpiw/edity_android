package com.edity.app.hub.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.edity.app.core.generated.PortfolioItem
import com.edity.app.design.Corner
import com.edity.app.design.NetImage
import com.edity.app.design.Palette
import com.edity.app.design.PlatformIcon

/** the picture of a portfolio piece, or the mark of its channel */
@Composable
fun PieceCover(piece: PortfolioItem, modifier: Modifier = Modifier) {
    if (piece.thumb.isNotEmpty()) NetImage(piece.thumb, modifier, shape = Corner.tile)
    else Box(modifier.background(Palette.N100, Corner.tile), contentAlignment = Alignment.Center) { PlatformIcon(piece.platform, size = 24.dp, named = false) }
}
