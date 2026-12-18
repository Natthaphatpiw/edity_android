package com.edity.app.core.upload

import com.edity.app.core.generated.UploadFinish
import com.edity.app.core.generated.UploadPart
import com.edity.app.core.generated.UploadTarget
import com.edity.app.core.media.Picked
import com.edity.app.core.net.Api
import com.edity.app.core.net.ApiException
import com.edity.app.core.net.json
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonObject
import java.io.InputStream
import kotlin.math.min

/**
 * Sends a file to the file store and returns its address, which then goes to the API (a video's record, a slip, a
 * profile picture). Cancelling the coroutine stops it; a short break in the network does not.
 * `onProgress` gets 0 to 1 and may come from any thread; writing it to a compose state is fine.
 *
 *     val url = Uploads.send(picked, UploadFor.Video) { progress = it }
 */
object Uploads {
    private const val ROUNDS = 3

    suspend fun send(file: Picked, goal: UploadFor, onProgress: (Float) -> Unit = {}): String = One(file.name, file.type, if (file.size > 0) file.size else measure(file), goal, null, onProgress, file::open).send()

    /** The same for a file nobody waits for: how far it got is written in [note], and the next call goes on from there */
    internal suspend fun send(file: Picked, goal: UploadFor, note: UploadNote, onProgress: (Float) -> Unit = {}): String = One(file.name, file.type, file.size, goal, note, onProgress, file::open).send()

    suspend fun send(bytes: ByteArray, name: String, type: String, goal: UploadFor, onProgress: (Float) -> Unit = {}): String = One(name, type, bytes.size.toLong(), goal, null, onProgress, bytes::inputStream).send()

    private class One(val name: String, val type: String, val size: Long, val goal: UploadFor, val note: UploadNote?, onProgress: (Float) -> Unit, val open: () -> InputStream) {
        private val progress = Progress(size, onProgress)

        suspend fun send(): String {
            val before = note?.read(size) ?: return begin()
            if (before.ticket.isEmpty()) return before.url
            val left = try {
                finish(before)
            } catch (e: ApiException) {
                // the API does not know this upload any more: from the beginning
                if (e.status !in 400..499 || e.needsSignIn || e.code == "account" || e.status == 429) throw e
                return begin()
            }
            progress.have(size - left.sumOf { before.length(it) })
            return parts(before, left)
        }

        private suspend fun begin(): String {
            repeat(ROUNDS) {
                val to: UploadTarget = Api.post("/v1/uploads", JsonObject(goal.fields + json("name" to name, "contentType" to type, "size" to size)), headers = goal.headers)
                val now = SentSoFar(size, System.currentTimeMillis(), to.url)
                to.parts?.let { p -> return parts(now.copy(ticket = p.ticket, partSize = p.partSize.toLong()).also { note?.write(it) }, p.left) }
                val put = to.put ?: throw ApiException(500, "อัปโหลดไม่สำเร็จ ลองใหม่อีกครั้ง")
                // a link that is older than an hour is asked for again
                if (FileStore.put(put.url, put.headers) { progress.body(0, 0, size, open) }) return to.url.also { note?.write(now) }
            }
            throw FileStore.lost()
        }

        /** Four at a time, read from the disk as they go. A part whose link is too old stays behind for the next round */
        private suspend fun parts(to: SentSoFar, first: List<UploadPart>): String {
            var left = first
            repeat(ROUNDS) {
                if (left.isEmpty()) return@repeat
                val lanes = Semaphore(4)
                coroutineScope {
                    left.map { p -> async { lanes.withPermit { FileStore.put(p.url, emptyMap()) { progress.body(p.n.toInt(), to.from(p), to.length(p), open) } } } }.awaitAll()
                }
                left = finish(to)
            }
            if (left.isNotEmpty()) throw FileStore.lost()
            note?.write(to.copy(ticket = ""))
            return to.url
        }

        /** joins the parts, or says which are not there */
        private suspend fun finish(to: SentSoFar): List<UploadPart> = Api.post<UploadFinish>("/v1/uploads/finish", json("ticket" to to.ticket), headers = goal.headers).left

        private fun SentSoFar.from(p: UploadPart) = (p.n.toLong() - 1) * partSize
        private fun SentSoFar.length(p: UploadPart) = min(partSize, size - from(p))
    }

    /** some providers do not say how long a file is */
    private suspend fun measure(file: Picked): Long = withContext(Dispatchers.IO) {
        file.open().use { s ->
            val b = ByteArray(1 shl 16)
            var n = 0L
            while (true) n += s.read(b).also { if (it < 0) return@use n }
            n
        }
    }
}
