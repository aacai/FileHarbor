package zhiqiu.app.fileobservers.core.lan.discovery

import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import java.net.HttpURLConnection
import java.net.URL
import zhiqiu.app.fileobservers.getApplicationContext

internal actual fun openLanConnection(url: URL): HttpURLConnection {
    val host = url.host?.lowercase().orEmpty()
    if (host == "127.0.0.1" || host == "localhost" || host == "::1") {
        return url.openConnection() as HttpURLConnection
    }
    val context = getApplicationContext()
    val cm = context?.getSystemService(ConnectivityManager::class.java)
    val wifiNetwork = cm?.let { manager ->
        val active = manager.activeNetwork
        if (active != null &&
            manager.getNetworkCapabilities(active)?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        ) {
            active
        } else {
            manager.allNetworks.firstOrNull { network ->
                manager.getNetworkCapabilities(network)
                    ?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
            }
        }
    }
    if (wifiNetwork != null) {
        return try {
            wifiNetwork.openConnection(url) as HttpURLConnection
        } catch (e: Exception) {
            url.openConnection() as HttpURLConnection
        }
    }
    return url.openConnection() as HttpURLConnection
}
