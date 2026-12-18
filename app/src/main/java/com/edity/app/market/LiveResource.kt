package com.edity.app.market

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import com.edity.app.core.session.Session
import com.edity.app.core.state.Loadable
import com.edity.app.core.state.StaysFresh
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop

/**
 * For a [Loadable] that a screen's model holds itself, because its question changes while the old answer stays in
 * view. It gets what `resource(…)` does by itself: it loads again after `Changes.tell(on)`, when the network is back, and
 * for somebody who signed in.
 */
@Composable
internal fun KeepFresh(of: Loadable<*>, on: String? = null) {
    StaysFresh(of, on)
    val me = Session.user?.id
    var last by rememberSaveable { mutableStateOf(me) }
    LaunchedEffect(me) { if (last != me) { last = me; of.reload() } }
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
