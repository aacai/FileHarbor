package zhiqiu.app.fileobservers.ui.screen.nativeeditor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.Path.Companion.toPath
import okio.buffer

class NativeEditorViewModel : ViewModel() {
    private val _state = MutableStateFlow(NativeEditorState(content = LineBuffer()))
    val state: StateFlow<NativeEditorState> = _state.asStateFlow()

    private val undoManager = UndoManager()
    private val fileSystem = FileSystem.SYSTEM

    private var highlighter: RegexSyntaxHighlighter =
            RegexSyntaxHighlighter(HighlightRules.forLanguage(EditorLanguage.PlainText))
    val highlightCache: HighlightCache = HighlightCache(highlighter)

    fun onEvent(event: NativeEditorEvent) {
        when (event) {
            is NativeEditorEvent.ContentChanged -> handleContentChanged(event.newText)
            is NativeEditorEvent.LineContentChanged ->
                    handleLineContentChanged(event.lineIndex, event.newLineText)
            is NativeEditorEvent.CursorMoved -> handleCursorMoved(event.line, event.column)
            is NativeEditorEvent.LanguageChanged -> handleLanguageChanged(event.language)
            is NativeEditorEvent.SearchQueryChanged -> handleSearchQueryChanged(event.query)
            is NativeEditorEvent.ToggleWordWrap -> handleToggleWordWrap()
            is NativeEditorEvent.Undo -> handleUndo()
            is NativeEditorEvent.Redo -> handleRedo()
            is NativeEditorEvent.LoadFile -> handleLoadFile(event.path)
            is NativeEditorEvent.LoadFromUrl -> handleLoadFromUrl(event.url, event.fileName)
            is NativeEditorEvent.FontSizeChanged -> handleFontSizeChanged(event.size)
            is NativeEditorEvent.TabSizeChanged -> handleTabSizeChanged(event.size)
            is NativeEditorEvent.SelectionStarted -> handleSelectionStarted(event.line, event.col)
            is NativeEditorEvent.SelectionUpdated -> handleSelectionUpdated(event.line, event.col)
            is NativeEditorEvent.SelectionCleared -> handleSelectionCleared()
        }
    }

    private fun handleContentChanged(newText: String) {
        val currentState = _state.value
        undoManager.pushState(currentState.content.getText())

        val newContent = LineBuffer(newText)
        highlightCache.rebuild(newContent.getLines())
        _state.value =
                currentState.copy(
                        content = newContent,
                        isModified = true,
                        highlightVersion = currentState.highlightVersion + 1
                )
    }

    private fun handleLineContentChanged(lineIndex: Int, newLineText: String) {
        val currentState = _state.value
        undoManager.pushState(currentState.content.getText())
        currentState.content.setLine(lineIndex, newLineText)
        highlightCache.updateLine(lineIndex, currentState.content.getLines())
        _state.value =
                currentState.copy(
                        isModified = true,
                        highlightVersion = currentState.highlightVersion + 1
                )
    }

    private fun handleCursorMoved(line: Int, column: Int) {
        _state.value = _state.value.copy(cursorLine = line, cursorColumn = column)
    }

    private fun handleLanguageChanged(language: EditorLanguage) {
        highlighter = RegexSyntaxHighlighter(HighlightRules.forLanguage(language))
        highlightCache.resetHighlighter(highlighter, _state.value.content.getLines())
        _state.value =
                _state.value.copy(
                        language = language,
                        highlightVersion = _state.value.highlightVersion + 1
                )
    }

    private fun handleSearchQueryChanged(query: String) {
        val matches =
                if (query.isEmpty()) {
                    emptyList()
                } else {
                    findMatches(query)
                }
        _state.value = _state.value.copy(searchQuery = query, searchMatches = matches)
    }

    private fun findMatches(query: String): List<IntRange> {
        val text = _state.value.content.getText()
        val matches = mutableListOf<IntRange>()
        var startIndex = 0
        while (true) {
            val index = text.indexOf(query, startIndex, ignoreCase = false)
            if (index == -1) break
            matches.add(index until index + query.length)
            startIndex = index + 1
        }
        return matches
    }

    private fun handleToggleWordWrap() {
        _state.value = _state.value.copy(isWordWrap = !_state.value.isWordWrap)
    }

    private fun handleUndo() {
        val currentState = _state.value
        val previousText = undoManager.undo(currentState.content.getText()) ?: return
        val newContent = LineBuffer(previousText)
        highlightCache.rebuild(newContent.getLines())
        _state.value =
                currentState.copy(
                        content = newContent,
                        isModified = true,
                        highlightVersion = currentState.highlightVersion + 1
                )
    }

    private fun handleRedo() {
        val currentState = _state.value
        val nextText = undoManager.redo(currentState.content.getText()) ?: return
        val newContent = LineBuffer(nextText)
        highlightCache.rebuild(newContent.getLines())
        _state.value =
                currentState.copy(
                        content = newContent,
                        isModified = true,
                        highlightVersion = currentState.highlightVersion + 1
                )
    }

    private fun handleLoadFile(path: String) {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null)
            try {
                val text =
                        withContext(Dispatchers.IO) {
                            fileSystem.source(path.toPath()).buffer().use { it.readUtf8() }
                        }
                val language = EditorLanguage.fromExtension(path.substringAfterLast('.', ""))
                val newContent = LineBuffer(text)
                highlighter = RegexSyntaxHighlighter(HighlightRules.forLanguage(language))
                highlightCache.resetHighlighter(highlighter, newContent.getLines())
                _state.value =
                        NativeEditorState(
                                content = newContent,
                                language = language,
                                isLoading = false,
                                fileName = path.substringAfterLast('/').substringAfterLast('\\')
                        )
                undoManager.pushState(text)
            } catch (e: Exception) {
                _state.value = _state.value.copy(isLoading = false, error = "加载文件失败: ${e.message}")
            }
        }
    }

    private fun handleFontSizeChanged(size: Int) {
        _state.value = _state.value.copy(fontSize = size)
    }

    private fun handleTabSizeChanged(size: Int) {
        _state.value = _state.value.copy(tabSize = size)
    }

    private fun handleSelectionStarted(line: Int, col: Int) {
        _state.value =
                _state.value.copy(selection = SelectionRange(line, col, line, col))
    }

    private fun handleSelectionUpdated(line: Int, col: Int) {
        val current = _state.value.selection ?: return
        _state.value =
                _state.value.copy(
                        selection =
                                SelectionRange(current.startLine, current.startCol, line, col)
                                        .normalize()
                )
    }

    private fun handleSelectionCleared() {
        _state.value = _state.value.copy(selection = null)
    }

    private fun handleLoadFromUrl(url: String, fileName: String) {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null)
            try {
                val (content, metrics) = measureLoadPerformance(url)
                if (content == null) {
                    _state.value = _state.value.copy(isLoading = false, error = "下载文件失败")
                    return@launch
                }
                val language = EditorLanguage.fromExtension(fileName.substringAfterLast('.', ""))
                val newContent = LineBuffer(content)
                highlighter = RegexSyntaxHighlighter(HighlightRules.forLanguage(language))
                highlightCache.resetHighlighter(highlighter, newContent.getLines())
                _state.value =
                        NativeEditorState(
                                content = newContent,
                                language = language,
                                isLoading = false,
                                fileName = fileName,
                                performanceMetrics = metrics
                        )
                undoManager.pushState(content)
            } catch (e: Exception) {
                _state.value = _state.value.copy(isLoading = false, error = "加载文件失败: ${e.message}")
            }
        }
    }
}
