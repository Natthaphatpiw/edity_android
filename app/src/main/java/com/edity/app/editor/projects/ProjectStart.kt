package com.edity.app.editor.projects

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.edity.app.core.generated.MediaAsset
import com.edity.app.core.media.Picked
import com.edity.app.core.net.ApiException
import com.edity.app.editor.Editor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Makes a project of picked files: one after the other on the main row, as they were picked */
@Stable
internal class ProjectStart(private val scope: CoroutineScope) {
    var busy by mutableStateOf(false)
        private set
    /** what was wrong with the files that stayed out */
    var refused by mutableStateOf(emptyList<String>())
        private set

    fun make(files: List<Picked>, onMade: (id: String) -> Unit) {
        if (busy || files.isEmpty()) return
        busy = true
        refused = emptyList()
        scope.launch {
            try {
                val taken = ArrayList<MediaAsset>()
                val wrong = ArrayList<String>()
                for (f in files) try { taken += Editor.take(f) } catch (e: ApiException) { wrong += e.message }
                refused = wrong.distinct()
                if (taken.isEmpty()) return@launch
                val p = Editor.make(taken, nameOf(taken.first()))
                Editor.save(p, Editor.picture(p, longSide = 480))
                onMade(p.id)
            } finally {
                busy = false
            }
        }
    }

    /** the photo picker gives numbers instead of names: those say nothing in a list */
    private fun nameOf(a: MediaAsset) = a.name.substringBeforeLast('.').trim().takeUnless { it.isEmpty() || it.all { c -> c.isDigit() || c == '_' || c == '-' } }?.take(80).orEmpty()
}
