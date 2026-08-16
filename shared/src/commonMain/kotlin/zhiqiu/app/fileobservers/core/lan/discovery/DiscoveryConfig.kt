package zhiqiu.app.fileobservers.core.lan.discovery

/**
 * 本 App 专用局域网发现/配对配置。
 *
 * 这里不再使用 LocalSend 的 53317，避免和用户手机上已安装的 LocalSend
 * 或其他服务争抢端口。UDP 只负责发现，HTTP 负责配对/文件，WS 只负责聊天。
 */
object DiscoveryConfig {
    /** UDP 组播/广播端口（与 LocalSend 相同：UDP/TCP 同端口） */
    const val UDP_PORT = 53417

    /** HTTP 配对/文件端口 */
    const val HTTP_PORT = 53417

    /** WebSocket 聊天端口 */
    const val WS_PORT = 53418

    /** 本 App 组播地址（仍使用局域网组播地址，不使用 LocalSend 端口） */
    const val MULTICAST_ADDRESS = "224.0.0.167"

    /** 心跳间隔（毫秒） */
    const val BROADCAST_INTERVAL_MS = 2000L

    /** 设备发现超时时间（毫秒）- 超过此时间未收到公告则认为设备离线 */
    const val DISCOVERY_TIMEOUT_MS = 30000L

    /** 本 App 协议标识 */
    const val PROTOCOL_VERSION = "fileobserver-lan-1"

    /** 配对 API 路径 */
    const val PAIR_PATH = "/fo/lan/pair"

    /** 健康检查 API 路径 */
    const val PING_PATH = "/fo/lan/ping"
}
