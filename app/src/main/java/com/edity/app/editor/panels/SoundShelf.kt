package com.edity.app.editor.panels

import android.media.AudioAttributes
import android.media.MediaPlayer
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.edity.app.core.Core
import com.edity.app.core.generated.Sound
import com.edity.app.core.net.Api
import com.edity.app.core.state.Ask
import com.edity.app.core.state.Rows
import com.edity.app.editor.ShelfSound
import kotlinx.serialization.Serializable
import java.io.IOException
import java.util.Locale

@Serializable
private class SoundPage(val items: List<Sound> = emptyList(), val total: Double = 0.0, val nextCursor: String? = null, val categories: List<String> = emptyList())

/** The online half of the shelf: what fits the words and the group that was picked. With it come the groups that hold anything at all */
internal suspend fun soundsPage(ask: Ask, kind: String, category: String, words: String): Rows<Sound, List<String>> =
    Api.get<SoundPage>("/v1/sounds", "kind" to kind, "category" to category.ifEmpty { null }, "q" to words.ifEmpty { null }, *ask.query).let { Rows(it.items, it.total.toInt(), it.nextCursor, it.categories) }

/** a line of the list: the sound, its group, what is written under its name and, for the app's own, what a search finds it by */
internal class SoundLine(val sound: ShelfSound, val category: String, val note: String, private val hay: String = "") {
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

        /** the sounds that came with the app */
        fun inApp(kind: String): List<SoundLine> = (if (kind == "music") ShelfSound.music else ShelfSound.effects).map { s ->
            SoundLine(s, own[s.category] ?: own[s.id] ?: "", s.use.replace(" · ", ", "), "${s.label} ${s.use} ${s.tags.joinToString(" ")}".lowercase(Locale.ROOT))
        }

        /** a sound of the server, which looked through the words itself */
        fun of(s: Sound): SoundLine {
            val group = groups[s.kind]?.firstOrNull { it.first == s.category }?.second
            return SoundLine(ShelfSound.of(s), s.category, listOfNotNull(group, s.author, s.sourceName, s.licence).filter { it.isNotBlank() }.joinToString(", "))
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
