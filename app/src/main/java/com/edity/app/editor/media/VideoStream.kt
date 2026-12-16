package com.edity.app.editor.media

import android.graphics.SurfaceTexture
import android.media.MediaCodec
import android.media.MediaCodecList
import android.media.MediaExtractor
import android.media.MediaFormat
import android.os.Build
import android.view.Surface
import com.edity.app.editor.draw.Gl
import com.edity.app.editor.draw.GlKit
import com.edity.app.editor.draw.Sheet
import java.io.File
import java.nio.ByteBuffer
import java.util.concurrent.Semaphore
import java.util.concurrent.TimeUnit

/**
 * One video being read: holds the last picture at or before the moment asked for, and one step further nothing is drawn.
 * Belongs to the thread that draws. [to] goes forward by decoding and jumps by the nearest key picture.
 */
internal class VideoStream(private val kit: GlKit, val asset: String, file: File, val software: Boolean) {
    private val ex = MediaExtractor()
    /** looks for key pictures without moving the reader */
    private val scout = MediaExtractor()
    private val codec: MediaCodec
    private val oes = Gl.oesTexture()
    private val surfaceTexture = SurfaceTexture(oes)
    private val surface = Surface(surfaceTexture)
    private val arrived = Semaphore(0)
    private val matrix = FloatArray(16)
    private val info = MediaCodec.BufferInfo()

    /** degrees clockwise the picture is turned for watching */
    val turn: Int
    /** as it is watched */
    val width: Int
    val height: Int

    /** the picture held, upright in memory as the camera wrote it; null before the first */
    var sheet: Sheet? = null
        private set
    var shown = NONE
        private set

    /** a picture taken out of the codec that may still be too early to draw, and the one after it */
    private var held = -1
    private var heldAt = NONE
    private var next = -1
    private var nextAt = NONE
    private var placed = false
    private var fedTo = NONE
    private var ended = false
    /** something went in since the last jump; something ever came out */
    private var fed = false
    private var spoke = false
    private val format: MediaFormat
    private val settings = ArrayDeque<ByteBuffer>()
    private var drained = false
    /** the clip it serves, and the last frame it was needed for */
    var owner: String? = null
    var usedAt = 0L

    init {
        try {
            ex.setDataSource(file.path)
            val track = (0 until ex.trackCount).first { ex.getTrackFormat(it).getString(MediaFormat.KEY_MIME).orEmpty().startsWith("video/") }
            ex.selectTrack(track)
            scout.setDataSource(file.path)
            scout.selectTrack(track)
            val f = ex.getTrackFormat(track)
            turn = if (f.containsKey(MediaFormat.KEY_ROTATION)) f.getInteger(MediaFormat.KEY_ROTATION) else 0
            // the turn is ours to make, so every phone does the same
            f.setInteger(MediaFormat.KEY_ROTATION, 0)
            val w = f.getInteger(MediaFormat.KEY_WIDTH)
            val h = f.getInteger(MediaFormat.KEY_HEIGHT)
            if (turn % 180 == 0) { width = w; height = h } else { width = h; height = w }
            if (Build.VERSION.SDK_INT >= 31 && f.containsKey(MediaFormat.KEY_COLOR_TRANSFER) && f.getInteger(MediaFormat.KEY_COLOR_TRANSFER).let { it == MediaFormat.COLOR_TRANSFER_HLG || it == MediaFormat.COLOR_TRANSFER_ST2084 })
                f.setInteger(MediaFormat.KEY_COLOR_TRANSFER_REQUEST, MediaFormat.COLOR_TRANSFER_SDR_VIDEO)
            surfaceTexture.setDefaultBufferSize(w, h)
            surfaceTexture.setOnFrameAvailableListener({ arrived.release() }, Frames.handler)
            format = f
            codec = open(f)
        } catch (e: Exception) {
            releaseSurfaces()
            throw e
        }
    }

    private fun open(f: MediaFormat): MediaCodec {
        val mime = requireNotNull(f.getString(MediaFormat.KEY_MIME))
        val c = if (!software) MediaCodec.createDecoderByType(mime) else {
            val decoder = MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos.firstOrNull { info ->
                !info.isEncoder && info.supportedTypes.any { it.equals(mime, ignoreCase = true) } &&
                    (if (Build.VERSION.SDK_INT >= 29) info.isSoftwareOnly else info.name.startsWith("OMX.google."))
            } ?: error("No software decoder for $mime")
            MediaCodec.createByCodecName(decoder.name)
        }
        try {
            c.configure(f, surface, null, 0)
            c.start()
        } catch (e: Exception) {
            c.release()
            throw e
        }
        return c
    }

    /**
     * Shows the picture of [seconds]. True when it is there; false when [deadline] (nanoTime) came first, and the next call goes on.
     * [coarse] shows the pictures on the way while a finger drags over the timeline.
     */
    fun to(seconds: Double, deadline: Long = Long.MAX_VALUE, coarse: Boolean = false): Boolean {
        val want = (seconds * 1e6 + 500).toLong().coerceAtLeast(0)
        val back = held >= 0 && want < heldAt || held < 0 && shown != NONE && want < shown
        if (!placed || back) jump(want) else if (!ended && want > fedTo + 400_000) {
            scout.seekTo(want, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
            if (scout.sampleTime > fedTo) jump(want)
        }
        while (true) {
            if (next < 0 && !drained) pull(deadline)
            if (next < 0) {
                if (held >= 0 && (drained || coarse)) drawHeld()
                return drained
            }
            if (nextAt > want) {
                // nothing lies before it: the file starts later than asked
                if (held < 0 && shown == NONE) { held = next; heldAt = nextAt; next = -1 }
                if (held >= 0) drawHeld()
                return true
            }
            if (held >= 0) codec.releaseOutputBuffer(held, false)
            held = next
            heldAt = nextAt
            next = -1
            if (System.nanoTime() > deadline) {
                if (coarse) drawHeld()
                return false
            }
        }
    }

    private fun drawHeld() {
        draw(held, heldAt)
        held = -1
    }

    private fun jump(want: Long) {
        ex.seekTo(want, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
        if (fed) {
            // the buffers taken out go back with it
            codec.flush()
            // flushed before it said anything, a codec has forgotten what it was told at the start
            if (!spoke) settings.addAll(listOf("csd-0", "csd-1", "csd-2").mapNotNull { if (format.containsKey(it)) format.getByteBuffer(it) else null })
        }
        fed = false
        held = -1
        next = -1
        placed = true
        fedTo = NONE
        ended = false
        drained = false
        shown = NONE
    }

    /** feeds the codec and takes the next picture out, until [deadline] */
    private fun pull(deadline: Long) {
        var idle = 0
        while (next < 0 && !drained) {
            while (!ended) {
                val i = codec.dequeueInputBuffer(0)
                if (i < 0) break
                fed = true
                val room = codec.getInputBuffer(i)!!
                val setting = settings.removeFirstOrNull()
                if (setting != null) {
                    room.put(setting.duplicate())
                    codec.queueInputBuffer(i, 0, setting.remaining(), 0, MediaCodec.BUFFER_FLAG_CODEC_CONFIG)
                    continue
                }
                val n = ex.readSampleData(room, 0)
                if (n < 0) {
                    codec.queueInputBuffer(i, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                    ended = true
                } else {
                    val t = ex.sampleTime
                    codec.queueInputBuffer(i, 0, n, t, 0)
                    fedTo = maxOf(fedTo, t)
                    ex.advance()
                }
            }
            val o = codec.dequeueOutputBuffer(info, 3000)
            if (o != MediaCodec.INFO_TRY_AGAIN_LATER) spoke = true
            if (o >= 0) {
                if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) drained = true
                if (info.size > 0 || info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM == 0) { next = o; nextAt = info.presentationTimeUs } else codec.releaseOutputBuffer(o, false)
            } else if (o == MediaCodec.INFO_TRY_AGAIN_LATER) {
                if (System.nanoTime() > deadline) return
                // a codec that says nothing for three seconds has hung
                check(++idle <= 1000) { "Video decoder timed out" }
            }
        }
    }

    private fun draw(index: Int, at: Long) {
        arrived.drainPermits()
        codec.releaseOutputBuffer(index, true)
        check(arrived.tryAcquire(600, TimeUnit.MILLISECONDS)) { "Video texture timed out" }
        surfaceTexture.updateTexImage()
        surfaceTexture.getTransformMatrix(matrix)
        val side = turn % 180 != 0
        val into = sheet ?: kit.sheet(if (side) height else width, if (side) width else height).also { sheet = it }
        kit.copyOes(oes, matrix, into)
        shown = at
    }

    fun release() {
        runCatching { codec.stop() }
        try { codec.release() } finally { releaseSurfaces() }
    }

    private fun releaseSurfaces() {
        surface.release()
        surfaceTexture.release()
        ex.release()
        scout.release()
        sheet?.release()
        Gl.deleteTexture(oes)
    }

    companion object { const val NONE = Long.MIN_VALUE / 4 }
}

/** decoders say on this thread that a picture has arrived; the drawing thread waits for it */
internal object Frames {
    val handler by lazy { android.os.Handler(android.os.HandlerThread("frames").apply { start() }.looper) }
}
