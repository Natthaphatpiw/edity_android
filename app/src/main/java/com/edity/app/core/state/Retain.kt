package com.edity.app.core.state

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import com.edity.app.BuildConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel

/** What one open screen keeps: its models and loaded data, by name. The shell makes one per page on the stack and closes it when the page is closed */
class ScreenStore {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private class Held(val keys: List<Any?>, val value: Any)
    private val held = HashMap<String, Held>()
    private val inUse = HashMap<String, Int>()

    @Suppress("UNCHECKED_CAST")
    fun <T : Any> get(name: String, keys: List<Any?>, make: (CoroutineScope) -> T): T {
        val old = held[name]
        if (old != null && old.keys == keys) return old.value as T
        return make(scope).also { held[name] = Held(keys, it) }
    }

    /** two things with one name would share one value without anybody noticing */
    internal fun use(name: String, by: Int) {
        val n = inUse.merge(name, by, Int::plus) ?: 0
        check(!BuildConfig.DEBUG || n < 2) { "two things on this screen are called \"$name\"" }
    }

    fun close() {
        scope.cancel()
        held.clear()
    }
}

val LocalScreenStore = staticCompositionLocalOf { ScreenStore() }

/**
 * `remember` that also lives through rotation and while the page is behind another one. The place to make a
 * screen's model: `val model = retain("planner", id) { scope -> PlannerModel(scope, id) }`.
 * [name] is free to choose, once per screen. Other [keys] than last time make a new one. The scope ends with the screen.
 */
@Composable
fun <T : Any> retain(name: String, vararg keys: Any?, make: (CoroutineScope) -> T): T {
    val store = LocalScreenStore.current
    DisposableEffect(store, name) {
        store.use(name, 1)
        onDispose { store.use(name, -1) }
    }
    return remember(store, name, *keys) { store.get(name, keys.toList(), make) }
}
