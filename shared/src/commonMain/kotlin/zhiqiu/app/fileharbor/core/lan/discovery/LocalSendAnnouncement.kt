package zhiqiu.app.fileharbor.core.lan.discovery
import zhiqiu.app.fileharbor.currentTimeMillis

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import zhiqiu.app.fileharbor.domain.model.DeviceType
import zhiqiu.app.fileharbor.domain.model.LanDevice

/**
 * 本 App 局域网发现心跳 JSON 编解码器。
 */
private val lsJson = Json { ignoreUnknownKeys = true; isLenient = true }

/**
 * 本 App 专用 UDP 心跳公告。
 * 保留文件名是为了减少本次重设的改动面，协议内容已不再兼容 LocalSend。
 */
@Serializable
data class LocalSendAnnouncement(
    val appProtocol: String = DiscoveryConfig.PROTOCOL_VERSION,
    val deviceId: String = "",
    val deviceName: String = "",
    val deviceType: String = "",
    val httpPort: Int = DiscoveryConfig.HTTP_PORT,
    val wsPort: Int = DiscoveryConfig.WS_PORT,
    val protocol: String = "",
    /** LocalSend 兼容：true 表示公告，对端应 HTTP register/pair 回应 */
    val announce: Boolean = true,
    val timestamp: Long = 0L
) {
    companion object {
        /**
         * 从 JSON 解析；非本 App 协议或缺少 deviceId 直接忽略。
         */
        fun fromJson(raw: String): LocalSendAnnouncement? {
            val ann = runCatching { lsJson.decodeFromString<LocalSendAnnouncement>(raw) }
                .getOrNull() ?: return null
            if (ann.appProtocol != DiscoveryConfig.PROTOCOL_VERSION || ann.deviceId.isBlank()) return null
            return ann
        }
    }

    /**
     * 转换为本地 LanDevice。
     * @param sourceIp 报文源 IP（由套接字 receive 得到，比包内字段更可信）
     */
    fun toLanDevice(sourceIp: String): LanDevice {
        val type = DeviceType.fromLocalSend(deviceType)
        val name = if (deviceName.isBlank()) {
            "${DefaultNicknames.stableNickname(deviceId)}·${type.label}"
        } else {
            deviceName
        }
        return LanDevice(
            deviceId = deviceId,
            deviceName = name,
            deviceType = type,
            ipAddress = sourceIp,
            port = if (httpPort > 0) httpPort else DiscoveryConfig.HTTP_PORT,
            protocolVersion = appProtocol,
            protocol = if (protocol.isBlank()) "http" else protocol,
            lastSeenTime = currentTimeMillis(),
            wsPort = if (wsPort > 0) wsPort else DiscoveryConfig.WS_PORT
        )
    }
}

/**
 * 本机公告构造。
 */
fun buildLocalAnnouncement(
    deviceId: String,
    alias: String,
    port: Int,
    deviceType: String = "mobile",
    protocol: String = "http",
): LocalSendAnnouncement = LocalSendAnnouncement(
    appProtocol = DiscoveryConfig.PROTOCOL_VERSION,
    deviceId = deviceId,
    deviceName = alias,
    deviceType = deviceType,
    httpPort = port,
    wsPort = DiscoveryConfig.WS_PORT,
    protocol = protocol,
    timestamp = currentTimeMillis()
)

/**
 * 序列化为公告 JSON（用于本机发送）。
 */
fun LocalSendAnnouncement.toJson(): String = lsJson.encodeToString(this)
