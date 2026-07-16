package zhiqiu.app.fileobservers.ui.screen.nativeeditor

import zhiqiu.app.fileobservers.ui.screen.nativeeditor.components.PerformanceMetrics

/**
 * 大文件警告信息
 */
data class LargeFileWarning(
    val filePath: String,
    val fileSize: Long,
)

/**
 * 编辑器不可变状态快照。
 *
 * 聚合全部 UI 状态（文本、光标、选区、语言、主题、搜索、撤销/重做等）。
 * 由 [NativeEditorViewModel] 通过 [androidx.compose.runtime.State] 暴露给 UI，
 * 文本以 [ILineBuffer] 承载，光标/选区等配置一并经此处传递。
 */
data class NativeEditorState(
    val content: ILineBuffer,
    val cursorLine: Int = 0,
    val cursorColumn: Int = 0,
    val language: EditorLanguage = EditorLanguage.PlainText,
    val isModified: Boolean = false,
    // 加载/保存时的基线内容：用于精确判断当前内容是否相对已保存文件发生改动
    val originalText: String = "",
    val fontSize: Int = 14,
    val tabSize: Int = 4,
    val isWordWrap: Boolean = false,
    val searchQuery: String = "",
    val searchMatches: List<IntRange> = emptyList(),
    val isSearchOpen: Boolean = false,
    val replaceQuery: String = "",
    val isReplaceExpanded: Boolean = false,
    val isCaseSensitive: Boolean = false,
    val isWholeWord: Boolean = false,
    val isRegex: Boolean = false,
    val searchCurrentIndex: Int = 0,
    val isLoading: Boolean = false,
    val error: String? = null,
    val fileName: String = "",
    val filePath: String = "",
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val performanceMetrics: PerformanceMetrics = PerformanceMetrics(),
    val highlightVersion: Int = 0,
    val selection: SelectionRange? = null,
    val isReadOnly: Boolean = false,
    val rightGutterDp: Float = 160f,
    val performanceMode: PerformanceMode = PerformanceMode.FULL,
    // 大文件警告对话框状态
    val showLargeFileWarning: LargeFileWarning? = null,
)
