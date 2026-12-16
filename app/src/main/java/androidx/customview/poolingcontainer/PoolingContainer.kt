/*
 * Stands in for the library androidx.customview:customview-poolingcontainer, which is missing from the
 * offline Gradle cache. Compose asks it whether a ComposeView sits in a RecyclerView. This app has
 * none, so the answer is always no. Delete this file once the real library may be downloaded
 * (see ARCHITECTURE.md, "Libraries").
 */
@file:JvmName("PoolingContainer")
@file:Suppress("UNUSED_PARAMETER", "unused", "UnusedReceiverParameter")

package androidx.customview.poolingcontainer

import android.view.View

fun interface PoolingContainerListener {
    fun onRelease()
}

val View.isWithinPoolingContainer: Boolean
    @JvmName("isWithinPoolingContainer") get() = false

fun View.addPoolingContainerListener(listener: PoolingContainerListener) = Unit

fun View.removePoolingContainerListener(listener: PoolingContainerListener) = Unit
