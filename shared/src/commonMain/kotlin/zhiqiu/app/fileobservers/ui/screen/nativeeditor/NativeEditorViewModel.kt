package zhiqiu.app.fileobservers.ui.screen.nativeeditor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.yield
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

    // 后台渐进高亮任务（可见行优先），任何新的全量重建都会先取消它
    private var highlightJob: Job? = null

    fun onEvent(event: NativeEditorEvent) {
        when (event) {
            is NativeEditorEvent.ContentChanged -> handleContentChanged(event.newText)
            is NativeEditorEvent.LineContentChanged ->
                    handleLineContentChanged(event.lineIndex, event.newLineText)
            is NativeEditorEvent.CursorMoved -> handleCursorMoved(event.line, event.column)
            is NativeEditorEvent.EnterPressed -> handleEnterKey(event.line, event.column)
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
            is NativeEditorEvent.SelectWord -> handleSelectWord(event.line, event.col)
            is NativeEditorEvent.SelectionHandleDragged ->
                    handleSelectionHandleDragged(
                            event.anchorLine,
                            event.anchorCol,
                            event.dragLine,
                            event.dragCol
                    )
            is NativeEditorEvent.SelectionCleared -> handleSelectionCleared()
            is NativeEditorEvent.ToggleReadOnly -> handleToggleReadOnly()
        }
    }

    private fun handleContentChanged(newText: String) {
        highlightJob?.cancel()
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

    /**
     * 回车拆行：在 [column] 处把当前行一分为二，左半留在原行、右半成为新的一行，
     * 光标下移新行行首。同时重算高亮（结构性变更后全量重建缓存）。
     */
    private fun handleEnterKey(line: Int, column: Int) {
        val currentState = _state.value
        val lines = currentState.content.getLines()
        if (line < 0 || line >= lines.size) return
        undoManager.pushState(currentState.content.getText())
        val current = lines[line]
        val col = column.coerceIn(0, current.length)
        val left = current.substring(0, col)
        val right = current.substring(col)
        currentState.content.setLine(line, left)
        currentState.content.insertLine(line + 1, right)
        val newLines = currentState.content.getLines()
        highlightCache.rebuild(newLines)
        _state.value =
                currentState.copy(
                        cursorLine = line + 1,
                        cursorColumn = 0,
                        isModified = true,
                        highlightVersion = currentState.highlightVersion + 1
                )
    }

    private fun handleLanguageChanged(language: EditorLanguage) {
        highlightJob?.cancel()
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
        highlightJob?.cancel()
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
        highlightJob?.cancel()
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
                val (text, language, newContent) =
                        withContext(Dispatchers.IO) {
                            val t =
                                    fileSystem.source(path.toPath()).buffer().use { it.readUtf8() }
                            val lang = EditorLanguage.fromExtension(path.substringAfterLast('.', ""))
                            val nc = LineBuffer(t)
                            Triple(t, lang, nc)
                        }
                // 高亮器就位后先占位，立即显示文本（无高亮），再后台渐进上色，
                // 避免大文件一次性 tokenize 阻塞首屏
                highlighter = RegexSyntaxHighlighter(HighlightRules.forLanguage(language))
                highlightCache.setHighlighter(highlighter)
                val lines = newContent.getLines()
                highlightCache.prefill(lines)
                _state.value =
                        NativeEditorState(
                                content = newContent,
                                language = language,
                                isLoading = false,
                                fileName = path.substringAfterLast('/').substringAfterLast('\\')
                        )
                undoManager.pushState(text)
                startIncrementalHighlight(lines)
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
        val newSel =
                SelectionRange(current.startLine, current.startCol, line, col).normalize()
        // 无变化则跳过状态拷贝，避免拖动时每帧冗余重组（优化卡顿）
        if (newSel == current.normalize() &&
                        _state.value.cursorLine == line &&
                        _state.value.cursorColumn == col
        ) {
            return
        }
        _state.value =
                _state.value.copy(
                        selection = newSel,
                        // 光标跟随活动端（拖拽扩展的终点），保证插入符与水滴末端一致
                        cursorLine = line,
                        cursorColumn = col
                )
    }

    /**
     * 长按选词：选中 [col] 处的完整单词并把光标置于词尾；
     * 若该处不在任何单词内（空白/标点），则不创建选区，仅将光标定位到该处。
     */
    private fun handleSelectWord(line: Int, col: Int) {
        val lines = _state.value.content.getLines()
        val text = lines.getOrNull(line) ?: return
        val range = WordBoundary.wordRangeAt(text, col)
        _state.value =
                if (range == null) {
                    _state.value.copy(
                            selection = null,
                            cursorLine = line,
                            cursorColumn = col.coerceIn(0, text.length)
                    )
                } else {
                    _state.value.copy(
                            selection = SelectionRange(line, range.first, line, range.second),
                            cursorLine = line,
                            cursorColumn = range.second
                    )
                }
    }

    /**
     * 选区手柄拖拽：保持锚点（未被拖拽的一端）不动，用拖拽端更新选区并 [normalize] 规整，
     * 光标跟随拖拽端。越过锚点时 normalize 保证起点仍在终点之前。
     */
    private fun handleSelectionHandleDragged(
            anchorLine: Int,
            anchorCol: Int,
            dragLine: Int,
            dragCol: Int
    ) {
        val sel = SelectionRange(anchorLine, anchorCol, dragLine, dragCol).normalize()
        val cur = _state.value.selection
        // 无变化则跳过状态拷贝，避免拖动时每帧冗余重组（优化卡顿）
        if (cur == sel &&
                        _state.value.cursorLine == dragLine &&
                        _state.value.cursorColumn == dragCol
        ) {
            return
        }
        _state.value =
                _state.value.copy(
                        selection = sel,
                        cursorLine = dragLine,
                        cursorColumn = dragCol
                )
    }

    private fun handleSelectionCleared() {
        _state.value = _state.value.copy(selection = null)
    }

    private fun handleToggleReadOnly() {
        _state.value = _state.value.copy(isReadOnly = !_state.value.isReadOnly)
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
                highlightCache.setHighlighter(highlighter)
                val lines = newContent.getLines()
                highlightCache.prefill(lines)
                _state.value =
                        NativeEditorState(
                                content = newContent,
                                language = language,
                                isLoading = false,
                                fileName = fileName,
                                performanceMetrics = metrics
                        )
                undoManager.pushState(content)
                startIncrementalHighlight(lines)
            } catch (e: Exception) {
                _state.value = _state.value.copy(isLoading = false, error = "加载文件失败: ${e.message}")
            }
        }
    }

    /**
     * 后台分块渐进高亮：先覆盖前部窗口，再补齐全文，每块完成即刷新可见区，
     * 避免大文件首屏长时间转圈。进行中的任务会被新的加载/重建通过代际(generation)及时停止。
     */
    private fun startIncrementalHighlight(lines: List<String>) {
        val previous = highlightJob
        highlightJob = viewModelScope.launch(Dispatchers.Default) {
            previous?.cancelAndJoin()
            if (!isActive) return@launch
            val expectedGen = highlightCache.generation
            val total = lines.size
            var from = 0
            val chunk = 2000
            while (from < total) {
                if (!isActive) break
                val to = (from + chunk).coerceAtMost(total)
                val result = highlightCache.tokenizeRange(from, to, lines, expectedGen)
                if (result == null) break
                from = to
                _state.value =
                        _state.value.copy(
                                highlightVersion = _state.value.highlightVersion + 1
                        )
                yield()
            }
        }
    }
}
