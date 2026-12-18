package com.edity.app.editor.cloud

import com.edity.app.core.Core
import com.edity.app.core.generated.CloudProject
import com.edity.app.core.generated.CloudProjects
import com.edity.app.core.generated.DeletedProject
import com.edity.app.core.generated.MediaAsset
import com.edity.app.core.generated.PlanState
import com.edity.app.core.generated.ProjectFile
import com.edity.app.core.generated.SavedProject
import com.edity.app.core.media.Picked
import com.edity.app.core.net.Api
import com.edity.app.core.net.ApiException
import com.edity.app.core.net.json
import com.edity.app.core.session.Session
import com.edity.app.core.upload.UploadFor
import com.edity.app.core.upload.UploadNote
import com.edity.app.core.upload.Uploads
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import java.io.File
import java.net.URLEncoder

/** The projects an account keeps (MOBILE_API 4.22). What goes wrong is an ApiException, as everywhere */
internal interface ProjectAccount {
    /** the device's name, as another one shows it */
    val device: String
    /** every project, whatever number of pages that takes */
    suspend fun all(): CloudProjects
    /** the timeline is left out when [have] is the version it is at */
    suspend fun open(id: String, have: Long = 0): CloudDetail
    suspend fun save(id: String, body: JsonObject): SavedProject
    /** [version] is the one this phone last had, 0 for none: at another one nothing is deleted. Answers the files that clips in the video library were cut from */
    suspend fun delete(id: String, version: Long): Set<String>

    /** null while the server keeps no files */
    suspend fun room(): Room?
    /** the address of the file. [note] lets it go on where it stopped */
    suspend fun upload(file: File, of: MediaAsset, note: UploadNote, onProgress: (Float) -> Unit): String
    suspend fun keep(assetId: String, url: String, name: String)

    /** bytes the plan still takes: in all, and as one file */
    class Room(val left: Long, val oneFile: Long)
}

/** The timeline stays as it came: a newer editor may have put something in it that this one does not know */
@Serializable
internal data class CloudDetail(val project: CloudProject = CloudProject(), val data: JsonObject? = null, val files: List<ProjectFile> = emptyList())

/** The API, for the person whose projects lie on this phone: every call names them. Once somebody else is signed in it goes silent */
internal class ServerProjects(private val userId: String) : ProjectAccount {
    private fun path(id: String) = "/v1/projects/" + URLEncoder.encode(id, "UTF-8").replace("+", "%20")
    private suspend fun <T> asUser(call: suspend () -> T): T = withContext(Dispatchers.Default) {
        if (!Session.signedIn || Session.user?.id != userId) throw CancellationException("another account")
        try {
            call()
        } catch (e: ApiException) {
            // the session belongs to somebody else by now: the app has to know who before anything goes on
            if (e.code == "account") runCatching { Session.refresh() }
            throw e
        }
    }
    private val whose = mapOf("X-Edity-Account" to userId)

    override val device get() = if (Core.context.resources.configuration.smallestScreenWidthDp >= 600) "แท็บเล็ต Android" else "Android"

    override suspend fun all(): CloudProjects = asUser {
        val items = LinkedHashMap<String, CloudProject>()
        var cursor: String? = null
        while (true) {
            val page: CloudProjects = Api.get("/v1/projects", "limit" to 100, "cursor" to cursor, headers = whose)
            page.items.forEach { items.putIfAbsent(it.id, it) }
            cursor = page.nextCursor ?: return@asUser page.copy(items = items.values.toList())
        }
        @Suppress("UNREACHABLE_CODE") error("")
    }

    override suspend fun open(id: String, have: Long): CloudDetail = asUser { Api.get(path(id), "have" to have.takeIf { it > 0 }, headers = whose) }
    override suspend fun save(id: String, body: JsonObject): SavedProject = asUser { Api.put(path(id), body, whose) }
    override suspend fun delete(id: String, version: Long): Set<String> = asUser { Api.delete<DeletedProject>(path(id), null, "version" to version, headers = whose).inClips.toSet() }

    override suspend fun room(): ProjectAccount.Room? = asUser {
        val status: JsonObject = Api.get("/v1/uploads/status")
        if ((status["ready"] as? JsonPrimitive)?.booleanOrNull != true) return@asUser null
        val plan: PlanState = Api.get("/v1/hub/plan")
        ProjectAccount.Room((plan.storage.limitBytes - plan.storage.usedBytes).toLong(), plan.plans[plan.plan]?.maxVideoBytes?.toLong() ?: Long.MAX_VALUE)
    }

    override suspend fun upload(file: File, of: MediaAsset, note: UploadNote, onProgress: (Float) -> Unit): String = asUser {
        val f = Picked.of(file)
        // the store takes films, pictures and sounds, so a file whose name says nothing goes as what it is used for
        val type = f.type.takeIf { f.isVideo || f.isImage || f.isAudio } ?: when (of.kind) { "image" -> "image/jpeg"; "audio" -> "audio/mpeg"; else -> "video/mp4" }
        Uploads.send(f.copy(name = of.name.substringBeforeLast('.') + "." + file.extension, type = type), UploadFor.Project(userId), note, onProgress)
    }

    override suspend fun keep(assetId: String, url: String, name: String): Unit = asUser { Api.post("/v1/projects/files", json("assetId" to assetId, "url" to url, "name" to name), headers = whose) }
}
