package com.edity.app.editor

import com.edity.app.core.Core
import com.edity.app.core.generated.FilterSettings
import com.edity.app.core.generated.LoopMotion
import com.edity.app.core.generated.TextStyle
import com.edity.app.core.net.AppJson
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject

/** Presets and choices of the editor, from the file the website's own tables are written to */
internal object EditorCatalog {
    class Look(val id: String, val label: String, val desc: String, val filter: FilterSettings)
    class TextLook(val id: String, val label: String, val role: String, val desc: String, val style: TextStyle)
    class Group(val label: String, val items: List<String>)
    /** what an app's own buttons cover, in shares of the frame */
    class SafeArea(val top: Double, val bottom: Double, val left: Double, val right: Double, val rightFrom: Double, val corner: Pair<Double, Double>?)
    @Serializable private class Row(val id: String = "", val label: String = "", val role: String = "", val desc: String = "", val items: List<String> = emptyList(), val style: TextStyle? = null, val values: FilterSettings? = null)

    private val file: JsonObject by lazy { AppJson.parseToJsonElement(Core.context.assets.open("editor-catalog.json").use { it.reader().readText() }).jsonObject }
    private fun rows(key: String): List<Row> = AppJson.decodeFromJsonElement(file[key] ?: JsonArray(emptyList()))
    private fun JsonElement?.text(key: String) = ((this as? JsonObject)?.get(key) as? JsonPrimitive)?.contentOrNull
    private fun JsonElement?.number(key: String) = ((this as? JsonObject)?.get(key) as? JsonPrimitive)?.doubleOrNull

    val looks by lazy { rows("FILTER_PRESETS").mapNotNull { r -> r.values?.let { Look(r.id, r.label, r.desc, it.copy(preset = r.id)) } } }
    val texts by lazy { rows("TEXT_PRESETS").mapNotNull { r -> r.style?.let { TextLook(r.id, r.label, r.role, r.desc, it) } } }
    val animations by lazy { rows("ANIMATION_GROUPS").map { Group(it.label, it.items) } }
    val stickers by lazy { file["STICKER_SET"]?.jsonArray.orEmpty().mapNotNull { (it as? JsonPrimitive)?.contentOrNull } }
    private val old by lazy { file["LEGACY_PRESETS"] as? JsonObject }

    fun look(id: String) = looks.find { it.id == id }

    fun text(id: String): TextLook {
        val now = old.text(id) ?: id
        return texts.find { it.id == now } ?: texts.first { it.id == "title-tiktok" }
    }

    fun motion(type: String): LoopMotion? {
        if (type == "none") return null
        val row = file["MOTION_DEFAULTS"]?.jsonArray?.find { it.text("id") == type }
        return LoopMotion(type, row.number("amount") ?: 0.35, row.number("speed") ?: 1.0)
    }

    fun safeArea(platform: String, surface: String): SafeArea {
        val row = (file["SAFE_AREAS"]?.jsonArray?.find { it.text("id") == platform } as? JsonObject)?.get(surface)
        fun n(k: String) = row.number(k) ?: 0.0
        val corner = (row as? JsonObject)?.get("corner")
        return SafeArea(n("top"), n("bottom"), n("left"), n("right"), n("rightFrom"), corner.number("x1")?.let { x -> corner.number("y1")?.let { y -> x to y } })
    }
}
