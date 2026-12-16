package com.edity.app

import android.app.Application
import com.edity.app.core.Core

class EdityApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Core.start(this)
    }
}
