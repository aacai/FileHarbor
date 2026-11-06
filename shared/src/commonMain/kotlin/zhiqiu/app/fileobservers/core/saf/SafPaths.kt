package zhiqiu.app.fileobservers.core.saf

import zhiqiu.app.fileobservers.domain.model.FileInfo

/** content:// Document Tree / Document URI（Android SAF）。 */
fun isSafPath(path: String): Boolean =
    path.startsWith("content://", ignoreCase = true)

/** 从 document URI 取出可读文件名（解码 %2F / %3A）。 */
fun safDisplayName(path: String): String {
    val last = path.substringAfterLast('/').substringBefore('?')
    val decoded =
        last
            .replace("%2F", "/", ignoreCase = true)
            .replace("%3A", ":", ignoreCase = true)
            .replace("+", " ")
    return decoded.substringAfterLast('/').substringAfterLast(':').ifBlank { last }
}

expect fun getPersistedSafTreeUri(): String?

expect fun hasSafTreeAccess(): Boolean

expect fun scanSafDirectory(path: String): List<FileInfo>

expect fun getSafParentPath(path: String): String?

expect fun deleteSafPath(path: String): Boolean

/** 成功返回新 document URI 字符串，失败返回 null。 */
expect fun renameSafPath(path: String, newName: String): String?
