package com.edity.app.shared

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.edity.app.design.ChipFlow

/** several of a set of choices, at most [most]; the rest go quiet when the number is reached */
@Composable
fun ChipPicks(options: Map<String, String>, picked: List<String>, onChange: (List<String>) -> Unit, modifier: Modifier = Modifier, most: Int = 99, enabled: Boolean = true) =
    ChipFlow(options.toList(), { it in picked }, { onChange(if (it in picked) picked - it else picked + it) }, modifier, enabled = { enabled && (it in picked || picked.size < most) })

/** exactly one of a set of choices, all in sight */
@Composable
fun ChipPick(options: Map<String, String>, picked: String, onPick: (String) -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) =
    ChipFlow(options.toList(), { it == picked }, onPick, modifier, enabled = { enabled })
