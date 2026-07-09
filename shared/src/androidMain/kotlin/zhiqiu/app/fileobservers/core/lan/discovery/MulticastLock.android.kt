package zhiqiu.app.fileobservers.core.lan.discovery

import android.content.Context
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
    return try {
        val lock = wifiManager.createMulticastLock("fileobservers-lan-discovery")
        lock.setReferenceCounted(false)
        lock.acquire()
        AppLogger.logger.i(tag = "LanDiscovery") { "acquireMulticastLock: 已获取 MulticastLock" }
        object : AutoCloseable {
            override fun close() {
                try {
                    lock.release()
                    AppLogger.logger.i(tag = "LanDiscovery") { "acquireMulticastLock: 已释放 MulticastLock" }
                } catch (e: Throwable) {
                    AppLogger.logger.w(tag = "LanDiscovery") { "acquireMulticastLock: 释放失败: ${e.message}" }
                }
            }
        }
    } catch (e: Throwable) {
        AppLogger.logger.e(tag = "LanDiscovery") { "acquireMulticastLock: 获取失败: ${e.message}" }
        null
    }
}
