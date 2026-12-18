package com.edity.app.editor.cloud

import com.edity.app.core.generated.AspectRatio
import com.edity.app.core.generated.Project
import kotlinx.serialization.Serializable

/** why a project only lives on this phone: the plan holds no more of them, there is no room for its files, or its timeline is too large */
@Serializable
internal enum class Stay { Plan, Storage, Big }

/** What this phone remembers about one of its projects: the line of the list, and how it stands against the account (EDITOR_FORMAT 7.7) */
@Serializable
internal data class ProjectLine(
    val id: String = "", val name: String = "",
    /** ms; the last change, made here or taken from the account. No two changes of a project have the same */
    val changed: Long = 0,
    val seconds: Double = 0.0, val shape: AspectRatio = "9:16",
    /** when its picture was drawn; 0 = none */
    val cover: Long = 0,
    /** ids of the person's own files. Null in a list from before projects were synced */
    val files: List<String>? = null,
    /** the account's version this phone has; 0 = the account has none */
    val base: Long = 0,
    /** [changed] as it was last sent or received. Another one: there is something to send */
    val synced: Long? = null,
    /** the save under way, written down before it is sent: finding it in the account means that only its answer got lost */
    val saveId: String? = null,
    /** its files are kept in the account too */
    val keepFiles: Boolean = false,
    val stay: Stay? = null,
    /** the [cover] the account has */
    val shown: Long = 0,
) {
    val dirty get() = changed != synced
}

/** A project that was deleted here and the account has to hear about: [version] and [saveId] are the last ones this phone had of it. Its [files] wait for the answer, which says what the video library still needs */
@Serializable
internal data class Goodbye(val id: String, val version: Long = 0, val saveId: String? = null, val files: List<String> = emptyList())

/** An editor that has a project open, as the sync sees it. All of it on the main thread */
internal interface OpenRoom {
    val id: String
    /** น้อง Edity works on it and needs it as it is */
    val atWork: Boolean
    /** writes down what is on screen, also in the middle of a drag, and says what that was */
    suspend fun writeDown(): Project
    /** The account's version takes its place: the playhead stays, undo starts again. False when [instead] is not what is on screen any more */
    fun replace(by: Project, instead: Project): Boolean
    /** it goes on as a project of its own; nothing on screen moves */
    fun goOnAs(id: String, name: String)
    /** the file of an asset came */
    fun found(assetId: String)
    fun say(text: String)
}
