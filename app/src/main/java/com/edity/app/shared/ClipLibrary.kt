package com.edity.app.shared

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.aspectRatio
import com.edity.app.core.generated.CreatorVideo
import com.edity.app.core.generated.Project
import com.edity.app.core.media.Picked
import com.edity.app.core.media.frameAt
import com.edity.app.core.media.jpeg
import com.edity.app.core.media.videoInfo
import com.edity.app.core.net.Api
import com.edity.app.core.net.ApiException
import com.edity.app.core.net.AppJson
import com.edity.app.core.net.json
import com.edity.app.core.state.Changes
import com.edity.app.core.upload.UploadFor
import com.edity.app.core.upload.Uploads
import java.io.File
import kotlin.math.min
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.encodeToJsonElement

/** Finished clips on their way into the video library (`/hub/videos`) */
object ClipLibrary {
    @Serializable private class Saved(val video: CreatorVideo = CreatorVideo())

    /** the server keeps at most this much project text */
    private const val PROJECT = 1_000_000
    /** a project that leaves out what is at its default would lose a clip at second 0 */
    private val Whole = Json(AppJson) { encodeDefaults = true }

    /**
     * Sends a finished clip with its poster and records it. The [project] goes along without the footage, which stays on
     * this phone. [parent] and [label] make it a version of another clip: "เปิดเรื่องแบบ 1". Tells `Changes` about "videos".
     */
    suspend fun save(
        file: File,
        title: String,
        project: Project? = null,
        shape: String? = project?.aspectRatio,
        source: String = "edity",
        parent: String? = null,
        label: String? = null,
        onProgress: (Float) -> Unit = {},
    ): CreatorVideo {
        val clip = Picked.of(file, when (file.extension.lowercase()) { "mov", "qt" -> "video/quicktime"; "webm" -> "video/webm"; else -> "video/mp4" })
        val info = videoInfo(clip.uri) ?: throw ApiException(400, "เปิดไฟล์คลิปไม่ได้ ลองใหม่อีกครั้ง")
        val url = Uploads.send(clip, UploadFor.Video, onProgress)
        // a clip without a poster still plays
        val poster = try {
            frameAt(clip.uri, min(1.0, info.seconds / 4), 720)?.let { Uploads.send(it.jpeg(82), "poster.jpg", "image/jpeg", UploadFor.Image) }
        } catch (_: ApiException) {
            null
        }
        val body = json(
            "url" to url, "thumb" to poster, "title" to title.trim().take(100).ifEmpty { "คลิปจาก Edity" },
            "duration" to info.seconds, "width" to info.width, "height" to info.height, "source" to source,
            "projectJson" to project?.let(::snapshot), "aspectRatio" to shape, "parentVideoId" to parent, "variantLabel" to label,
        )
        return Api.post<Saved>("/v1/hub/videos", body, timeout = 60).video.also { Changes.tell("videos") }
    }

    private fun snapshot(p: Project) = Whole.encodeToJsonElement(
        p.copy(assets = p.assets.map { it.copy(thumbnail = null, gemini = null, url = if (it.source == "upload") "" else it.url) }),
    ).takeIf { it.toString().length <= PROJECT }
}
