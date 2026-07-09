package zhiqiu.app.fileobservers.core.lan.discovery

import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import java.net.Inet4Address
import zhiqiu.app.fileobservers.core.util.AppLogger
import zhiqiu.app.fileobservers.getApplicationContext

internal actual fun bindAppToWifiNetwork(): String? {
    val context = getApplicationContext() ?: return null
    val cm = context.getSystemService(ConnectivityManager::class.java) ?: return null
    val network = pickWifiNetwork(cm) ?: run {
        AppLogger.logger.w(tag = "LanDiscovery") { "bindWifi: 未找到 Wi‑Fi Network" }
        return null
    }
    val bound = runCatching { cm.bindProcessToNetwork(network) }.getOrElse { e ->
        AppLogger.logger.w(tag = "LanDiscovery") { "bindWifi: bindProcessToNetwork 异常: ${e.message}" }
        return null
    }
    if (!bound) {
        AppLogger.logger.w(tag = "LanDiscovery") { "bindWifi: bindProcessToNetwork 失败" }
        return null
    }
    val ip = runCatching { readWifiIpv4(cm, network) }.getOrNull() ?: fallbackIpv4()
    AppLogger.logger.i(tag = "LanDiscovery") { "bindWifi: 已绑定 Wi‑Fi ip=$ip" }
    return ip
}

/** 不绑定进程，只读当前 Wi‑Fi IPv4 */
internal fun getWifiLanIpv4(): String? {
    val context = getApplicationContext() ?: return fallbackIpv4()
    val cm = context.getSystemService(ConnectivityManager::class.java) ?: return fallbackIpv4()
    val network = pickWifiNetwork(cm) ?: return fallbackIpv4()
    return readWifiIpv4(cm, network) ?: fallbackIpv4()
}

private fun fallbackIpv4(): String? = LanNetworkUtil.pickLanInterface()?.ipv4?.hostAddress

internal actual fun releaseWifiNetworkBinding() {
    val cm = getApplicationContext()?.getSystemService(ConnectivityManager::class.java) ?: return
    runCatching { cm.bindProcessToNetwork(null) }
        .onFailure { e -> AppLogger.logger.w(tag = "LanDiscovery") { "bindWifi: 解除绑定失败: ${e.message}" } }
    AppLogger.logger.d(tag = "LanDiscovery") { "bindWifi: 已解除 Wi‑Fi 绑定" }
}

private fun pickWifiNetwork(cm: ConnectivityManager) =
    cm.activeNetwork?.takeIf { n ->
        cm.getNetworkCapabilities(n)?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
    } ?: cm.allNetworks.firstOrNull { n ->
        cm.getNetworkCapabilities(n)?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
    }

private fun readWifiIpv4(cm: ConnectivityManager, network: Network): String? {
    val link = cm.getLinkProperties(network) ?: return null
    return link.linkAddresses.firstOrNull { la ->
        val ip = la.address
        ip is Inet4Address && !ip.isLoopbackAddress && isPrivateLan(ip)
    }?.address?.hostAddress
}

private fun isPrivateLan(ip: Inet4Address): Boolean {
    val b = ip.address
    if (b.size != 4) return false
    val b0 = b[0].toInt() and 0xFF
    val b1 = b[1].toInt() and 0xFF
    return when (b0) {
        10 -> true
        172 -> b1 in 16..31
        192 -> b1 == 168
        else -> false
    }
}
