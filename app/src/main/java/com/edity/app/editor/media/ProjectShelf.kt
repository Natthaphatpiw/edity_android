package com.edity.app.editor.media

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.edity.app.core.Core
import com.edity.app.core.generated.Project
import com.edity.app.core.net.AppJson
import com.edity.app.editor.ProjectCard
import com.edity.app.editor.engine.ProjectJson
import com.edity.app.editor.engine.length
import com.edity.app.editor.panels.PictureMaker
import com.edity.app.make.cut.HeldCuts
import com.edity.app.make.cut.ToolShelf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.JsonObject
import java.io.File

/** The projects on this phone: a file each, an index for the list, a small cover */
internal object ProjectShelf {
    // Never infer ownership of legacy unscoped projects from whoever signs in next.
    // Retain those files in place. Each editor keeps its own shelf through async saves.
    var current by mutableStateOf(AccountProjects("guest"))
        private set

    fun select(userId: String?) {
        val key = userId?.let {
            java.security.MessageDigest.getInstance("SHA-256").digest(it.toByteArray(Charsets.UTF_8))
                .joinToString("") { byte -> "%02x".format(byte) }
        } ?: "guest"
        if (current.key != key) current = AccountProjects(key)
    }
}

internal class AccountProjects(val key: String) {
    val media = AccountMedia(key)
    /** what น้อง Edity has not finished, kept beside the projects */
    val held by lazy { HeldCuts(File(Core.context.filesDir, "drafts/$key/held")) }
    private val tools get() = ToolShelf.folder(key)
    @Serializable private class Line(val id: String = "", val name: String = "", val changed: Long = 0, val seconds: Double = 0.0, val shape: String = "9:16", val cover: Long = 0)

    private val dir by lazy { File(Core.context.filesDir, "drafts/$key/projects").apply { mkdirs() } }
    private val index get() = File(dir, "index.json")
    private val lock = Mutex()
    /** the files as they were read, for the fields this version does not know */
    private val sources = HashMap<String, JsonObject>()

    private var lines by mutableStateOf<List<Line>?>(null)

    private fun listed(): List<Line> = lines ?: readIndex().also { lines = it }
    val cards: List<ProjectCard> get() = listed().map { ProjectCard(it.id, it.name, it.changed, it.seconds, it.shape, coverOf(it)) }

    private fun path(id: String, ext: String): File {
        require(id.isNotBlank() && id != "index" && !id.contains('/') && !id.contains('\\') && !id.contains('\u0000'))
        return File(dir, "$id.$ext")
    }

    private fun coverFile(id: String) = path(id, "jpg")
    // the number in the address changes with the cover, so a list does not show the old one from its memory
    private fun coverOf(l: Line) = if (l.cover == 0L) null else Uri.fromFile(coverFile(l.id)).toString() + "?v=${l.cover}"
    private fun file(id: String) = path(id, "json")

    private fun readIndex(): List<Line> = runCatching { AppJson.decodeFromString(ListSerializer(Line.serializer()), index.readText()) }.getOrElse {
        dir.listFiles { _, n -> n.endsWith(".json") && n != "index.json" }.orEmpty().mapNotNull { f ->
            runCatching { ProjectJson.read(f.readText()).project }.getOrNull()?.let { Line(it.id, it.name, f.lastModified(), it.length, it.aspectRatio, if (coverFile(it.id).exists()) f.lastModified() else 0) }
        }
    }.sortedByDescending { it.changed }

    private fun put(text: String, to: File) {
        val part = File(dir, to.name + ".part")
        part.writeText(text)
        if (!part.renameTo(to)) {
            part.delete()
            throw com.edity.app.core.net.ApiException(507, "บันทึกร่างไม่สำเร็จ ตรวจพื้นที่ว่างในเครื่องแล้วลองใหม่")
        }
    }

    suspend fun read(id: String): Project? = withContext(Dispatchers.IO) {
        lock.withLock {
            val f = runCatching { file(id) }.getOrNull() ?: return@withLock null
            if (!f.exists()) return@withLock null
            runCatching { ProjectJson.read(f.readText()) }.getOrNull()?.let {
                sources[id] = it.source
                it.project
            }
        }
    }

    suspend fun write(p: Project, cover: Bitmap? = null): String {
        // the list and the cover follow at once, the disk when it can
        val old = listed().find { it.id == p.id }
        val now = System.currentTimeMillis()
        val line = Line(p.id, p.name, now, p.length, p.aspectRatio, if (cover != null) now else old?.cover ?: 0)
        withContext(Dispatchers.IO) {
            lock.withLock {
                put(ProjectJson.write(p, sources[p.id]), file(p.id))
                if (cover != null) coverFile(p.id).outputStream().use { cover.compress(Bitmap.CompressFormat.JPEG, 82, it) }
            }
        }
        setLines(listOf(line) + listed().filter { it.id != p.id })
        return p.id
    }

    private suspend fun setLines(next: List<Line>) {
        withContext(Dispatchers.Main.immediate) { lines = next }
        withContext(Dispatchers.IO) { lock.withLock { put(AppJson.encodeToString(ListSerializer(Line.serializer()), next), index) } }
    }

    /** a new picture for the list; the project itself stays as it is */
    suspend fun cover(id: String, picture: Bitmap) {
        withContext(Dispatchers.IO) { coverFile(id).outputStream().use { picture.compress(Bitmap.CompressFormat.JPEG, 82, it) } }
        setLines(listed().map { if (it.id == id) Line(it.id, it.name, it.changed, it.seconds, it.shape, System.currentTimeMillis()) else it })
    }

    fun hasCover(id: String) = listed().any { it.id == id && it.cover != 0L }

    suspend fun copyCover(from: String, to: String): Bitmap? = withContext(Dispatchers.IO) { android.graphics.BitmapFactory.decodeFile(coverFile(from).path) }

    suspend fun delete(id: String) {
        setLines(listed().filter { it.id != id })
        held.discard(id)
        ToolShelf.discard(PictureMaker.slot(id), tools)
        withContext(Dispatchers.IO) {
            val mine = runCatching { ProjectJson.read(file(id).readText()).project.assets.map { it.id } }.getOrDefault(emptyList())
            file(id).delete()
            coverFile(id).delete()
            sources.remove(id)
            dropUnused(mine)
        }
    }

    /** files of [ids] that no project and no unfinished request uses */
    suspend fun dropUnused(ids: Collection<String>) = withContext(Dispatchers.IO) {
        if (ids.isEmpty()) return@withContext
        val used = dir.listFiles { _, n -> n.endsWith(".json") && n != "index.json" }.orEmpty().mapNotNull { runCatching { it.readText() }.getOrNull() } + held.texts() + ToolShelf.texts(tools)
        ids.filter { id -> used.none { "\"$id\"" in it } }.forEach(media::delete)
    }
}
