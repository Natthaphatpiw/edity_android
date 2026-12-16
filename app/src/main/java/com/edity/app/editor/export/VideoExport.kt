package com.edity.app.editor.export

import android.graphics.Bitmap
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.opengl.GLES30
import androidx.core.graphics.createBitmap
import com.edity.app.core.Core
import com.edity.app.core.allocatableBytes
import com.edity.app.core.generated.Project
import com.edity.app.core.net.ApiException
import com.edity.app.editor.ExportOptions
import com.edity.app.editor.draw.FrameRenderer
import com.edity.app.editor.draw.GlContext
import com.edity.app.editor.draw.GlKit
import com.edity.app.editor.draw.Painter
import com.edity.app.editor.engine.FileSize
import com.edity.app.editor.engine.length
import com.edity.app.editor.engine.sizeOf
import com.edity.app.editor.engine.videosAt
import com.edity.app.editor.media.ExactSources
import com.edity.app.editor.media.PcmFile
import com.edity.app.editor.media.SoundLimiter
import com.edity.app.editor.media.SoundMix
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer
import java.util.concurrent.Executors
import kotlin.coroutines.coroutineContext
import kotlin.math.ceil
import kotlin.math.min
import kotlin.math.roundToInt

/** Turns a project into a file, or into one picture, with the same [FrameRenderer] the player uses (EDITOR_FORMAT 6) */
internal object VideoExport {
    /** a drawing context belongs to one thread, and one job at a time is as much as a phone can do */
    private val studio = Executors.newSingleThreadExecutor { Thread(it, "export") }.asCoroutineDispatcher()
    private val turn = Mutex()

    suspend fun run(p: Project, o: ExportOptions, onProgress: (Float) -> Unit): File = turn.withLock {
        withContext(studio) {
            val seconds = min(p.length, o.seconds ?: Double.MAX_VALUE)
            if (seconds <= 0) throw ApiException(400, "ยังไม่มีคลิปให้ส่งออก")
            val (w, h) = sizeOf(p.aspectRatio, o.height)
            val dir = File(Core.context.cacheDir, "exports").apply { mkdirs() }
            dir.listFiles()?.filter { System.currentTimeMillis() - it.lastModified() > 6 * 3_600_000 }?.forEach { it.delete() }
            val room = FileSize.bytes(p, o.height, o.fps, o.small)
            if (allocatableBytes(dir) < room * 1.5 + 30_000_000) throw ApiException(400, "พื้นที่ในเครื่องไม่พอสำหรับไฟล์นี้ ลบไฟล์ที่ไม่ใช้แล้วลองใหม่")
            val file = File(dir, "export-${System.currentTimeMillis()}.mp4")
            var ok = false
            try {
                onProgress(0f)
                val sound = AacTrack.make(p, seconds, o.small) { onProgress(it * 0.06f) }
                write(p, o, w, h, seconds, sound, file) { onProgress(0.06f + it * 0.94f) }
                ok = true
                file
            } catch (e: CancellationException) {
                throw e
            } catch (e: ApiException) {
                throw e
            } catch (e: Exception) {
                throw ApiException(500, "ส่งออกไม่สำเร็จ ปิดแอปอื่นที่ใช้วิดีโออยู่แล้วลองใหม่ หรือเลือก 720p")
            } finally {
                if (!ok) file.delete()
            }
        }
    }

    private fun encoder(w: Int, h: Int, o: ExportOptions): MediaCodec {
        // Build a fresh format per attempt. The copy constructor is unavailable on API 26–28.
        fun format() = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, w, h).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
            setInteger(MediaFormat.KEY_BIT_RATE, FileSize.picture(w, h, o.fps, o.small))
            setInteger(MediaFormat.KEY_FRAME_RATE, o.fps)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 2)
            setInteger(MediaFormat.KEY_COLOR_STANDARD, MediaFormat.COLOR_STANDARD_BT709)
            setInteger(MediaFormat.KEY_COLOR_RANGE, MediaFormat.COLOR_RANGE_LIMITED)
            setInteger(MediaFormat.KEY_COLOR_TRANSFER, MediaFormat.COLOR_TRANSFER_SDR_VIDEO)
        }
        fun open(f: MediaFormat): MediaCodec {
            val c = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
            try { c.configure(f, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE) } catch (e: Exception) { c.release(); throw e }
            return c
        }
        return try {
            open(format().apply {
                setInteger(MediaFormat.KEY_PROFILE, MediaCodecInfo.CodecProfileLevel.AVCProfileHigh)
                setInteger(MediaFormat.KEY_LEVEL, if (o.fps > 30) MediaCodecInfo.CodecProfileLevel.AVCLevel42 else MediaCodecInfo.CodecProfileLevel.AVCLevel4)
            })
        } catch (_: Exception) { // an encoder without the high profile
            open(format())
        }
    }

    private suspend fun write(p: Project, o: ExportOptions, w: Int, h: Int, seconds: Double, sound: AacTrack?, file: File, onProgress: (Float) -> Unit) {
        val job = coroutineContext
        val codec = encoder(w, h, o)
        val input = codec.createInputSurface()
        var gl: GlContext? = null
        var muxer: MediaMuxer? = null
        var renderer: FrameRenderer? = null
        var sources: ExactSources? = null
        try {
            codec.start()
            val context = GlContext().also { gl = it }
            val window = checkNotNull(context.window(input)) { "no surface" }
            val kit = GlKit()
            val r = FrameRenderer(kit).also { renderer = it }
            val from = ExactSources(kit, exporting = true).also { sources = it }
            val mux = MediaMuxer(file.path, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4).also { muxer = it }
            val info = MediaCodec.BufferInfo()
            var picture = -1
            var heard = -1

            /** true when the last picture is out */
            fun drain(wait: Boolean): Boolean {
                while (true) {
                    val i = codec.dequeueOutputBuffer(info, if (wait) 20_000 else 0)
                    when {
                        i == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            picture = mux.addTrack(codec.outputFormat)
                            if (sound != null) heard = mux.addTrack(sound.format)
                            mux.start()
                        }
                        i >= 0 -> {
                            if (info.size > 0 && info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG == 0) {
                                if (sound != null) sound.writeUntil(info.presentationTimeUs, mux, heard)
                                mux.writeSampleData(picture, codec.getOutputBuffer(i)!!, info)
                            }
                            codec.releaseOutputBuffer(i, false)
                            if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) return true
                        }
                        !wait -> return false
                    }
                    job.ensureActive()
                }
            }

            val frames = ceil(seconds * o.fps - 1e-6).toInt().coerceAtLeast(1)
            for (i in 0 until frames) {
                job.ensureActive()
                from.next(p.videosAt(i.toDouble() / o.fps))
                context.rest()
                val sheet = r.draw(p, i.toDouble() / o.fps, w, h, from, o.watermark)
                context.use(window)
                Painter(kit, 0, w, h, flip = true).full(GlKit.Pipe.Copy, tex = sheet)
                context.time(window, i * 1_000_000_000L / o.fps)
                context.swap(window)
                kit.give(sheet)
                drain(wait = false)
                onProgress((i + 1f) / frames)
            }
            codec.signalEndOfInputStream()
            drain(wait = true)
            sound?.writeUntil(Long.MAX_VALUE, mux, heard)
            mux.stop()
            context.drop(window)
        } finally {
            sources?.release()
            renderer?.release()
            gl?.release()
            runCatching { codec.stop() }
            codec.release()
            input.release()
            runCatching { muxer?.release() }
        }
    }

    /** one finished picture */
    suspend fun picture(p: Project, at: Double, longSide: Int): Bitmap? {
        val (fw, fh) = sizeOf(p.aspectRatio, 1080)
        val k = min(1.0, longSide.toDouble() / maxOf(fw, fh))
        return drawing { it.shot(p, at, (fw * k / 2).roundToInt() * 2, (fh * k / 2).roundToInt() * 2) }
    }

    /** a drawing table for single pictures */
    class Table(private val kit: GlKit, private val renderer: FrameRenderer, private val from: ExactSources) {
        fun shot(p: Project, at: Double, w: Int, h: Int): Bitmap {
            val sheet = renderer.draw(p, at.coerceIn(0.0, (p.length - 0.001).coerceAtLeast(0.0)), w, h, from)
            return read(sheet.fbo, w, h).also { kit.give(sheet) }
        }
    }

    /** null when this phone gives no drawing context: a list then shows a plain card */
    suspend fun <T> drawing(work: suspend (Table) -> T): T? = turn.withLock {
        withContext(studio) {
            var gl: GlContext? = null
            var renderer: FrameRenderer? = null
            var sources: ExactSources? = null
            try {
                gl = GlContext()
                val kit = GlKit()
                val r = FrameRenderer(kit).also { renderer = it }
                val from = ExactSources(kit).also { sources = it }
                work(Table(kit, r, from))
            } catch (e: CancellationException) {
                throw e
            } catch (_: IllegalStateException) {
                null
            } finally {
                sources?.release()
                renderer?.release()
                gl?.release()
            }
        }
    }

    fun read(fbo: Int, w: Int, h: Int): Bitmap {
        val b = ByteBuffer.allocateDirect(w * h * 4)
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, fbo)
        GLES30.glPixelStorei(GLES30.GL_PACK_ALIGNMENT, 1)
        GLES30.glReadPixels(0, 0, w, h, GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, b)
        b.rewind()
        return createBitmap(w, h).apply { copyPixelsFromBuffer(b) }
    }
}
