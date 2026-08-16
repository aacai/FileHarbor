package zhiqiu.app.fileobservers.ui.screen.lan.model

import zhiqiu.app.fileobservers.domain.model.FileTransfer
import zhiqiu.app.fileobservers.domain.model.LanDevice
import zhiqiu.app.fileobservers.domain.model.TextMessage
import zhiqiu.app.fileobservers.domain.model.TransferProgress

/**
 * 局域网功能状态
 */
data class LanState(
    val discoveryPhase: LanDiscoveryPhase = LanDiscoveryPhase.Idle,
    val discoveredDevices: List<LanDevice> = emptyList(),
    val selectedDevice: LanDevice? = null,
    val activeTransfers: List<TransferProgress> = emptyList(),
    val messages: List<TextMessage> = emptyList(),
    val pendingReceiveRequests: List<FileTransfer> = emptyList(),
    val deviceName: String = "",
    val localIpAddress: String = "",
    val isRefreshing: Boolean = false,
    val connectionStatus: ConnectionStatus = ConnectionStatus.Disconnected,
    val error: String? = null,
    val isPinEnabled: Boolean = false,
    val pinHash: String = "",
    /** 发现过程状态文案（启动服务 / 扫描子网 / 失败原因等） */
    val discoveryStatusMessage: String = "",
    val debugLogs: List<DiscoveryLog> = emptyList(),
    val networkDebugInfo: NetworkDebugInfo = NetworkDebugInfo(),
    val errorLogs: List<DiscoveryLog> = emptyList(),
    /** 发现开始时间（用于计算剩余时间） */
    val discoveryStartTime: Long = 0L,
    /** 当前阶段超时阈值（Preparing: 30s, Scanning: 60s） */
    val discoveryTimeoutMs: Long = 0L,
    /** 剩余秒数（UI显示） */
    val remainingSeconds: Int = 0,
    /** 手动连接输入框当前 IP */
    val manualIpInput: String = "192.168.",
    /** 当前扫描轮次 */
    val scanRound: Int = 0,
    /** 各对端在线状态（deviceId -> 是否在线），由 WS 连接态与心跳共同维护 */
    val peerOnlineStatus: Map<String, Boolean> = emptyMap(),
    /** 已主动「离开聊天」的对端集合：收到其系统提示消息后置位，连接断开时不再提示「已离线」 */
    val peerLeftChat: Set<String> = emptySet(),
) {
    /** 仅当子网扫描协程在跑时为 true（与日志 activeScan 一致） */
    val isDiscovering: Boolean get() = discoveryPhase == LanDiscoveryPhase.Scanning || discoveryPhase == LanDiscoveryPhase.Preparing
}

/**
 * 连接状态
 */
enum class ConnectionStatus {
    Disconnected,
    Connecting,
    Connected,
    Failed
}
