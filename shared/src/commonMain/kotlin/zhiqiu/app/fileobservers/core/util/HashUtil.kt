package zhiqiu.app.fileobservers.core.util

expect object HashUtil {
    fun md5File(path: String): String
    fun sha256(bytes: ByteArray): String
}
