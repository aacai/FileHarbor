package zhiqiu.app.fileobservers.ui.screen.lan.model

import zhiqiu.app.fileobservers.domain.model.FileInfo
import zhiqiu.app.fileobservers.domain.model.LanDevice

/**
 * 局域网功能事件
 */
sealed interface LanEvent {
    object StartDiscovery : LanEvent
    object StopDiscovery : LanEvent
    object RefreshDiscovery : LanEvent
    object GenerateNickname : LanEvent
    data class SelectDevice(val device: LanDevice) : LanEvent
    data class ConnectToDevice(val device: LanDevice) : LanEvent
    object DisconnectFromDevice : LanEvent
    data class SendFile(val file: FileInfo, val targetDevice: LanDevice) : LanEvent
    data class SendMessage(val text: String, val targetDevice: LanDevice) : LanEvent
    data class AcceptReceive(val sessionId: String) : LanEvent
    data class RejectReceive(val sessionId: String) : LanEvent
    data class SetDeviceName(val name: String) : LanEvent
    data class SetLanPin(val pin: String, val enabled: Boolean) : LanEvent
    data class ValidatePinForReceive(val sessionId: String, val pin: String) : LanEvent
}