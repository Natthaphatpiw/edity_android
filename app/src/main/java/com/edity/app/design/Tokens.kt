package com.edity.app.design

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

object Space {
    /** from the screen's side to a card */
    val screen = 16.dp
    /** from the screen's side to text that stands on the ground */
    val text = 20.dp
    /** inside a card */
    val card = 18.dp
    /** between two cards */
    val cards = 14.dp
    /** above a section's heading on the ground */
    val section = 10.dp
    /** what is read never gets wider than this, on a tablet or a phone held sideways */
    val reading = 640.dp
    /** a page of cards side by side never gets wider than this */
    val page = 1120.dp
}

object Corner {
    val tag = RoundedCornerShape(6.dp)
    val tile = RoundedCornerShape(12.dp)
    val field = RoundedCornerShape(16.dp)
    val inner = RoundedCornerShape(20.dp)
    val card = RoundedCornerShape(24.dp)
    val sheet = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    val pill = CircleShape
}

/** 150 to 250 ms, only to show that something changed. The system's "remove animations" turns them all off */
object Motion {
    val settle = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
    val out = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
    const val QUICK = 150
    const val NORMAL = 220
    const val PAGE = 320
    fun <T> quick() = tween<T>(QUICK)
    fun <T> normal() = tween<T>(NORMAL, easing = settle)
    fun <T> page() = tween<T>(PAGE, easing = settle)
}
