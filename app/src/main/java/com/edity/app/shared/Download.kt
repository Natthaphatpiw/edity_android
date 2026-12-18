package com.edity.app.shared

import com.edity.app.core.generated.CreatorVideo
import com.edity.app.core.net.ApiException
import com.edity.app.core.net.Pieces
import java.io.File

/** Brings a file from the file store onto the phone, into [to]. Cancelling leaves nothing behind; [onProgress] may come from any thread */
suspend fun download(url: String, to: File, onProgress: (Float) -> Unit = {}): File {
    val lost = "โหลดไฟล์ไม่สำเร็จ ตรวจอินเทอร์เน็ตแล้วลองใหม่"
    val part = File(to.path + ".part")
    part.delete()
    try {
        Pieces.read(url, part, lost) { done, all -> onProgress(done.toFloat() / all) }
        if (!part.renameTo(to)) throw ApiException(0, lost)
        return to
    } finally {
        part.delete()
    }
}

/** the finished file of a library clip under its title, where the share sheet can read it */
suspend fun clipFile(v: CreatorVideo, onProgress: (Float) -> Unit = {}): File =
    download(v.url, shareFile("${v.title.take(60)}.${if (v.url.substringBefore('?').endsWith(".webm")) "webm" else if (v.url.substringBefore('?').endsWith(".mov")) "mov" else "mp4"}"), onProgress)
