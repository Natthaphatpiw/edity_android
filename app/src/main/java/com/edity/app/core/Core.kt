package com.edity.app.core

import android.annotation.SuppressLint
import android.app.Application
import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import com.edity.app.core.session.Session
import com.edity.app.core.store.Store
import com.edity.app.editor.media.ProjectShelf

/** What the app-wide services (Store, Session, Api, Images, Uploads) stand on. Started once, in EdityApp */
@SuppressLint("StaticFieldLeak") // the application itself, which lives as long as the process
object Core {
    lateinit var context: Context
        private set

    /** for work that outlives a screen: signing out, an upload that goes on */
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    fun start(app: Application) {
        context = app
        Store.start(app)
        AppConfig.start()
        Session.start()
        Online.start(app)
        Online.onChange = { ProjectShelf.current.sync.lineChanged(Online.now) }
    }
}
