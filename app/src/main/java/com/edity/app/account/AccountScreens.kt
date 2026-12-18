package com.edity.app.account

import androidx.compose.runtime.Composable
import com.edity.app.account.legal.PrivacyScreen
import com.edity.app.account.legal.TermsScreen
import com.edity.app.nav.AccountRoute
import com.edity.app.safety.BlockedScreen

/** group F: which screen draws which route */
@Composable
fun AccountScreens(route: AccountRoute) = when (route) {
    AccountRoute.Me -> MeScreen()
    AccountRoute.Credits -> CreditsScreen()
    AccountRoute.Memory -> MemoryScreen()
    AccountRoute.MyTemplates -> MyTemplatesScreen()
    AccountRoute.Settings -> SettingsScreen()
    AccountRoute.ChangeName -> ChangeNameScreen()
    AccountRoute.ChangeEmail -> ChangeEmailScreen()
    AccountRoute.ChangePassword -> ChangePasswordScreen()
    AccountRoute.Devices -> DevicesScreen()
    AccountRoute.LinkedAccounts -> LinkedAccountsScreen()
    AccountRoute.Blocked -> BlockedScreen()
    AccountRoute.DeleteAccount -> DeleteAccountScreen()
    AccountRoute.Terms -> TermsScreen()
    AccountRoute.Privacy -> PrivacyScreen()
    AccountRoute.Support -> SupportScreen()
}
