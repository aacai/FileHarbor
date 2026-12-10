package zhiqiu.app.fileharbor.core.util

/** 一次读取文件得到的三种摘要，均为小写十六进制。 */
data class FileHashes(
    val md5: String,
    val sha256: String,
    val sha1: String,
)

expect object HashUtil {
    fun md5File(path: String): String
    fun sha256(bytes: ByteArray): String
    fun sha256File(path: String): String
    fun sha1File(path: String): String

    /** 单次流式读取同时计算 MD5 / SHA-256 / SHA-1，避免大文件被读三遍。 */
    fun hashFile(path: String): FileHashes
}
