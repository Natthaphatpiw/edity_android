package com.edity.app.core.net

import com.edity.app.core.Hosts
import com.edity.app.core.session.Session
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

/**
 * Calls to the API host. The answer type decides how it is read, the session goes along by itself, and
 * everything that goes wrong is an [ApiException] with a Thai sentence.
 *
 *     val jobs: Paged<JobPost> = Api.get("/v1/market/jobs", "category" to "food")
 *     Api.post<Unit>("/v1/market/jobs/$id/close")
 *     val saved: Campaign = Api.patch("/v1/employer/campaigns/$id", json("name" to name))
 *
 * A null query value is left out. AI calls carry `headers = mapOf("X-Edity-Run" to run)` and a longer [timeout].
 */
object Api {
    suspend inline fun <reified T> get(path: String, vararg query: Pair<String, Any?>, headers: Map<String, String> = emptyMap(), timeout: Long? = null): T =
        read(send("GET", path, null, query.toList(), headers, timeout))

    suspend inline fun <reified T> post(path: String, body: JsonElement = Nothing, vararg query: Pair<String, Any?>, headers: Map<String, String> = emptyMap(), timeout: Long? = null): T =
        read(send("POST", path, body, query.toList(), headers, timeout))

    suspend inline fun <reified T> put(path: String, body: JsonElement = Nothing, headers: Map<String, String> = emptyMap()): T = read(send("PUT", path, body, headers = headers))

    suspend inline fun <reified T> patch(path: String, body: JsonElement): T = read(send("PATCH", path, body))

    suspend inline fun <reified T> delete(path: String, body: JsonElement? = null, vararg query: Pair<String, Any?>, headers: Map<String, String> = emptyMap()): T = read(send("DELETE", path, body, query.toList(), headers))

    @PublishedApi internal val Nothing: JsonElement = JsonObject(emptyMap())

    @PublishedApi
    internal inline fun <reified T> read(text: String): T {
        if (T::class == Unit::class) return Unit as T
        return try {
            AppJson.decodeFromString<T>(text)
        } catch (e: SerializationException) {
            throw ApiException(-1, "อ่านคำตอบจากเซิร์ฟเวอร์ไม่ได้ ลองใหม่ หรืออัปเดตแอป").apply { initCause(e) }
        }
    }

    suspend fun send(method: String, path: String, body: JsonElement? = null, query: List<Pair<String, Any?>> = emptyList(), headers: Map<String, String> = emptyMap(), timeout: Long? = null): String {
        val url = (Hosts.api + path).toHttpUrl().newBuilder().apply {
            query.forEach { (k, v) -> if (v != null) addQueryParameter(k, v.toString()) }
        }.build()
        val token = Session.apiToken
        val request = Request.Builder().url(url).header("X-Edity-Platform", "android").method(method, body?.toString()?.toRequestBody(Http.Json))
        if (token != null) request.header("Authorization", "Bearer $token")
        headers.forEach { (k, v) -> request.header(k, v) }
        val answer = Http.text(request.build(), timeout)
        if (answer.ok) return answer.body
        // the session ended elsewhere or ran out. A review room also says 401 to a wrong password: that has a code of its own
        if (answer.status == 401 && token != null && token == Session.apiToken) Session.lost()
        throw answer.toError()
    }

    private fun Http.Answer.toError(): ApiException {
        val j = runCatching { AppJson.parseToJsonElement(body) as? JsonObject }.getOrNull()
        fun text(key: String) = j?.get(key)?.let { runCatching { it.jsonPrimitive.contentOrNull }.getOrNull() }
        val said = text("error")
        return ApiException(
            status,
            said ?: when {
                status == 413 -> "ไฟล์ใหญ่เกินที่เซิร์ฟเวอร์รับได้"
                status == 429 -> "ลองบ่อยเกินไป รอสักครู่แล้วลองใหม่"
                status >= 500 -> "เซิร์ฟเวอร์ขัดข้อง ลองใหม่อีกครั้ง"
                else -> "ทำรายการไม่สำเร็จ ลองใหม่อีกครั้ง"
            },
            text("code"),
            text("id"),
            j,
        )
    }
}
