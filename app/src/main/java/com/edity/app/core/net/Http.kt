package com.edity.app.core.net

import android.os.Build
import com.edity.app.BuildConfig
import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Call
import okhttp3.Callback
import okhttp3.Headers
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.IOException
import java.net.SocketTimeoutException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** The shared HTTP client. No cookie jar (a cookie from the sign-in host would break the next sign-in) and no Origin header */
object Http {
    private val agent = "Edity/${BuildConfig.VERSION_NAME} (Android ${Build.VERSION.RELEASE}; ${Build.MODEL})".filter { it in ' '..'~' }

    val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .addInterceptor { it.proceed(it.request().newBuilder().header("User-Agent", agent).build()) }
        .build()

    val Json = "application/json".toMediaType()

    class Answer(val status: Int, val body: String, val headers: Headers) {
        val ok get() = status in 200..299
    }

    /** sends and reads the whole answer as text. Cancelling the coroutine cancels the call */
    suspend fun text(request: Request, timeoutSeconds: Long? = null): Answer {
        val http = if (timeoutSeconds == null) client else client.newBuilder().readTimeout(timeoutSeconds, TimeUnit.SECONDS).build()
        return try {
            http.newCall(request).await { r -> Answer(r.code, r.body?.string().orEmpty(), r.headers) }
        } catch (e: SocketTimeoutException) {
            throw ApiException(0, "เซิร์ฟเวอร์ตอบช้าเกินไป ลองใหม่อีกครั้ง")
        } catch (e: IOException) {
            throw ApiException(0, "ต่ออินเทอร์เน็ตไม่ได้ ตรวจสัญญาณแล้วลองใหม่")
        }
    }
}

/** runs a call off the main thread; [read] turns the open response into a value before it is closed */
suspend fun <T> Call.await(read: (Response) -> T): T = suspendCancellableCoroutine { c ->
    c.invokeOnCancellation { cancel() }
    enqueue(object : Callback {
        override fun onFailure(call: Call, e: IOException) { if (c.isActive) c.resumeWithException(e) }
        override fun onResponse(call: Call, response: Response) {
            val value = runCatching { response.use(read) }
            if (!c.isActive) return
            value.fold({ c.resume(it) }, { c.resumeWithException(it) })
        }
    })
}
