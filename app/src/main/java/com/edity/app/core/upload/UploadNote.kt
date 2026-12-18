package com.edity.app.core.upload

import com.edity.app.core.net.AppJson
import kotlinx.serialization.Serializable
import java.io.File

/** How far a file has gone up, written down so that it goes on from there after a lost line or a closed app */
@Serializable
internal data class SentSoFar(
    val size: Long, val since: Long,
    /** the store's names for an upload in parts, and what it answered for each part that is there */
    val path: String = "", val key: String = "", val id: String = "", val etags: Map<Int, String> = emptyMap(),
    /** all of it is there, at this address */
    val url: String? = null,
)

/** [SentSoFar] of one file, kept in [file]. Whoever uses the address the upload answered with says [done] afterwards */
internal class UploadNote(private val file: File) {
    /** the store lets go of an upload nobody finishes */
    fun read(size: Long): SentSoFar? = runCatching { AppJson.decodeFromString(SentSoFar.serializer(), file.readText()) }.getOrNull()?.takeIf { it.size == size && System.currentTimeMillis() - it.since < HALF_DAY }

    @Synchronized
    fun write(s: SentSoFar) {
        file.parentFile?.mkdirs()
        val part = File(file.path + ".part")
        runCatching { part.writeText(AppJson.encodeToString(SentSoFar.serializer(), s)); if (!part.renameTo(file)) part.delete() }
    }

    fun done() { file.delete() }

    private companion object { const val HALF_DAY = 12 * 3_600_000L }
}
