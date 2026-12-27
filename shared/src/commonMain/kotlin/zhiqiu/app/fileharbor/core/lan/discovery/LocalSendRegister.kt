package zhiqiu.app.fileharbor.core.lan.discovery
import zhiqiu.app.fileharbor.currentTimeMillis

import kotlinx.serialization.Serializable
import zhiqiu.app.fileharbor.domain.model.DeviceType
import zhiqiu.app.fileharbor.domain.model.LanDevice

/**
 * 本 App 专用 HTTP 配对请求/响应体。
 * 保留文件名是为了控制本次改动面，内容已不再是 LocalSend register。
 */
@Serializable
data class LocalSendRegisterDto(
    val alias: String = "",
    val version: String = DiscoveryConfig.PROTOCOL_VERSION,
    val deviceType: String = "",
    val deviceId: String = "",
    val port: Int = DiscoveryConfig.HTTP_PORT,
    val wsPort: Int = DiscoveryConfig.WS_PORT,
    val protocol: String = "http"
) {
    fun toLanDevice(sourceIp: String): LanDevice {
        val type = DeviceType.fromLocalSend(deviceType)
        val name = if (alias.isBlank()) {
            "${DefaultNicknames.stableNickname(deviceId)}·${type.label}"
        } else {
            alias
        }
        return LanDevice(
            deviceId = deviceId,
            deviceName = name,
            deviceType = type,
            ipAddress = sourceIp,
            port = if (port > 0) port else DiscoveryConfig.HTTP_PORT,
            protocolVersion = version.ifBlank { DiscoveryConfig.PROTOCOL_VERSION },
            protocol = if (protocol.isBlank()) "http" else protocol,
            lastSeenTime = currentTimeMillis(),
            wsPort = if (wsPort > 0) wsPort else DiscoveryConfig.WS_PORT
        )
    }
}

/** pair 响应。 */
@Serializable
data class LocalSendRegisterResponseDto(
    val accepted: Boolean = true,
    val alias: String = "",
    val version: String = DiscoveryConfig.PROTOCOL_VERSION,
    val deviceType: String = "",
    val deviceId: String = "",
    val port: Int = DiscoveryConfig.HTTP_PORT,
    val wsPort: Int = DiscoveryConfig.WS_PORT,
    val protocol: String = "http",
    val message: String = "OK"
)

fun LocalSendAnnouncement.toRegisterDto(): LocalSendRegisterDto = LocalSendRegisterDto(
    alias = deviceName,
    version = appProtocol.ifBlank { DiscoveryConfig.PROTOCOL_VERSION },
    deviceType = deviceType,
    deviceId = deviceId,
    port = if (httpPort > 0) httpPort else DiscoveryConfig.HTTP_PORT,
    wsPort = if (wsPort > 0) wsPort else DiscoveryConfig.WS_PORT,
    protocol = if (protocol.isBlank()) "http" else protocol
)
