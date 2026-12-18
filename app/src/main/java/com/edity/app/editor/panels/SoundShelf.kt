package com.edity.app.editor.panels

import android.media.AudioAttributes
import android.media.MediaPlayer
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.edity.app.core.Core
import com.edity.app.core.generated.Sound
import com.edity.app.core.net.Api
import com.edity.app.core.net.ApiException
import com.edity.app.editor.ShelfSound
import kotlinx.serialization.Serializable
import java.io.IOException
import java.util.Locale

/** The online half of the shelf, asked for once while the app is open */
internal object SoundShelf {
    /** the server answers `{ items, total }`, like every other list */
    @Serializable private class Answer(val items: List<Sound> = emptyList())
    private val sounds = mutableStateMapOf<String, List<Sound>>()
    private val failed = mutableStateMapOf<String, Boolean>()

    fun of(kind: String): List<Sound>? = sounds[kind]
    fun hasFailed(kind: String) = failed[kind] == true

    suspend fun load(kind: String) {
        if (kind in sounds) return
        failed -= kind
        try { sounds[kind] = Api.get<Answer>("/v1/sounds", "kind" to kind).items } catch (_: ApiException) { failed[kind] = true }
    }
}

/** a line of the list: the sound, its group, what is written under its name and what a search finds it by */
internal class SoundLine(val sound: ShelfSound, val category: String, val note: String, private val hay: String) {
    fun fits(words: String) = words.isEmpty() || words in hay

    companion object {
        val groups = mapOf(
            "music" to listOf("upbeat" to "สดใส", "chill" to "ชิล", "luxury" to "หรู นุ่ม", "cute" to "น่ารัก", "hype" to "มันส์", "acoustic" to "อะคูสติก", "cinematic" to "ซีเนมาติก", "funny" to "ตลก"),
            "sfx" to listOf("pop" to "ป๊อป", "whoosh" to "วูบ", "ding" to "ติ๊ง", "click" to "คลิก", "impact" to "กระแทก", "cash" to "เหรียญ", "camera" to "กล้อง", "notify" to "แจ้งเตือน", "comedy" to "ตลก", "ambient-hit" to "เปิดตัว"),
        )
        /** the app's own sounds were sorted before the online ones came */
        private val own = mapOf(
            "upbeat-pop" to "upbeat", "hype-trap" to "hype", "chill-lofi" to "chill", "luxury-ambient" to "luxury", "text_pop" to "pop", "highlight" to "ding",
            "product_reveal" to "ambient-hit", "beauty" to "ding", "transition" to "whoosh", "impact" to "impact", "comedy" to "comedy", "ui" to "click",
        )

        fun all(kind: String): List<SoundLine> {
            val names = groups.getValue(kind).toMap()
            val order = groups.getValue(kind).map { it.first }
            val mine = (if (kind == "music") ShelfSound.music else ShelfSound.effects).map { s ->
                SoundLine(s, own[s.category] ?: own[s.id] ?: "", s.use.replace(" · ", ", "), "${s.label} ${s.use} ${s.tags.joinToString(" ")}".lowercase(Locale.ROOT))
            }
            val online = SoundShelf.of(kind).orEmpty().map { s ->
                val note = listOfNotNull(names[s.category], s.author, s.sourceName, s.licence).filter { it.isNotBlank() }.joinToString(", ")
                SoundLine(ShelfSound.of(s), s.category, note, "${s.label} ${s.title} ${s.tags.joinToString(" ")} ${names[s.category].orEmpty()} ${s.author}".lowercase(Locale.ROOT))
            }
            return mine + online.sortedBy { l -> order.indexOf(l.category).let { if (it < 0) 99 else it } }
        }
    }
}

/** Plays one sound of the shelf at a time */
@Stable
internal class SoundTaste {
    var playing by mutableStateOf<String?>(null)
        private set
    private var player: MediaPlayer? = null

    fun toggle(s: ShelfSound) {
        if (playing == s.id) return stop()
        stop()
        val p = MediaPlayer()
        player = p
        playing = s.id
        try {
            p.setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
            if (s.url == null) Core.context.assets.openFd("library/${if (s.isMusic) "music" else "sfx"}/${s.id}.wav").use { p.setDataSource(it.fileDescriptor, it.startOffset, it.length) } else p.setDataSource(s.url)
            p.setOnPreparedListener { if (player === p) p.start() }
            p.setOnCompletionListener { if (player === p) stop() }
            p.setOnErrorListener { _, _, _ -> if (player === p) stop(); true }
            p.prepareAsync()
        } catch (_: IOException) {
            stop()
        }
    }

    fun stop() {
        player?.release()
        player = null
        playing = null
    }
}
