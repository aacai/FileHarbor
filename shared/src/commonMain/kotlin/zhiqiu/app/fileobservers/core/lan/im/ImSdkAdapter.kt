package zhiqiu.app.fileobservers.core.lan.im

import kotlinx.coroutines.flow.Flow
import zhiqiu.app.fileobservers.domain.model.LanDevice

/**
 * IM SDK 配置
 *
 * @property appId 应用 ID
 * @property appKey 应用密钥
 * @property serverUrl 服务器地址
 * @property timeout 连接超时时间（毫秒）
 * @property enableLog 是否启用日志
 * @property extraConfig 扩展配置（用于特定 IM SDK 的额外参数）
 */
data class ImSdkConfig(
    val appId: String,
    val appKey: String,
    val serverUrl: String,
    val timeout: Long = 30000,
    val enableLog: Boolean = false,
    val extraConfig: Map<String, Any> = emptyMap()
)

/**
 * IM SDK 适配器接口
 *
 * 定义 IM SDK 集成的标准接口，支持初始化、消息通道创建和设备在线状态管理。
 * 设计时兼容主流 IM SDK（如腾讯 IM、环信、融云等）。
 */
interface ImSdkAdapter {

    /**
     * 初始化 IM SDK
     *
     * @param config SDK 配置参数
     */
    fun initialize(config: ImSdkConfig)

    /**
     * 创建消息通道
     *
     * @return 消息通道实例
     */
    fun createMessageChannel(): MessageChannel

    /**
     * 获取在线设备流
     *
     * @return 在线设备流，持续监听设备上线事件
     */
    fun getOnlineDevices(): Flow<LanDevice>

    /**
     * 处理设备上线事件
     *
     * @param device 上线设备信息
     */
    fun handleDeviceOnline(device: LanDevice)

    /**
     * 处理设备离线事件
     *
     * @param device 离线设备信息
     */
    fun handleDeviceOffline(device: LanDevice)

    /**
     * 销毁 SDK 实例
     */
    fun destroy()
}
