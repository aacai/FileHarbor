package zhiqiu.app.fileharbor.core.util

import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val units = arrayOf("B", "KB", "MB", "GB", "TB")
private val fileSizeFormatter = ThreadLocal.withInitial { DecimalFormat("#.##") }

// SimpleDateFormat / DecimalFormat 非线程安全，按线程缓存实例，避免文件列表渲染等高频路径每次重建（重建开销很大）。
private val dateTimeFormatter = ThreadLocal.withInitial {
    SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.getDefault())
}
private val dateTimeWithSecondsFormatter = ThreadLocal.withInitial {
    SimpleDateFormat("yyyy/MM/dd HH:mm:ss", Locale.getDefault())
}

fun Long.formatFileSize(): String {
    if (this <= 0) return "0 B"
    var size = this.toDouble()
    var unitIndex = 0
    while (size >= 1024 && unitIndex < units.lastIndex) {
        size /= 1024.0
        unitIndex++
    }
    return "${fileSizeFormatter.get().format(size)} ${units[unitIndex]}"
}

/** 传输速度，字节/秒 -> 人类可读（如 "3.2 MB/s"），为 0 时返回空串 */
fun Long.formatSpeed(): String =
    if (this <= 0) "" else "${this.formatFileSize()}/s"

/** 剩余时间，毫秒 -> 人类可读（如 "12s"、"3m5s"、"1h2m"） */
fun Long.formatDuration(): String {
    if (this <= 0) return ""
    val totalSec = this / 1000
    return when {
        totalSec < 60 -> "${totalSec}s"
        totalSec < 3600 -> "${totalSec / 60}m${totalSec % 60}s"
        else -> "${totalSec / 3600}h${(totalSec % 3600) / 60}m"
    }
}

fun Long.formatDateTime(): String {
    return dateTimeFormatter.get().format(Date(this))
}

fun Long.formatDateTimeWithSeconds(): String {
    return dateTimeWithSecondsFormatter.get().format(Date(this))
}

/** 时:分，如 "14:32" */
fun Long.formatHm(): String {
    val cal = java.util.Calendar.getInstance().apply { timeInMillis = this@formatHm }
    return "%02d:%02d".format(
        cal.get(java.util.Calendar.HOUR_OF_DAY),
        cal.get(java.util.Calendar.MINUTE)
    )
}

/** 时:分:秒.毫秒，用于调试日志，如 "14:32:05.123" */
fun Long.formatHmsMilli(): String {
    val cal = java.util.Calendar.getInstance().apply { timeInMillis = this@formatHmsMilli }
    return "%02d:%02d:%02d.%03d".format(
        cal.get(java.util.Calendar.HOUR_OF_DAY),
        cal.get(java.util.Calendar.MINUTE),
        cal.get(java.util.Calendar.SECOND),
        cal.get(java.util.Calendar.MILLISECOND)
    )
}

/** 本地日期 y-M-d，如 "2026-7-10" */
fun Long.formatDate(): String {
    val cal = java.util.Calendar.getInstance().apply { timeInMillis = this@formatDate }
    return "${cal.get(java.util.Calendar.YEAR)}-${cal.get(java.util.Calendar.MONTH) + 1}-${cal.get(java.util.Calendar.DAY_OF_MONTH)}"
}

private val EDITABLE_EXTENSIONS = setOf(
    "txt", "log", "conf", "cfg", "ini", "properties", "toml", "env",
    "kt", "kts", "java", "py", "js", "mjs", "cjs", "ts", "tsx", "jsx", "ets", "arkts",
    "html", "htm", "css", "scss", "less", "xml", "plist", "json", "yaml", "yml",
    "md", "markdown", "sql", "sh", "bash", "zsh", "bat", "cmd", "ps1", "psm1", "psd1",
    "c", "h", "cpp", "cc", "cxx", "hpp", "go", "rs", "rb", "php",
    "swift", "strings", "dart", "scala", "groovy", "gradle", "lua", "pl", "pm",
    "r", "diff", "patch", "csv", "tsv", "gitignore", "dockerfile",
    "cmake", "makefile", "vue", "svelte","command"
)

private val EDITABLE_MIME_PREFIXES = setOf("text/")

private val EDITABLE_MIME_TYPES = setOf(
    "application/json",
    "application/javascript",
    "application/xml",
    "application/x-yaml",
    "application/x-shellscript",
    "application/x-python",
    "application/x-java-source",
    "application/x-httpd-php",
    "application/toml",
    "application/x-latex",
    "application/x-ruby",
    "application/x-perl",
    "application/x-lua"
)

private val AUDIO_EXTENSIONS = setOf(
    "mp3", "wav", "ogg", "flac", "aac", "m4a", "wma", "opus", "mid", "midi",
    "amr", "3gp", "oga", "mka", "aiff", "ape", "alac"
)

private val AUDIO_MIME_PREFIXES = setOf("audio/")

private val IMAGE_EXTENSIONS = setOf(
    "jpg", "jpeg", "png", "gif", "bmp", "webp", "svg", "ico",
    "tiff", "tif", "avif", "heic", "heif"
)

private val PLATFORM_IMAGE_EXTENSIONS = setOf(
    "heic", "heif", "tiff", "tif", "avif", "bmp"
)

private val IMAGE_MIME_PREFIXES = setOf("image/")

fun needsPlatformImageDecoder(fileName: String): Boolean {
    val ext = fileName.substringAfterLast('.', "").lowercase()
    return ext in PLATFORM_IMAGE_EXTENSIONS
}

fun isImageFile(mimeType: String, fileName: String): Boolean {
    if (mimeType.isNotEmpty() && IMAGE_MIME_PREFIXES.any { mimeType.startsWith(it) }) return true
    val ext = fileName.substringAfterLast('.', "").lowercase()
    return ext in IMAGE_EXTENSIONS
}

fun isAudioFile(mimeType: String, fileName: String): Boolean {
    if (mimeType.isNotEmpty() && AUDIO_MIME_PREFIXES.any { mimeType.startsWith(it) }) return true
    val ext = fileName.substringAfterLast('.', "").lowercase()
    return ext in AUDIO_EXTENSIONS
}

fun isEditableTextFile(mimeType: String, fileName: String): Boolean {
    if (mimeType in EDITABLE_MIME_PREFIXES) return true
    if (mimeType in EDITABLE_MIME_TYPES) return true
    val ext = fileName.substringAfterLast('.', "").lowercase()
    if (ext in EDITABLE_EXTENSIONS) return true
    val nameLower = fileName.lowercase()
    if (nameLower == "makefile" || nameLower == "dockerfile" || nameLower == "cmakelists.txt") return true
    return false
}

private val SO_EXTENSIONS = setOf("so", "o", "ko")

fun isSoFile(fileName: String): Boolean {
    val ext = fileName.substringAfterLast('.', "").lowercase()
    return ext in SO_EXTENSIONS
}

private val VIDEO_EXTENSIONS = setOf(
    "mp4", "mkv", "mov", "avi", "wmv", "flv", "webm", "m4v",
    "mpg", "mpeg", "3gp", "3g2", "ogv", "vob", "ts", "m2ts",
    "mts", "mxf", "rm", "rmvb", "asf", "divx", "f4v", "swf"
)

private val VIDEO_MIME_PREFIXES = setOf("video/")

fun isVideoFile(mimeType: String, fileName: String): Boolean {
    if (mimeType.isNotEmpty() && VIDEO_MIME_PREFIXES.any { mimeType.startsWith(it) }) return true
    val ext = fileName.substringAfterLast('.', "").lowercase()
    return ext in VIDEO_EXTENSIONS
}
