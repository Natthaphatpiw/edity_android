package com.edity.app.core.upload

import com.edity.app.core.net.ApiException
import com.edity.app.core.net.Http
import com.edity.app.core.net.await
import kotlinx.coroutines.delay
import okhttp3.Headers.Companion.toHeaders
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

/** Sending to the file store. Each link from the API takes one file or one part, of the size that was asked for (MOBILE_API 5.3) */
internal object FileStore {
    private const val TRIES = 5
    private val client: OkHttpClient by lazy { Http.client.newBuilder().writeTimeout(60, TimeUnit.SECONDS).readTimeout(60, TimeUnit.SECONDS).build() }

    /** One PUT, again with a growing pause when the network or the store stumbles. False: the link is too old */
    suspend fun put(url: String, headers: Map<String, String>, body: () -> RequestBody): Boolean {
        for (attempt in 0 until TRIES) {
            val status = try {
                client.newCall(Request.Builder().url(url).headers(headers.toHeaders()).put(body()).build()).await { it.code }
            } catch (_: IOException) {
                0
            }
            when {
                // 412: it is there already, an earlier try arrived and only its answer was lost
                status in 200..299 || status == 412 -> return true
                status == 403 -> return false
                status != 0 && status < 500 && status != 408 && status != 429 -> break
                attempt < TRIES - 1 -> delay(1000L shl attempt)
            }
        }
        throw lost()
    }

    fun lost() = ApiException(0, "ส่งไฟล์ไม่สำเร็จ ตรวจอินเทอร์เน็ตแล้วลองใหม่")
}
