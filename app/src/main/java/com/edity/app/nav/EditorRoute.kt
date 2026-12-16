package com.edity.app.nav

import kotlinx.serialization.Serializable

/** Group C */
@Serializable
sealed interface EditorRoute : Route {
    /** the projects on this phone */
    @Serializable data object Projects : EditorRoute
    /** null opens a new, empty project */
    @Serializable data class Editor(val projectId: String? = null) : EditorRoute
    @Serializable data class Export(val projectId: String) : EditorRoute
}
