package zhiqiu.app.fileobservers.core.lan.discovery

import kotlin.AutoCloseable

/**
 * 获取组播锁。
 *
 * Android 上部分系统/厂商会按 WiFi 省电策略直接丢弃组播包，
 * 必须先握 [android.net.wifi.WifiManager.MulticastLock] 才能稳定收到 LocalSend 公告；
 * 桌面/非 Android 平台无需锁，返回 null（调用方安全忽略）。
 *
 * 返回的 [AutoCloseable] 由调用方在停止发现时 [AutoCloseable.close] 释放。
 */
expect fun acquireMulticastLock(): AutoCloseable?
