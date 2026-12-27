package zhiqiu.app.fileharbor.download

/** 下载任务状态。 */
enum class DownloadStatus {
    Running,
    Paused,
    Done,
    Error,
    Canceled,
    ;

    val wireName: String
        get() = when (this) {
            Running -> "running"
            Paused -> "paused"
            Done -> "done"
            Error -> "error"
            Canceled -> "canceled"
        }

    companion object {
        fun fromWire(value: String?): DownloadStatus = when (value) {
            "paused" -> Paused
            "done" -> Done
            "error" -> Error
            "canceled" -> Canceled
            else -> Running
        }
    }
}

/** 与平台无关的下载任务快照，供 UI 展示。 */
data class DownloadTaskInfo(
    val taskId: String,
    var url: String,
    val fileName: String,
    var destPath: String = "",
    var status: DownloadStatus = DownloadStatus.Running,
    var total: Long = 0L,
    var downloaded: Long = 0L,
    var percent: Int = 0,
    var threadCount: Int = 1,
    val isM3u8: Boolean = false,
    var message: String = "",
)

/**
 * 平台 IO 抽象：由各端注入实现（JVM/Android 用 Ktor CIO + java.io，鸿蒙用 Kuikly Module 桥接 ArkTS）。
 * 全部方法都在调用方协程中执行，实现内部可自由切到 IO 调度器。
 */
interface DownloadPlatform {
    /** 默认下载保存目录，为空表示平台尚未就绪。 */
    fun defaultDownloadDir(): String

    /** 拉取纯文本（播放列表等）。 */
    suspend fun fetchText(url: String): String

    /** HEAD 探测内容长度，未知返回 0 或 -1。 */
    suspend fun probeLength(url: String): Long

    /** 按字节区间拉取数据（HTTP Range）。 */
    suspend fun fetchRange(url: String, start: Long, end: Long): ByteArray

    /** 整体拉取数据（不支持 Range 或单个分片时使用）。 */
    suspend fun fetchAll(url: String): ByteArray

    /** 创建或截断目标文件，[size] > 0 时预分配到指定长度。 */
    fun createOrTruncate(path: String, size: Long = 0L): Boolean

    /** 在指定偏移写入数据（多线程分块随机写）。 */
    fun writeAt(path: String, offset: Long, data: ByteArray): Boolean

    /** 追加写入数据（m3u8 分片合并）。 */
    fun appendBytes(path: String, data: ByteArray): Boolean

    /** 读取整个文件（m3u8 分片合并时读取临时分片）。 */
    fun readBytes(path: String): ByteArray?

    /** 创建目录（含多级）。 */
    fun mkdirs(path: String): Boolean

    /** 递归删除目录或文件。 */
    fun deleteRecursive(path: String)
}
