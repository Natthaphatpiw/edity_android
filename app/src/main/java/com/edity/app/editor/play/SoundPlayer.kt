package com.edity.app.editor.play

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.edity.app.core.generated.Project
import com.edity.app.editor.engine.length
import com.edity.app.editor.media.PcmFile
import com.edity.app.editor.media.SoundLimiter
import com.edity.app.editor.media.SoundMix
import kotlin.math.max
import kotlin.math.min

/** Plays the mix and keeps the time: the picture follows what is heard. A project without sound plays silence, so the clock is always the same one */
internal class SoundPlayer(private val onEnd: () -> Unit) {
    private var project: Project? = null
    @Volatile private var mix: SoundMix? = null
    @Volatile private var end = 0.0
    @Volatile private var run: Run? = null

    /** nothing is heard while a voice is recorded: the microphone would hear it too */
    @Volatile var quiet = false

    val playing get() = run != null
    /** seconds on the timeline being heard now */
    val now get() = run?.now ?: 0.0

    /** while nothing plays the mix is made at the next start: a drag changes the project many times a second */
    fun load(p: Project) {
        project = p
        end = p.length
        mix = if (playing) SoundMix(p) else null
    }

    fun start(from: Double) {
        stop()
        if (mix == null) mix = project?.let(::SoundMix)
        run = Run(from).also { it.start() }
    }

    fun stop() {
        run?.quit = true
        run = null
    }

    private inner class Run(private val from: Double) : Thread("sound") {
        @Volatile var quit = false
        @Volatile private var track: AudioTrack? = null
        private val first = (from * PcmFile.RATE).toInt()
        private val stamp = android.media.AudioTimestamp()
        private val began = System.nanoTime()
        private var last = from
        private var lazy = false

        val now: Double
            @Synchronized get() {
                val t = track ?: return last
                val frames = runCatching {
                    if (t.getTimestamp(stamp) && stamp.framePosition > 0) stamp.framePosition + (System.nanoTime() - stamp.nanoTime) * PcmFile.RATE / 1_000_000_000.0 else t.playbackHeadPosition.toDouble()
                }.getOrDefault(0.0)
                val since = (System.nanoTime() - began) / 1e9
                // no sound device, or one that never starts: the phone's own clock
                if (frames <= 0 && since > 0.7) lazy = true
                last = max(last, from + if (lazy) since - 0.1 else min(frames / PcmFile.RATE, since + 0.02))
                return min(last, end)
            }

        override fun run() {
            android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_AUDIO)
            val block = 960
            val least = AudioTrack.getMinBufferSize(PcmFile.RATE, AudioFormat.CHANNEL_OUT_STEREO, AudioFormat.ENCODING_PCM_16BIT)
            val t = try {
                AudioTrack(
                    AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MOVIE).build(),
                    AudioFormat.Builder().setSampleRate(PcmFile.RATE).setChannelMask(AudioFormat.CHANNEL_OUT_STEREO).setEncoding(AudioFormat.ENCODING_PCM_16BIT).build(),
                    max(least, block * 4 * 5), AudioTrack.MODE_STREAM, android.media.AudioManager.AUDIO_SESSION_ID_GENERATE,
                )
            } catch (_: RuntimeException) { // sound hardware taken: play on without it
                null
            }
            val out = ShortArray(block * 2)
            val limiter = SoundLimiter()
            var at = first
            try {
                if (quiet) t?.setVolume(0f)
                t?.play()
                track = t
                while (!quit && at < end * PcmFile.RATE) {
                    val m = mix
                    if (m == null) java.util.Arrays.fill(out, 0) else limiter.run(m, out, at, block)
                    if (t == null || t.write(out, 0, out.size) < 0) sleep(20)
                    at += block
                }
                if (!quit) {
                    runCatching { t?.stop() }
                    while (!quit && now < end - 0.02 && System.nanoTime() - began < ((end - from) + 2) * 1e9) sleep(10)
                    if (!quit) onEnd()
                }
            } catch (_: InterruptedException) {
            } finally {
                track = null
                runCatching { t?.pause(); t?.flush() }
                t?.release()
            }
        }
    }
}
