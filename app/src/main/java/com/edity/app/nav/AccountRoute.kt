package com.edity.app.nav

import kotlinx.serialization.Serializable

/** Group F */
@Serializable
sealed interface AccountRoute : Route {
    /** tab ฉัน. Guests see it too, with a way to sign in */
    @Serializable data object Me : AccountRoute
    @Serializable data object Credits : AccountRoute, NeedsAccount
    /** what the AI remembers */
    @Serializable data object Memory : AccountRoute, NeedsAccount
    @Serializable data object MyTemplates : AccountRoute, NeedsAccount
    @Serializable data object Settings : AccountRoute
    @Serializable data object ChangeName : AccountRoute, NeedsAccount
    @Serializable data object ChangeEmail : AccountRoute, NeedsAccount
    @Serializable data object ChangePassword : AccountRoute, NeedsAccount
    @Serializable data object Devices : AccountRoute, NeedsAccount
    @Serializable data object LinkedAccounts : AccountRoute, NeedsAccount
    /** who this person blocked */
    @Serializable data object Blocked : AccountRoute, NeedsAccount
    @Serializable data object DeleteAccount : AccountRoute, NeedsAccount
    @Serializable data object Terms : AccountRoute
    @Serializable data object Privacy : AccountRoute
    @Serializable data object Support : AccountRoute
}
