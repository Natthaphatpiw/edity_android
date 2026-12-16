package com.edity.app.core.upload

import com.edity.app.core.Hosts
import com.edity.app.core.media.Picked
import com.edity.app.core.net.Api
import com.edity.app.core.net.ApiException
import com.edity.app.core.net.Http
import com.edity.app.core.net.json
import com.edity.app.core.session.Session
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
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
import java.net.URLEncoder
import java.util.UUID
import kotlin.math.min

/** A large file in parts of 8 MiB, four at a time. This is the store's own protocol (MOBILE_API 5.3, step 3b) */
internal class BlobParts(private val file: Picked, private val size: Long, private val goal: UploadFor, private val progress: Progress) {
    private var token = ""
    private var access = "public"
    private var path = ""
    private val url by lazy { "${Hosts.blob}/mpu".toHttpUrl().newBuilder().addQueryParameter("pathname", path).build() }

    suspend fun send(): String {
        val status: Status = Api.get("/v1/uploads/status")
        if (!status.ready) throw ApiException(503, "ตอนนี้ยังอัปโหลดไฟล์ไม่ได้ แนบเป็นลิงก์แทนได้")
        if (status.maxBytes > 0 && size > status.maxBytes) throw ApiException(413, "ไฟล์ใหญ่เกิน ${(status.maxBytes / 1048576).toInt()} MB")
        access = status.access ?: access
        path = "${status.prefix}/${goal.folder(Session.user?.id.orEmpty())}/${safe(file.name)}"
        newToken()

        val begun = post("create") { ByteArray(0).toRequestBody() }
        val key = arrayOf("x-mpu-key" to URLEncoder.encode(begun.text("key"), "UTF-8"), "x-mpu-upload-id" to begun.text("uploadId"))
        val lanes = Semaphore(4)
        val done = coroutineScope {
            List(((size + PART - 1) / PART).toInt()) { i -> async { lanes.withPermit { part(i, key) } } }.awaitAll()
        }
        return post("complete", *key) { JsonArray(done).toString().toRequestBody(Http.Json) }.address()
    }

    private suspend fun part(i: Int, key: Array<Pair<String, String>>): JsonObject {
        val from = i.toLong() * PART
        val bytes = withContext(Dispatchers.IO) { slice(from, min(PART.toLong(), size - from).toInt()) }
        val answer = post("upload", *key, "x-mpu-part-number" to "${i + 1}") { progress.body(i, file.type, bytes::inputStream) }
        return json("partNumber" to i + 1, "etag" to answer.text("etag"))
    }

    private suspend fun post(action: String, vararg more: Pair<String, String>, body: () -> RequestBody): JsonObject =
        Blob.retrying(::newToken) { attempt ->
            val request = Request.Builder().url(url).headers(headers(attempt)).header("x-mpu-action", action)
            more.forEach { (k, v) -> request.header(k, v) }
            Blob.call(request.post(body()).build())
        }

    private suspend fun newToken() {
        val payload = json("pathname" to path, "clientPayload" to goal.fields.toString(), "multipart" to true)
        token = Api.post<JsonObject>("/v1/uploads", json("type" to "blob.generate-client-token", "payload" to payload)).text("clientToken")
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

    private fun slice(from: Long, length: Int): ByteArray = file.open().use { s ->
        var skip = from
        while (skip > 0) skip -= s.skip(skip).also { if (it <= 0) throw IOException("short file") }
        val out = ByteArray(length)
        var at = 0
        while (at < length) at += s.read(out, at, length - at).also { if (it < 0) throw IOException("short file") }
        out
    }

    private fun safe(name: String): String {
        val ext = Regex("\\.[A-Za-z0-9]{1,5}$").find(name)?.value.orEmpty()
        val stem = name.removeSuffix(ext).replace(Regex("[^A-Za-z0-9_-]+"), "-").trim('-').take(60)
        return stem.ifEmpty { "file" } + ext.lowercase()
    }

    @Serializable
    private data class Status(val ready: Boolean = false, val access: String? = null, val maxBytes: Double = 0.0, val prefix: String = "edity")

    private companion object { const val PART = 8 * 1024 * 1024 }
}
