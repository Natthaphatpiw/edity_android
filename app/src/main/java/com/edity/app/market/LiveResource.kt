package com.edity.app.market

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.semantics.error
import com.edity.app.core.Online
import com.edity.app.core.state.Changes
import com.edity.app.core.state.Resource
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop

/**
 * For a [Resource] that a screen's model holds itself, because its question changes while the old answer stays in
 * view. It gets what `resource(…)` does by itself: it loads again after `Changes.tell(on)` and when the network is back.
 */
@Composable
internal fun KeepFresh(of: Resource<*>, on: String? = null) {
    val version = if (on == null) 0 else Changes[on]
    LaunchedEffect(of, version) { of.see(version) }
    LaunchedEffect(of, Online.now) { if (Online.now && of.error?.offline == true) of.reload() }
}

/** calls [look] a moment after [key] stopped changing, not for the value it starts with */
@Composable
internal fun <K> Debounced(key: () -> K, look: () -> Unit) {
    val now by rememberUpdatedState(look)
    LaunchedEffect(Unit) {
        snapshotFlow(key).drop(1).collectLatest {
            delay(280)
            now()
        }
    }
}
