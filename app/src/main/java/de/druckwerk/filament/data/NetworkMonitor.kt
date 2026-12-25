package de.druckwerk.filament.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities

/**
 * Prüft, ob aktuell eine Internetverbindung besteht, und meldet Wechsel
 * zwischen online und offline, damit die App den Bestand nur lesend öffnen
 * bzw. nach Rückkehr der Verbindung automatisch aktualisieren kann.
 */
class NetworkMonitor(context: Context) {
    private val manager = context.applicationContext
        .getSystemService(ConnectivityManager::class.java)

    /**
     * Wahr, wenn ein Netzwerk mit Internetzugang verfügbar ist. Bei aktivem
     * VPN kann die VPN-Schnittstelle auch ohne dahinterliegende Verbindung
     * noch Internetzugang melden; deshalb muss zusätzlich ein normales Netz
     * (WLAN/Mobilfunk) Internetzugang haben.
     */
    fun isOnline(): Boolean {
        val cm = manager ?: return false
        fun hasInternet(network: Network): Boolean {
            val capabilities = cm.getNetworkCapabilities(network) ?: return false
            return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                !capabilities.hasTransport(NetworkCapabilities.TRANSPORT_VPN)
        }
        val active = cm.activeNetwork
        if (active != null && hasInternet(active)) return true
        return cm.allNetworks.any { it != active && hasInternet(it) }
    }

    /**
     * Meldet sich bei Wechseln des Standardnetzwerks. Die Rückrufe laufen auf
     * einem Hintergrund-Thread. Rückgabe ist das Handle zum Abmelden in
     * [unwatch]; null, wenn die Überwachung nicht eingerichtet werden konnte.
     */
    fun watch(
        onOnline: () -> Unit,
        onOffline: () -> Unit,
    ): ConnectivityManager.NetworkCallback? {
        val cm = manager ?: return null
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                notifyState()
            }

            override fun onCapabilitiesChanged(
                network: Network,
                networkCapabilities: NetworkCapabilities,
            ) {
                notifyState()
            }

            override fun onLost(network: Network) {
                if (!isOnline()) onOffline()
            }

            private fun notifyState() {
                if (isOnline()) onOnline() else onOffline()
            }
        }
        return runCatching {
            cm.registerDefaultNetworkCallback(callback)
            callback
        }.getOrNull()
    }

    /** Beendet die Überwachung aus [watch]. */
    fun unwatch(callback: ConnectivityManager.NetworkCallback?) {
        if (callback == null) return
        runCatching { manager?.unregisterNetworkCallback(callback) }
    }
}
