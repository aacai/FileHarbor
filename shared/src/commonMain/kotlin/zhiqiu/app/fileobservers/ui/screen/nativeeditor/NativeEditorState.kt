package zhiqiu.app.fileobservers.ui.screen.nativeeditor

import zhiqiu.app.fileobservers.ui.screen.nativeeditor.components.PerformanceMetrics

data class NativeEditorState(
        val content: LineBuffer,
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
        val rightGutterDp: Float = 160f
)
