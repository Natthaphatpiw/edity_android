package com.edity.app.editor.export

import android.graphics.Bitmap
import android.util.LruCache
import androidx.compose.ui.graphics.toArgb
import com.edity.app.core.generated.Clip
import com.edity.app.core.generated.Project
import com.edity.app.design.Palette
import com.edity.app.editor.EditorCatalog
import com.edity.app.editor.draw.VideoFonts
import com.edity.app.editor.engine.PlainPlace
import com.edity.app.editor.engine.TextLines
import com.edity.app.editor.engine.TimelineOps
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.yield
import kotlin.coroutines.coroutineContext
import kotlin.math.min

/** Samples of looks, drawn by the video's own renderer: what is shown is what comes out */
internal object LookSamples {
    private const val W = 444
    private const val H = 180
    private val Ground = String.format("#%06x", Palette.N700.toArgb() and 0xffffff)
    private val texts = LruCache<String, Bitmap>(60)

    /** the words of a look filling a strip on dark grey */
    suspend fun text(look: EditorCatalog.TextLook, lit: Boolean): Bitmap? {
        val key = "${look.id} $lit"
        texts[key]?.let { return it }
        return VideoExport.drawing { table ->
            coroutineContext.ensureActive()
            val words = if (lit) "${look.label} เน้นคำ" else look.label
            val marks = if (lit) listOf("เน้นคำ") else emptyList()
            val style = look.style.copy(maxWidth = 3.0)
            // the strip is as high as 1080 px of a frame would be
            val wide = 1080.0 * W / H
            val box = TextLines(words, style, marks, wide, VideoFonts)
            val scale = min(wide * 0.88 / box.boxWidth.coerceAtLeast(1.0), 1080 * 0.72 / box.boxHeight.coerceAtLeast(1.0))
            val p = TimelineOps.create()
            table.shot(p.copy(background = Ground, clips = listOf(Clip(type = "text", id = "look", trackId = p.tracks.first().id, start = 0.0, duration = 1.0, text = words, style = style, highlights = marks, transform = PlainPlace.copy(scale = scale)))), 0.5, W, H)
        }?.also { texts.put(key, it) }
    }

    /** one frame of [clip] in every look */
    suspend fun filters(clip: Clip, project: Project, time: Double, onReady: (String, Bitmap) -> Unit) {
        val plain = clip.copy(transition = null, animationIn = null, animationOut = null, motion = null, keys = null, zoom = null, frame = null, fit = "cover", transform = PlainPlace)
        val at = time.coerceIn(clip.start, (clip.start + clip.duration - 0.04).coerceAtLeast(clip.start))
        VideoExport.drawing { table ->
            EditorCatalog.looks.forEach { l ->
                yield()
                onReady(l.id, table.shot(project.copy(clips = listOf(plain.copy(filter = l.filter))), at, 280, 244))
            }
        }
    }
}
