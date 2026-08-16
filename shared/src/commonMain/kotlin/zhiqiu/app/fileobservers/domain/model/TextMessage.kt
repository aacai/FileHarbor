package zhiqiu.app.fileobservers.domain.model

import kotlinx.serialization.Serializable

/**
 * 消息类型：用于区分普通聊天消息与系统提示（如「对方已离开聊天」）。
 * 系统提示在聊天流中以居中说明样式渲染，不显示为气泡。
 */
@Serializable
enum class MessageType {
    NORMAL,
    SYSTEM
}

/**
 * 文本消息模型
 *
 * @property messageId 消息唯一标识
 * @property content 消息内容
 * @property senderDevice 发送方设备
 * @property receiverDevice 接收方设备
 * @property timestamp 时间戳
 * @property messageType 消息类型（普通 / 系统提示），默认 NORMAL 以兼容历史记录
 */
@Serializable
data class TextMessage(
    val messageId: String,
    val content: String,
    val senderDevice: LanDevice,
    val receiverDevice: LanDevice,
    val timestamp: Long,
    /** 可选附件：非空表示这是一条文件/图片/语音/音频消息 */
    val attachment: MessageAttachment? = null,
    /** 消息类型，默认普通消息；历史持久化数据缺省此字段时按 NORMAL 解析 */
    val messageType: MessageType = MessageType.NORMAL
)
