package com.edity.app.editor.export

import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import com.edity.app.core.generated.Project
import com.edity.app.editor.engine.FileSize
import com.edity.app.editor.media.PcmFile
import com.edity.app.editor.media.SoundLimiter
import com.edity.app.editor.media.SoundMix
import kotlinx.coroutines.ensureActive
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.coroutines.coroutineContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

private const val PACKET = 1024

/**
 * The whole mix as AAC, made before the picture: a few seconds of work and a few MB.
 * Every AAC encoder starts with some silence of its own, and the muxer does not write down how much. So the delay is measured
 * once on this phone, filled up to whole packets, and those packets are left out: the sound then starts with the picture.
 */
internal class AacTrack private constructor(val format: MediaFormat, private val packets: List<ByteArray>) {
    private var next = 0
    private fun at(i: Int) = i * PACKET * 1_000_000L / PcmFile.RATE

    fun writeUntil(us: Long, mux: MediaMuxer, track: Int) {
        val info = MediaCodec.BufferInfo()
        while (next < packets.size && at(next) <= us) {
            info.set(0, packets[next].size, at(next), MediaCodec.BUFFER_FLAG_KEY_FRAME)
            mux.writeSampleData(track, ByteBuffer.wrap(packets[next]), info)
            next++
        }
    }

    companion object {
        /** null when nothing sounds: the file then has no sound track */
        suspend fun make(p: Project, seconds: Double, small: Boolean, onProgress: (Float) -> Unit): AacTrack? {
            val mix = SoundMix(p)
            if (mix.silent) return null
            mix.await()
            val job = coroutineContext
            val limiter = SoundLimiter()
            val lead = delay ?: runCatching { measure() }.getOrNull().also { delay = it } ?: 2048
            val pad = (PACKET - lead % PACKET) % PACKET
            val total = ceil(seconds * PcmFile.RATE).toInt()
            val part = ShortArray(PACKET * 2)
            val (format, all) = encode(pad + total, FileSize.sound(small)) { out, first, n ->
                job.ensureActive()
                val quiet = (pad - first).coerceIn(0, n)
                java.util.Arrays.fill(out, 0, quiet * 2, 0)
                if (n > quiet) {
                    limiter.run(mix, part, first + quiet - pad, n - quiet)
                    part.copyInto(out, quiet * 2, 0, (n - quiet) * 2)
                }
                onProgress(min(1f, first.toFloat() / total))
            }
            return AacTrack(format, all.drop((lead + pad) / PACKET).take(ceil(total / PACKET.toDouble()).toInt()))
        }

        @Volatile private var delay: Int? = null

        /** sends a short beep through encoder and decoder and looks where it comes out */
        private fun measure(): Int {
            val at = 9600
            fun beep(i: Int) = if (i in at until at + 960) (20000 * sin(2 * PI * 1000 * (i - at) / PcmFile.RATE)).toInt().toShort() else 0
            val (format, packets) = encode(24000, FileSize.sound(false)) { out, first, n -> for (i in 0 until n) { out[i * 2] = beep(first + i); out[i * 2 + 1] = out[i * 2] } }
            val heard = decode(format, packets)
            fun start(size: Int, v: (Int) -> Int): Int { val top = (0 until size).maxOf(v); return (0 until size).first { v(it) > top * 0.4 } }
            val late = start(heard.size) { abs(heard[it].toInt()) } - start(at + 960) { abs(beep(it).toInt()) }
            return late.also { check(it in 0..8192) }
        }

        private fun encode(total: Int, bits: Int, fill: (ShortArray, Int, Int) -> Unit): Pair<MediaFormat, List<ByteArray>> {
            val want = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, PcmFile.RATE, 2).apply {
                setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
                setInteger(MediaFormat.KEY_BIT_RATE, bits)
                setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16384)
            }
            val codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
            try {
                codec.configure(want, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
                codec.start()
                val packets = ArrayList<ByteArray>()
                var format: MediaFormat? = null
                val block = ShortArray(PACKET * 2)
                val info = MediaCodec.BufferInfo()
                // the sound runs on in silence until the encoder has given back all of it
                val length = total + PACKET * 4
                var fed = 0
                var ended = false
                while (true) {
                    if (!ended) {
                        val i = codec.dequeueInputBuffer(5000)
                        if (i >= 0) {
                            val us = fed * 1_000_000L / PcmFile.RATE
                            if (fed >= length) {
                                codec.queueInputBuffer(i, 0, 0, us, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                ended = true
                            } else {
                                val n = min(PACKET, max(0, total - fed))
                                if (n > 0) fill(block, fed, n)
                                java.util.Arrays.fill(block, n * 2, block.size, 0)
                                codec.getInputBuffer(i)!!.apply { clear() }.order(ByteOrder.nativeOrder()).asShortBuffer().put(block)
                                codec.queueInputBuffer(i, 0, PACKET * 4, us, 0)
                                fed += PACKET
                            }
                        }
                    }
                    val o = codec.dequeueOutputBuffer(info, if (ended) 5000 else 0)
                    if (o == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) format = codec.outputFormat
                    if (o < 0) continue
                    if (info.size > 0 && info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG == 0) {
                        val b = codec.getOutputBuffer(o)!!
                        b.position(info.offset)
                        packets += ByteArray(info.size).also { b.get(it) }
                    }
                    codec.releaseOutputBuffer(o, false)
                    if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) return checkNotNull(format) to packets
                }
            } finally {
                runCatching { codec.stop() }
                codec.release()
            }
        }

        /** the left side */
        private fun decode(encoded: MediaFormat, packets: List<ByteArray>): ShortArray {
            val plain = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, PcmFile.RATE, 2).apply { setByteBuffer("csd-0", encoded.getByteBuffer("csd-0")) }
            val codec = MediaCodec.createDecoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
            try {
                codec.configure(plain, null, null, 0)
                codec.start()
                val out = ArrayList<ShortArray>()
                val info = MediaCodec.BufferInfo()
                var fed = 0
                while (true) {
                    if (fed <= packets.size) {
                        val i = codec.dequeueInputBuffer(5000)
                        if (i >= 0) {
                            val us = fed * PACKET * 1_000_000L / PcmFile.RATE
                            if (fed == packets.size) codec.queueInputBuffer(i, 0, 0, us, MediaCodec.BUFFER_FLAG_END_OF_STREAM) else {
                                codec.getInputBuffer(i)!!.put(packets[fed])
                                codec.queueInputBuffer(i, 0, packets[fed].size, us, 0)
                            }
                            fed++
                        }
                    }
                    val o = codec.dequeueOutputBuffer(info, 5000)
                    if (o < 0) continue
                    val wide = codec.getOutputFormat(o).getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                    val b = codec.getOutputBuffer(o)!!.order(ByteOrder.nativeOrder()).asShortBuffer()
                    out += ShortArray(info.size / 2 / wide) { b.get(it * wide) }
                    codec.releaseOutputBuffer(o, false)
                    if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) return ShortArray(out.sumOf { it.size }).also { all -> var at = 0; out.forEach { it.copyInto(all, at); at += it.size } }
                }
            } finally {
                runCatching { codec.stop() }
                codec.release()
            }
        }
    }
}
