package zhiqiu.app.fileharbor.core.util

import zhiqiu.app.fileharbor.domain.model.FileInfo
import kotlinx.serialization.Serializable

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

/** 本次深度搜索用于在打开的文档中自动高亮并定位的关键词与匹配选项。 */
data class DeepSearchHighlight(
    val query: String,
    val caseSensitive: Boolean = false,
    val useRegex: Boolean = false,
)

/** Serializable search form. It intentionally contains no credentials or live results. */
@Serializable
data class SearchCriteria(
    val nameQuery: String = "",
    val caseSensitive: Boolean = false,
    val useRegex: Boolean = false,
    val contentQuery: String = "",
    val onlyTextFiles: Boolean = true,
    /** null means follow the panel that starts the search. */
    val scopeRoot: String? = null,
)

@Serializable
data class SavedSearch(
    val name: String,
    val criteria: SearchCriteria,
    val createdAt: Long,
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
