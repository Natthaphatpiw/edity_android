package com.edity.app.core.media

import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.os.Build
import androidx.core.graphics.scale

/**
 * The picture a video shows at [us], of [size] when given. Android 8 answers nothing for the last frame or two of a file: its reader meets the end
 * before it hands them over. The closest earlier frame it does give is used then, a sixtieth of a second back at a time, and only after that the
 * nearest one a decoder can start with, which may be seconds away.
 */
fun MediaMetadataRetriever.frameShown(us: Long, size: Pair<Int, Int>? = null): Bitmap? {
    for (back in 0..LOOK_BACK) {
        val at = us - back * 16_667L
        if (at < 0) break
        frame(at, MediaMetadataRetriever.OPTION_CLOSEST, size)?.let { return it }
    }
    return frame(us, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, size) ?: frame(us, MediaMetadataRetriever.OPTION_PREVIOUS_SYNC, size)
}

/** [how] is one of the retriever's OPTION_ values */
fun MediaMetadataRetriever.frame(us: Long, how: Int, size: Pair<Int, Int>?): Bitmap? = when {
    size == null -> getFrameAtTime(us, how)
    Build.VERSION.SDK_INT >= 27 -> getScaledFrameAtTime(us, how, size.first.coerceAtLeast(1), size.second.coerceAtLeast(1))
    else -> getFrameAtTime(us, how)?.let { it.scale(size.first.coerceAtLeast(1), size.second.coerceAtLeast(1), true) }
}

/** a fifth of a second: at 24 pictures a second that is five of them */
private const val LOOK_BACK = 12
