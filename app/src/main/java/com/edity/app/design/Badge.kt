package com.edity.app.design

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/** Remembers a count and says when it went up. The first number that is known is where it starts, not news */
internal class Counted {
    private var last: Int? = null

    fun wentUp(count: Int?): Boolean {
        val before = last
        last = count
        return count != null && before != null && count > before
    }
}

/** the jump of a count that went up: to a quarter larger and back in 260 ms. [tilt] is for the bell it sits on */
@Stable
internal class Bump {
    private val jump = Animatable(0f)
    private val tip = Animatable(0f)
    val scale get() = 1f + 0.25f * jump.value
    val tilt get() = tip.value

    suspend fun go() = coroutineScope {
        launch { jump.animateTo(1f, tween(110)); jump.animateTo(0f, tween(150)) }
        launch { tip.animateTo(0f, keyframes { durationMillis = 420; -14f at 90; 10f at 220; -5f at 330 }) }
        Unit
    }
}

@Composable
internal fun rememberBump(count: Int?): Bump {
    val bump = remember { Bump() }
    val counted = remember { Counted() }
    LaunchedEffect(count) { if (counted.wentUp(count)) bump.go() }
    return bump
}

/** the red waiting count on a round button or a tab. Nothing is drawn at zero; the button's label says the number to TalkBack */
@Composable
internal fun CountBadge(count: Int, modifier: Modifier = Modifier, bump: Bump = rememberBump(count)) {
    if (count <= 0) return
    // grows with the reader's text, but not so far that it hides the icon it sits on; the label says the number
    val density = LocalDensity.current
    val size = with(density) { minOf(Type.Xs.fontSize.toDp(), 15.dp) }
    val side = size * 1.58f
    Box(
        modifier
            .offset(x = 3.dp, y = (-3).dp)
            .graphicsLayer { scaleX = bump.scale; scaleY = bump.scale }
            .background(Color.White, Corner.pill)
            .padding(2.dp)
            .background(Palette.Alert, Corner.pill)
            .sizeIn(minWidth = side, minHeight = side)
            .padding(horizontal = 5.dp)
            .clearAndSetSemantics { },
        contentAlignment = Alignment.Center,
    ) {
        Text(if (count > 9) "9+" else "$count", style = Type.Xs.semibold.tabular.copy(fontSize = with(density) { size.toSp() }, lineHeight = with(density) { (size * 1.5f).toSp() }), color = Color.White)
    }
}

/** The same count in a row of text, null while it is not known yet. [orMore] when only so many could be counted: "30+" */
@Composable
fun CountMark(count: Int?, modifier: Modifier = Modifier, orMore: Boolean = false) {
    val bump = rememberBump(count)
    if (count == null || count <= 0) return
    val side = maxOf(22.dp, with(LocalDensity.current) { 19.sp.toDp() }) // stays round in large text
    Box(modifier.graphicsLayer { scaleX = bump.scale; scaleY = bump.scale }.background(Palette.Alert, Corner.pill).sizeIn(minWidth = side, minHeight = side).padding(horizontal = 6.dp), contentAlignment = Alignment.Center) {
        Text(if (count > 99) "99+" else if (orMore) "$count+" else "$count", style = Type.Xs.semibold.tabular, color = Color.White)
    }
}
