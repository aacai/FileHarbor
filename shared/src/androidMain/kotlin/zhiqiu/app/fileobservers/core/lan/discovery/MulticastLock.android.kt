package zhiqiu.app.fileobservers.core.lan.discovery

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import kotlin.AutoCloseable
import zhiqiu.app.fileobservers.core.util.AppLogger
import zhiqiu.app.fileobservers.getApplicationContext

actual fun acquireMulticastLock(): AutoCloseable? {
    val context = getApplicationContext()
    if (context == null) {
        AppLogger.logger.w(tag = "LanDiscovery") { "acquireMulticastLock: application context 未初始化，跳过组播锁" }
        return null
    }
    val wifiManager = context.getSystemService(Context.WIFI_SERVICE) as? WifiManager
    if (wifiManager == null) {
        AppLogger.logger.w(tag = "LanDiscovery") { "acquireMulticastLock: 无法获取 WifiManager，跳过组播锁" }
        return null
    }
    
    // 检查 WiFi 是否已连接
    val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    if (connectivityManager != null) {
        val network = connectivityManager.activeNetwork
        val capabilities = connectivityManager.getNetworkCapabilities(network)
        if (capabilities == null || !capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
            AppLogger.logger.w(tag = "LanDiscovery") { "acquireMulticastLock: WiFi 未连接，组播可能无法正常工作" }
        }
    }
    
    return runCatching {
        val lock = wifiManager.createMulticastLock("fileobservers-lan-discovery")
        lock.setReferenceCounted(false)
        lock.acquire()
        AppLogger.logger.i(tag = "LanDiscovery") { 
            "acquireMulticastLock: 已获取 MulticastLock, isHeld=${lock.isHeld}, referenceCount=${lock}"
        }
        AutoCloseable {
            runCatching {
                lock.release()
                AppLogger.logger.i(tag = "LanDiscovery") {
                    "acquireMulticastLock: 已释放 MulticastLock, isHeld=${lock.isHeld}"
                }
            }.onFailure { e ->
                AppLogger.logger.w(tag = "LanDiscovery") { "acquireMulticastLock: 释放失败: ${e.message}" }
            }
        }
    }.onFailure { e ->
        AppLogger.logger.e(tag = "LanDiscovery") { 
            "acquireMulticastLock: 获取失败: ${e.message}, 可能需要在 AndroidManifest.xml 中添加 ACCESS_WIFI_STATE 和 CHANGE_WIFI_MULTICAST_STATE 权限" 
        }
    }.getOrNull()
}
