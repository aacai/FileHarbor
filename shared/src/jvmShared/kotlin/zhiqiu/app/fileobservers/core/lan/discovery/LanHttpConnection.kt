package zhiqiu.app.fileobservers.core.lan.discovery

import java.net.HttpURLConnection
import java.net.URL

/**
 * 打开局域网 HTTP 连接；Android 上绑定 Wi‑Fi 网络，避免走蜂窝导致扫不到同网段设备。
 */
internal expect fun openLanConnection(url: URL): HttpURLConnection
