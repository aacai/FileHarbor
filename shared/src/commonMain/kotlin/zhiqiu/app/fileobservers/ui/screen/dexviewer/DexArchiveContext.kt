package zhiqiu.app.fileobservers.ui.screen.dexviewer

import kotlinx.serialization.Serializable

/**
 * 从压缩包/APK 预览 DEX 时的上下文，用于退出时将修改写回压缩包。
 * @param dexEntryPaths DEX 临时文件绝对路径 → 压缩包内 entry 路径
 */
@Serializable
data class DexArchiveContext(
    val archivePath: String,
    val dexEntryPaths: Map<String, String>
)
