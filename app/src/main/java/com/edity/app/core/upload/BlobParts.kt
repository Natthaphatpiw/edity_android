package com.edity.app.core.upload

import com.edity.app.core.Hosts
import com.edity.app.core.media.Picked
import com.edity.app.core.net.Api
import com.edity.app.core.net.ApiException
import com.edity.app.core.net.Http
import com.edity.app.core.net.json
import com.edity.app.core.session.Session
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import okhttp3.Headers
import okhttp3.Headers.Companion.toHeaders
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.io.InputStream
import java.net.URLEncoder
import java.util.UUID
import kotlin.math.min

/**
 * A large file in parts of 8 MiB, four at a time, read from the disk as they go. This is the store's own protocol (MOBILE_API 5.3, step 3b).
 * With a [note] the parts that are there are not sent again, also after the app was closed.
 */
internal class BlobParts(private val file: Picked, private val size: Long, private val goal: UploadFor, private val progress: Progress, private val note: UploadNote? = null) {
    private var token = ""
    private var access = "public"
    private var path = ""
    private val url get() = "${Hosts.blob}/mpu".toHttpUrl().newBuilder().addQueryParameter("pathname", path).build()

    suspend fun send(): String {
        val status: Status = Api.get("/v1/uploads/status")
        if (!status.ready) throw ApiException(503, "ตอนนี้ยังอัปโหลดไฟล์ไม่ได้ แนบเป็นลิงก์แทนได้")
        if (status.maxBytes > 0 && size > status.maxBytes) throw ApiException(413, "ไฟล์ใหญ่เกิน ${(status.maxBytes / 1048576).toInt()} MB")
        access = status.access ?: access
        val before = note?.read(size)?.takeIf { it.path.isNotEmpty() }
        if (before != null) try {
            return rest(before)
        } catch (e: ApiException) {
            // the store does not know this upload any more: from the beginning
            if (e.offline || e.needsSignIn || e.code == "account") throw e
            progress.restart()
        }
        path = "${status.prefix}/${goal.folder(Session.user?.id.orEmpty())}/${safe(file.name)}"
        newToken()
        val begun = post("create") { ByteArray(0).toRequestBody() }
        return rest(SentSoFar(size, System.currentTimeMillis(), path, begun.text("key"), begun.text("uploadId")), fresh = true)
    }

    private var sofar = SentSoFar(0, 0)

    /** the parts that are not there yet, and the end */
    private suspend fun rest(from: SentSoFar, fresh: Boolean = false): String {
        sofar = from
        if (!fresh) {
            path = from.path
            newToken()
        }
        val key = arrayOf("x-mpu-key" to URLEncoder.encode(from.key, "UTF-8"), "x-mpu-upload-id" to from.id)
        val lanes = Semaphore(4)
        val done = coroutineScope {
            List(((size + PART - 1) / PART).toInt()) { i -> async { lanes.withPermit { part(i, key) } } }.awaitAll()
        }
        val url = post("complete", *key) { JsonArray(done).toString().toRequestBody(Http.Json) }.address()
        note?.write(sofar.copy(url = url))
        return url
    }

    private suspend fun part(i: Int, key: Array<Pair<String, String>>): JsonObject {
        val from = i.toLong() * PART
        val length = min(PART.toLong(), size - from)
        val etag = sofar.etags[i]?.also { progress.have(i, length) }
            ?: post("upload", *key, "x-mpu-part-number" to "${i + 1}") { progress.body(i, file.type) { Slice(file.open(), from, length) } }.text("etag").also { sent(i, it) }
        return json("partNumber" to i + 1, "etag" to etag)
    }

    @Synchronized
    private fun sent(i: Int, etag: String) {
        sofar = sofar.copy(etags = sofar.etags + (i to etag))
        note?.write(sofar)
    }

    private suspend fun post(action: String, vararg more: Pair<String, String>, body: () -> RequestBody): JsonObject =
        Blob.retrying(::newToken) { attempt ->
            val request = Request.Builder().url(url).headers(headers(attempt)).header("x-mpu-action", action)
            more.forEach { (k, v) -> request.header(k, v) }
            Blob.call(request.post(body()).build())
        }

    private suspend fun newToken() {
        val payload = json("pathname" to path, "clientPayload" to goal.fields.toString(), "multipart" to true)
        token = Api.post<JsonObject>("/v1/uploads", json("type" to "blob.generate-client-token", "payload" to payload), headers = goal.headers).text("clientToken")
    }

    private fun headers(attempt: Int): Headers {
        val store = token.split('_').getOrElse(3) { "" }
        return mapOf(
            "authorization" to "Bearer $token",
            "x-api-version" to "13",
            "x-vercel-blob-access" to access,
            "x-vercel-blob-store-id" to store,
            "x-content-type" to file.type,
            "x-api-blob-request-id" to "$store:${System.currentTimeMillis()}:${UUID.randomUUID().toString().take(12)}",
            "x-api-blob-request-attempt" to "$attempt",
        ).toHeaders()
    }

    private fun safe(name: String): String {
        val ext = Regex("\\.[A-Za-z0-9]{1,5}$").find(name)?.value.orEmpty()
        val stem = name.removeSuffix(ext).replace(Regex("[^A-Za-z0-9_-]+"), "-").trim('-').take(60)
        return stem.ifEmpty { "file" } + ext.lowercase()
    }

    @Serializable
    private data class Status(val ready: Boolean = false, val access: String? = null, val maxBytes: Double = 0.0, val prefix: String = "edity")

    companion object { const val PART = 8 * 1024 * 1024 }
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
