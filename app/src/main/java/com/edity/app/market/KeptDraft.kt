package com.edity.app.market

import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import com.edity.app.core.net.AppJson
import com.edity.app.core.state.retain
import com.edity.app.core.upload.text
import kotlinx.coroutines.CoroutineScope
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString

/** what [keptDraft] hands to the system's saved state */
@PublishedApi internal class DraftBox<M>(val text: String?) { var model: M? = null }

/**
 * The model of a form: it lives as long as its screen, so an answer of the AI finds it even when another page is in
 * front, and what was typed ([words]) also survives the system closing the app.
 */
@Composable
internal inline fun <reified T : Any, M : Any> keptDraft(name: String, noinline first: () -> T, crossinline make: (CoroutineScope, T) -> M, crossinline words: (M) -> T): M {
    val box = rememberSaveable(saver = Saver<DraftBox<M>, String>({ b -> b.model?.let { AppJson.encodeToString(words(it)) } ?: b.text }, { DraftBox(it) })) { DraftBox(null) }
    val model = retain(name) { scope -> make(scope, box.text?.let { runCatching { AppJson.decodeFromString<T>(it) }.getOrNull() } ?: first()) }
    box.model = model
    return model
}
