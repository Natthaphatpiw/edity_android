package com.edity.app.editor.media

import android.webkit.MimeTypeMap
import com.edity.app.core.Core
import com.edity.app.core.Hosts
import com.edity.app.core.allocatableBytes
import com.edity.app.core.generated.MediaAsset
import com.edity.app.core.generated.ProjectFile
import com.edity.app.core.media.Picked
import com.edity.app.core.net.ApiException
import com.edity.app.core.net.Pieces
import com.edity.app.editor.ShelfSound
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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
        if (whole <= 0) throw ApiException(404, "ไม่พบไฟล์ ${f.name}")
        Pieces.read(f.url, part, "โหลดไฟล์ ${f.name} ไม่สำเร็จ ตรวจสัญญาณแล้วลองใหม่", whole) { done, _ -> onBytes(done) }
        val type = f.contentType.ifEmpty { if (kind == "image") "image/jpeg" else if (kind == "audio") "audio/mpeg" else "video/mp4" }
        val to = place(f.assetId, extension(f.name, type))
        if (!part.renameTo(to)) throw ApiException(507, "เก็บไฟล์ ${f.name} ไม่สำเร็จ ตรวจพื้นที่ว่างในเครื่องแล้วลองใหม่")
        to
    }

    /** a file of the account on its way here */
    private fun coming(id: String) = File(dir, safe(id) + ".cloud.part")
    /** a file with an address of its own on its way here */
    private fun fetched(id: String) = File(dir, safe(id) + ".web.part")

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
        val part = fetched(a.id)
        return try {
            val type = Pieces.read(address, part, "", again = 1) { done, all -> onProgress(done.toFloat() / all) }
            part.renameTo(place(a.id, extension(address.substringBefore('?').substringAfterLast('/'), type ?: if (a.kind == "image") "image/jpeg" else if (a.kind == "audio") "audio/mpeg" else "video/mp4")))
        } catch (_: ApiException) {
            false
        } catch (_: IllegalArgumentException) { // an address that is none
            false
        }
    }

    fun delete(id: String) {
        file(id)?.delete()
        coming(id).delete()
        fetched(id).delete()
        found.remove(id)
        onGone(id)
    }

    /** which of [ids] have no file on this phone, with one look at the folder */
    fun away(ids: Collection<String>): Set<String> {
        val here = dir.list().orEmpty().filter { !it.endsWith(".part") }.mapTo(HashSet()) { it.substringBeforeLast('.') }
        return ids.filterTo(HashSet()) { safe(it) !in here }
    }
}
