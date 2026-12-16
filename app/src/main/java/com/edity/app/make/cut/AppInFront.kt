package com.edity.app.make.cut

import android.app.Activity
import android.app.Application
import android.os.Bundle
import com.edity.app.core.Core
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first

/** Whether the person is looking at the app. The system cuts the line of an app that is not, and that is no reason to give up a clip */
internal object AppInFront : Application.ActivityLifecycleCallbacks {
    private val open = MutableStateFlow(true)
    /** when the app was last left, in milliseconds */
    var leftAt = 0L
        private set

    init { (Core.context as Application).registerActivityLifecycleCallbacks(this) }

    suspend fun wait() { open.first { it } }

    override fun onActivityStarted(activity: Activity) { open.value = true }
    override fun onActivityStopped(activity: Activity) { if (!activity.isChangingConfigurations) { open.value = false; leftAt = System.currentTimeMillis() } }
    override fun onActivityCreated(activity: Activity, saved: Bundle?) = Unit
    override fun onActivityResumed(activity: Activity) = Unit
    override fun onActivityPaused(activity: Activity) = Unit
    override fun onActivitySaveInstanceState(activity: Activity, out: Bundle) = Unit
    override fun onActivityDestroyed(activity: Activity) = Unit
}
