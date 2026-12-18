package com.edity.app.editor.media

import android.webkit.MimeTypeMap
import com.edity.app.core.Core
import com.edity.app.core.Hosts
import com.edity.app.core.allocatableBytes
import com.edity.app.core.generated.MediaAsset
import com.edity.app.core.generated.ProjectFile
import com.edity.app.core.media.Picked
import com.edity.app.core.net.ApiException
import com.edity.app.core.net.Http
import com.edity.app.core.net.await
import com.edity.app.editor.ShelfSound
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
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

internal class AccountMedia(val key: String, private val dir: File, private val onGone: (id: String) -> Unit) {
    init { dir.mkdirs() }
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

    /**
     * A file the account keeps, by its signed link, in pieces of 8 MB written to the disk as they come. What is there already is not read
     * again: after a lost line, or the next day, it goes on from there.
     */
    suspend fun bring(f: ProjectFile, kind: String, free: (File) -> Long = ::allocatableBytes, onBytes: (Long) -> Unit): File = withContext(Dispatchers.IO) {
        val part = coming(f.assetId)
        val whole = f.bytes.toLong()
        if (part.length() > whole) part.delete()
        if (free(dir) < whole - part.length() + 50_000_000) throw ApiException(507, "พื้นที่ในเครื่องเหลือไม่พอสำหรับไฟล์ ${f.name} ลบไฟล์ที่ไม่ใช้แล้วลองใหม่")
        var tries = 0
        while (part.length() < whole) {
            val at = part.length()
            try {
                piece(f.url, part, at, minOf(whole, at + PIECE) - 1, onBytes)
                if (part.length() <= at) throw IOException("empty")
                tries = 0
            } catch (e: IOException) {
                // some of it came all the same: that is not a failure yet
                if (part.length() > at) tries = 0
                if (++tries > 3) throw ApiException(0, "โหลดไฟล์ ${f.name} ไม่สำเร็จ ตรวจสัญญาณแล้วลองใหม่")
                delay(1000L * tries)
            }
        }
        if (whole <= 0) throw ApiException(404, "ไม่พบไฟล์ ${f.name}")
        val type = f.contentType.ifEmpty { if (kind == "image") "image/jpeg" else if (kind == "audio") "audio/mpeg" else "video/mp4" }
        val to = place(f.assetId, extension(f.name, type))
        if (!part.renameTo(to)) throw ApiException(507, "เก็บไฟล์ ${f.name} ไม่สำเร็จ ตรวจพื้นที่ว่างในเครื่องแล้วลองใหม่")
        to
    }

    private val writing = Any()
    private fun coming(id: String) = File(dir, safe(id) + ".cloud.part")

    private suspend fun piece(url: String, to: File, at: Long, last: Long, onBytes: (Long) -> Unit) =
        Http.client.newCall(Request.Builder().url(Hosts.absolute(url)).header("Range", "bytes=$at-$last").build()).await { r ->
            when {
                r.code == 416 -> { to.delete(); throw IOException("range") }
                r.code in 400..499 && r.code != 408 && r.code != 429 -> throw ApiException(r.code, "ลิงก์ของไฟล์นี้หมดอายุแล้ว ลองใหม่อีกครั้ง", "link")
                !r.isSuccessful -> throw IOException("${r.code}")
            }
            // a server that sends the whole file anyway
            val begin = if (r.code == 206) at else 0L
            // a read that was just called off may still be writing its last bytes
            synchronized(writing) {
                if (begin > 0 && to.length() != begin) throw IOException("moved")
                FileOutputStream(to, begin > 0).use { out ->
                    val room = ByteArray(1 shl 16)
                    var done = begin
                    val input = checkNotNull(r.body).byteStream()
                    while (true) {
                        val n = input.read(room)
                        if (n < 0) break
                        out.write(room, 0, n)
                        done += n
                        onBytes(done)
                    }
                }
            }
        }

    /** a checked file takes the place it was meant for */
    fun move(from: String, to: String) {
        val file = file(from) ?: return
        val place = place(to, file.extension)
        if (!file.renameTo(place)) throw ApiException(507, "เก็บไฟล์ไม่สำเร็จ ตรวจพื้นที่ว่างในเครื่องแล้วลองใหม่")
        found.remove(from)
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
        coming(id).delete()
        found.remove(id)
        onGone(id)
    }

    /** which of [ids] have no file on this phone, with one look at the folder */
    fun away(ids: Collection<String>): Set<String> {
        val here = dir.list().orEmpty().filter { !it.endsWith(".part") }.mapTo(HashSet()) { it.substringBeforeLast('.') }
        return ids.filterTo(HashSet()) { safe(it) !in here }
    }

    private companion object { const val PIECE = 8L * 1024 * 1024 }
}
