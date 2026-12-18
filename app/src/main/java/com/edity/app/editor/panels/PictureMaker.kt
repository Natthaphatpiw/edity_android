package com.edity.app.editor.panels

import android.util.Base64
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.edity.app.core.Core
import com.edity.app.core.generated.ImageCredit
import com.edity.app.core.media.Picked
import com.edity.app.core.net.ApiException
import com.edity.app.core.net.json
import com.edity.app.editor.Editor
import com.edity.app.editor.engine.asset
import com.edity.app.editor.engine.clip
import com.edity.app.editor.room.EditorModel
import com.edity.app.editor.room.EditorPanel
import com.edity.app.editor.room.addPicture
import com.edity.app.editor.room.swapPicture
import com.edity.app.make.cut.AiRun
import com.edity.app.make.cut.AiStage
import com.edity.app.make.cut.HeldTool
import com.edity.app.make.cut.read
import com.edity.app.make.images.PictureWork
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable

/**
 * One picture at a time, from the server to a file of the project. It goes on when the panel closes, and the next time this project opens
 * when the editor or the app was closed.
 */
@Stable
internal class PictureMaker(scope: CoroutineScope, private val model: EditorModel) {
    /** [at]: where the playhead was when it was asked for; [swap]: the picture it takes the place of */
    @Serializable
    data class Ask(val words: String, val look: String, val source: String, val at: Double, val swap: String? = null)
    @Serializable private class Answer(val image: Image = Image())
    @Serializable private class Image(val data: String = "", val whiteBackground: Boolean? = null, val credit: ImageCredit? = null)

    val tool = HeldTool(slot(model.project.id), Ask.serializer(), same = { a, b -> a.words == b.words && a.look == b.look && a.source == b.source }, work = ::make)
    /** the box was empty */
    var trouble by mutableStateOf<String?>(null)

    init {
        model.workers += { tool.busy }
        scope.coroutineContext.job.invokeOnCompletion { Core.scope.launch { tool.leave() } }
    }

    /** the project opened: a picture that was under way on it is put in its place when it is there */
    suspend fun goOn() { if (tool.open()) model.panel = EditorPanel.Pictures }

    private suspend fun make(ask: Ask, run: AiRun) {
        val id = "ast_" + run.id.removePrefix("run_")
        // it was put in just before the app was closed
        if (model.project.asset(id) != null) return
        val body = if (ask.source == "library") json("mode" to "search", "query" to ask.words, "look" to ask.look)
        else json("mode" to "generate", "provider" to ask.source, "prompt" to ask.words, "look" to ask.look, "aspect" to "1:1", "enhance" to false)
        val image = AiStage.ask("/v1/ai/image", body, run, "image").read<Answer>()?.image
        val raw = withContext(Dispatchers.Default) { runCatching { Base64.decode(image?.data.orEmpty(), Base64.DEFAULT) }.getOrNull() }
        val ready = raw?.takeIf { it.isNotEmpty() }?.let { PictureWork.prepare(it, cutout = image?.whiteBackground == true, side = 1024) } ?: throw ApiException(502, "ทำภาพไม่สำเร็จ ลองใหม่อีกครั้ง")
        val file = File(Core.context.cacheDir, "picture-$id.${ready.ext}")
        val a = try {
            withContext(Dispatchers.IO) { file.writeBytes(ready.data) }
            Editor.take(Picked.of(file), id, ask.words.take(40)).copy(credit = image?.credit?.let { it.copy(look = ask.look, query = it.query ?: ask.words) })
        } finally {
            file.delete()
        }
        if (ask.swap != null && model.project.clip(ask.swap) != null) model.swapPicture(ask.swap, a) else model.addPicture(a, ask.look, ask.at)
        // it is on the phone before the request is forgotten
        withContext(NonCancellable) { model.saved() }
    }

    companion object {
        fun slot(project: String) = "editor-picture-$project"
    }
}
