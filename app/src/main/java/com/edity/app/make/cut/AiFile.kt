package com.edity.app.make.cut

import com.edity.app.core.Hosts
import com.edity.app.core.generated.MediaAsset
import com.edity.app.core.media.Picked
import com.edity.app.core.net.Api
import com.edity.app.core.net.ApiException
import com.edity.app.core.net.AppJson
import com.edity.app.core.net.Http
import com.edity.app.core.net.json
import com.edity.app.core.session.Session
import com.edity.app.core.store.Store
import com.edity.app.core.upload.UploadFor
import com.edity.app.core.upload.Uploads
import com.edity.app.editor.Editor
import com.edity.app.editor.engine.length
import java.io.File
import kotlinx.coroutines.delay
import kotlinx.serialization.Serializable
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody

/** A clip handed to the AI. It keeps the file for 48 hours, so one that was sent is used again for 46 */
@Serializable
internal data class AiFile(val uri: String = "", val mimeType: String = "", val name: String = "", val state: String? = null, val sent: Long = 0) {
    val body get() = json("uri" to uri, "mimeType" to mimeType)

    companion object {
        private var all by Store.json<Map<String, AiFile>>("me.ai.files")
        private val kept get() = all.orEmpty().filterValues { System.currentTimeMillis() - it.sent < 46 * 3_600_000L }

        /** the server takes no larger body; bigger clips go through the file store */
        private const val DIRECT = 4L shl 20

        /** [log]: the request it is for, when that can go on after the app was closed. [key]: which clip it is, when its id is a new one every time */
        suspend fun of(clip: MediaAsset, run: String, log: AiRun? = null, key: String = clip.id): AiFile {
            kept[key]?.let { return it }
            val step = "upload:$key"
            // handed over just before the app was closed
            val was = log?.let { AiStage.earlier(step, it, free = true, within = 46 * 3_600_000L) }
            was?.result.read<AiFile>()?.let { return ready(it, key, was!!.at) }
            val file = Editor.file(clip.id) ?: throw ApiException(400, "ไม่พบไฟล์ ${clip.name} ในเครื่อง เลือกคลิปใหม่อีกครั้ง")
            val type = Picked.of(file).type.takeIf { it.startsWith("video/") } ?: "video/mp4"
            val f = if (file.length() <= DIRECT) direct(file, clip.name, type, run) else {
                val url = Uploads.send(Picked.of(file, type).copy(name = clip.name), UploadFor.Ai)
                val body = json("blobUrl" to url, "name" to clip.name, "mimeType" to type)
                (if (log != null) AiStage.run("upload", body, log, step) else AiStage.run("upload", body, run)).read<AiFile>() ?: throw lost()
            }
            return ready(f, key, System.currentTimeMillis())
        }

        /** waits until the AI can read it */
        private suspend fun ready(file: AiFile, key: String, sent: Long): AiFile {
            var f = file
            val started = System.currentTimeMillis()
            while (f.state != null && f.state != "ACTIVE") {
                if (System.currentTimeMillis() - started > 600_000) throw ApiException(504, "ใช้เวลาเตรียมคลิปนานเกินไป ลองคลิปที่สั้นลง")
                delay(3000)
                f = Api.get("/v1/ai/files/${f.name.removePrefix("files/")}")
            }
            return f.copy(sent = sent).also { all = kept + (key to it) }
        }

        private suspend fun direct(file: File, name: String, type: String, run: String): AiFile {
            val form = MultipartBody.Builder().setType(MultipartBody.FORM)
                .addFormDataPart("mimeType", type).addFormDataPart("name", name)
                .addFormDataPart("file", "clip.${file.extension.ifEmpty { "mp4" }}", file.asRequestBody(type.toMediaType()))
                .build()
            val request = Request.Builder().url(Hosts.api + "/v1/ai/upload").header("X-Edity-Run", run).post(form)
            Session.apiToken?.let { request.header("Authorization", "Bearer $it") }
            val a = Http.text(request.build(), 300)
            val said = runCatching { AppJson.parseToJsonElement(a.body) }.getOrNull()
            if (!a.ok) throw ApiException(a.status, said.at("error").words ?: lost().message, said.at("code").words)
            return said.read<AiFile>() ?: throw lost()
        }

        private fun lost() = ApiException(502, "อัปโหลดคลิปไม่สำเร็จ ตรวจอินเทอร์เน็ตแล้วลองใหม่")
    }
}
