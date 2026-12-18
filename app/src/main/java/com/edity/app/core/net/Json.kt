package com.edity.app.core.net

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.encodeToJsonElement

/** The one reader and writer. Unknown keys are skipped, a null where a value is expected takes the default: the server may grow without breaking old apps */
@OptIn(ExperimentalSerializationApi::class)
val AppJson = Json {
    ignoreUnknownKeys = true
    coerceInputValues = true
    explicitNulls = false
    isLenient = true
}

/**
 * A request body: `json("title" to title, "price" to 99, "tags" to listOf("a"))`.
 * A null value is left out; write [JsonNull] to send null. For a @Serializable object use [asJson].
 */
fun json(vararg fields: Pair<String, Any?>): JsonObject = JsonObject(fields.filter { it.second != null }.associate { (k, v) -> k to element(v) })

inline fun <reified T> T.asJson(): JsonElement = AppJson.encodeToJsonElement(this)

private fun element(v: Any?): JsonElement = when (v) {
    null -> JsonNull
    is JsonElement -> v
    is String -> JsonPrimitive(v)
    is Number -> JsonPrimitive(v)
    is Boolean -> JsonPrimitive(v)
    is Iterable<*> -> JsonArray(v.map(::element))
    is Map<*, *> -> JsonObject(v.entries.associate { (k, x) -> k.toString() to element(x) })
    else -> error("json() takes plain values; turn ${v::class.java.simpleName} into JSON with asJson()")
}

/** one page of a list: [total] is how many rows there are in all, [nextCursor] leads to the next page and is null on the last one */
@Serializable
data class Paged<T>(val items: List<T> = emptyList(), val total: Double = 0.0, val nextCursor: String? = null)
