package com.edity.app.nav

import kotlinx.serialization.Serializable

/**
 * Every screen of the app, with what it needs to open. The stack of open screens is saved as JSON, so a route holds
 * ids and short texts only, never a loaded object.
 *
 * Each owner has a file of routes (StartRoute … AccountRoute) and, in their own package, a `…Screens.kt` that says
 * which composable draws which route. Add a screen in those two places.
 */
@Serializable
sealed interface Route

/** A screen that cannot show anything to a guest. The shell asks for the sign-in before it opens */
interface NeedsAccount

/** every component of the design folder in its states. Debug builds only: a long press on the logo */
@Serializable
data object GalleryRoute : Route
