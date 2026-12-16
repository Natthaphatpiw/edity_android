package com.edity.app.editor

import com.edity.app.core.Core
import com.edity.app.core.Hosts
import com.edity.app.core.generated.MediaAsset
import com.edity.app.core.generated.Sound
import com.edity.app.core.net.AppJson
import kotlinx.serialization.Serializable

/** a sound of the shelf: one of the 24 that come with the app, or one from GET /v1/sounds */
@Serializable
data class ShelfSound(
    val id: String,
    val kind: String = "sfx",
    val label: String = "",
    val duration: Double = 0.0,
    /** what it sounds like and where it fits */
    val use: String = "",
    val tags: List<String> = emptyList(),
    val category: String = "",
    val bpm: Double? = null,
    /** the level a clip of it starts with */
    val volume: Double? = null,
    /** only online ones have an address */
    val url: String? = null,
) {
    val isMusic get() = kind == "music"

    val asset get() = MediaAsset(id = "lib_$id", kind = "audio", name = label, url = url ?: "/library/${if (isMusic) "music" else "sfx"}/$id.wav", duration = duration, hasAudio = true, source = "library", libraryId = id)

    companion object {
        @Serializable private class Shelf(val sounds: List<ShelfSound> = emptyList(), val aliases: Map<String, String> = emptyMap())
        private val shelf by lazy { Core.context.assets.open("sound-library.json").use { AppJson.decodeFromString<Shelf>(it.readBytes().decodeToString()) } }

        val music get() = shelf.sounds.filter { it.isMusic }
        val effects get() = shelf.sounds.filter { !it.isMusic }

        /** also under an older id */
        fun find(id: String): ShelfSound? = shelf.sounds.find { it.id == id } ?: shelf.aliases[id]?.let { a -> shelf.sounds.find { it.id == a } }

        fun of(s: Sound) = ShelfSound(s.id, s.kind, s.label.ifBlank { s.title }, s.duration, tags = s.tags, category = s.category, url = Hosts.absolute(s.url))
    }
}
