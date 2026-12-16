package com.edity.app.make.cut

import com.edity.app.core.Core
import com.edity.app.core.net.ApiException
import com.edity.app.core.net.AppJson
import kotlin.math.round
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.encodeToJsonElement

/** A body that leaves out what is at its default would lose a clip at second 0. The server's steps want every field */
internal val Wire = Json(AppJson) { encodeDefaults = true }

internal inline fun <reified T> T.wire(): JsonElement = Wire.encodeToJsonElement(this)

/** null when it is not there or has another shape */
internal inline fun <reified T> JsonElement?.read(): T? = this?.takeIf { it !is JsonNull }?.let { runCatching { AppJson.decodeFromJsonElement<T>(it) }.getOrNull() }

internal fun JsonElement?.at(key: String): JsonElement? = (this as? JsonObject)?.get(key)?.takeIf { it !is JsonNull }

internal val JsonElement?.words: String? get() = (this as? JsonPrimitive)?.contentOrNull
internal val JsonElement?.number: Double? get() = (this as? JsonPrimitive)?.doubleOrNull
internal val JsonElement?.flag: Boolean? get() = (this as? JsonPrimitive)?.booleanOrNull
internal val JsonElement?.list: List<JsonElement> get() = (this as? JsonArray).orEmpty()

/** numbers with two decimals: the stages read long lists, and more digits only cost */
internal val JsonElement.short: JsonElement
    get() = when (this) {
        is JsonObject -> JsonObject(mapValues { it.value.short })
        is JsonArray -> JsonArray(map { it.short })
        is JsonPrimitive -> if (isString) this else doubleOrNull?.let { JsonPrimitive(Math.round(it * 100) / 100.0) } ?: this
    }

/** a call whose answer nobody waits for */
internal fun quietly(call: suspend () -> Unit) {
    Core.scope.launch { try { call() } catch (_: ApiException) { } }
}
