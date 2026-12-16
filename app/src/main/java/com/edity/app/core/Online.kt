package com.edity.app.core

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** whether the phone has a network. The shell shows the offline notice from it; a screen rarely needs it */
object Online {
    var now by mutableStateOf(true)
        private set

    internal fun start(context: Context) {
        val manager = context.getSystemService(ConnectivityManager::class.java) ?: return
        now = manager.activeNetwork != null
        manager.registerDefaultNetworkCallback(
            object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) { now = true }
                override fun onLost(network: Network) { now = false }
            },
            Handler(Looper.getMainLooper()),
        )
    }
}
