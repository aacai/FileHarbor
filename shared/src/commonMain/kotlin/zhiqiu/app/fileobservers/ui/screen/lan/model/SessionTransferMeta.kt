package zhiqiu.app.fileobservers.ui.screen.lan.model

/**
 * 会话内传输的轻量元数据（仅内存，用于「传输会话」详情页按设备过滤气泡）。
 * 注意：历史记录落库（Room）属于后续 C 步，这里只服务当前进行中的传输展示。
 */
data class SessionTransferMeta(
    val deviceId: String,
    val isOutgoing: Boolean,
    val fileName: String,
    val fileSize: Long,
    val startTime: Long
)
