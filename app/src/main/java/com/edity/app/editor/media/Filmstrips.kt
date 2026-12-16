package com.edity.app.editor.media

import android.graphics.Bitmap
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.scale
import com.edity.app.core.generated.MediaAsset
import com.edity.app.editor.engine.isImage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.log2
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

/** The small pictures on the clips: frames of a video at round moments, so zooming and trimming find them again, and one picture of a still */
internal class Filmstrips(private val scope: CoroutineScope) {
    private class Strip { val frames = HashMap<Int, ImageBitmap>(); val wanted = ArrayDeque<Int>(); var working = false }
    private val strips = HashMap<String, Strip>()
    private val stills = HashMap<String, ImageBitmap?>()
    /** changes when pictures arrive: what draws them reads it */
    var news by mutableIntStateOf(0)
        private set
    private var telling = false

    /** milliseconds between two pictures of a strip where one covers [span] seconds of the file: a power of two, from 1/8 s */
    private fun step(span: Double) = (2.0.pow(floor(log2(max(0.125, span)))) * 1000).toInt()

    /** the frame for [at] seconds of the file, or the closest one there is while it is read */
    fun frame(a: MediaAsset, at: Double, span: Double): ImageBitmap? {
        val step = step(span)
        val key = (max(0.0, min(at, a.duration)) * 1000).toInt() / step * step
        val s = strips.getOrPut(a.id) { Strip() }
        s.frames[key]?.let { return it }
        if (key !in s.wanted) {
            s.wanted.addLast(key)
            if (s.wanted.size > 40) s.wanted.removeFirst()
        }
        if (!s.working) {
            s.working = true
            scope.launch { read(a, s, step) }
        }
        return s.frames.minByOrNull { abs(it.key - key) }?.value
    }

    private suspend fun read(a: MediaAsset, s: Strip, step: Int) {
        val file = MediaShelf.file(a.id)
        val reader = if (file == null) null else withContext(reading) { runCatching { FrameReader(file.path) }.getOrNull() }
        if (reader != null) {
            // the newest wish first: that is what is on screen
            while (true) {
                val key = s.wanted.removeLastOrNull() ?: break
                val b = withContext(reading) { reader.at(min(key / 1000.0, max(0.0, a.duration - 0.05)), step / 2000.0) } ?: continue
                if (s.frames.size > 200) s.frames.clear()
                s.frames[key] = b.asImageBitmap()
                tell()
            }
            withContext(reading) { reader.close() }
        } else {
            s.wanted.clear()
            delay(1500) // a file on its way is asked for again
        }
        s.working = false
    }

    /** one picture of a still, or the card of an empty slot */
    fun still(a: MediaAsset): ImageBitmap? {
        if (a.id in stills) return stills[a.id]
        stills[a.id] = null
        scope.launch {
            val b = withContext(reading) { StillFile.read(a, SIDE * 2) }
            if (b == null) { delay(1500); stills.remove(a.id) } else stills[a.id] = b.asImageBitmap()
            tell()
        }
        return null
    }

    fun forget(id: String) {
        strips.remove(id)
        stills.remove(id)
        news++
    }

    /** several at once make one redraw */
    private fun tell() {
        if (telling) return
        telling = true
        scope.launch { delay(50); telling = false; news++ }
    }

    companion object {
        const val SIDE = 132
        @OptIn(ExperimentalCoroutinesApi::class)
        private val reading = Dispatchers.IO.limitedParallelism(2)

        /** one picture of a file, for a shelf */
        suspend fun one(a: MediaAsset): Bitmap? = withContext(reading) {
            if (a.isImage) StillFile.read(a, SIDE * 3)
            else MediaShelf.file(a.id)?.let { f -> runCatching { FrameReader(f.path) }.getOrNull()?.run { at(min(0.5, a.duration / 2), 0.5).also { close() } } }
        }
    }
}

/** Small frames of a video for one reader at a time */
private class FrameReader(path: String) {
    private val from = MediaMetadataRetriever().apply { setDataSource(path) }
    private val index = MediaExtractor().apply {
        setDataSource(path)
        (0 until trackCount).firstOrNull { getTrackFormat(it).getString(MediaFormat.KEY_MIME).orEmpty().startsWith("video/") }?.let(::selectTrack)
    }
    private fun number(key: Int) = from.extractMetadata(key)?.toIntOrNull() ?: 0
    private val size = run {
        val w = number(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
        val h = number(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
        val k = Filmstrips.SIDE * 1.5 / max(1, min(w, h))
        if (number(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION) % 180 == 0) (w * k).roundToInt() to (h * k).roundToInt() else (h * k).roundToInt() to (w * k).roundToInt()
    }

    /** a picture a decoder can start with is ten times quicker to get: it will do when it is within [slack] */
    fun at(seconds: Double, slack: Double): Bitmap? = runCatching {
        val us = (seconds * 1e6).toLong()
        index.seekTo(us, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
        val near = index.sampleTime >= 0 && abs(index.sampleTime - us) <= slack * 1e6
        val how = if (near) MediaMetadataRetriever.OPTION_CLOSEST_SYNC else MediaMetadataRetriever.OPTION_CLOSEST
        if (Build.VERSION.SDK_INT >= 27) from.getScaledFrameAtTime(us, how, max(1, size.first), max(1, size.second))
        else from.getFrameAtTime(us, how)?.let { it.scale(max(1, size.first), max(1, size.second), true) }
    }.getOrNull()

    fun close() { runCatching { from.release() }; index.release() }
}
