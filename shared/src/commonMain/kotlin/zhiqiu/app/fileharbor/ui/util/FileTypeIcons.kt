package zhiqiu.app.fileharbor.ui.util

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.ui.graphics.vector.ImageVector
import zhiqiu.app.fileharbor.core.util.FileTypeUtils
import zhiqiu.app.fileharbor.core.util.isAudioFile
import zhiqiu.app.fileharbor.core.util.isImageFile
import zhiqiu.app.fileharbor.core.util.isVideoFile
import zhiqiu.app.fileharbor.domain.model.FileInfo

/**
 * 文件类型 → 矢量图标的统一映射入口。
 *
 * 所有「按文件类型取图标」的场景（文件列表、操作菜单、搜索结果、搜索范围、目录选择器等）
 * 都应通过 [iconFor] 获取，避免各处手写 `if (isDirectory) Folder else Description` 造成不一致。
 *
 * 注意：本对象只负责**类型矢量图标**，与应用图标/缩略图（APK/HAP/.app 的 ImageBitmap，
 * 见 `AppIconRepository`）是两条正交链路；后者由 `FileThumbnail` 优先展示，失败时回退到本映射。
 *
 * 扩展方式：在 [RULES] 中按「先特化、后泛化」的顺序追加 [IconRule]；规则按序匹配，
 * 首个命中者生效，未命中返回 [DEFAULT_ICON]。新增类型时放在通用规则（如压缩包、文本）之前。
 */
object FileTypeIcons {
    private val ANDROID_MIME = "application/vnd.android.package-archive"
    private val HAP_MIME = "application/vnd.harmonyos.hap"

    private data class IconRule(
        val icon: ImageVector,
        val matches: (name: String, mimeType: String, isDirectory: Boolean) -> Boolean,
    )

    /** 有序规则表：先特化后泛化，新增类型请插在通用规则之前。 */
    private val RULES = listOf(
        IconRule(Icons.Default.Folder) { _, _, isDir -> isDir },
        IconRule(Icons.Default.Android) { name, mime, _ ->
            FileTypeUtils.isApkFile(name) || mime == ANDROID_MIME
        },
        IconRule(Icons.Default.Apps) { name, mime, _ ->
            FileTypeUtils.isHapFile(name) || mime == HAP_MIME
        },
        IconRule(Icons.Default.Code) { name, _, _ -> FileTypeUtils.isAbcFile(name) },
        IconRule(Icons.Default.Image) { name, mime, _ -> isImageFile(mime, name) },
        IconRule(Icons.Default.Movie) { name, mime, _ -> isVideoFile(mime, name) },
        IconRule(Icons.Default.MusicNote) { name, mime, _ -> isAudioFile(mime, name) },
        IconRule(Icons.Default.FolderZip) { name, _, _ -> FileTypeUtils.isArchiveFile(name) },
    )

    private val DEFAULT_ICON: ImageVector = Icons.Default.Description

    /** 按文件信息取图标。 */
    fun iconFor(file: FileInfo): ImageVector = iconFor(file.name, file.mimeType, file.isDirectory)

    /** 按文件名 / MIME / 是否目录取图标；用于只有名称的场景（如搜索范围条目、目录选择器）。 */
    fun iconFor(name: String, mimeType: String = "", isDirectory: Boolean = false): ImageVector {
        for (rule in RULES) {
            if (rule.matches(name, mimeType, isDirectory)) return rule.icon
        }
        return DEFAULT_ICON
    }
}
