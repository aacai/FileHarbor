package zhiqiu.app.fileobservers.ui.screen.finder.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import zhiqiu.app.fileobservers.core.util.FileTypeUtils.isArchiveFile
import zhiqiu.app.fileobservers.domain.model.FileInfo

/**
 * 文件类型 → 图标 / 着色 / 中文标签 的映射，被分栏视图与列表视图共用。
 */

internal fun fileKindIcon(file: FileInfo): androidx.compose.ui.graphics.vector.ImageVector {
    val name = file.name.lowercase()
    return when {
        file.isDirectory -> Icons.Default.Folder
        isArchiveFile(name) -> Icons.Default.FolderZip
        name.endsWith(".png") || name.endsWith(".jpg") || name.endsWith(".jpeg") ||
            name.endsWith(".gif") || name.endsWith(".webp") || name.endsWith(".bmp") -> Icons.Default.Image
        name.endsWith(".mp4") || name.endsWith(".mkv") || name.endsWith(".avi") ||
            name.endsWith(".mov") || name.endsWith(".3gp") -> Icons.Default.Movie
        name.endsWith(".mp3") || name.endsWith(".wav") || name.endsWith(".flac") ||
            name.endsWith(".ogg") || name.endsWith(".m4a") -> Icons.Default.MusicNote
        else -> Icons.Default.Description
    }
}

@Composable
internal fun fileKindTint(file: FileInfo): Color {
    return if (file.isDirectory) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
}

internal fun fileKindLabel(file: FileInfo): String {
    if (file.isDirectory) return "文件夹"
    val name = file.name.lowercase()
    val ext = name.substringAfterLast('.', "")
    return when {
        isArchiveFile(name) -> "压缩包"
        ext.isEmpty() -> "文件"
        ext == "apk" -> "APK 安装包"
        ext == "dex" -> "DEX 文件"
        ext == "so" -> "共享库"
        ext == "xml" -> "XML 文档"
        ext == "json" -> "JSON 文档"
        ext == "md" -> "Markdown"
        ext == "txt" -> "纯文本"
        ext in setOf("png", "jpg", "jpeg", "gif", "webp", "bmp") -> "图像"
        ext in setOf("mp4", "mkv", "avi", "mov", "3gp") -> "视频"
        ext in setOf("mp3", "wav", "flac", "ogg", "m4a") -> "音频"
        ext == "arsc" -> "资源表"
        ext == "jks" || ext == "keystore" || ext == "bks" -> "密钥库"
        ext == "pk8" -> "私钥"
        else -> "${ext.uppercase()} 文件"
    }
}
