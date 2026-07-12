package zhiqiu.app.fileobservers.ui.screen.nativeeditor

data class NativeEditorState(
        val content: LineBuffer,
        val cursorLine: Int = 0,
        val cursorColumn: Int = 0,
        val language: EditorLanguage = EditorLanguage.PlainText,
        val isModified: Boolean = false,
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
