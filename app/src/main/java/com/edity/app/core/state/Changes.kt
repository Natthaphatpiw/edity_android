package com.edity.app.core.state

import androidx.compose.runtime.mutableStateMapOf

/**
 * Tells pages further back that something they show has changed: `Changes.tell("orders")` after sending a draft,
 * and every `resource("…", on = "orders")` loads again as soon as it is seen.
 */
object Changes {
    private val counts = mutableStateMapOf<String, Int>()
    operator fun get(subject: String) = counts[subject] ?: 0
    fun tell(vararg subjects: String) = subjects.forEach { counts[it] = this[it] + 1 }
}
