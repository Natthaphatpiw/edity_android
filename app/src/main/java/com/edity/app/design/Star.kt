package com.edity.app.design

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.edity.app.R

/**
 * น้อง Edity, the 3D picture. Once per screen, and only where Edity itself says or does something. [bob] while it
 * waits for someone. To let it stand behind a card, draw it before the card and let the card cover its feet.
 */
@Composable
fun Star(modifier: Modifier = Modifier, size: Dp = 180.dp, bob: Boolean = false) {
    val lift = if (bob) rememberInfiniteTransition(label = "bob").animateFloat(0f, 1f, infiniteRepeatable(tween(1700, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "lift") else null
    Image(
        painterResource(if (size <= 72.dp) R.drawable.star_small else R.drawable.star),
        contentDescription = null,
        modifier.width(size).aspectRatio(1000f / 981f).graphicsLayer { if (lift != null) translationY = -6.dp.toPx() * lift.value },
    )
}

/** the word Edity */
@Composable
fun Logo(modifier: Modifier = Modifier, height: Dp = 32.dp) =
    Image(painterResource(R.drawable.logo), contentDescription = "Edity", modifier.height(height).aspectRatio(420f / 162f))
