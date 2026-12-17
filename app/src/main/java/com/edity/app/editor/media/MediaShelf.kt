package com.edity.app.editor.media

import android.webkit.MimeTypeMap
import com.edity.app.core.Core
import com.edity.app.core.Hosts
import com.edity.app.core.allocatableBytes
import com.edity.app.core.generated.MediaAsset
import com.edity.app.core.media.Picked
import com.edity.app.core.net.ApiException
import com.edity.app.core.net.Http
import com.edity.app.core.net.await
import com.edity.app.editor.ShelfSound
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.io.File
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap

/** The files behind the assets: one file each, named after the asset's id. A project never holds a path */
internal object MediaShelf {
    val current get() = ProjectShelf.current.media
    fun file(id: String) = current.file(id)
    fun place(id: String, extension: String) = current.place(id, extension)
    fun delete(id: String) = current.delete(id)
    suspend fun fetch(a: MediaAsset, onProgress: (Float) -> Unit) = current.fetch(a, onProgress)
}

internal class AccountMedia(val key: String) {
    private val dir by lazy { File(Core.context.filesDir, "drafts/$key/media").apply { mkdirs() } }
    private val found = ConcurrentHashMap<String, File>()

    private fun safe(id: String) = id.map { if (it.isLetterOrDigit() && it.code < 128 || it == '_' || it == '-') it else '_' }.joinToString("")

    fun file(id: String): File? {
        found[id]?.let { if (it.exists()) return it }
        val name = safe(id) + "."
        return dir.listFiles { _, n -> n.startsWith(name) && !n.endsWith(".part") }?.firstOrNull()?.also { found[id] = it }
    }

    fun place(id: String, extension: String): File {
        file(id)?.delete()
        return File(dir, safe(id) + "." + extension.filter(Char::isLetterOrDigit).take(5).lowercase().ifEmpty { "bin" }).also { found[id] = it }
    }

    fun extension(name: String, type: String): String =
        name.substringAfterLast('.', "").takeIf { it.length in 2..5 } ?: MimeTypeMap.getSingleton().getExtensionFromMimeType(type) ?: type.substringAfter('/', "bin")

    suspend fun copy(from: Picked, id: String): File = withContext(Dispatchers.IO) {
        val to = place(id, extension(from.name, from.type))
        val part = File(dir, to.name + ".part")
        try {
            from.open().use { i -> part.outputStream().use { i.copyTo(it, 1 shl 17) } }
            if (!part.renameTo(to)) throw IOException("rename")
            to
        } catch (e: Exception) {
            part.delete()
            found.remove(id)
            if (e is IOException || e is SecurityException || e is IllegalStateException) throw ApiException(400, if (allocatableBytes(dir) < 50_000_000) "พื้นที่ในเครื่องเหลือน้อย ลบไฟล์ที่ไม่ใช้แล้วลองใหม่" else "เปิดไฟล์ ${from.name} ไม่ได้ ลองเลือกไฟล์อีกครั้ง") else throw e
        }
    }

    /** the file of an asset with an address of its own: a library sound out of the app, anything else from the web */
    suspend fun fetch(a: MediaAsset, onProgress: (Float) -> Unit): Boolean {
        if (file(a.id) != null) return true
        val bundled = (a.libraryId ?: a.id.removePrefix("lib_").takeIf { a.id.startsWith("lib_") })?.let(ShelfSound::find)
        if (bundled != null && bundled.url == null) return withContext(Dispatchers.IO) {
            val to = place(a.id, "wav")
            Core.context.assets.open("library/${if (bundled.isMusic) "music" else "sfx"}/${bundled.id}.wav").use { i -> to.outputStream().use { i.copyTo(it) } }
            true
        }
        if (a.url.startsWith("data:")) return withContext(Dispatchers.IO) {
            val bytes = runCatching { android.util.Base64.decode(a.url.substringAfter(','), android.util.Base64.DEFAULT) }.getOrNull() ?: return@withContext false
            place(a.id, a.url.substringAfter('/').substringBefore(';').substringBefore('+')).writeBytes(bytes)
            true
        }
        if (a.url.isBlank() || a.url.startsWith("blob:")) return false
        val address = Hosts.absolute(a.url)
        return try {
            Http.client.newCall(Request.Builder().url(address).build()).await { r ->
                val body = r.body
                if (!r.isSuccessful || body == null) return@await false
                val to = place(a.id, extension(address.substringBefore('?').substringAfterLast('/'), body.contentType()?.let { "${it.type}/${it.subtype}" } ?: if (a.kind == "image") "image/jpeg" else if (a.kind == "audio") "audio/mpeg" else "video/mp4"))
                val part = File(dir, to.name + ".part")
                val total = body.contentLength()
                var done = 0L
                part.outputStream().use { out ->
                    val room = ByteArray(1 shl 16)
                    val input = body.byteStream()
                    while (true) {
                        val n = input.read(room)
                        if (n < 0) break
                        out.write(room, 0, n)
                        done += n
                        if (total > 0) onProgress(done.toFloat() / total)
                    }
                }
                part.renameTo(to)
            }
        } catch (_: IOException) {
            false
        } catch (_: IllegalArgumentException) { // an address that is none
            false
        }
    }

    fun delete(id: String) {
        file(id)?.delete()
        found.remove(id)
        PcmFiles.forget(key, id)
    }

    fun ids(): List<String> = dir.list()?.map { it.substringBeforeLast('.') }.orEmpty()
    fun matches(id: String, stored: String) = safe(id) == stored
}
