package zhiqiu.app.fileobservers.core.util

import zhiqiu.app.fileobservers.domain.model.FileInfo

/**
 * 深度搜索进度（供 UI 展示）。
 *
 * @param scanned 已扫描文件/条目数
 * @param found 已命中数
 * @param currentPath 当前正在扫描的路径（节流更新，可为 null）
 * @param contentUnsupported 当前范围不支持内容搜索（如 ISO 压缩包），一旦为 true 保持到本次搜索结束
 */
data class DeepSearchProgress(
    val scanned: Int = 0,
    val found: Int = 0,
    val currentPath: String? = null,
    val contentUnsupported: Boolean = false
)

/** 搜索范围，由活动窗口决定。 */
sealed interface SearchScope {
    data class Local(val rootDir: String) : SearchScope
    data class Archive(val archivePath: String, val password: String?) : SearchScope
    /** FTP 走缓存文件名列表，不支持内容搜索。 */
    data class FtpCached(val cachedFiles: List<FileInfo>) : SearchScope
}

/** 统一搜索请求。 */
data class SearchRequest(
    val scope: SearchScope,
    val nameQuery: String = "",
    val caseSensitive: Boolean = false,
    val useRegex: Boolean = false,
    val contentQuery: String? = null,
    val onlyTextFiles: Boolean = true,
    val maxFileSizeBytes: Long = 16L * 1024 * 1024,
    val maxResults: Int = 500
)
