package com.edity.app.core.upload

import okhttp3.RequestBody
import okio.BufferedSink
import java.io.IOException
import java.io.InputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.min

/** Adds up what has been sent. A part that starts again takes its share back */
internal class Progress(private val size: Long, private val report: (Float) -> Unit) {
    private val total = AtomicLong()
    private val parts = ConcurrentHashMap<Int, Long>()

    /** what went up before the app was closed */
    fun have(bytes: Long) = add(bytes)

    fun restart() {
        parts.clear()
        total.set(0)
    }

    private fun add(bytes: Long) = report((total.addAndGet(bytes).toFloat() / size).coerceIn(0f, 1f))

    /** [length] bytes of a file, beginning at [from], as part [part]. The store wants to know the length before the first byte */
    fun body(part: Int, from: Long, length: Long, open: () -> InputStream): RequestBody = object : RequestBody() {
        // the type is in the headers the API gave
        override fun contentType() = null
        override fun contentLength() = length

        override fun writeTo(sink: BufferedSink) {
            total.addAndGet(-(parts.put(part, 0L) ?: 0L))
            Slice(open(), from, length).use { s ->
                val b = ByteArray(1 shl 16)
                while (true) {
                    val n = s.read(b)
                    if (n < 0) break
                    sink.write(b, 0, n)
                    parts.merge(part, n.toLong(), Long::plus)
                    add(n.toLong())
                }
            }
        }
    }
}

/** [length] bytes of a file, beginning at [from] */
private class Slice(private val of: InputStream, from: Long, length: Long) : InputStream() {
    private var left = length

    init {
        var skip = from
        while (skip > 0) skip -= of.skip(skip).also { if (it <= 0) throw IOException("short file") }
    }

    override fun read(): Int = if (left <= 0) -1 else of.read().also { if (it < 0) throw IOException("short file") else left-- }
    override fun read(b: ByteArray, off: Int, len: Int): Int {
        if (left <= 0) return -1
        val n = of.read(b, off, min(len.toLong(), left).toInt())
        if (n < 0) throw IOException("short file")
        left -= n
        return n
    }
    override fun close() = of.close()
}
