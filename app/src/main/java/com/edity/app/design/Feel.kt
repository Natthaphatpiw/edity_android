package com.edity.app.design

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.MotionDurationScale

/*
 * What the hand feels. Three moments only: a switch was flipped, a hold is full, and a pull may be let go.
 * A tap has its ink and needs nothing more.
 */

internal fun View.feelSwitch(on: Boolean) =
    feel(if (Build.VERSION.SDK_INT >= 34) (if (on) HapticFeedbackConstants.TOGGLE_ON else HapticFeedbackConstants.TOGGLE_OFF) else HapticFeedbackConstants.CLOCK_TICK)

internal fun View.feelHeld() = feel(if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.LONG_PRESS)

internal fun View.feelReady() = feel(if (Build.VERSION.SDK_INT >= 34) HapticFeedbackConstants.GESTURE_THRESHOLD_ACTIVATE else HapticFeedbackConstants.CLOCK_TICK)

private fun View.feel(what: Int) { performHapticFeedback(what) }

/** the person asked their phone for no animations. What is drawn frame by frame and not by Compose's animations has to ask */
@Composable
internal fun standsStill(): Boolean = rememberCoroutineScope().coroutineContext[MotionDurationScale]?.scaleFactor == 0f
