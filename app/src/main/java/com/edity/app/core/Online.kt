package com.edity.app.core

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** whether the phone has a network. The shell shows the offline notice from it; a screen rarely needs it */
object Online {
    var now by mutableStateOf(true)
        private set
    /** Wi-Fi, or another line that does not eat the person's mobile data. A hotspot of a phone counts as mobile data, as the system sees it */
    var free by mutableStateOf(true)
        private set
    /** either of the two changed */
    internal var onChange: () -> Unit = {}

    internal fun start(context: Context) {
        val manager = context.getSystemService(ConnectivityManager::class.java) ?: return
        now = manager.activeNetwork != null
        free = manager.getNetworkCapabilities(manager.activeNetwork).isFree
        manager.registerDefaultNetworkCallback(
            object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) = set(true, free)
                override fun onLost(network: Network) = set(false, free)
                override fun onCapabilitiesChanged(network: Network, can: NetworkCapabilities) = set(now, can.isFree)
            },
            Handler(Looper.getMainLooper()),
        )
    }

    private fun set(now: Boolean, free: Boolean) {
        if (now == this.now && free == this.free) return
        this.now = now
        this.free = free
        onChange()
    }

    private val NetworkCapabilities?.isFree get() = this?.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED) == true
}
