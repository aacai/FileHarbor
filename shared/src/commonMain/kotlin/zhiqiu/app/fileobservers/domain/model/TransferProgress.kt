package zhiqiu.app.fileobservers.domain.model

import kotlinx.serialization.Serializable

/**
 * 传输进度模型
 *
 * @property sessionId 传输会话ID
 * @property bytesTransferred 已传输字节数
 * @property totalBytes 总字节数
 * @property percentage 完成百分比
 * @property speed 传输速度（字节/秒）
 * @property remainingTime 剩余时间（毫秒）
 */
@Serializable
data class TransferProgress(
    val sessionId: String,
    val bytesTransferred: Long,
    val totalBytes: Long,
    val percentage: Int,
    val speed: Long,
    val remainingTime: Long
)
