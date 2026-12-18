package com.edity.app.editor.media

import android.graphics.Bitmap
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.edity.app.core.Core
import com.edity.app.core.generated.CloudProject
import com.edity.app.core.generated.Project
import com.edity.app.core.image.Images
import com.edity.app.core.media.frameAt
import com.edity.app.core.media.jpeg
import com.edity.app.core.media.within
import com.edity.app.core.net.ApiException
import com.edity.app.core.net.AppJson
import com.edity.app.editor.ProjectCard
import com.edity.app.design.Toasts
import com.edity.app.editor.cloud.FileLine
import com.edity.app.editor.cloud.Goodbye
import com.edity.app.editor.cloud.OpenRoom
import com.edity.app.editor.cloud.ProjectAccount
import com.edity.app.editor.cloud.ProjectLine
import com.edity.app.editor.cloud.ProjectSync
import com.edity.app.editor.cloud.ServerProjects
import com.edity.app.editor.cloud.Stay
import com.edity.app.editor.cloud.savedName
import com.edity.app.editor.engine.ProjectJson
import com.edity.app.editor.engine.TimelineOps
import com.edity.app.editor.engine.isImage
import com.edity.app.editor.engine.length
import com.edity.app.editor.panels.PictureMaker
import com.edity.app.make.cut.HeldCuts
import com.edity.app.make.cut.ToolShelf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.io.File
import java.time.Instant
import java.util.Base64

/** The projects on this phone: a file each, an index for the list, a small cover. [ProjectSync] keeps them in step with the account */
internal object ProjectShelf {
    // Never infer ownership of legacy unscoped projects from whoever signs in next.
    // Retain those files in place. Each editor keeps its own shelf through async saves.
    var current by mutableStateOf(AccountProjects("guest", folder("guest")))
        private set

    private fun folder(key: String) = File(Core.context.filesDir, "drafts/$key")

    fun select(userId: String?) {
        val key = userId?.let {
            java.security.MessageDigest.getInstance("SHA-256").digest(it.toByteArray(Charsets.UTF_8))
                .joinToString("") { byte -> "%02x".format(byte) }
        } ?: "guest"
        if (current.key == key) return
        current.sync.stop()
        current = AccountProjects(key, folder(key), userId?.let(::ServerProjects))
    }
}

/** The projects of one account, or of a guest when there is no [account], under [root] */
internal class AccountProjects(
    val key: String, private val root: File, account: ProjectAccount? = null, scope: CoroutineScope = Core.scope,
    freeLine: () -> Boolean = { FileLine.free }, onFileGone: (String) -> Unit = { PcmFiles.forget(key, it) }, say: (String) -> Unit = { Toasts.show(it) },
) {
    val media = AccountMedia(key, File(root, "media"), onFileGone)
    /** what น้อง Edity has not finished, kept beside the projects */
    val held by lazy { HeldCuts(File(root, "held")) }
    private val tools = File(root, "tools")
    private val dir = File(root, "projects").apply { mkdirs() }
    private val index = File(dir, "index.json")
    /** projects deleted here that the account has not heard about */
    private val goneList = File(root, "gone.json")
    private val lock = Mutex()
    /** the files as they were read, for the fields this version does not know */
    private val sources = HashMap<String, JsonObject>()
    /** which work lies in a file, by project, once it was looked at: drawing a small picture is not a change */
    private val marks = HashMap<String, String>()

    /** the last changed first */
    var lines by mutableStateOf(readIndex())
        private set
    /** files of a project that are not on this phone: how many of them, by project. Counted by [count] */
    var gaps by mutableStateOf(emptyMap<String, Int>())
        private set

    /** the editors that are open */
    val rooms = ArrayList<OpenRoom>()
    /** somebody worked on a project of this phone */
    var onWork: () -> Unit = {}
    val sync = ProjectSync(this, account, scope, freeLine, say)

    val cards: List<ProjectCard> get() = lines.map { ProjectCard(it.id, it.name, it.changed, it.seconds, it.shape, coverOf(it)) }
    fun line(id: String) = lines.find { it.id == id }

    // ---- the rows on the disk

    private fun path(id: String, ext: String): File {
        require(id.isNotBlank() && id != "index" && !id.contains('/') && !id.contains('\\') && !id.contains('\u0000'))
        return File(dir, "$id.$ext")
    }

    private fun coverFile(id: String) = path(id, "jpg")
    // the number in the address changes with the cover, so a list does not show the old one from its memory
    fun coverOf(l: ProjectLine) = if (l.cover == 0L) null else "file://${coverFile(l.id).path}?v=${l.cover}"
    private fun file(id: String) = path(id, "json")
    private fun filesOf(p: Project) = p.assets.filter { it.source == "upload" }.map { it.id }.distinct()

    private fun readIndex(): List<ProjectLine> = runCatching { AppJson.decodeFromString(ListSerializer(ProjectLine.serializer()), index.readText()) }.getOrElse {
        dir.listFiles { _, n -> n.endsWith(".json") && n != "index.json" }.orEmpty().mapNotNull { f ->
            runCatching { ProjectJson.read(f.readText()).project }.getOrNull()?.let { ProjectLine(it.id, it.name, f.lastModified(), it.length, it.aspectRatio, if (coverFile(it.id).exists()) f.lastModified() else 0, filesOf(it)) }
        }
    }.filter { file(it.id).exists() }.map { l ->
        if (l.files != null) l else l.copy(files = runCatching { filesOf(ProjectJson.read(file(l.id).readText()).project) }.getOrDefault(emptyList()))
    }.sortedByDescending { it.changed }

    private fun put(text: String, to: File) {
        val part = File(to.path + ".part")
        part.writeText(text)
        if (!part.renameTo(to)) {
            part.delete()
            throw ApiException(507, "บันทึกร่างไม่สำเร็จ ตรวจพื้นที่ว่างในเครื่องแล้วลองใหม่")
        }
    }

    /** one change at a time, so a save and an answer of the account never overwrite each other */
    private suspend fun <T> inLine(work: suspend () -> T): T = withContext(Dispatchers.IO) { lock.withLock { work() } }

    private fun set(next: List<ProjectLine>) {
        put(AppJson.encodeToString(ListSerializer(ProjectLine.serializer()), next), index)
        lines = next.sortedByDescending { it.changed }
    }
    private fun set(l: ProjectLine) = set(lines.filter { it.id != l.id } + l)

    private fun load(id: String): ProjectJson.Read? {
        val f = runCatching { file(id) }.getOrNull()?.takeIf { it.exists() } ?: return null
        return runCatching { ProjectJson.read(f.readText()) }.getOrNull()?.also { sources[id] = it.source }
    }

    suspend fun read(id: String): Project? = inLine { load(id)?.project }

    /** the timeline of a project as the account is sent it */
    suspend fun work(id: String): JsonObject? = inLine { load(id)?.let { ProjectJson.work(ProjectJson.whole(it.project, it.source)) } }

    private fun markOf(id: String): String? = if (line(id) == null) null else marks[id] ?: load(id)?.let { ProjectJson.mark(it.project) }?.also { marks[id] = it }
    /** which work lies here under this id: null when there is none */
    suspend fun mark(id: String): String? = inLine { markOf(id) }

    /** Writes a project down, over the one with the same id. It counts as changed only when the work in it is another: see [ProjectJson.work] */
    suspend fun write(p: Project, cover: Bitmap? = null): String {
        put(p, cover, null)
        return p.id
    }

    /**
     * Writes down work that was made from the project marked [from]. When another one lies here by now, because it was worked on in another
     * place, nothing is written and that one comes back: a project is never overwritten by a copy that was not made from it
     */
    suspend fun writeOver(p: Project, from: String): Project? = put(p, null, from)

    private suspend fun put(p: Project, cover: Bitmap?, from: String?): Project? {
        var newer: Project? = null
        val worked = inLine {
            val had = line(p.id)
            val whole = ProjectJson.whole(p, sources[p.id])
            val mark = ProjectJson.mark(p)
            val before = markOf(p.id)
            val same = before == mark
            if (from != null && before != null && before != from && !same) {
                newer = load(p.id)?.project
                if (newer != null) return@inLine false
            }
            val now = System.currentTimeMillis()
            val line = (had ?: ProjectLine(p.id)).copy(
                name = p.name, seconds = p.length, shape = p.aspectRatio, files = filesOf(p), cover = if (cover != null) now else had?.cover ?: 0,
                changed = if (same) had!!.changed else maxOf(now, (had?.changed ?: 0) + 1), stay = had?.stay?.takeIf { same || it != Stay.Big },
            )
            // first the note that there is something new: a phone that goes off in between sends too much, not too little
            if (line != had) set(line)
            put(ProjectJson.text(whole), file(p.id))
            marks[p.id] = mark
            if (cover != null) coverFile(p.id).outputStream().use { cover.compress(Bitmap.CompressFormat.JPEG, 82, it) }
            !same
        }
        if (worked) onWork()
        return newer
    }

    /**
     * Keeps a project as it was when a clip, an order or the AI kept it. The one that lies here under its id wins: it is the answer when it says the
     * same, and it is only written over when the new one was made [from] it. Otherwise the new one goes on beside it, under an id and a name of its own.
     */
    suspend fun settle(p: Project, from: String? = null): Project {
        val mark = withContext(Dispatchers.Default) { ProjectJson.mark(p) }
        if (mark(p.id) == mark) return read(p.id) ?: p
        if (writeOver(p, from.orEmpty()) == null) return p
        val name = savedName(p.name)
        // it was opened like this before, and nobody changed it
        for (l in lines) if (l.name == name) read(l.id)?.let { if (ProjectJson.mark(it.copy(id = p.id, name = p.name)) == mark) return it }
        return p.copy(id = TimelineOps.id("prj"), name = name).also { write(it) }
    }

    suspend fun patch(id: String, change: (ProjectLine) -> ProjectLine) = inLine { line(id)?.let { l -> change(l).let { if (it != l) set(it) } } ?: Unit }

    /** a new picture for the list; the project itself stays as it is */
    suspend fun cover(id: String, picture: Bitmap) = inLine {
        val l = line(id) ?: return@inLine
        coverFile(id).outputStream().use { picture.compress(Bitmap.CompressFormat.JPEG, 82, it) }
        set(l.copy(cover = System.currentTimeMillis()))
    }

    fun hasCover(id: String) = (line(id)?.cover ?: 0L) != 0L

    suspend fun copyCover(from: String): Bitmap? = withContext(Dispatchers.IO) { android.graphics.BitmapFactory.decodeFile(coverFile(from).path) }

    /** A small picture for the lists of other devices: the cover, else the first thing on the timeline */
    suspend fun thumb(id: String): String? {
        val bytes = runCatching {
            val picture = if (hasCover(id)) Images.bitmap("file://${coverFile(id).path}", THUMB, THUMB) else {
                val p = read(id) ?: return null
                val a = p.clips.filter { it.assetId != null && it.type != "audio" }.sortedBy { it.start }.firstNotNullOfOrNull { c -> p.assets.find { it.id == c.assetId && media.file(it.id) != null } } ?: return null
                val at = "file://${media.file(a.id)!!.path}"
                if (a.isImage) Images.bitmap(at, THUMB, THUMB) else frameAt(android.net.Uri.parse(at), minOf(0.5, a.duration / 2), THUMB)
            }
            picture?.within(THUMB)?.jpeg(72)
        }.getOrNull() ?: return null
        return ("data:image/jpeg;base64," + Base64.getEncoder().encodeToString(bytes)).takeIf { it.length <= MOST_THUMB }
    }

    // ---- what the account says

    /** What the account sent takes the place of what is here. False when somebody worked on it since it was [seen], which is the line's [ProjectLine.changed] */
    suspend fun takeIn(data: JsonObject, cloud: CloudProject, seen: Long?): Boolean = inLine {
        val had = line(cloud.id)
        if (had?.changed != seen) return@inLine false
        val p = runCatching { ProjectJson.read(data).project }.getOrNull() ?: throw ApiException(-1, "เปิดโปรเจกต์นี้ไม่ได้ ลองอัปเดตแอป")
        // the small pictures and the AI's copies of this phone stay with it
        val mine = (load(cloud.id)?.source?.get("assets") as? JsonArray).orEmpty().filterIsInstance<JsonObject>().associateBy { it["id"] }
        val whole = JsonObject(data + ("assets" to JsonArray((data["assets"] as? JsonArray).orEmpty().map { a ->
            if (a is JsonObject) JsonObject(a + mine[a["id"]].orEmpty().filterKeys { it == "thumbnail" || it == "gemini" }) else a
        })))
        // the timeline first: a phone that goes off in between takes it in once more
        put(ProjectJson.text(whole), file(cloud.id))
        sources[cloud.id] = whole
        marks.remove(cloud.id)
        val picture = cloud.thumb?.let { runCatching { Base64.getDecoder().decode(it.substringAfter(',')) }.getOrNull() }
        picture?.let { coverFile(cloud.id).writeBytes(it) }
        val cover = if (picture != null) System.currentTimeMillis() else had?.cover ?: 0
        val at = runCatching { Instant.parse(cloud.updatedAt).toEpochMilli() }.getOrElse { System.currentTimeMillis() }
        set(ProjectLine(cloud.id, p.name, at, p.length, p.aspectRatio, cover, filesOf(p), base = cloud.version.toLong(), synced = at, keepFiles = cloud.keepFiles, shown = cover))
        true
    }

    /** This phone keeps its own work under a new id and name; the old id is free for the account's version. An editor may have written the copy down already */
    suspend fun splitOff(id: String, to: String, name: String) {
        inLine {
            val had = line(id) ?: return@inLine
            val old = load(id)
            if (line(to) == null && old != null) {
                val copy = JsonObject(old.source + mapOf("id" to JsonPrimitive(to), "name" to JsonPrimitive(name)))
                put(ProjectJson.text(copy), file(to))
                sources[to] = copy
                if (coverFile(id).exists()) coverFile(id).copyTo(coverFile(to), overwrite = true)
                set(lines.filter { it.id != id } + had.copy(id = to, name = name, base = 0, synced = null, saveId = null, stay = null, shown = 0))
            } else set(lines.filter { it.id != id })
            drop(id)
        }
        held.move(id, to)
    }

    private fun drop(id: String) {
        file(id).delete()
        coverFile(id).delete()
        sources.remove(id)
        marks.remove(id)
    }

    /** takes a guest's project off this phone, with every file nothing else here uses */
    suspend fun forget(id: String) = dropUnused(takeOut(id, null))

    /** takes a project off this phone and writes down [goodbye] with its files, which stay until the account has answered. Returns it with them */
    suspend fun part(id: String, goodbye: Goodbye): Goodbye = goodbye.copy(files = takeOut(id, goodbye))

    private suspend fun takeOut(id: String, goodbye: Goodbye?): List<String> {
        held.discard(id)
        ToolShelf.discard(PictureMaker.slot(id), tools)
        return inLine {
            val files = (line(id)?.files.orEmpty() + load(id)?.project?.assets?.map { it.id }.orEmpty()).distinct()
            // the note first: a phone that goes off in between deletes it once more
            if (goodbye != null) setGone(readGone().filter { it.id != id } + goodbye.copy(files = files))
            set(lines.filter { it.id != id })
            drop(id)
            files
        }
    }

    /** from this phone, and from the account, so from every other device too */
    suspend fun delete(id: String) = sync.delete(id)

    private val goodbyes = ListSerializer(Goodbye.serializer())
    suspend fun gone(): List<Goodbye> = inLine { readGone() }
    private fun readGone() = runCatching { AppJson.decodeFromString(goodbyes, goneList.readText()) }.getOrDefault(emptyList())
    private fun setGone(all: List<Goodbye>) = put(AppJson.encodeToString(goodbyes, all), goneList)
    /** it was deleted here, and the account has it at [version] now */
    suspend fun stillGone(id: String, version: Long) = inLine { readGone().let { all -> setGone(all.filter { it.id != id } + (all.find { it.id == id } ?: Goodbye(id)).copy(version = version, saveId = null)) } }
    suspend fun heard(id: String) = inLine { setGone(readGone().filter { it.id != id }) }

    /** where the upload of a file is written down while it goes */
    fun uploadNote(assetId: String) = File(root, "uploads/${assetId.filter { it.isLetterOrDigit() || it == '_' || it == '-' }}.json")

    /** looks which files are here */
    suspend fun count() = inLine {
        val away = media.away(lines.flatMap { it.files.orEmpty() })
        gaps = lines.mapNotNull { l -> l.files.orEmpty().count { it in away }.takeIf { it > 0 }?.let { l.id to it } }.toMap()
    }

    /** deletes the files of [ids] that no project and no unfinished request uses, nor another project the account has not answered about: [after] is the one it did */
    suspend fun dropUnused(ids: Collection<String>, after: Goodbye? = null) = withContext(Dispatchers.IO) {
        if (ids.isEmpty()) return@withContext
        val waits = gone().filter { it.id != after?.id }.flatMapTo(HashSet()) { it.files }
        val used = dir.listFiles { _, n -> n.endsWith(".json") && n != "index.json" }.orEmpty().mapNotNull { runCatching { it.readText() }.getOrNull() } + held.texts() + ToolShelf.texts(tools)
        ids.filter { id -> id !in waits && used.none { "\"$id\"" in it } }.forEach { media.delete(it); uploadNote(it).delete() }
    }

    private companion object {
        const val THUMB = 240
        const val MOST_THUMB = 60_000
    }
}
