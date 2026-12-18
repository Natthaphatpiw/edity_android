package com.edity.app.core.upload

import com.edity.app.core.net.AppJson
import kotlinx.serialization.Serializable
import java.io.File

/** How far a file has gone up, written down so that it goes on from there after a lost line or a closed app */
@Serializable
internal data class SentSoFar(
    val size: Long, val since: Long,
    /** the file's address once all of it is there */
    val url: String,
    /** the API's name for an upload in parts that is not finished; empty once it is */
    val ticket: String = "", val partSize: Long = 0,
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
