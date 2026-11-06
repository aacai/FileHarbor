package zhiqiu.app.fileobservers.domain.model

import kotlinx.serialization.Serializable

/**
 * 设备类型枚举
 */
@Serializable
enum class DeviceType {
    PHONE,
    COMPUTER,
    DESKTOP;

    /**
     * 本地化类型标签（用于默认网名后缀，如「摸鱼的小猫·手机」）。
     */
    val label: String
        get() = when (this) {
            PHONE -> "手机"
            DESKTOP -> "电脑"
            COMPUTER -> "电脑"
        }

    companion object {
        /**
         * 由 LocalSend 公告的 deviceType 字符串映射为本地枚举。
         * LocalSend 取值：mobile / desktop / web / headless / server。
         */
        fun fromLocalSend(value: String?): DeviceType = when (value?.lowercase()) {
            "mobile" -> PHONE
            "desktop" -> DESKTOP
            "web", "headless", "server" -> COMPUTER
            else -> COMPUTER
        }
    }
}

/**
 * 局域网设备模型
 *
 * @property deviceId 设备唯一标识（UUID）
 * @property deviceName 设备名称
 * @property deviceType 设备类型
 * @property ipAddress IP地址
 * @property port 端口号
 * @property protocolVersion 协议版本
 * @property protocol 服务器协议（"https" 表示 WSS/HTTPS，"http" 表示 WS/HTTP）
 * @property lastSeenTime 最后发现时间戳
 */
@Serializable
data class LanDevice(
    val deviceId: String,
    val deviceName: String,
    val deviceType: DeviceType,
    val ipAddress: String,
    val port: Int,
    val protocolVersion: String,
    val protocol: String = "https",
    val lastSeenTime: Long,
    /** 对端 WebSocket 聊天端口；0 表示未知，连接时回退到通道默认 WS 端口 */
    val wsPort: Int = 0
) : java.io.Serializable
