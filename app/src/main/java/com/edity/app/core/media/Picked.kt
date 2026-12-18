package com.edity.app.core.media

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import androidx.core.graphics.createBitmap
import androidx.core.graphics.scale
import com.edity.app.core.Core
import com.edity.app.core.image.Images
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** A file the person picked, or one of ours. [size] -1 when the provider does not say */
data class Picked(val uri: Uri, val name: String, val type: String, val size: Long) {
    val isVideo get() = type.startsWith("video/")
    val isImage get() = type.startsWith("image/")
    val isAudio get() = type.startsWith("audio/")

    fun open(): InputStream = checkNotNull(Core.context.contentResolver.openInputStream(uri)) { "cannot open $uri" }

    /** A copy in the app's own files. A picked address stops working when the app restarts, so anything kept longer is copied first */
    suspend fun copyTo(file: File): Picked = withContext(Dispatchers.IO) {
        file.parentFile?.mkdirs()
        open().use { from -> file.outputStream().use { from.copyTo(it, 1 shl 16) } }
        Picked(Uri.fromFile(file), name, type, file.length())
    }

    companion object {
        fun of(file: File, type: String? = null) = Picked(Uri.fromFile(file), file.name, type ?: typeOf(file.name), file.length())

        suspend fun of(uri: Uri): Picked = withContext(Dispatchers.IO) { read(Core.context, uri) }

        private fun read(context: Context, uri: Uri): Picked {
            if (uri.scheme == "file") return of(File(checkNotNull(uri.path)))
            var name = ""
            var size = -1L
            runCatching {
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { c ->
                    if (c.moveToFirst()) {
                        name = c.getString(0).orEmpty()
                        if (!c.isNull(1)) size = c.getLong(1)
                    }
                }
            }
            val type = context.contentResolver.getType(uri) ?: typeOf(name)
            // the photo picker names a file by its number ("1000000021.mp4"): call it by when it was shot instead
            if (uri.authority == "media" && name.substringBeforeLast('.').let { it.isNotEmpty() && it.all(Char::isDigit) }) {
                val taken = runCatching {
                    context.contentResolver.query(uri, arrayOf("datetaken"), null, null, null)?.use { c -> if (c.moveToFirst() && !c.isNull(0)) c.getLong(0) else null }
                }.getOrNull()?.takeIf { it > 0 }
                name = pickedName(taken ?: System.currentTimeMillis(), type, name.substringAfterLast('.', ""))
            }
            if (name.isBlank()) name = "file"
            if ('.' !in name) MimeTypeMap.getSingleton().getExtensionFromMimeType(type)?.let { name = "$name.$it" }
            return Picked(uri, name, type, size)
        }

        /** "คลิป 18 ธ.ค. 07.17.mp4": what a picked video or picture is called when the picker gives only a number */
        internal fun pickedName(at: Long, type: String, ext: String): String {
            val what = if (type.startsWith("image/")) "รูป" else "คลิป"
            val time = java.text.SimpleDateFormat("d MMM HH.mm", java.util.Locale("th", "TH")).format(java.util.Date(at))
            return "$what $time" + if (ext.isNotEmpty()) ".$ext" else ""
        }

        private fun typeOf(name: String) =
            MimeTypeMap.getSingleton().getMimeTypeFromExtension(name.substringAfterLast('.', "").lowercase()) ?: "application/octet-stream"
    }
}

/** length and picture size of a video, turned the way it is watched. Null when the phone cannot read it */
data class VideoInfo(val seconds: Double, val width: Int, val height: Int)

suspend fun videoInfo(uri: Uri): VideoInfo? = withContext(Dispatchers.IO) {
    reading(uri) { r ->
        fun get(key: Int) = r.extractMetadata(key)?.toIntOrNull() ?: 0
        val w = get(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
        val h = get(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
        val side = get(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION) % 180 != 0
        VideoInfo(get(MediaMetadataRetriever.METADATA_KEY_DURATION) / 1000.0, if (side) h else w, if (side) w else h)
    }
}

/** One frame of a video. The website's poster is `frameAt(uri, min(1.0, seconds / 4), 720)` sent as [jpeg] at 82 */
suspend fun frameAt(uri: Uri, seconds: Double, longSide: Int): Bitmap? = withContext(Dispatchers.IO) {
    reading(uri) { r ->
        val us = (seconds * 1_000_000).toLong()
        if (Build.VERSION.SDK_INT >= 27) r.getScaledFrameAtTime(us, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, longSide, longSide)
        else r.getFrameAtTime(us, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)?.within(longSide)
    }
}

/** a picked photo made small enough to send: the right way up, at most [longSide] long, as JPEG */
suspend fun smallJpeg(photo: Picked, longSide: Int = 1600, quality: Int = 86): ByteArray? =
    Images.bitmap(photo.uri.toString(), longSide, longSide)?.let { withContext(Dispatchers.Default) { it.within(longSide).jpeg(quality) } }

/** a logo with a see-through ground stands on white: a JPEG would turn it black */
fun Bitmap.jpeg(quality: Int): ByteArray {
    val flat = if (!hasAlpha()) this else createBitmap(width, height).also {
        val canvas = android.graphics.Canvas(it)
        canvas.drawColor(android.graphics.Color.WHITE)
        canvas.drawBitmap(this, 0f, 0f, null)
    }
    return ByteArrayOutputStream().also { flat.compress(Bitmap.CompressFormat.JPEG, quality, it) }.toByteArray()
}

fun Bitmap.within(longSide: Int): Bitmap {
    val k = min(1f, longSide.toFloat() / max(width, height))
    return if (k == 1f) this else this.scale((width * k).roundToInt(), (height * k).roundToInt(), true)
}

private fun <T> reading(uri: Uri, read: (MediaMetadataRetriever) -> T): T? {
    val r = MediaMetadataRetriever()
    return try {
        // a web address has to be given as words: as a Uri it is looked for on the phone
        if (uri.scheme?.startsWith("http") == true) r.setDataSource(uri.toString(), emptyMap()) else r.setDataSource(Core.context, uri)
        read(r)
    } catch (_: RuntimeException) { // a broken file, or a format the phone does not know
        null
    } finally {
        r.release()
    }
}
