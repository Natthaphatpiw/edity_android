package com.edity.app.core.store

import android.content.Context
import android.content.SharedPreferences
import com.edity.app.core.net.AppJson
import kotlinx.serialization.KSerializer
import kotlinx.serialization.serializer
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty

/**
 * Small things this phone remembers: settings, the last answer of a call that should show at once next time.
 * One line per value. Never tokens (Session keeps those encrypted) and never big files.
 * A feature keeps its own values: `object StudioStore { var tier by Store.text("studio.tier", "pro") }`.
 */
object Store {
    private lateinit var prefs: SharedPreferences

    internal fun start(context: Context) {
        prefs = context.getSharedPreferences("edity", Context.MODE_PRIVATE)
    }

    /** the welcome screen was seen */
    var welcomed by flag("welcomed", false)
    /** day number on which the session was last extended */
    var sessionDay by number("session.day", 0)
    var webOrigin by text("config.web", "")
    var authOrigin by text("config.auth", "")

    fun flag(key: String, default: Boolean) = property({ prefs.getBoolean(key, default) }, { prefs.edit().putBoolean(key, it).apply() })
    fun number(key: String, default: Long) = property({ prefs.getLong(key, default) }, { prefs.edit().putLong(key, it).apply() })
    fun text(key: String, default: String) = property({ prefs.getString(key, default) ?: default }, { prefs.edit().putString(key, it).apply() })

    /** any @Serializable value. One that no longer fits the class reads as null */
    inline fun <reified T : Any> json(key: String): ReadWriteProperty<Any?, T?> = json(key, serializer<T>())

    fun <T : Any> json(key: String, of: KSerializer<T>) = property<T?>(
        { prefs.getString(key, null)?.let { runCatching { AppJson.decodeFromString(of, it) }.getOrNull() } },
        { v -> prefs.edit().apply { if (v == null) remove(key) else putString(key, AppJson.encodeToString(of, v)) }.apply() },
    )

    fun remove(prefix: String) = prefs.edit().apply { prefs.all.keys.filter { it.startsWith(prefix) }.forEach(::remove) }.apply()

    private fun <T> property(read: () -> T, write: (T) -> Unit) = object : ReadWriteProperty<Any?, T> {
        override fun getValue(thisRef: Any?, property: KProperty<*>) = read()
        override fun setValue(thisRef: Any?, property: KProperty<*>, value: T) = write(value)
    }
}
