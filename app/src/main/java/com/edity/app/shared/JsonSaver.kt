package com.edity.app.shared

import androidx.compose.runtime.saveable.Saver
import com.edity.app.core.net.AppJson
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString

/** lets `rememberSaveable(stateSaver = jsonSaver())` keep any serializable value: a form half filled in when the phone closes the app behind the photo picker */
inline fun <reified T> jsonSaver(): Saver<T, String> = Saver(save = { AppJson.encodeToString(it) }, restore = { AppJson.decodeFromString<T>(it) })
