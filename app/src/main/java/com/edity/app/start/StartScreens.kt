package com.edity.app.start

import androidx.compose.runtime.Composable
import com.edity.app.nav.StartRoute

/** group A: which screen draws which route */
@Composable
fun StartScreens(route: StartRoute) = when (route) {
    StartRoute.Welcome -> WelcomeScreen()
    is StartRoute.SignIn -> SignInScreen(route)
    is StartRoute.SignUp -> SignUpScreen(route)
    is StartRoute.Code -> CodeScreen(route)
    is StartRoute.Forgot -> ForgotScreen(route)
}
