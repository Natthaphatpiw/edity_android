package com.edity.app.nav

import com.edity.app.core.session.Auth
import kotlinx.serialization.Serializable

/** Group A. All of these go away together once somebody is signed in: [Nav.signedIn] */
@Serializable
sealed interface StartRoute : Route {
    /** first run only */
    @Serializable data object Welcome : StartRoute
    @Serializable data class SignIn(val email: String = "") : StartRoute
    @Serializable data class SignUp(val email: String = "") : StartRoute
    /** six digits from an email: to sign in with, or to prove the address of a new account */
    @Serializable data class Code(val email: String, val purpose: Auth.Purpose) : StartRoute
    /** forgotten password: address, then code and new password */
    @Serializable data class Forgot(val email: String = "") : StartRoute
}
