package zhiqiu.app.fileobservers.domain.model

import kotlinx.serialization.Serializable

/**
 * 文本消息模型
 *
 * @property messageId 消息唯一标识
 * @property content 消息内容
 * @property senderDevice 发送方设备
 * @property receiverDevice 接收方设备
 * @property timestamp 时间戳
 */
@Serializable
data class TextMessage(
    val messageId: String,
    val content: String,
    val senderDevice: LanDevice,
    val receiverDevice: LanDevice,
    val timestamp: Long,
    /** 可选附件：非空表示这是一条文件/图片/语音/音频消息 */
    val attachment: MessageAttachment? = null
)