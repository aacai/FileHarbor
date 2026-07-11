package zhiqiu.app.fileobservers.ui.screen.nativeeditor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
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

    private var highlighter: SyntaxHighlighter =
            createSyntaxHighlighter(EditorLanguage.PlainText)
    val highlightCache: HighlightCache = HighlightCache(highlighter)

    // 后台渐进高亮任务（可见行优先），任何新的全量重建都会先取消它
    private var highlightJob: Job? = null

    fun onEvent(event: NativeEditorEvent) {
        // 统一异常捕获：任何同步 handler 抛出的异常都不再直接崩溃进程，
        // 而是降级并把「异常类型 + 消息 + 精简堆栈」暴露到 UI，方便定位与上报。
        try {
            dispatchEvent(event)
        } catch (t: Throwable) {
            reportError(event::class.simpleName ?: "Unknown", t)
        }
    }

    private fun dispatchEvent(event: NativeEditorEvent) {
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
            is NativeEditorEvent.DismissError -> _state.value = _state.value.copy(error = null)
        }
    }

    /** 统一错误上报：把异常信息（类型 + 消息 + 前几行堆栈）写入 state.error，供 UI 展示。 */
    private fun reportError(where: String, t: Throwable) {
        val trace = t.stackTraceToString().lineSequence().take(6).joinToString("\n")
        _state.value =
                _state.value.copy(
                        error = "编辑器异常[$where] ${t::class.simpleName}: ${t.message}\n$trace"
                )
    }

    private fun handleContentChanged(newText: String) {
        highlightJob?.cancel()
        val currentState = _state.value
        val oldText = currentState.content.getText()
        if (oldText == newText) return
        val newContent = LineBuffer(newText)
        highlightCache.rebuild(newContent.getLines())
        undoManager.push(EditOp.ReplaceAll(oldText, newText))
        _state.value =
                currentState.copy(
                        content = newContent,
                        isModified = true,
                        highlightVersion = currentState.highlightVersion + 1
                )
    }

    private fun handleLineContentChanged(lineIndex: Int, newLineText: String) {
        highlightJob?.cancel()
        val currentState = _state.value
        if (lineIndex !in 0 until currentState.content.lineCount) return
        val oldText = currentState.content.getLine(lineIndex)
        if (oldText == newLineText) return
        currentState.content.setLine(lineIndex, newLineText)
        val lines = currentState.content.getLines()
        highlightCache.updateLine(lineIndex, lines)
        // 行级增量：仅记录被替换的那一行，避免每次按键存储整份文件（大文件 OOM 闪退根因）
        undoManager.push(EditOp.Single(lineIndex, oldText, newLineText))
        _state.value =
                currentState.copy(
                        isModified = true,
                        highlightVersion = currentState.highlightVersion + 1
                )
    }

    private fun handleCursorMoved(line: Int, column: Int) {
        val maxCol = _state.value.content.getLines().getOrNull(line)?.length ?: 0
        _state.value = _state.value.copy(
            cursorLine = line.coerceIn(0, (_state.value.content.lineCount - 1).coerceAtLeast(0)),
            cursorColumn = column.coerceIn(0, maxCol)
        )
    }

    /**
     * 回车拆行：在 [column] 处把当前行一分为二，左半留在原行、右半成为新的一行，
     * 光标下移新行行首。同时重算高亮（结构性变更后全量重建缓存）。
     */
    private fun handleEnterKey(line: Int, column: Int) {
        val currentState = _state.value
        val lines = currentState.content.getLines()
        if (line < 0 || line >= lines.size) return
        val current = lines[line]
        val col = column.coerceIn(0, current.length)
        val left = current.substring(0, col)
        val right = current.substring(col)
        currentState.content.setLine(line, left)
        currentState.content.insertLine(line + 1, right)
        val newLines = currentState.content.getLines()
        highlightCache.rebuild(newLines)
        undoManager.push(EditOp.Enter(line, current, left, right))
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
        highlighter = createSyntaxHighlighter(language)
        // 切换语言不再在主线程同步全量 tokenize（大文件会 ANR）。
        // 改为占位 + 后台分块渐进上色，主线程立即返回，避免界面卡死。
        highlightCache.setHighlighter(highlighter)
        val lines = _state.value.content.getLines()
        highlightCache.prefill(lines)
        _state.value =
                _state.value.copy(
                        language = language,
                        highlightVersion = _state.value.highlightVersion + 1
                )
        startIncrementalHighlight(lines)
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
        val op = undoManager.undo() ?: return
        when (op) {
            is EditOp.Single -> {
                currentState.content.setLine(op.lineIndex, op.oldText)
                val lines = currentState.content.getLines()
                highlightCache.updateLine(op.lineIndex, lines)
                _state.value =
                        currentState.copy(
                                isModified = true,
                                highlightVersion = currentState.highlightVersion + 1,
                                cursorLine = op.lineIndex,
                                cursorColumn = op.oldText.length
                        )
            }
            is EditOp.Enter -> {
                currentState.content.setLine(op.lineIndex, op.oldText)
                currentState.content.deleteLine(op.lineIndex + 1)
                val lines = currentState.content.getLines()
                highlightCache.rebuild(lines)
                _state.value =
                        currentState.copy(
                                isModified = true,
                                highlightVersion = currentState.highlightVersion + 1,
                                cursorLine = op.lineIndex,
                                cursorColumn = op.oldText.length
                        )
            }
            is EditOp.ReplaceAll -> {
                val newContent = LineBuffer(op.oldText)
                highlightCache.rebuild(newContent.getLines())
                _state.value =
                        currentState.copy(
                                content = newContent,
                                isModified = true,
                                highlightVersion = currentState.highlightVersion + 1
                        )
            }
        }
    }

    private fun handleRedo() {
        highlightJob?.cancel()
        val currentState = _state.value
        val op = undoManager.redo() ?: return
        when (op) {
            is EditOp.Single -> {
                currentState.content.setLine(op.lineIndex, op.newText)
                val lines = currentState.content.getLines()
                highlightCache.updateLine(op.lineIndex, lines)
                _state.value =
                        currentState.copy(
                                isModified = true,
                                highlightVersion = currentState.highlightVersion + 1,
                                cursorLine = op.lineIndex,
                                cursorColumn = op.newText.length
                        )
            }
            is EditOp.Enter -> {
                currentState.content.setLine(op.lineIndex, op.left)
                currentState.content.insertLine(op.lineIndex + 1, op.right)
                val lines = currentState.content.getLines()
                highlightCache.rebuild(lines)
                _state.value =
                        currentState.copy(
                                isModified = true,
                                highlightVersion = currentState.highlightVersion + 1,
                                cursorLine = op.lineIndex + 1,
                                cursorColumn = op.right.length
                        )
            }
            is EditOp.ReplaceAll -> {
                val newContent = LineBuffer(op.newText)
                highlightCache.rebuild(newContent.getLines())
                _state.value =
                        currentState.copy(
                                content = newContent,
                                isModified = true,
                                highlightVersion = currentState.highlightVersion + 1
                        )
            }
        }
    }

    private fun handleLoadFile(path: String) {
        viewModelScope.launch(GlobalCrashState.handler) {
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
                highlighter = createSyntaxHighlighter(language)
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
                undoManager.clear()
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
        viewModelScope.launch(GlobalCrashState.handler) {
            _state.value = _state.value.copy(isLoading = true, error = null)
            try {
                val (content, metrics) = measureLoadPerformance(url)
                if (content == null) {
                    _state.value = _state.value.copy(isLoading = false, error = "下载文件失败")
                    return@launch
                }
                val language = EditorLanguage.fromExtension(fileName.substringAfterLast('.', ""))
                val newContent = LineBuffer(content)
                highlighter = createSyntaxHighlighter(language)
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
                undoManager.clear()
                startIncrementalHighlight(lines)
            } catch (e: Exception) {
                _state.value = _state.value.copy(isLoading = false, error = "加载文件失败: ${e.message}")
            }
        }
    }

    /**
     * 分块渐进高亮：把整份文件的 tokenize 拆成小块，每块之间 yield() 让出主线程，
     * 避免大文件一次性 tokenize 阻塞首屏（切换语言 / 加载大文件的 ANR 根因）。
     *
     * 关键：本任务运行在 viewModelScope 默认的主线程调度器上（而非后台线程）。
     * HighlightCache 的 token 列表会被主线程的渲染（getAnnotatedLine）、输入（updateLine）
     * 以及本任务同时访问；若放在后台线程，就会与主线程并发读写同一个 ArrayList，
     * 造成结构性并发修改 → 索引越界 / substring 越界 → 崩溃（这正是「切换语言崩溃」
     * 和「Java 预览时输入崩溃」的真正根因）。改为单线程 + 分块 yield 后，
     * 三者严格串行执行，从根上消除数据竞争，同时靠 yield 保持界面流畅、不 ANR。
     * 进行中的任务会被新的加载/重建通过代际(generation)及时停止。
     */
    private fun startIncrementalHighlight(lines: List<String>) {
        val previous = highlightJob
        highlightJob = viewModelScope.launch(GlobalCrashState.handler) {
            try {
                previous?.cancelAndJoin()
                if (!isActive) return@launch
                val expectedGen = highlightCache.generation
                val total = lines.size
                var from = 0
                // 单线程分块：块偏小以缩短每次占用主线程的时长，靠帧间 yield 累进上色
                val chunk = 600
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
            } catch (c: CancellationException) {
                throw c
            } catch (t: Throwable) {
                // 后台高亮异常不影响文本可用性：降级为无高亮，并上报错误供定位
                reportError("IncrementalHighlight", t)
            }
        }
    }
}
