package com.edity.app.editor.export

import android.graphics.Bitmap
import android.os.SystemClock
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.edity.app.core.Core
import com.edity.app.core.generated.Project
import com.edity.app.core.net.Api
import com.edity.app.core.net.ApiException
import com.edity.app.core.net.json
import com.edity.app.core.session.Session
import com.edity.app.editor.Editor
import com.edity.app.editor.ExportOptions
import com.edity.app.editor.engine.FileSize
import com.edity.app.editor.engine.isCard
import com.edity.app.editor.engine.length
import com.edity.app.editor.engine.sizeOf
import com.edity.app.make.cut.quietly
import com.edity.app.shared.shareFile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

/** One export of one project: the choices, the work, the file */
@Stable
internal class ExportTask(private val scope: CoroutineScope, private val id: String) {
    var project by mutableStateOf<Project?>(null)
        private set
    /** the project is not on this phone */
    var lost by mutableStateOf(false)
        private set
    var look by mutableStateOf<Bitmap?>(null)
        private set
    /** files the project uses that are not here */
    var missing by mutableIntStateOf(0)
        private set

    var height by mutableIntStateOf(1080)
    var fps by mutableIntStateOf(30)
    var small by mutableStateOf(false)

    var running by mutableStateOf(false)
        private set
    var done by mutableFloatStateOf(0f)
        private set
    /** how long the rest will take, in seconds, once that can be told */
    var left by mutableStateOf<Int?>(null)
        private set
    var file by mutableStateOf<File?>(null)
        private set
    /** shown until the film plays */
    var poster by mutableStateOf<String?>(null)
        private set
    var trouble by mutableStateOf<String?>(null)
        private set
    private var job: Job? = null

    init {
        scope.launch {
            val p = Editor.project(id)
            if (p == null) { lost = true; return@launch }
            project = p
            val used = p.clips.mapNotNullTo(HashSet()) { it.assetId }
            missing = p.assets.count { it.id in used && !it.isCard && Editor.file(it.id) == null }
            look = Editor.picture(p, longSide = 900)
        }
    }

    val seconds get() = project?.length ?: 0.0
    val size get() = project?.let { sizeOf(it.aspectRatio, height) } ?: (0 to 0)
    val bytes get() = project?.let { FileSize.bytes(it, height, fps, small) } ?: 0.0

    fun start() {
        val p = project ?: return
        if (running) return
        running = true
        done = 0f
        left = null
        trouble = null
        val began = SystemClock.elapsedRealtime()
        job = scope.launch {
            try {
                val made = Editor.export(p, ExportOptions(height, fps, small)) { part ->
                    done = part
                    val spent = (SystemClock.elapsedRealtime() - began) / 1000f
                    left = if (part > 0.04f && spent > 2) (spent / part * (1 - part)).roundToInt() else null
                }
                // under a name of its own: that is what a chat or a drive shows
                val named = shareFile("${p.name.ifBlank { "edity" }.take(60)}-${p.aspectRatio.replace(':', 'x')}-${height}p.mp4")
                val still = look
                val (film, face) = withContext(Dispatchers.IO) {
                    named.delete()
                    val film = if (made.renameTo(named)) named else made
                    film to still?.let { b -> File(Core.context.cacheDir, "export-$id.jpg").also { f -> f.outputStream().use { b.compress(Bitmap.CompressFormat.JPEG, 88, it) } } }
                }
                poster = face?.let { "file://${it.path}?${it.lastModified()}" }
                file = film
                count(p)
            } catch (e: ApiException) {
                trouble = e.message
            } finally {
                running = false
            }
        }
    }

    fun cancel() { job?.cancel() }
    fun reset() { file = null; trouble = null; done = 0f }

    private fun count(p: Project) {
        if (!Session.signedIn) return
        quietly { Api.post<Unit>("/v1/events", json("kind" to "export")) }
        p.templateId?.let { t -> quietly { Api.post<Unit>("/v1/templates/$t/export") } }
    }
}
