package com.edity.app.make.images

import com.edity.app.core.Core
import com.edity.app.core.generated.ImageCredit
import com.edity.app.core.net.AppJson
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString

/** a picture made, changed, found or brought in, and what made it */
@Serializable
internal data class ShelfPicture(
    val id: String,
    /** the file's name in the shelf's folder */
    val file: String,
    val prompt: String,
    /** the words the AI really drew from, when they were rewritten */
    val enhanced: String? = null,
    val style: String = "",
    val aspect: String = "1:1",
    /** gemini, openai, upload, library */
    val maker: String = "gemini",
    val transparent: Boolean = false,
    val width: Int = 0,
    val height: Int = 0,
    val editedFrom: String? = null,
    val credit: ImageCredit? = null,
) {
    val drawn get() = maker == "gemini" || maker == "openai"
    val path get() = File(ImageShelf.folder, file)
    val type get() = if (file.endsWith("png")) "image/png" else "image/jpeg"
}

/** the pictures of one account, kept on this phone: the newest forty */
internal object ImageShelf {
    private const val LIMIT = 40
    val folder by lazy { File(Core.context.filesDir, "images").apply { mkdirs() } }
    private fun list(owner: String) = File(folder, "$owner.json")

    suspend fun load(owner: String): List<ShelfPicture> = withContext(Dispatchers.IO) {
        val text = runCatching { list(owner).readText() }.getOrNull() ?: return@withContext emptyList()
        runCatching { AppJson.decodeFromString<List<ShelfPicture>>(text) }.getOrDefault(emptyList()).filter { it.path.exists() }
    }

    /** what stays, and whether the phone could keep the list */
    suspend fun save(all: List<ShelfPicture>, owner: String): Pair<List<ShelfPicture>, Boolean> = withContext(Dispatchers.IO) {
        all.drop(LIMIT).forEach(::drop)
        val newest = all.take(LIMIT)
        newest to runCatching { File(folder, "$owner.new").apply { writeText(AppJson.encodeToString(newest)) }.renameTo(list(owner)) }.getOrDefault(false)
    }

    fun drop(p: ShelfPicture) { p.path.delete() }
}
