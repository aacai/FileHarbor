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
    val nickname: String = "",
    val isRefreshing: Boolean = false,
    val connectionStatus: ConnectionStatus = ConnectionStatus.Disconnected,
    val error: String? = null,
    val isPinEnabled: Boolean = false,
    val pinHash: String = "",
    val showPinDialog: Boolean = false,
    val pendingSessionId: String? = null,
    /** 发现过程状态文案（启动服务 / 扫描子网 / 失败原因等） */
    val discoveryStatusMessage: String = "",
) {
    /** 仅当子网扫描协程在跑时为 true（与日志 activeScan 一致） */
    val isDiscovering: Boolean get() = discoveryPhase == LanDiscoveryPhase.Scanning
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