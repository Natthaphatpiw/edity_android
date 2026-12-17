package com.edity.app.editor.media

import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import com.edity.app.core.Core
import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.MappedByteBuffer
import java.nio.ShortBuffer
import java.nio.channels.FileChannel
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * The sound of a file as plain numbers: 48,000 times a second, left and right in turn, 16 bits. Written to the cache once and then
 * read from any place, so scrubbing, the mix and the waves all start from the same numbers. It can be read while it is still being written.
 */
internal class PcmFile(val id: String, private val source: File, private val file: File) {
    /** pairs that can be read already */
    @Volatile var frames = 0
        private set
    @Volatile var done = false
        private set
    @Volatile var failed = false
        private set
    /** the loudest moment of every 1/50 s, 0…255 */
    @Volatile var peaks = ByteArray(0)
        private set
    private var map: MappedByteBuffer? = null
    private val waiting = Object()

    /** a view on the numbers, good for one reader. Null until something is there */
    fun reader(): ShortBuffer? {
        val m = map ?: return null
        return m.duplicate().order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
    }

    fun await() = synchronized(waiting) { while (!done) waiting.wait(500) }

    fun run() {
        try {
            if (file.exists() && file.length() > 0 && File(file.path + ".peaks").exists()) {
                RandomAccessFile(file, "r").use { map = it.channel.map(FileChannel.MapMode.READ_ONLY, 0, it.length()) }
                peaks = File(file.path + ".peaks").readBytes()
                frames = (file.length() / 4).toInt()
                file.setLastModified(System.currentTimeMillis())
            } else decode()
        } catch (_: Exception) { // a codec that gives up, a full disk: the clip is silent
            failed = true
            if (frames == 0) file.delete()
        } finally {
            done = true
            synchronized(waiting) { waiting.notifyAll() }
        }
    }

    private fun decode() {
        val ex = MediaExtractor()
        var codec: MediaCodec? = null
        val part = File(file.path + ".part")
        try {
            ex.setDataSource(source.path)
            val track = (0 until ex.trackCount).firstOrNull { ex.getTrackFormat(it).getString(MediaFormat.KEY_MIME).orEmpty().startsWith("audio/") } ?: run { failed = true; return }
            ex.selectTrack(track)
            val format = ex.getTrackFormat(track)
            val long = if (format.containsKey(MediaFormat.KEY_DURATION)) format.getLong(MediaFormat.KEY_DURATION) else 0L
            val room = ((long / 1e6 + 2) * RATE).toLong() * 4
            RandomAccessFile(part, "rw").use { raf ->
                raf.setLength(max(room, 4L * RATE))
                val out = raf.channel.map(FileChannel.MapMode.READ_WRITE, 0, raf.length()).order(ByteOrder.LITTLE_ENDIAN) as MappedByteBuffer
                map = out
                val c = MediaCodec.createDecoderByType(format.getString(MediaFormat.KEY_MIME)!!).also { codec = it }
                format.setInteger(MediaFormat.KEY_PCM_ENCODING, AudioFormat.ENCODING_PCM_16BIT)
                c.configure(format, null, null, 0)
                c.start()
                val sink = Sink(out.asShortBuffer(), (raf.length() / 4).toInt())
                val info = MediaCodec.BufferInfo()
                var fed = false
                var first = -1L
                while (true) {
                    if (!fed) {
                        val i = c.dequeueInputBuffer(4000)
                        if (i >= 0) {
                            val b = c.getInputBuffer(i)!!
                            val n = ex.readSampleData(b, 0)
                            if (n < 0) { c.queueInputBuffer(i, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM); fed = true } else {
                                c.queueInputBuffer(i, 0, n, max(0, ex.sampleTime), 0)
                                ex.advance()
                            }
                        }
                    }
                    val o = c.dequeueOutputBuffer(info, 4000)
                    if (o < 0) continue
                    val f = c.getOutputFormat(o)
                    if (info.size > 0) {
                        if (first < 0) first = info.presentationTimeUs
                        val b = c.getOutputBuffer(o)!!
                        b.position(info.offset).limit(info.offset + info.size)
                        // sound that starts later than the picture keeps its place
                        sink.seek(info.presentationTimeUs / 1e6, f.getInteger(MediaFormat.KEY_SAMPLE_RATE))
                        sink.add(b, f.getInteger(MediaFormat.KEY_CHANNEL_COUNT), f.getInteger(MediaFormat.KEY_SAMPLE_RATE), if (f.containsKey(MediaFormat.KEY_PCM_ENCODING)) f.getInteger(MediaFormat.KEY_PCM_ENCODING) else AudioFormat.ENCODING_PCM_16BIT)
                        frames = sink.written
                        peaks = sink.peaks()
                    }
                    c.releaseOutputBuffer(o, false)
                    if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0 || sink.full || Thread.interrupted()) break
                }
                raf.setLength(max(4L, frames * 4L))
            }
            File(file.path + ".peaks").writeBytes(peaks)
            part.renameTo(file)
        } finally {
            runCatching { codec?.stop() }
            codec?.release()
            ex.release()
            part.delete()
        }
    }

    /** takes whatever the codec gives and writes 48,000 stereo */
    private class Sink(private val out: ShortBuffer, private val room: Int) {
        var written = 0
            private set
        val full get() = written >= room
        private var pos = 0.0
        private var l0 = 0f
        private var r0 = 0f
        private var started = false
        private var peak = ByteArray(1024)
        private var loud = 0

        fun seek(seconds: Double, rate: Int) {
            val at = (seconds * RATE).toInt()
            // codecs round their times: only a real gap is filled
            if (at - written > RATE / 25) { while (written < min(at, room)) put(0f, 0f); started = false }
            if (rate <= 0) return
        }

        fun add(b: ByteBuffer, channels: Int, rate: Int, encoding: Int) {
            b.order(ByteOrder.LITTLE_ENDIAN)
            val float = encoding == AudioFormat.ENCODING_PCM_FLOAT
            val n = b.remaining() / (if (float) 4 else 2) / channels
            val fb = if (float) b.asFloatBuffer() else null
            val sb = if (float) null else b.asShortBuffer()
            fun at(i: Int, c: Int) = if (fb != null) fb.get(i * channels + c) * 32767f else sb!!.get(i * channels + c).toFloat()
            val step = rate.toDouble() / RATE
            for (i in 0 until n) {
                var l = at(i, 0)
                var r = if (channels > 1) at(i, 1) else l
                if (channels >= 6) { // front, middle and back of a surround track
                    val mid = at(i, 2) * 0.707f
                    l = (l + mid + at(i, 4) * 0.707f) * 0.6f
                    r = (r + mid + at(i, 5) * 0.707f) * 0.6f
                }
                if (rate == RATE) { put(l, r); continue }
                if (!started) { started = true; l0 = l; r0 = r; pos = 0.0; put(l, r); pos += step; continue }
                while (pos <= 1.0) {
                    val f = pos.toFloat()
                    put(l0 + (l - l0) * f, r0 + (r - r0) * f)
                    pos += step
                }
                pos -= 1.0
                l0 = l
                r0 = r
            }
        }

        private fun put(l: Float, r: Float) {
            if (written >= room) return
            out.put(written * 2, l.toInt().coerceIn(-32768, 32767).toShort())
            out.put(written * 2 + 1, r.toInt().coerceIn(-32768, 32767).toShort())
            loud = max(loud, max(abs(l), abs(r)).toInt())
            written++
            if (written % PEAK == 0) {
                val i = written / PEAK - 1
                if (i >= peak.size) peak = peak.copyOf(peak.size * 2)
                peak[i] = min(255, loud / 128).toByte()
                loud = 0
            }
        }

        fun peaks(): ByteArray = peak.copyOf(written / PEAK)
    }

    companion object {
        const val RATE = 48_000
        const val PEAK = RATE / 50
    }
}

/** every sound once, the longest unused thrown away when the cache grows past its share */
internal object PcmFiles {
    private val open = ConcurrentHashMap<String, PcmFile>()
    private val worker = Executors.newFixedThreadPool(2) { Thread(it, "pcm").apply { priority = Thread.NORM_PRIORITY - 1 } }
    private val dir by lazy { File(Core.context.cacheDir, "pcm").apply { mkdirs() } }
    private const val ROOM = 900L * 1024 * 1024

    /** starts reading when it has not been read. Null when the file is not here */
    fun get(id: String): PcmFile? {
        val media = MediaShelf.current
        val key = media.key + "_" + id
        open[key]?.let { return it }
        val source = media.file(id) ?: return null
        return open.computeIfAbsent(key) { PcmFile(key, source, File(dir, media.key + "_" + source.nameWithoutExtension + ".pcm")).also { f -> worker.execute { trim(); f.run() } } }
    }

    /** waits until all of it is there; called off the main thread */
    fun whole(id: String): PcmFile? = get(id)?.also { it.await() }?.takeIf { it.frames > 0 }

    private fun trim() {
        val all = dir.listFiles()?.filter { it.name.endsWith(".pcm") } ?: return
        var size = all.sumOf { it.length() }
        for (f in all.sortedBy { it.lastModified() }) {
            if (size < ROOM) break
            if (open.values.any { it.id == f.nameWithoutExtension }) continue
            size -= f.length()
            f.delete()
            File(f.path + ".peaks").delete()
        }
    }

    fun forget(owner: String, id: String) {
        open.remove(owner + "_" + id)
        val name = owner + "_" + id.filter { it.isLetterOrDigit() || it == '_' || it == '-' }
        File(dir, "$name.pcm").delete()
        File(dir, "$name.pcm.peaks").delete()
    }
}
