package com.edity.app.editor.cloud

import com.edity.app.core.generated.CloudProject
import com.edity.app.core.generated.CloudProjects
import com.edity.app.core.generated.MediaAsset
import com.edity.app.core.generated.ProjectFile
import com.edity.app.core.generated.SavedProject
import com.edity.app.core.net.ApiException
import com.edity.app.core.net.AppJson
import com.edity.app.core.net.json
import com.edity.app.core.upload.UploadNote
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.double
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import java.time.Instant

/** An account as the server keeps it (src/routes/projects.ts of the API), in memory, and what can go wrong on the way to it */
internal class FakeAccount(var max: Int = 10) {
    class Kept(val project: CloudProject, val data: JsonObject, val assets: List<String>)

    val kept = LinkedHashMap<String, Kept>()
    val files = LinkedHashMap<String, ProjectFile>()
    /** footage that clips of the video library were cut from */
    var inClips = emptySet<String>()
    var room: ProjectAccount.Room? = ProjectAccount.Room(1_000_000, 1_000_000)
    /** what was asked for, in order: "save prj_1" */
    val calls = ArrayList<String>()
    private var clock = 0L

    fun names() = kept.values.map { it.project.name }
    fun version(id: String) = kept[id]?.project?.version?.toInt()

    /** the line of one device */
    inner class Line(override val device: String) : ProjectAccount {
        var offline = false
        /** the save arrives, its answer does not: as many times as this says */
        var loseAnswers = 0
        /** something that happens while a call is on its way */
        var meanwhile: (suspend (String) -> Unit)? = null

        private suspend fun begin(what: String) {
            if (offline) throw ApiException(0, "ต่ออินเทอร์เน็ตไม่ได้")
            calls += what
            meanwhile?.let { meanwhile = null; it(what) }
        }

        private fun view(k: Kept) = k.project.copy(files = k.assets.size.toDouble(), filesKept = k.assets.count { it in files }.toDouble())

        override suspend fun all(): CloudProjects {
            begin("list")
            return CloudProjects(max = max.toDouble(), items = kept.values.map(::view).sortedByDescending { it.updatedAt }, total = kept.size.toDouble())
        }

        override suspend fun open(id: String, have: Long): CloudDetail {
            begin("open $id")
            val k = kept[id] ?: throw ApiException(404, "โปรเจกต์นี้ถูกลบจากบัญชีแล้ว", "deleted")
            return CloudDetail(view(k), k.data.takeIf { k.project.version.toLong() != have }, k.assets.mapNotNull { files[it] })
        }

        override suspend fun save(id: String, body: JsonObject): SavedProject {
            begin("save $id")
            val data = body.getValue("data").jsonObject
            check(data["id"] == JsonPrimitive(id))
            val saveId = body.getValue("saveId").jsonPrimitive.content
            val base = body.getValue("baseVersion").jsonPrimitive.double.toInt()
            val cur = kept[id]
            if (cur?.project?.saveId != saveId) {
                if (cur == null && base > 0) throw ApiException(404, "โปรเจกต์นี้ถูกลบจากบัญชีแล้ว", "deleted")
                if (cur != null && cur.project.version.toInt() != base) throw ApiException(409, "มีรุ่นที่ใหม่กว่า", "conflict", answer = json("project" to AppJson.encodeToJsonElement(CloudProject.serializer(), view(cur))))
                if (cur == null && kept.size >= max) throw ApiException(402, "ครบแล้ว", "plan")
                val assets = data.getValue("assets").jsonArray.map { it.jsonObject }
                check(assets.none { "thumbnail" in it || "gemini" in it || it["source"] == JsonPrimitive("upload") && it["url"] != JsonPrimitive("") }) { "a device's own addresses were sent" }
                val own = assets.filter { it["source"] == JsonPrimitive("upload") }.map { it.getValue("id").jsonPrimitive.content }
                val keep = body["keepFiles"]?.jsonPrimitive?.boolean ?: cur?.project?.keepFiles ?: false
                kept[id] = Kept(
                    CloudProject(
                        id, data.getValue("name").jsonPrimitive.content, data.getValue("aspectRatio").jsonPrimitive.content, version = (cur?.project?.version ?: 0.0) + 1, saveId = saveId, device = device, keepFiles = keep,
                        thumb = body["thumb"]?.jsonPrimitive?.contentOrNull ?: cur?.project?.thumb, updatedAt = Instant.ofEpochMilli(1_800_000_000_000 + clock++).toString(),
                    ),
                    data, own,
                )
                if (cur?.project?.keepFiles == true && !keep) own.forEach { files -= it }
            }
            if (loseAnswers > 0) { loseAnswers--; throw ApiException(0, "ต่ออินเทอร์เน็ตไม่ได้") }
            val now = view(kept.getValue(id))
            return SavedProject(now, if (now.keepFiles) kept.getValue(id).assets.filter { it !in files } else emptyList())
        }

        override suspend fun delete(id: String, version: Long): Set<String> {
            begin("delete $id")
            kept[id]?.let { if (it.project.version.toLong() != version) throw ApiException(409, "อีกเครื่องหนึ่งทำงานต่อในโปรเจกต์นี้แล้ว จึงยังไม่ลบ", "conflict", answer = json("project" to AppJson.encodeToJsonElement(CloudProject.serializer(), view(it)))) }
            kept -= id
            return inClips
        }

        override suspend fun room() = this@FakeAccount.room
        override suspend fun upload(file: File, of: MediaAsset, note: UploadNote, onProgress: (Float) -> Unit): String {
            begin("upload ${of.id}")
            onProgress(0.5f)
            return "blob/${of.id}"
        }
        override suspend fun keep(assetId: String, url: String, name: String) {
            begin("keep $assetId")
            files[assetId] = ProjectFile(assetId, name, "video/mp4", 100.0, url)
        }
    }
}

/** a change made by something other than this app, with a field it does not know */
internal fun JsonObject.with(vararg f: Pair<String, Any?>) = JsonObject(this + json(*f))
internal val JsonObject.clips get() = getValue("clips") as JsonArray
