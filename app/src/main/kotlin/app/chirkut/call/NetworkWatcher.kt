package app.chirkut.call

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities

/** Tells the call when the phone moves to another network, such as Wi-Fi to mobile data. */
class NetworkWatcher(context: Context, private val onSwitched: (metered: Boolean) -> Unit) {
    private val connectivity = context.getSystemService(ConnectivityManager::class.java)
    private var seenFirst = false

    private val callback = object : ConnectivityManager.NetworkCallback() {
        // The first callback names the network the call starts on; later ones are a change.
        override fun onAvailable(network: Network) {
            if (seenFirst) onSwitched(isMetered)
            seenFirst = true
        }
    }

    val isMetered: Boolean get() = connectivity.isActiveNetworkMetered

    fun start() = connectivity.registerDefaultNetworkCallback(callback)

    fun stop() = connectivity.unregisterNetworkCallback(callback)

    fun kind(): NetworkKind {
        val capabilities = connectivity.getNetworkCapabilities(connectivity.activeNetwork)
            ?: return NetworkKind.None
        return when {
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> NetworkKind.Wifi
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> NetworkKind.Mobile
            else -> NetworkKind.Other
        }
    }
}
