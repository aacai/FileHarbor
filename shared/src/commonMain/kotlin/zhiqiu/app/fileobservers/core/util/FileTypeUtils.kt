package zhiqiu.app.fileobservers.core.util

/**
 * 文件类型检测工具
 * 集中管理所有文件类型相关的检测逻辑
 */
object FileTypeUtils {

    private val ARCHIVE_EXTENSIONS = setOf(
        "zip", "7z", "rar", "tar", "gz", "bz2", "xz", "lzma", "lz4", "zst",
        "tgz", "tbz2", "txz", "jar", "dmg", "iso", "cab", "arj", "deb", "rpm",
        "cpio", "wim", "pkg", "war", "ear"
    )

    private val SPLIT_ARCHIVE_EXTENSIONS = setOf(
        "001", "002", "003", "004", "005", "006", "007", "008", "009"
    )

    /**
     * 检查文件名是否为压缩包
     */
    fun isArchiveFile(name: String): Boolean {
        val lower = name.lowercase()
        val lastDot = lower.lastIndexOf('.')
        if (lastDot > 0) {
            val lastExt = lower.substring(lastDot + 1)
            if (lastExt in SPLIT_ARCHIVE_EXTENSIONS) {
                val prevDot = lower.lastIndexOf('.', lastDot - 1)
                if (prevDot > 0) {
                    val mainExt = lower.substring(prevDot + 1, lastDot)
                    if (mainExt in ARCHIVE_EXTENSIONS) return true
                }
            }
        }
        val ext = lower.substringAfterLast('.', "")
        return ext in ARCHIVE_EXTENSIONS
    }

    /**
     * 检查文件是否为 DEX 文件
     */
    fun isDexFile(name: String): Boolean = name.lowercase().endsWith(".dex")

    /**
     * 检查文件是否为 XML 文件
     */
    fun isXmlFile(name: String): Boolean = name.lowercase().endsWith(".xml")

    /**
     * 检查文件是否为 ARSC 文件
     */
    fun isArscFile(name: String): Boolean = name.lowercase().endsWith(".arsc")

    /**
     * 检查文件是否为 JKS/Keystore 文件
     */
    fun isJksFile(name: String): Boolean {
        val lower = name.lowercase()
        return lower.endsWith(".jks") || lower.endsWith(".keystore") || lower.endsWith(".bks")
    }

    /**
     * 检查文件是否为 PK8 文件
     */
    fun isPk8File(name: String): Boolean = name.lowercase().endsWith(".pk8")

    /**
     * 检查文件是否为 SO 库文件
     */
    fun isSoFile(name: String): Boolean = name.lowercase().endsWith(".so")

    /**
     * 检查文件是否为图片文件
     */
    fun isImageFile(mimeType: String, name: String): Boolean {
        if (mimeType.startsWith("image/")) return true
        val ext = name.substringAfterLast('.', "").lowercase()
        return ext in setOf("jpg", "jpeg", "png", "gif", "webp", "bmp", "ico", "svg")
    }

    /**
     * 检查文件是否为音频文件
     */
    fun isAudioFile(mimeType: String, name: String): Boolean {
        if (mimeType.startsWith("audio/")) return true
        val ext = name.substringAfterLast('.', "").lowercase()
        return ext in setOf("mp3", "wav", "ogg", "flac", "aac", "wma", "m4a")
    }

    /**
     * 检查文件是否为视频文件
     */
    fun isVideoFile(mimeType: String, name: String): Boolean {
        if (mimeType.startsWith("video/")) return true
        val ext = name.substringAfterLast('.', "").lowercase()
        return ext in setOf("mp4", "avi", "mkv", "mov", "wmv", "flv", "webm", "m4v", "3gp")
    }

    /**
     * 根据文件扩展名猜测 MIME 类型
     */
    fun guessMimeType(name: String): String {
        val ext = name.substringAfterLast('.', "").lowercase()
        return when (ext) {
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            "gif" -> "image/gif"
            "webp" -> "image/webp"
            "mp4" -> "video/mp4"
            "mp3" -> "audio/mpeg"
            "pdf" -> "application/pdf"
            "zip" -> "application/zip"
            "txt" -> "text/plain"
            "json" -> "application/json"
            "xml" -> "application/xml"
            "html" -> "text/html"
            "apk" -> "application/vnd.android.package-archive"
            else -> "application/octet-stream"
        }
    }
}
