package com.edity.app.core.upload

import com.edity.app.core.generated.UploadTarget
import com.edity.app.core.media.Picked
import com.edity.app.core.net.Api
import com.edity.app.core.net.json
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonObject
import okhttp3.Headers.Companion.toHeaders
import okhttp3.Request
import okhttp3.RequestBody

/**
 * Sends a file to the file store and returns its address, which then goes to the API (a video's record, a slip, a
 * profile picture). Cancelling the coroutine stops it; a short break in the network does not.
 * `onProgress` gets 0 to 1 and may come from any thread; writing it to a compose state is fine.
 *
 *     val url = Uploads.send(picked, UploadFor.Video) { progress = it }
 */
object Uploads {
    /** above this a file goes in parts, so a lost connection costs one part and not all of it */
    private const val ONE_REQUEST = 50L * 1024 * 1024

    suspend fun send(file: Picked, goal: UploadFor, onProgress: (Float) -> Unit = {}): String {
        val size = if (file.size > 0) file.size else measure(file)
        val progress = Progress(size, onProgress)
        if (size > ONE_REQUEST) return BlobParts(file, size, goal, progress).send()
        return whole(file.name, file.type, size, goal) { progress.body(0, file.type, file::open) }
    }

    /** The same for a file nobody waits for: how far it got is written in [note], and the next call goes on from there */
    internal suspend fun send(file: Picked, goal: UploadFor, note: UploadNote, onProgress: (Float) -> Unit = {}): String {
        note.read(file.size)?.url?.let { return it }
        val progress = Progress(file.size, onProgress)
        if (file.size > BlobParts.PART) return BlobParts(file, file.size, goal, progress, note).send()
        return whole(file.name, file.type, file.size, goal) { progress.body(0, file.type, file::open) }.also { note.write(SentSoFar(file.size, System.currentTimeMillis(), url = it)) }
    }

    suspend fun send(bytes: ByteArray, name: String, type: String, goal: UploadFor, onProgress: (Float) -> Unit = {}): String {
        val progress = Progress(bytes.size.toLong(), onProgress)
        return whole(name, type, bytes.size.toLong(), goal) { progress.body(0, type, bytes::inputStream) }
    }

    /** the server writes the request, the app adds the file */
    private suspend fun whole(name: String, type: String, size: Long, goal: UploadFor, body: () -> RequestBody): String {
        val ask = JsonObject(goal.fields + json("name" to name, "contentType" to type, "size" to size))
        var target: UploadTarget = Api.post("/v1/uploads", ask, headers = goal.headers)
        return Blob.retrying(onExpired = { target = Api.post("/v1/uploads", ask, headers = goal.headers) }) { attempt ->
            val headers = target.headers + ("x-api-blob-request-attempt" to "$attempt")
            Blob.call(Request.Builder().url(target.url).headers(headers.toHeaders()).method(target.method, body()).build())
        }.address()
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
