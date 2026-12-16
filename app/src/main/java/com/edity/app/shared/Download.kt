package com.edity.app.shared

import com.edity.app.core.Hosts
import com.edity.app.core.generated.CreatorVideo
import com.edity.app.core.net.ApiException
import com.edity.app.core.net.Http
import com.edity.app.core.net.await
import java.io.File
import java.io.IOException
import okhttp3.Request

/** Brings a file from the file store onto the phone, into [to]. Cancelling leaves nothing behind; [onProgress] may come from any thread */
suspend fun download(url: String, to: File, onProgress: (Float) -> Unit = {}): File {
    val part = File(to.path + ".part")
    val lost = ApiException(0, "โหลดไฟล์ไม่สำเร็จ ตรวจอินเทอร์เน็ตแล้วลองใหม่")
    try {
        Http.client.newCall(Request.Builder().url(Hosts.absolute(url)).build()).await { r ->
            val body = r.body
            if (!r.isSuccessful || body == null) throw IOException("${r.code}")
            val all = body.contentLength()
            var done = 0L
            body.byteStream().use { from ->
                part.outputStream().use { out ->
                    val b = ByteArray(1 shl 16)
                    while (true) {
                        val n = from.read(b)
                        if (n < 0) break
                        out.write(b, 0, n)
                        done += n
                        if (all > 0) onProgress(done.toFloat() / all)
                    }
                }
            }
        }
        if (!part.renameTo(to)) throw IOException("rename")
        return to
    } catch (_: IOException) {
        throw lost
    } finally {
        part.delete()
    }
}

/** the finished file of a library clip under its title, where the share sheet can read it */
suspend fun clipFile(v: CreatorVideo, onProgress: (Float) -> Unit = {}): File =
    download(v.url, shareFile("${v.title.take(60)}.${if (v.url.substringBefore('?').endsWith(".webm")) "webm" else if (v.url.substringBefore('?').endsWith(".mov")) "mov" else "mp4"}"), onProgress)
