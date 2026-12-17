package com.edity.app.editor.draw

import android.app.ActivityManager
import android.content.Context
import com.edity.app.core.Core

/**
 * How much memory the pictures and drawn letters of a project may hold on to, and the longest side a picture is read at. Textures are counted
 * against the app: a phone with 2 GB closes it long before the 360 MB a large phone can spare.
 */
internal data class PictureRoom(val stills: Long, val drawn: Long, val longest: Int) {
    companion object {
        private const val MB = 1L shl 20
        private const val GB = 1L shl 30

        /** [total] is what the system can use, always a little under the number on the box */
        fun of(total: Long, low: Boolean) = when {
            low || total < 3 * GB -> PictureRoom(72 * MB, 48 * MB, 1920)
            total < 6 * GB -> PictureRoom(140 * MB, 96 * MB, 2560)
            else -> PictureRoom(220 * MB, 140 * MB, 2560)
        }

        val here: PictureRoom by lazy {
            val m = Core.context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            of(ActivityManager.MemoryInfo().also(m::getMemoryInfo).totalMem, m.isLowRamDevice)
        }
    }
}
