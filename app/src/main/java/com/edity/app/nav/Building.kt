package com.edity.app.nav

import androidx.compose.runtime.Composable
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityCard
import com.edity.app.design.EmptyState
import com.edity.app.design.Page

/** stands in for a screen nobody has written yet */
@Composable
fun Building(title: String) = Page(title) { item { EdityCard { EmptyState("กำลังทำ", icon = DuoIcon.Layers) } } }
