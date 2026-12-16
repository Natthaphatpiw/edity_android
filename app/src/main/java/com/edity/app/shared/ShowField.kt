package com.edity.app.shared

import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.edity.app.hub.planner.with

/** Scrolls to a field with something wrong in it and leaves it clear of the page's title and foot, which lie over the scrolling part */
suspend fun BringIntoViewRequester.showField(density: Density) = with(density) { bringIntoView(Rect(0f, -144.dp.toPx(), 1f, 250.dp.toPx())) }
