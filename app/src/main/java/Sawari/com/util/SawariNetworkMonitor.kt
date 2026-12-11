package Sawari.com.util

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Build
import android.provider.Settings
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

/**
 * Live internet access classification used to strictly block all offline usage
 * and prevent mid-session internet-off fraud across every Sawari screen.
 */
enum class InternetConnectionStatus {
    /** Active network has both INTERNET and VALIDATED capabilities (confirmed live internet). */
    ONLINE,

    /** Mobile data / Wi-Fi is switched off or Airplane mode is enabled (no active network). */
    NO_NETWORK,

    /** Connected to Wi-Fi / hotspot / captive portal, but Android confirmed NO real internet access. */
    NO_INTERNET_ACCESS;

    val isOnline: Boolean get() = this == ONLINE
}

/**
 * Pure, unit-testable resolver for Android [NetworkCapabilities] flags.
 *
 * Strictly requires BOTH [hasInternetCapability] and [isValidated] (and rejects unauthenticated
 * captive portals) so connecting to a dead Wi-Fi router or fake hotspot cannot bypass the
 * mandatory online lock.
 */
fun resolveInternetConnectionStatus(
    hasActiveNetwork: Boolean,
    hasInternetCapability: Boolean,
    isValidated: Boolean,
    isCaptivePortal: Boolean = false
): InternetConnectionStatus {
    if (!hasActiveNetwork) return InternetConnectionStatus.NO_NETWORK
    if (!hasInternetCapability || isCaptivePortal || !isValidated) {
        return InternetConnectionStatus.NO_INTERNET_ACCESS
    }
    return InternetConnectionStatus.ONLINE
}

object SawariNetworkMonitor {

    /**
     * Synchronously evaluates whether the device currently has validated live internet access.
     */
    fun currentStatus(context: Context): InternetConnectionStatus {
        return runCatching {
            val cm = context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return InternetConnectionStatus.NO_NETWORK
            val activeNetwork = cm.activeNetwork ?: return InternetConnectionStatus.NO_NETWORK
            val caps = cm.getNetworkCapabilities(activeNetwork) ?: return InternetConnectionStatus.NO_NETWORK
            resolveInternetConnectionStatus(
                hasActiveNetwork = true,
                hasInternetCapability = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET),
                isValidated = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED),
                isCaptivePortal = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_CAPTIVE_PORTAL)
            )
        }.getOrDefault(InternetConnectionStatus.NO_NETWORK)
    }

    fun isOnline(context: Context): Boolean = currentStatus(context).isOnline

    /**
     * Observes real-time OS network & validation transitions via [ConnectivityManager.NetworkCallback].
     * Emits immediately with the current state and updates instantaneously whenever Mobile Data,
     * Wi-Fi, Airplane Mode, or real internet reachability changes.
     */
    fun observeStatus(context: Context): Flow<InternetConnectionStatus> = callbackFlow {
        val appContext = context.applicationContext
        val cm = runCatching {
            appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        }.getOrNull()

        if (cm == null) {
            trySend(InternetConnectionStatus.NO_NETWORK)
            awaitClose { }
            return@callbackFlow
        }

        fun emitLatest() {
            trySend(currentStatus(appContext))
        }

        emitLatest()

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                emitLatest()
            }

            override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                emitLatest()
            }

            override fun onLost(network: Network) {
                emitLatest()
            }

            override fun onUnavailable() {
                trySend(InternetConnectionStatus.NO_NETWORK)
            }
        }

        val registered = runCatching {
            cm.registerDefaultNetworkCallback(callback)
            true
        }.getOrDefault(false)

        awaitClose {
            if (registered) {
                runCatching { cm.unregisterNetworkCallback(callback) }
            }
        }
    }.distinctUntilChanged()

    /**
     * Opens the system Internet quick-panel (Android 10+) or Wireless Settings so the user
     * can re-enable Mobile Data or Wi-Fi with one tap.
     */
    fun openInternetSettings(context: Context) {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)
        } else {
            Intent(Settings.ACTION_WIRELESS_SETTINGS)
        }.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching {
            context.startActivity(intent)
        }.onFailure {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_SETTINGS).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                )
            }
        }
    }
}
