package zhiqiu.app.fileharbor.core.util

import androidx.compose.ui.graphics.ImageBitmap

/**
 * 目录的应用图标提取。
 * - macOS `.app` 包：解析 Contents/Resources 里的 icns/png
 * - Android/data/<包名> 目录：用 PackageManager 取已安装应用图标
 * 桌面端无 PackageManager，Android 端无 .app 包，故按平台 expect/actual 实现。
 */
internal expect fun extractAppBundleIcon(appPath: String): ImageBitmap?

internal expect fun extractInstalledAppIcon(packageName: String): ImageBitmap?

/** 是否 macOS 应用包目录 */
internal fun isAppBundleName(name: String): Boolean =
    name.endsWith(".app", ignoreCase = true)

/**
 * 从路径中提取 Android/data/<包名> 的包名。
 * 只取 Android/data（或 Android/obb）的下一级，且做基础包名格式校验。
 */
internal fun packageNameFromAndroidDataPath(path: String): String? {
    val normalized = path.replace('\\', '/').trimEnd('/')
    val marker = "/android/data/"
    val lower = normalized.lowercase()
    val idx = lower.lastIndexOf(marker)
    if (idx < 0) return null
    val rest = normalized.substring(idx + marker.length)
    val packageName = rest.substringBefore('/')
    if (packageName.isEmpty()) return null
    // 包名基本格式：点分隔的标识符，每段以字母开头
    val valid = packageName.split('.').all { segment ->
        segment.isNotEmpty() &&
            segment.first().isLetter() &&
            segment.all { it.isLetterOrDigit() || it == '_' }
    }
    return if (valid) packageName else null
}
