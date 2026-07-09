package zhiqiu.app.fileobservers.core.lan.discovery

/**
 * 将应用流量绑定到 Wi‑Fi（Android 上无互联网 Wi‑Fi 时必须，否则局域网 HTTP 走移动数据）。
 * @return 绑定成功时的本机局域网 IPv4；失败返回 null
 */
internal expect fun bindAppToWifiNetwork(): String?

internal expect fun releaseWifiNetworkBinding()
