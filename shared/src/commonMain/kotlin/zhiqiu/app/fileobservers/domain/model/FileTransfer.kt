package zhiqiu.app.fileobservers.domain.model

import kotlinx.serialization.Serializable

/**
 * 文件传输状态枚举
 */
enum class TransferStatus {
    PENDING,
    ACCEPTED,
    REJECTED,
    IN_PROGRESS,
    COMPLETED,
    FAILED
}

/**
 * 文件传输模型
 *
 * @property sessionId 传输会话ID
 * @property fileName 文件名
 * @property fileSize 文件大小（字节）
 * @property sourceDevice 源设备
 * @property targetDevice 目标设备
 * @property transferStatus 传输状态
 */
@Serializable
data class FileTransfer(
    val sessionId: String,
    val fileName: String,
    val fileSize: Long,
    val sourceDevice: LanDevice,
    val targetDevice: LanDevice?,
    val transferStatus: TransferStatus
)
