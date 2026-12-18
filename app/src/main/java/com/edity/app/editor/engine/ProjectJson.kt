package com.edity.app.editor.engine

import com.edity.app.core.generated.Project
import com.edity.app.core.net.AppJson
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.StructureKind
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import java.security.MessageDigest

/**
 * Reads and writes the project file. Fields this version does not know (a newer website wrote them) are kept aside by
 * [read] and put back by [write], so opening a project here never loses anything.
 */
@OptIn(ExperimentalSerializationApi::class)
object ProjectJson {
    /** what a file holds beside [project]: the file itself */
    class Read(val project: Project, val source: JsonObject)

    fun read(text: String): Read = read(AppJson.parseToJsonElement(text) as JsonObject)
    fun read(source: JsonObject) = Read(AppJson.decodeFromJsonElement(Project.serializer(), source), source)

    /** what is at its default is written too: the other editors read the same file, and a clip at second 0 would lose its place there */
    private val Whole = Json(AppJson) { encodeDefaults = true }

    /** [source] null for a project made here */
    fun write(p: Project, source: JsonObject? = null): String = text(whole(p, source))
    fun text(p: JsonObject): String = AppJson.encodeToString(JsonElement.serializer(), p)
    fun whole(p: Project, source: JsonObject? = null): JsonObject {
        val now = Whole.encodeToJsonElement(Project.serializer(), p) as JsonObject
        return explicit(if (source == null) now else merge(now, source, known))
    }

    /** The work alone, as the account keeps it: without addresses of the person's own files, small pictures and the AI's copies, which belong to one device */
    fun work(p: JsonObject): JsonObject = p["assets"].let { all ->
        if (all !is JsonArray) p else JsonObject(p + ("assets" to JsonArray(all.map { a ->
            if (a !is JsonObject) a else (a - "thumbnail" - "gemini").let { JsonObject(if (text(it, "source") == "upload") it + ("url" to JsonPrimitive("")) else it) }
        })))
    }

    /** A short name for the [work] of a project: two have the same one when the work in them is the same, whoever wrote them down */
    fun mark(p: Project): String {
        val text = StringBuilder().also { spell(work(whole(p)), it) }.toString()
        return MessageDigest.getInstance("SHA-256").digest(text.toByteArray()).joinToString("") { "%02x".format(it) }
    }

    /** every object in the order of its names, without the fields that say nothing */
    private fun spell(e: JsonElement, to: StringBuilder) {
        when (e) {
            is JsonObject -> {
                to.append('{')
                for ((k, v) in e.toSortedMap()) if (v !is JsonNull) { to.append(k).append(':'); spell(v, to); to.append(',') }
                to.append('}')
            }
            is JsonArray -> { to.append('['); e.forEach { spell(it, to); to.append(',') }; to.append(']') }
            is JsonPrimitive -> to.append(e.toString())
        }
    }

    private fun text(o: Map<String, JsonElement>, key: String) = (o[key] as? JsonPrimitive)?.contentOrNull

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
