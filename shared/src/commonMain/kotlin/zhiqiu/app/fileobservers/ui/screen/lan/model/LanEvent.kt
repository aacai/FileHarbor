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
    data class ManualConnect(val ip: String) : LanEvent
    data class ManualIpChanged(val ip: String) : LanEvent
    object SelfTest : LanEvent

    /** 删除指定对端会话中的单条消息 */
    data class DeleteMessage(val peerId: String, val messageId: String) : LanEvent
    /** 清空与指定对端的全部聊天记录 */
    data class ClearConversation(val peerId: String) : LanEvent
    /** 清空全部聊天记录 */
    object ClearAllMessages : LanEvent
    /** 设定与指定对端的连接协议（http / https） */
    data class SetProtocol(val peerId: String, val protocol: String) : LanEvent
    /** 从会话列表移除一条进行中的文件传输记录 */
    data class RemoveTransfer(val sessionId: String) : LanEvent
    /** 离开与指定对端的聊天页：主动断开 WS 会话并通知对端 */
    data class LeaveChat(val deviceId: String) : LanEvent
}
