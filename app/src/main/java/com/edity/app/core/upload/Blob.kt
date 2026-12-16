package com.edity.app.core.upload

import com.edity.app.core.net.ApiException
import com.edity.app.core.net.AppJson
import com.edity.app.core.net.Http
import com.edity.app.core.net.await
import kotlinx.coroutines.delay
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit

/** One request to the file store, and trying it again */
internal object Blob {
    private const val TRIES = 6
    private val client: OkHttpClient by lazy { Http.client.newBuilder().writeTimeout(60, TimeUnit.SECONDS).readTimeout(60, TimeUnit.SECONDS).build() }

    suspend fun call(request: Request): JsonObject = client.newCall(request).await { r ->
        val j = runCatching { AppJson.parseToJsonElement(r.body?.string().orEmpty()).jsonObject }.getOrDefault(JsonObject(emptyMap()))
        if (!r.isSuccessful) throw Refused(r.code, (j["error"] as? JsonObject)?.text("code").orEmpty())
        j
    }

    /** a few tries with growing pauses. What will never work (too large, wrong type) stops at once */
    suspend fun retrying(onExpired: suspend () -> Unit, block: suspend (attempt: Int) -> JsonObject): JsonObject {
        repeat(TRIES) { attempt ->
            val why = try {
                return block(attempt)
            } catch (e: IOException) {
                e
            }
            if (why is Refused) {
                why.final()?.let { throw it }
                if (why.code == "client_token_expired") onExpired()
            }
            if (attempt < TRIES - 1) delay(700L shl attempt)
        }
        throw ApiException(0, "อัปโหลดไม่สำเร็จ ตรวจอินเทอร์เน็ตแล้วลองใหม่")
    }

    private class Refused(val status: Int, val code: String) : IOException("$status $code") {
        fun final(): ApiException? = when {
            code == "file_too_large" || status == 413 -> ApiException(413, "ไฟล์ใหญ่เกินที่เก็บได้", code)
            code == "content_type_not_allowed" -> ApiException(400, "ไฟล์ชนิดนี้อัปโหลดไม่ได้", code)
            code == "client_token_expired" || status == 408 || status == 429 || status >= 500 -> null
            else -> ApiException(status, "อัปโหลดไม่สำเร็จ ลองใหม่อีกครั้ง", code)
        }
    }
}

internal fun JsonObject.text(key: String) = get(key)?.jsonPrimitive?.contentOrNull.orEmpty()
internal fun JsonObject.address() = text("url").ifEmpty { throw ApiException(500, "อัปโหลดไม่สำเร็จ ลองใหม่อีกครั้ง") }
