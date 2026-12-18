package com.edity.app

import androidx.activity.OnBackPressedDispatcher
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.edity.app.account.AccountScreens
import com.edity.app.core.AppConfig
import com.edity.app.core.Online
import com.edity.app.core.Waiting
import com.edity.app.core.net.ApiException
import com.edity.app.core.session.Invite
import com.edity.app.core.session.Session
import com.edity.app.design.EdityTheme
import com.edity.app.design.LocalBackDispatcher
import com.edity.app.design.LocalPageFrame
import com.edity.app.design.LocalSignIn
import com.edity.app.design.OverlayHost
import com.edity.app.design.PageFrame
import com.edity.app.design.WIDE
import com.edity.app.design.windowWidthDp
import com.edity.app.editor.EditorScreens
import com.edity.app.editor.media.ProjectShelf
import com.edity.app.employer.EmployerScreens
import com.edity.app.hub.HubScreens
import com.edity.app.make.MakeScreens
import com.edity.app.make.cut.Cut
import com.edity.app.market.MarketScreens
import com.edity.app.nav.AccountRoute
import com.edity.app.nav.EditorRoute
import com.edity.app.nav.EmployerRoute
import com.edity.app.nav.Entry
import com.edity.app.nav.GalleryRoute
import com.edity.app.nav.Gate
import com.edity.app.nav.HubRoute
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MakeRoute
import com.edity.app.nav.MarketRoute
import com.edity.app.nav.Nav
import com.edity.app.nav.NavHost
import com.edity.app.nav.RailSpace
import com.edity.app.nav.StartRoute
import com.edity.app.nav.TabBar
import com.edity.app.nav.TabBarSpace
import com.edity.app.nav.TabRail
import com.edity.app.safety.SafetySheets
import com.edity.app.start.OfflineNotice
import com.edity.app.start.StartScreens
import com.edity.app.start.UpdateScreen
import kotlinx.coroutines.awaitCancellation

/** everything on screen: the open page, the tab bar over it, and sheets, dialogs and toasts over both */
@Composable
fun App(nav: Nav, back: OnBackPressedDispatcher) = EdityTheme {
    CompositionLocalProvider(LocalNav provides nav, LocalBackDispatcher provides back, LocalSignIn provides { nav.withAccount {} }) {
        KeepFresh(nav)
        if (AppConfig.now.update == "required") return@CompositionLocalProvider UpdateScreen()
        val wide = windowWidthDp >= WIDE
        remember(wide) { nav.wide = wide }
        OverlayHost {
            Box(Modifier.fillMaxSize()) {
                TabRail(nav, Modifier.align(Alignment.CenterStart).zIndex(1f))
                NavHost(nav) { Screen(it, nav) }
                if (nav.top.route !is StartRoute) OfflineNotice(Modifier.align(Alignment.BottomCenter))
                if (!wide) TabBar(nav, Modifier.align(Alignment.BottomCenter))
            }
            SafetySheets(nav)
            Gate(nav)
        }
    }
}

@Composable
private fun Screen(entry: Entry, nav: Nav) {
    val wide = nav.wide
    val beside = entry == nav.room
    val frame = remember(entry.id, wide, beside) {
        when {
            beside -> PageFrame()
            entry.depth > 0 -> PageFrame(onBack = { nav.back() })
            wide -> PageFrame(beside = RailSpace)
            else -> PageFrame(below = TabBarSpace)
        }
    }
    CompositionLocalProvider(LocalPageFrame provides frame) {
        when (val route = entry.route) {
            is StartRoute -> StartScreens(route)
            is MakeRoute -> MakeScreens(route)
            is EditorRoute -> EditorScreens(route)
            is MarketRoute -> MarketScreens(route)
            is HubRoute -> HubScreens(route)
            is EmployerRoute -> EmployerScreens(route)
            is AccountRoute -> AccountScreens(route)
            GalleryRoute -> Gallery()
        }
    }
}

/** settings, session and red counts, each time the app comes to the front */
@Composable
private fun KeepFresh(nav: Nav) {
    val lifecycle = LocalLifecycleOwner.current
    // a clip that was being cut when the app was closed
    LaunchedEffect(Session.user?.id) { Cut.goOn() }
    LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            AppConfig.refresh()
            try {
                Session.extendDaily()
                Session.refresh()
                Invite.claim()
            } catch (_: ApiException) {
                // the copy from last time stays
            }
        }
    }
    LaunchedEffect(lifecycle, ProjectShelf.current) {
        val sync = ProjectShelf.current.sync
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            sync.go()
            try { awaitCancellation() } finally { sync.leaving() }
        }
    }
    LaunchedEffect(Online.now, Session.signedIn) {
        if (Online.now) com.edity.app.core.push.RemoteAlerts.retryRetirements()
    }
    LaunchedEffect(Session.signedIn, nav.top.id, Online.now) { Waiting.refresh() }
    LaunchedEffect(Session.ended) { if (Session.ended) nav.askAgain() }
}
