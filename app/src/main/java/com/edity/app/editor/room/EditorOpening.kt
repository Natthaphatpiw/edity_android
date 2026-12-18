package com.edity.app.editor.room

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.edity.app.core.net.Api
import com.edity.app.core.net.ApiException
import com.edity.app.core.net.json
import com.edity.app.core.session.Session
import com.edity.app.editor.Editor
import com.edity.app.editor.EditorWords
import com.edity.app.editor.engine.TimelineOps
import com.edity.app.editor.media.ProjectShelf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Finds the project on the phone and makes the room's model of it. [fresh] when nobody named one: then there is nothing to find the first time */
@Stable
internal class EditorOpening(private val scope: CoroutineScope, private val id: String, private val fresh: Boolean) {
    var model by mutableStateOf<EditorModel?>(null)
        private set
    /** a Thai sentence */
    var trouble by mutableStateOf<String?>(null)
        private set
    var part by mutableFloatStateOf(0f)
        private set
    val words: String? = EditorWords.take()

    init {
        open()
        if (Session.signedIn) scope.launch { runCatching { Api.post<Unit>("/v1/events", json("kind" to "editor_open")) } }
    }

    fun open() {
        trouble = null
        scope.launch {
            val shelf = ProjectShelf.current
            // one that was cut on another device comes here first
            if (!fresh && shelf.line(id) == null) try {
                shelf.sync.bring(id)
            } catch (e: ApiException) {
                trouble = if (e.code == "deleted") "โปรเจกต์นี้ถูกลบไปแล้ว" else e.message
                return@launch
            }
            val kept = shelf.read(id)
            if (kept == null && !fresh) { trouble = "ไม่พบโปรเจกต์นี้ในเครื่อง อาจถูกลบไปแล้ว"; return@launch }
            val p = kept ?: TimelineOps.create().copy(id = id)
            // what came from the shelves may have been cleared by the phone: the room opens when the clips are there
            val away = p.assets.filter { it.source != "upload" && it.source != "placeholder" && it.url.isNotEmpty() && Editor.file(it.id) == null }
            away.forEachIndexed { i, a -> runCatching { Editor.fetch(a) { part = (i + it) / away.size } } }
            if (shelf !== ProjectShelf.current) return@launch
            model = EditorModel(scope, p, stored = kept != null)
            shelf.sync.go()
        }
    }
}
