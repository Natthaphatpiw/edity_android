package com.edity.app.editor.panels

import android.util.Base64
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.edity.app.core.Core
import com.edity.app.core.generated.ImageCredit
import com.edity.app.core.generated.MediaAsset
import com.edity.app.core.media.Picked
import com.edity.app.core.net.Api
import com.edity.app.core.net.ApiException
import com.edity.app.core.net.json
import com.edity.app.core.session.Session
import com.edity.app.editor.Editor
import com.edity.app.make.images.PictureWork
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import java.io.File

/** One picture at a time, from the server to a file of the project */
@Stable
internal class PictureMaker(private val scope: CoroutineScope) {
    @Serializable private class Answer(val image: Image = Image())
    @Serializable private class Image(val data: String = "", val whiteBackground: Boolean? = null, val credit: ImageCredit? = null)

    var busy by mutableStateOf(false)
        private set
    var seconds by mutableIntStateOf(0)
        private set
    var trouble by mutableStateOf<String?>(null)
    private var job: Job? = null

    fun make(text: String, look: String, source: String, done: (MediaAsset) -> Unit) {
        job?.cancel()
        trouble = null
        busy = true
        seconds = 0
        job = scope.launch {
            val clock = launch { while (true) { delay(1000); seconds++ } }
            try {
                done(ask(text, look, source))
            } catch (e: ApiException) {
                // signed out: the notice above the button says what to do
                if (!e.needsSignIn) trouble = e.message
            } finally {
                clock.cancel()
                if (job?.isCancelled != true) busy = false
            }
            Session.refreshCredits()
        }
    }

    fun stop() {
        job?.cancel()
        busy = false
    }

    private suspend fun ask(text: String, look: String, source: String): MediaAsset {
        val body = if (source == "library") json("mode" to "search", "query" to text, "look" to look)
        else json("mode" to "generate", "provider" to source, "prompt" to text, "look" to look, "aspect" to "1:1", "enhance" to false)
        val image = Api.post<Answer>("/v1/ai/image", body, timeout = 180).image
        val ready = runCatching { Base64.decode(image.data, Base64.DEFAULT) }.getOrNull()?.takeIf { it.isNotEmpty() }?.let { PictureWork.prepare(it, cutout = image.whiteBackground == true, side = 1024) }
            ?: throw ApiException(0, "ทำภาพไม่สำเร็จ ลองใหม่อีกครั้ง")
        val file = File(Core.context.cacheDir, "picture-${System.nanoTime()}.${ready.ext}")
        withContext(Dispatchers.IO) { file.writeBytes(ready.data) }
        try {
            return Editor.take(Picked.of(file), name = text.take(40)).copy(credit = image.credit?.let { it.copy(look = look, query = it.query ?: text) })
        } finally {
            file.delete()
        }
    }
}
