package zhiqiu.app.fileobservers.core.saf

import zhiqiu.app.fileobservers.domain.model.FileInfo

/** content:// Document Tree / Document URI（Android SAF）。 */
fun isSafPath(path: String): Boolean =
    path.startsWith("content://", ignoreCase = true)

/**
 * Android 11+ 受限目录：`Android/data`、`Android/obb`（含包名子目录）。
 * 这类路径通常必须走 SAF，不能靠普通 File API。
 */
fun isRestrictedAndroidStoragePath(path: String): Boolean {
    if (isSafPath(path)) return false
    val n = path.replace('\\', '/').trimEnd('/')
    val lower = n.lowercase()
    return lower.contains("/android/data") || lower.contains("/android/obb")
}

/** 取受限根：`…/Android/data` 或 `…/Android/obb`；非受限则原样返回。 */
fun restrictedAndroidStorageRoot(path: String): String {
    val n = path.replace('\\', '/').trimEnd('/')
    val lower = n.lowercase()
    for (marker in listOf("/android/data", "/android/obb")) {
        val i = lower.indexOf(marker)
        if (i >= 0) return n.substring(0, i + marker.length)
    }
    return n
}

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

/**
 * 若已有覆盖 [filePath] 的 SAF 树授权，返回可浏览的 content:// URI；否则 null。
 * 桌面端恒为 null。
 */
expect fun resolveSafUriForFilePath(filePath: String): String?

/** 打开系统选目录时的初始 URI（可能为 null）。 */
expect fun buildSafInitialUriForPath(filePath: String): String?

/**
 * Android 11+ 进入受限目录且尚无覆盖授权时为 true。
 * 桌面端恒 false。
 */
expect fun needsSafAuthorization(filePath: String): Boolean

/**
 * 持久化用户为 [filePath] 选中的文档树，并返回应 navigateTo 的 content://。
 * [asDefaultRoot] 为 true 时同时更新应用默认 SAF 根（启动 Gate 用）。
 */
expect fun persistSafTreeForFilePath(
    filePath: String,
    treeUri: String,
    asDefaultRoot: Boolean = false,
): String?
