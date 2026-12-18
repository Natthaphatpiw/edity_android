package com.edity.app.core.upload

import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody
import okio.BufferedSink
import java.io.InputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

/** Adds up what has been sent. A part that starts again takes its share back */
internal class Progress(private val size: Long, private val report: (Float) -> Unit) {
    private val total = AtomicLong()
    private val parts = ConcurrentHashMap<Int, Long>()

    /** a part that went up before the app was closed */
    fun have(part: Int, bytes: Long) {
        parts[part] = bytes
        report((total.addAndGet(bytes).toFloat() / size).coerceIn(0f, 1f))
    }

    fun restart() {
        parts.clear()
        total.set(0)
    }

    fun body(part: Int, type: String, open: () -> InputStream): RequestBody = object : RequestBody() {
        override fun contentType() = type.toMediaTypeOrNull()

        override fun writeTo(sink: BufferedSink) {
            total.addAndGet(-(parts.put(part, 0L) ?: 0L))
            open().use { from ->
                val b = ByteArray(1 shl 16)
                while (true) {
                    val n = from.read(b)
                    if (n < 0) break
                    sink.write(b, 0, n)
                    parts.merge(part, n.toLong(), Long::plus)
                    report((total.addAndGet(n.toLong()).toFloat() / size).coerceIn(0f, 1f))
                }
            }
        }
    }
}
