package com.edity.app

import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.ui.platform.ComposeView
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.ViewModel
import com.edity.app.core.session.Session
import com.edity.app.core.session.GoogleSignIn
import com.edity.app.core.store.Store
import com.edity.app.nav.Nav
import com.edity.app.nav.StartRoute

/** the only activity: every screen is a [com.edity.app.nav.Route] */
class MainActivity : ComponentActivity() {
    /** keeps [Nav], and what the open screens hold on to, through rotation */
    class Holder : ViewModel() {
        var nav: Nav? = null
        override fun onCleared() { nav?.close() }
    }

    private val holder: Holder by viewModels()

    override fun onCreate(saved: Bundle?) {
        installSplashScreen()
        // the interface is always light, so the marks in the bars are always dark
        enableEdgeToEdge(SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT), SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT))
        if (Build.VERSION.SDK_INT >= 29) window.isNavigationBarContrastEnforced = false
        super.onCreate(saved)

        val isNew = holder.nav == null
        val nav = holder.nav ?: Nav(saved?.getString(NAV)).also { holder.nav = it }
        if (isNew && saved == null) {
            if (!Store.welcomed && !Session.signedIn && intent?.data == null) nav.open(StartRoute.Welcome)
            open(intent, nav)
        }
        setContentView(ComposeView(this).apply { setContent { App(nav, onBackPressedDispatcher) } })
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        holder.nav?.let { open(intent, it) }
    }

    override fun onResume() {
        super.onResume()
        GoogleSignIn.returnedToApp()
    }

    override fun onSaveInstanceState(out: Bundle) {
        super.onSaveInstanceState(out)
        holder.nav?.let { out.putString(NAV, it.save()) }
    }

    private fun open(intent: Intent?, nav: Nav) {
        if (intent != null && !com.edity.app.core.push.RemoteAlerts.canOpen(intent)) return
        if (intent?.action == Intent.ACTION_VIEW) intent.data?.let { if (!GoogleSignIn.callback(it)) nav.openLink(it) }
    }

    private companion object { const val NAV = "nav" }
}
