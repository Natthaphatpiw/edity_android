package com.edity.app.design

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.progressSemantics
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** how far a thing has got, 0 to 1. Only with a real number behind it: otherwise use [Spinner] */
@Composable
fun ProgressBar(progress: Float, modifier: Modifier = Modifier, label: String = "ความคืบหน้า") {
    val shown by animateFloatAsState(progress.coerceIn(0f, 1f), Motion.normal())
    Box(
        modifier.fillMaxWidth().height(12.dp).clip(Corner.pill).background(Palette.N100)
            .semantics { contentDescription = label }
            .progressSemantics(progress.coerceIn(0f, 1f))
            .drawBehind { drawRoundRect(Palette.Sky, size = size.copy(width = size.width * shown), cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.height / 2)) },
    )
}

/** a turning ring for a wait of unknown length */
@Composable
fun Spinner(modifier: Modifier = Modifier, size: Dp = 24.dp, color: Color = Palette.Ink) {
    val turn by rememberInfiniteTransition(label = "spinner").animateFloat(0f, 360f, infiniteRepeatable(tween(900, easing = LinearEasing)), label = "turn")
    Spacer(
        modifier.size(size).progressSemantics().drawBehind {
            val w = this.size.minDimension * 0.12f
            val inset = w / 2
            val box = androidx.compose.ui.geometry.Size(this.size.width - w, this.size.height - w)
            val at = androidx.compose.ui.geometry.Offset(inset, inset)
            drawArc(color.copy(alpha = color.alpha * 0.2f), 0f, 360f, false, at, box, style = Stroke(w))
            rotate(turn) { drawArc(color, -90f, 90f, false, at, box, style = Stroke(w, cap = StrokeCap.Round)) }
        },
    )
}

/** a grey shape that breathes where content will be. Give it the content's own size */
@Composable
fun Skeleton(modifier: Modifier = Modifier, shape: Shape = Corner.inner) {
    val a = rememberInfiniteTransition(label = "skeleton").animateFloat(1f, 0.45f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "alpha")
    Spacer(modifier.graphicsLayer { alpha = a.value }.background(Palette.Ink.copy(alpha = 0.055f), shape).clearAndSetSemantics { })
}

/** rows that are still loading */
@Composable
fun SkeletonRows(rows: Int = 3, modifier: Modifier = Modifier, height: Dp = 56.dp) {
    Column(modifier.fillMaxWidth().semantics { contentDescription = "กำลังโหลด" }, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        repeat(rows) { Skeleton(Modifier.fillMaxWidth().height(height), Corner.field) }
    }
}
