package com.edity.app.core.net

import com.edity.app.core.Hosts
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap

/**
 * A file from the server in pieces of 8 MB, written to the disk as they come. A lost line costs one piece and not the file,
 * no answer takes the server longer than it may, and what is there already is not read again.
 */
internal object Pieces {
    private const val PIECE = 8L * 1024 * 1024
    private val writing = ConcurrentHashMap<String, Any>()

    private class Came(val all: Long, val type: String?)

    /**
     * Fills [part] and answers with the file's type. [whole]: how long the file is, when that is known. [lost] is said when the line
     * does not come back after [again] more tries in a row; a link that opens nothing any more is an ApiException with the code "link".
     */
    suspend fun read(url: String, part: File, lost: String, whole: Long? = null, again: Int = 3, onBytes: (done: Long, all: Long) -> Unit): String? = withContext(Dispatchers.IO) {
        var all = whole
        var type: String? = null
        var tries = 0
        while (all == null || part.length() < all) {
            val at = part.length()
            try {
                val came = piece(url, part, at, minOf(all ?: Long.MAX_VALUE, at + PIECE) - 1, all, onBytes)
                all = all ?: came.all
                type = came.type
                if (part.length() <= at) throw IOException("empty")
                tries = 0
            } catch (_: IOException) {
                // some of it came all the same: that is not a failure yet
                if (part.length() > at) tries = 0
                if (++tries > again) throw ApiException(0, lost)
                delay(1000L * tries)
            }
        }
        type
    }

    private suspend fun piece(url: String, to: File, at: Long, last: Long, whole: Long?, onBytes: (Long, Long) -> Unit): Came =
        Http.client.newCall(Request.Builder().url(Hosts.absolute(url)).header("Range", "bytes=$at-$last").build()).await { r ->
            when {
                r.code == 416 -> { to.delete(); throw IOException("range") }
                r.code in 400..499 && r.code != 408 && r.code != 429 -> throw ApiException(r.code, "ลิงก์ของไฟล์นี้หมดอายุแล้ว ลองใหม่อีกครั้ง", "link")
                !r.isSuccessful -> throw IOException("${r.code}")
            }
            val body = checkNotNull(r.body)
            // a server that sends the whole file anyway
            val begin = if (r.code == 206) at else 0L
            var all = whole ?: if (r.code == 206) r.header("Content-Range")?.substringAfter('/')?.toLongOrNull() ?: throw IOException("length") else body.contentLength()
            // a read that was just called off may still be writing its last bytes
            synchronized(writing.getOrPut(to.path) { Any() }) {
                if (begin > 0 && to.length() != begin) throw IOException("moved")
                FileOutputStream(to, begin > 0).use { out ->
                    val room = ByteArray(1 shl 16)
                    var done = begin
                    val input = body.byteStream()
                    while (true) {
                        val n = input.read(room)
                        if (n < 0) break
                        out.write(room, 0, n)
                        done += n
                        if (all > 0) onBytes(done, all)
                    }
                    // it did not say how long it is, and this was all
                    if (all < 0) all = done
                }
            }
            Came(all, body.contentType()?.let { "${it.type}/${it.subtype}" })
        }
}
