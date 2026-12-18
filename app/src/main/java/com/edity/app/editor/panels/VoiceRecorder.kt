package com.edity.app.editor.panels

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.edity.app.core.Core
import com.edity.app.core.media.Picked
import com.edity.app.core.net.ApiException
import com.edity.app.editor.Editor
import com.edity.app.editor.engine.TimelineOps
import com.edity.app.editor.room.EditorModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.max

/** A voice over the clip: the pictures run without sound while one speaks, and the recording lands where it began */
@Stable
internal class VoiceRecorder(private val model: EditorModel) {
    var recording by mutableStateOf(false)
        private set
    /** put on the timeline */
    var keeping by mutableStateOf(false)
        private set
    var seconds by mutableDoubleStateOf(0.0)
        private set
    /** 0 to 1 */
    var level by mutableFloatStateOf(0f)
        private set
    var trouble by mutableStateOf<String?>(null)

    @Volatile private var quit = false

    /** called with the permission to use the microphone */
    @SuppressLint("MissingPermission")
    fun start() {
        if (recording || keeping) return
        trouble = null
        model.pause()
        val least = AudioRecord.getMinBufferSize(RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        val mic = runCatching { AudioRecord(MediaRecorder.AudioSource.MIC, RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, max(least, RATE)) }.getOrNull()?.takeIf { it.state == AudioRecord.STATE_INITIALIZED }
        if (mic == null) { trouble = "เปิดไมโครโฟนไม่ได้ ปิดแอปอื่นที่ใช้ไมค์อยู่แล้วลองใหม่"; return }
        quit = false
        recording = true
        seconds = 0.0
        val at = if (model.time >= model.length - 0.05) model.length else model.time
        model.scope.launch {
            val file = File(Core.context.cacheDir, "voice.wav")
            val length = withContext(Dispatchers.IO) { write(mic, file) { if (model.length > at + 0.05) { model.engine.quiet = true; model.play() } } }
            recording = false
            model.pause()
            model.engine.quiet = false
            level = 0f
            if (length > 0.2) keep(file, at) else {
                file.delete()
                // said, not dropped in silence: a press that was too quick, or a microphone that stopped by itself
                trouble = if (quit) "อัดสั้นเกินไป กดอัดแล้วพูดสักครู่ก่อนกดหยุด" else "ไมโครโฟนหยุดอัดเองก่อนได้เสียง ลองใหม่อีกครั้ง"
            }
        }
    }

    fun stop() { quit = true }

    private suspend fun write(mic: AudioRecord, file: File, onFirst: () -> Unit): Double {
        var bytes = 0L
        try {
            RandomAccessFile(file, "rw").use { out ->
                out.setLength(0)
                out.write(ByteArray(44))
                val part = ShortArray(RATE / 50)
                val raw = ByteBuffer.allocate(part.size * 2).order(ByteOrder.LITTLE_ENDIAN)
                mic.startRecording()
                while (!quit) {
                    val n = mic.read(part, 0, part.size)
                    if (n <= 0) break
                    if (bytes == 0L) withContext(Dispatchers.Main) { onFirst() }
                    raw.clear()
                    raw.asShortBuffer().put(part, 0, n)
                    out.write(raw.array(), 0, n * 2)
                    bytes += n * 2
                    level = max(level * 0.85f, part.maxOf { abs(it.toInt()) } / 32768f)
                    seconds = bytes / 2.0 / RATE
                }
                out.seek(0)
                out.write(head(bytes.toInt()))
            }
        } finally {
            runCatching { mic.stop() }
            mic.release()
        }
        return bytes / 2.0 / RATE
    }

    private suspend fun keep(file: File, at: Double) {
        keeping = true
        try {
            val n = model.project.assets.count { it.name.startsWith(NAME) } + 1
            val a = Editor.take(Picked.of(file), name = "$NAME $n")
            val c = TimelineOps.audioClip(a, at, "voice")
            model.commit(listOf(c.id)) { TimelineOps.add(TimelineOps.add(it, a), c) }
            model.say("วางเสียงที่อัดลงไทม์ไลน์แล้ว")
        } catch (e: ApiException) {
            trouble = e.message
        } finally {
            keeping = false
            file.delete()
        }
    }

    private fun head(size: Int) = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
        put("RIFF".toByteArray()); putInt(36 + size); put("WAVEfmt ".toByteArray())
        putInt(16); putShort(1); putShort(1); putInt(RATE); putInt(RATE * 2); putShort(2); putShort(16)
        put("data".toByteArray()); putInt(size)
    }.array()

    private companion object {
        const val RATE = 48000
        const val NAME = "เสียงพากย์"
    }
}
