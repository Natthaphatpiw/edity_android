package com.edity.app.editor.engine

import com.edity.app.core.generated.Project
import com.edity.app.core.net.AppJson
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.StructureKind
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive

/**
 * Reads and writes the project file. Fields this version does not know (a newer website wrote them) are kept aside by
 * [read] and put back by [write], so opening a project here never loses anything.
 */
@OptIn(ExperimentalSerializationApi::class)
object ProjectJson {
    /** what a file holds beside [project]: the file itself */
    class Read(val project: Project, val source: JsonObject)

    fun read(text: String): Read {
        val source = AppJson.parseToJsonElement(text) as JsonObject
        return Read(AppJson.decodeFromJsonElement(Project.serializer(), source), source)
    }

    /** [source] null for a project made here */
    fun write(p: Project, source: JsonObject? = null): String {
        val now = AppJson.encodeToJsonElement(Project.serializer(), p) as JsonObject
        val plain = if (source == null) now else merge(now, source, known)
        return AppJson.encodeToString(JsonElement.serializer(), explicit(plain))
    }

    /** the names a [Project] has, so that a field taken away here is not put back */
    private val known = Project.serializer().descriptor

    private fun merge(now: JsonObject, old: JsonObject, type: SerialDescriptor): JsonObject {
        val mine = (0 until type.elementsCount).associate { type.getElementName(it) to type.getElementDescriptor(it) }
        val out = LinkedHashMap<String, JsonElement>(now)
        for ((k, v) in old) {
            val d = mine[k]
            if (d == null) out[k] = v
            else if (d.kind == StructureKind.LIST && now[k] is JsonArray && v is JsonArray) {
                val item = d.getElementDescriptor(0)
                if (item.kind != StructureKind.CLASS) continue
                val before = v.filterIsInstance<JsonObject>().mapNotNull { o -> id(o)?.let { it to o } }.toMap()
                out[k] = JsonArray((now[k] as JsonArray).map { e -> (e as? JsonObject)?.let { o -> before[id(o)]?.let { merge(o, it, item) } } ?: e })
            } else if (d.kind == StructureKind.CLASS && now[k] is JsonObject && v is JsonObject) out[k] = merge(now[k] as JsonObject, v, d)
        }
        return JsonObject(out)
    }

    private fun id(o: JsonObject) = o["id"]?.let { runCatching { it.jsonPrimitive.contentOrNull }.getOrNull() }

    /** the website reads `background: null` of a text style as "no plate"; a missing one is the same there, so only the style needs it spelled out */
    private fun explicit(p: JsonObject): JsonObject {
        val clips = p["clips"] as? JsonArray ?: return p
        return JsonObject(p + ("clips" to JsonArray(clips.map { c ->
            val style = (c as? JsonObject)?.get("style") as? JsonObject
            if (style == null || "background" in style) c else JsonObject(c + ("style" to JsonObject(style + ("background" to JsonNull))))
        })))
    }
}
