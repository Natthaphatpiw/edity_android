package com.edity.app.core.image

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.os.Build
import android.util.Base64
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.net.toUri
import androidx.exifinterface.media.ExifInterface
import com.edity.app.core.Core
import com.edity.app.core.Hosts
import com.edity.app.core.net.Http
import com.edity.app.core.net.await
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.Cache
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import kotlin.math.max

/**
 * Reads pictures for [com.edity.app.design.NetImage]: from memory, from disk, then from the server. Never larger than
 * asked, so a list of photos stays light. Most code wants NetImage; the editor may call [bitmap] for its own drawing.
 */
object Images {
    /** the longest side of a picture whose place has no size yet */
    const val LARGE = 1600

    private class Held(val image: ImageBitmap, val width: Int, val height: Int, val full: Boolean)

    private val memory = object : LruCache<String, Held>((Runtime.getRuntime().maxMemory() / 6 / 1024).toInt()) {
        override fun sizeOf(key: String, value: Held) = value.width * value.height / 256 + 1
    }
    private val decoding = Semaphore(3)

    private val client: OkHttpClient by lazy {
        Http.client.newBuilder()
            .cache(Cache(File(Core.context.cacheDir, "pictures"), 120L * 1024 * 1024))
            // pictures get a new address when they change, so a copy is good for a month whatever the server says
            .addNetworkInterceptor {
                val r = it.proceed(it.request())
                if (!r.isSuccessful || signed(r.request.url.toString())) r
                else r.newBuilder().removeHeader("Pragma").header("Cache-Control", "max-age=2592000").build()
            }
            .build()
    }

    /** a link that ends (signed files, slips) is not kept on disk: the next one has another address anyway */
    private fun signed(url: String) = url.contains("sig=") || url.contains("X-Amz-")

    fun cached(url: String?): ImageBitmap? = url?.let { memory[key(it)]?.image }

    /** null when there is no such picture, or it cannot be read */
    suspend fun load(url: String?, width: Int, height: Int): ImageBitmap? {
        if (url.isNullOrBlank()) return null
        val key = key(url)
        memory[key]?.let { if (it.full || (it.width >= width * 0.9f || it.height >= height * 0.9f)) return it.image }
        val (bmp, full) = read(url, width, height, hardware = true) ?: return null
        val image = bmp.asImageBitmap()
        memory.put(key, Held(image, bmp.width, bmp.height, full))
        return image
    }

    /** a plain bitmap that can be drawn on a software canvas, at least as large as asked where the picture is */
    suspend fun bitmap(url: String, width: Int = LARGE, height: Int = LARGE): Bitmap? = read(url, width, height, hardware = false)?.first

    /** after signing out: nothing of the account stays in memory or on disk */
    internal fun forgetPrivate() {
        memory.evictAll()
        Thread { runCatching { client.cache?.evictAll() } }.start()
    }

    private fun key(url: String) = if (url.length > 300) "${url.length}:${url.hashCode()}:${url.takeLast(24)}" else url

    private suspend fun read(url: String, width: Int, height: Int, hardware: Boolean): Pair<Bitmap, Boolean>? {
        val bytes = runCatching { bytes(url) }.getOrElse { if (it is CancellationException) throw it else null } ?: return null
        return decoding.withPermit { withContext(Dispatchers.Default) { runCatching { decode(bytes, width, height, hardware) }.getOrNull() } }
    }

    private suspend fun bytes(url: String): ByteArray? = when {
        url.startsWith("data:") -> withContext(Dispatchers.Default) { Base64.decode(url.substringAfter(','), Base64.DEFAULT) }
        url.startsWith("content:") || url.startsWith("file:") -> withContext(Dispatchers.IO) { Core.context.contentResolver.openInputStream(url.toUri())?.use { it.readBytes() } }
        else -> client.newCall(Request.Builder().url(Hosts.absolute(url)).build()).await { if (it.isSuccessful) it.body?.bytes() else null }
    }

    private fun decode(bytes: ByteArray, width: Int, height: Int, hardware: Boolean): Pair<Bitmap, Boolean>? {
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, o)
        if (o.outWidth <= 0) return null
        val turn = turnOf(bytes)
        val (w, h) = if (turn % 180 == 0) o.outWidth to o.outHeight else o.outHeight to o.outWidth
        // the picture covers its place: half it as long as both sides stay large enough
        var sample = 1
        while (w / (sample * 2) >= width && h / (sample * 2) >= height) sample *= 2
        while (max(w, h) / sample > 4096) sample *= 2
        o.inJustDecodeBounds = false
        o.inSampleSize = sample
        if (hardware && turn == 0 && Build.VERSION.SDK_INT >= 28) o.inPreferredConfig = Bitmap.Config.HARDWARE
        var bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, o) ?: return null
        if (turn != 0) bmp = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, Matrix().apply { postRotate(turn.toFloat()) }, true)
        return bmp to (sample == 1)
    }

    /** phones save a photo as the sensor saw it, with a note on how to hold it */
    private fun turnOf(bytes: ByteArray) = runCatching {
        when (ExifInterface(bytes.inputStream()).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1)) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90
            ExifInterface.ORIENTATION_ROTATE_180 -> 180
            ExifInterface.ORIENTATION_ROTATE_270 -> 270
            else -> 0
        }
    }.getOrDefault(0)
}
