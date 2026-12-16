package com.edity.app.design

import androidx.activity.BackEventCompat
import androidx.activity.OnBackPressedCallback
import androidx.activity.OnBackPressedDispatcher
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.consumeAsFlow
import kotlinx.coroutines.launch

/** the activity's back dispatcher. (The library activity-compose is not in the offline cache, so these few lines are ours) */
val LocalBackDispatcher = staticCompositionLocalOf<OnBackPressedDispatcher?> { null }

/** runs [onBack] on the back gesture or button. The last one composed wins */
@Composable
fun BackHandler(enabled: Boolean = true, onBack: () -> Unit) {
    val now by rememberUpdatedState(onBack)
    PredictiveBack(enabled) { events ->
        events.collect { }
        now()
    }
}

/**
 * Follows the back gesture while the finger moves. [onBack] collects the events: when the flow ends the
 * gesture was finished, when it is cancelled the finger went back. The back button gives an empty flow.
 */
@Composable
fun PredictiveBack(enabled: Boolean = true, onBack: suspend (Flow<BackEventCompat>) -> Unit) {
    val dispatcher = LocalBackDispatcher.current ?: return
    val scope = rememberCoroutineScope()
    val now by rememberUpdatedState(onBack)
    val callback = remember(dispatcher) { GestureCallback(scope) { now(it) } }
    SideEffect { callback.isEnabled = enabled }
    DisposableEffect(dispatcher) {
        dispatcher.addCallback(callback)
        onDispose { callback.remove() }
    }
}

private class GestureCallback(private val scope: CoroutineScope, private val onBack: suspend (Flow<BackEventCompat>) -> Unit) : OnBackPressedCallback(true) {
    private var channel: Channel<BackEventCompat>? = null
    private var job: Job? = null

    private fun begin(): Channel<BackEventCompat> {
        job?.cancel()
        val events = Channel<BackEventCompat>(Channel.UNLIMITED)
        channel = events
        job = scope.launch(start = CoroutineStart.UNDISPATCHED) { onBack(events.consumeAsFlow()) }
        return events
    }

    override fun handleOnBackStarted(backEvent: BackEventCompat) { begin().trySend(backEvent) }
    override fun handleOnBackProgressed(backEvent: BackEventCompat) { channel?.trySend(backEvent) }
    override fun handleOnBackPressed() {
        (channel ?: begin()).close()
        channel = null
    }
    override fun handleOnBackCancelled() {
        job?.cancel()
        channel = null
    }
}
