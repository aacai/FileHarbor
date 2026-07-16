package zhiqiu.app.fileobservers.ui.screen.nativeeditor

/** 搜索选项：区分大小写 / 全词匹配 / 正则表达式 */
enum class SearchOption {
    CASE,
    WHOLE_WORD,
    REGEX,
}

sealed interface NativeEditorEvent {
    data class ContentChanged(
        val newText: String,
    ) : NativeEditorEvent

    data class LineContentChanged(
        val lineIndex: Int,
        val newLineText: String,
    ) : NativeEditorEvent

    data class CursorMoved(
        val line: Int,
        val column: Int,
    ) : NativeEditorEvent

    data class EnterPressed(
        val line: Int,
        val column: Int,
    ) : NativeEditorEvent

    data class LanguageChanged(
        val language: EditorLanguage,
    ) : NativeEditorEvent

    data class SearchQueryChanged(
        val query: String,
    ) : NativeEditorEvent

    data object ToggleWordWrap : NativeEditorEvent

    data object Undo : NativeEditorEvent

    data object Redo : NativeEditorEvent

    data class LoadFile(
        val path: String,
    ) : NativeEditorEvent

    data class LoadFromUrl(
        val url: String,
        val fileName: String,
    ) : NativeEditorEvent

    data class FontSizeChanged(
        val size: Int,
    ) : NativeEditorEvent

    data class TabSizeChanged(
        val size: Int,
    ) : NativeEditorEvent

    data class SelectionStarted(
        val line: Int,
        val col: Int,
    ) : NativeEditorEvent

    data class SelectionUpdated(
        val line: Int,
        val col: Int,
    ) : NativeEditorEvent

    data class SelectWord(
        val line: Int,
        val col: Int,
    ) : NativeEditorEvent

    data class SelectionHandleDragged(
        val anchorLine: Int,
        val anchorCol: Int,
        val dragLine: Int,
        val dragCol: Int,
    ) : NativeEditorEvent

    data object SelectionCleared : NativeEditorEvent

    data object SelectAll : NativeEditorEvent

    data class SelectLine(
        val line: Int,
    ) : NativeEditorEvent

    data object ToggleReadOnly : NativeEditorEvent

    // ---- 搜索 / 替换 ----
    data object OpenSearch : NativeEditorEvent
    data object CloseSearch : NativeEditorEvent
    data object ToggleReplace : NativeEditorEvent
    data class ReplaceQueryChanged(val query: String) : NativeEditorEvent
    data object SearchNext : NativeEditorEvent
    data object SearchPrev : NativeEditorEvent
    data object ReplaceNext : NativeEditorEvent
    data object ReplaceAll : NativeEditorEvent
    data class SearchOptionToggled(val option: SearchOption) : NativeEditorEvent

    // ---- 跳转行 ----
    data class GoToLine(val line: Int) : NativeEditorEvent

    data object DismissError : NativeEditorEvent

    data object Save : NativeEditorEvent

    data object CutSelection : NativeEditorEvent

    data object CutCurrentLine : NativeEditorEvent

    data class PasteSelection(
        val text: String,
    ) : NativeEditorEvent

    /** 确认加载大文件 */
    data object ConfirmLoadLargeFile : NativeEditorEvent

    /** 取消加载大文件 */
    data object CancelLoadLargeFile : NativeEditorEvent
}
