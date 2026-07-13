package zhiqiu.app.fileobservers.ui.screen.nativeeditor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.yield
import kotlinx.coroutines.delay
import okio.FileSystem
import okio.Path.Companion.toPath
import okio.buffer
import zhiqiu.app.fileobservers.core.ftp.FtpFileResolver
import zhiqiu.app.fileobservers.ui.screen.nativeeditor.components.GlobalCrashState
import zhiqiu.app.fileobservers.ui.screen.nativeeditor.components.measureLoadPerformance

class NativeEditorViewModel(
        // 后台计算调度器（全文本搜索等），默认 Dispatchers.Default；测试可注入以确定性等待
        private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default
) : ViewModel() {
    private val _state = MutableStateFlow(NativeEditorState(content = LineBuffer()))
    val state: StateFlow<NativeEditorState> = _state.asStateFlow()

    // 轻量 UI 事件（保存结果等提示），由界面收集后展示 Toast
    private val _uiEvents = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val uiEvents: SharedFlow<String> = _uiEvents.asSharedFlow()

    private val undoManager = UndoManager()
    private val fileSystem = FileSystem.SYSTEM

    // 手指拖选期间冻结的锚点（不被 normalize 换边），避免跨行拖时选区两端对调导致乱跳
    private var selectionGestureAnchor: Pair<Int, Int>? = null

    private var highlighter: SyntaxHighlighter =
            createSyntaxHighlighter(EditorLanguage.PlainText)
    val highlightCache: HighlightCache = HighlightCache(highlighter)

    // 后台渐进高亮任务（可见行优先），任何新的全量重建都会先取消它
    private var highlightJob: Job? = null
    // 搜索任务：输入防抖 + 后台扫描，任何新的搜索都会先取消上一次
    private var searchJob: Job? = null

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
            is NativeEditorEvent.SelectAll -> handleSelectAll()
            is NativeEditorEvent.ToggleReadOnly -> handleToggleReadOnly()
            is NativeEditorEvent.Save -> handleSave()
            is NativeEditorEvent.CutSelection -> handleCutSelection()
            is NativeEditorEvent.CutCurrentLine -> handleCutCurrentLine()
            is NativeEditorEvent.PasteSelection -> handlePasteSelection(event.text)
            is NativeEditorEvent.DismissError -> _state.value = _state.value.copy(error = null)
        }
    }

    /**
     * 判断当前内容是否相对基线（已加载 / 已保存）发生改动。
     * 用内容对比而非依赖 isModified 自身历史值，避免撤销回原始内容后仍残留「未保存」标记。
     */
    private fun isContentModified(state: NativeEditorState = _state.value): Boolean =
            state.content.getText() != state.originalText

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
                        highlightVersion = currentState.highlightVersion + 1,
                        canUndo = undoManager.canUndo,
                        canRedo = undoManager.canRedo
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
                        highlightVersion = currentState.highlightVersion + 1,
                        canUndo = undoManager.canUndo,
                        canRedo = undoManager.canRedo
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
                        highlightVersion = currentState.highlightVersion + 1,
                        canUndo = undoManager.canUndo,
                        canRedo = undoManager.canRedo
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
                        highlightVersion = _state.value.highlightVersion + 1,
                        canUndo = undoManager.canUndo,
                        canRedo = undoManager.canRedo
                )
        startIncrementalHighlight(lines)
    }

    private fun handleSearchQueryChanged(query: String) {
        // 先更新查询词以便 UI 即时回显，重文本的匹配放到后台并防抖，避免主线程卡顿
        _state.value = _state.value.copy(searchQuery = query)
        searchJob?.cancel()
        if (query.isEmpty()) {
            _state.value = _state.value.copy(searchMatches = emptyList())
            return
        }
        searchJob = viewModelScope.launch {
            delay(200) // 输入防抖：停顿 200ms 后才执行扫描
            // 主线程安全快照：先取文本（LineBuffer 被原地修改，须在调度器线程上取一致快照），
            // 再切到后台线程做全文本扫描，既避免主线程掉帧，又避免与编辑并发读写竞争。
            val text = withContext(Dispatchers.Main) { _state.value.content.getText() }
            val matches =
                    try {
                        withContext(defaultDispatcher) { findMatches(text, query) }
                    } catch (t: Throwable) {
                        reportError("Search", t)
                        emptyList()
                    }
            if (isActive) _state.value = _state.value.copy(searchMatches = matches)
        }
    }

    private fun findMatches(text: String, query: String): List<IntRange> {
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
                if (op.lineIndex !in 0 until currentState.content.lineCount) {
                    undoManager.cancelUndo(op)
                    return
                }
                currentState.content.setLine(op.lineIndex, op.oldText)
                val lines = currentState.content.getLines()
                highlightCache.rebuild(lines)
                _state.value =
                        currentState.copy(
                                isModified = isContentModified(currentState),
                                highlightVersion = currentState.highlightVersion + 1,
                                cursorLine = op.lineIndex,
                                cursorColumn = op.oldText.length.coerceAtMost(
                                        lines.getOrNull(op.lineIndex)?.length ?: 0
                                ),
                                selection = null,
                                canUndo = undoManager.canUndo,
                                canRedo = undoManager.canRedo
                        )
            }
            is EditOp.Enter -> {
                if (op.lineIndex !in 0 until currentState.content.lineCount ||
                                op.lineIndex + 1 >= currentState.content.lineCount
                ) {
                    undoManager.cancelUndo(op)
                    return
                }
                currentState.content.setLine(op.lineIndex, op.oldText)
                currentState.content.deleteLine(op.lineIndex + 1)
                val lines = currentState.content.getLines()
                highlightCache.rebuild(lines)
                _state.value =
                        currentState.copy(
                                isModified = isContentModified(currentState),
                                highlightVersion = currentState.highlightVersion + 1,
                                cursorLine = op.lineIndex,
                                cursorColumn = op.oldText.length.coerceAtMost(
                                        lines.getOrNull(op.lineIndex)?.length ?: 0
                                ),
                                selection = null,
                                canUndo = undoManager.canUndo,
                                canRedo = undoManager.canRedo
                        )
            }
            is EditOp.ReplaceAll -> {
                val newContent = LineBuffer(op.oldText)
                val lines = newContent.getLines()
                highlightCache.rebuild(lines)
                val lastLine = lines.lastIndex.coerceAtLeast(0)
                val cursorLine = currentState.cursorLine.coerceIn(0, lastLine)
                val cursorColumn =
                        currentState.cursorColumn.coerceIn(
                                0,
                                lines.getOrNull(cursorLine)?.length ?: 0
                        )
                _state.value =
                        currentState.copy(
                                content = newContent,
                                isModified = isContentModified(currentState),
                                highlightVersion = currentState.highlightVersion + 1,
                                cursorLine = cursorLine,
                                cursorColumn = cursorColumn,
                                selection = null,
                                canUndo = undoManager.canUndo,
                                canRedo = undoManager.canRedo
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
                if (op.lineIndex !in 0 until currentState.content.lineCount) {
                    undoManager.cancelRedo(op)
                    return
                }
                currentState.content.setLine(op.lineIndex, op.newText)
                val lines = currentState.content.getLines()
                highlightCache.rebuild(lines)
                _state.value =
                        currentState.copy(
                                isModified = true,
                                highlightVersion = currentState.highlightVersion + 1,
                                cursorLine = op.lineIndex,
                                cursorColumn = op.newText.length.coerceAtMost(
                                        lines.getOrNull(op.lineIndex)?.length ?: 0
                                ),
                                selection = null,
                                canUndo = undoManager.canUndo,
                                canRedo = undoManager.canRedo
                        )
            }
            is EditOp.Enter -> {
                if (op.lineIndex !in 0 until currentState.content.lineCount) {
                    undoManager.cancelRedo(op)
                    return
                }
                currentState.content.setLine(op.lineIndex, op.left)
                currentState.content.insertLine(op.lineIndex + 1, op.right)
                val lines = currentState.content.getLines()
                highlightCache.rebuild(lines)
                _state.value =
                        currentState.copy(
                                isModified = true,
                                highlightVersion = currentState.highlightVersion + 1,
                                cursorLine = op.lineIndex + 1,
                                cursorColumn = op.right.length.coerceAtMost(
                                        lines.getOrNull(op.lineIndex + 1)?.length ?: 0
                                ),
                                selection = null,
                                canUndo = undoManager.canUndo,
                                canRedo = undoManager.canRedo
                        )
            }
            is EditOp.ReplaceAll -> {
                val newContent = LineBuffer(op.newText)
                val lines = newContent.getLines()
                highlightCache.rebuild(lines)
                val lastLine = lines.lastIndex.coerceAtLeast(0)
                val cursorLine = currentState.cursorLine.coerceIn(0, lastLine)
                val cursorColumn =
                        currentState.cursorColumn.coerceIn(
                                0,
                                lines.getOrNull(cursorLine)?.length ?: 0
                        )
                _state.value =
                        currentState.copy(
                                content = newContent,
                                isModified = true,
                                highlightVersion = currentState.highlightVersion + 1,
                                cursorLine = cursorLine,
                                cursorColumn = cursorColumn,
                                selection = null,
                                canUndo = undoManager.canUndo,
                                canRedo = undoManager.canRedo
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
                                fileName = path.substringAfterLast('/').substringAfterLast('\\'),
                                filePath = path,
                                originalText = text,
                                canUndo = false,
                                canRedo = false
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
        selectionGestureAnchor = line to col
        _state.value =
                _state.value.copy(selection = SelectionRange(line, col, line, col))
    }

    private fun handleSelectionUpdated(line: Int, col: Int) {
        val current = _state.value.selection ?: return
        // 锚点在手势开始时冻结；若尚未设置（菜单出现后再拖），用当前选区起点
        val anchor =
                selectionGestureAnchor
                        ?: current.normalize().let { it.startLine to it.startCol }.also {
                            selectionGestureAnchor = it
                        }
        val newSel = SelectionRange(anchor.first, anchor.second, line, col).normalize()
        // 无变化则跳过状态拷贝，避免拖动时每帧冗余重组（优化卡顿）
        if (newSel == current.normalize()) {
            return
        }
        _state.value = _state.value.copy(selection = newSel)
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
                    selectionGestureAnchor = null
                    _state.value.copy(
                            selection = null,
                            cursorLine = line,
                            cursorColumn = col.coerceIn(0, text.length)
                    )
                } else {
                    // 锚点钉在词首，后续拖选只动另一端
                    selectionGestureAnchor = line to range.first
                    _state.value.copy(
                            selection = SelectionRange(line, range.first, line, range.second),
                            cursorLine = line,
                            cursorColumn = range.second
                    )
                }
    }

    /**
     * 选区手柄拖拽：保持锚点（未被拖拽的一端）不动，用拖拽端更新选区并 [normalize] 规整。
     * 拖动期间仅更新选区，光标在 UI 层 [HandleLayer.endDrag] 结束时同步到选区末端，避免 InputLayer 跳行闪烁。
     */
    private fun handleSelectionHandleDragged(
            anchorLine: Int,
            anchorCol: Int,
            dragLine: Int,
            dragCol: Int
    ) {
        selectionGestureAnchor = anchorLine to anchorCol
        val sel = SelectionRange(anchorLine, anchorCol, dragLine, dragCol).normalize()
        val cur = _state.value.selection
        if (cur == sel) {
            return
        }
        _state.value = _state.value.copy(selection = sel)
    }

    private fun handleSelectionCleared() {
        selectionGestureAnchor = null
        _state.value = _state.value.copy(selection = null)
    }

    private fun handleSelectAll() {
        val lines = _state.value.content.getLines()
        if (lines.isEmpty()) return
        val last = lines.lastIndex
        val endCol = lines[last].length
        selectionGestureAnchor = 0 to 0
        _state.value =
                _state.value.copy(
                        selection = SelectionRange(0, 0, last, endCol),
                        cursorLine = last,
                        cursorColumn = endCol
                )
    }

    private fun handleToggleReadOnly() {
        _state.value = _state.value.copy(isReadOnly = !_state.value.isReadOnly)
    }

    /**
     * 保存：将当前内容写回 [NativeEditorState.filePath]。
     * 本地写入成功即视为保存成功；FTP 回传失败不影响本地结果。
     * @return true 表示本地已写入成功
     */
    suspend fun save(): Boolean {
        val path = _state.value.filePath
        if (path.isBlank()) {
            _uiEvents.tryEmit("无法保存：没有本地路径")
            return false
        }
        val content = _state.value.content.getText()
        return try {
            withContext(Dispatchers.IO) {
                // 与 TextEditor 一致：直接覆写本地文件
                java.io.File(path).writeText(content, Charsets.UTF_8)
            }
            _state.value =
                    _state.value.copy(isModified = false, originalText = content)
            _uiEvents.tryEmit("已保存")
            // FTP 回传失败不回滚本地保存
            runCatching { FtpFileResolver.uploadBack(path) }
            true
        } catch (e: Exception) {
            _uiEvents.tryEmit("保存失败: ${e.message}")
            false
        }
    }

    private fun handleSave() {
        viewModelScope.launch(GlobalCrashState.handler) { save() }
    }

    private fun handleCutSelection() {
        // 实际写入剪贴板由界面层完成；此处仅删除选区内容。
        applyReplacement("", _state.value.selection)
    }

    private fun handleCutCurrentLine() {
        // 删除当前行（实际写入剪贴板由界面层完成）
        val currentState = _state.value
        val lines = currentState.content.getLines()
        val currentLine = currentState.cursorLine.coerceIn(0, lines.lastIndex.coerceAtLeast(0))

        // 如果只有一行，清空该行
        if (lines.size == 1) {
            applyReplacement("", SelectionRange(0, 0, 0, lines[0].length))
            return
        }

        // 如果是最后一行，删除前一行的换行符和当前行
        if (currentLine == lines.lastIndex) {
            applyReplacement("", SelectionRange(currentLine - 1, lines[currentLine - 1].length, currentLine, lines[currentLine].length))
            return
        }

        // 否则删除当前行和其后的换行符
        applyReplacement("", SelectionRange(currentLine, 0, currentLine + 1, 0))
    }

    private fun handlePasteSelection(text: String) {
        if (text.isEmpty()) return
        applyReplacement(text, _state.value.selection)
    }

    /**
     * 用 [replacement] 替换当前选区（无选区则在光标处插入），并维护光标位置、撤销栈与高亮缓存。
     */
    private fun applyReplacement(replacement: String, sel: SelectionRange?) {
        val currentState = _state.value
        val lines = currentState.content.getLines()
        val n = sel?.normalize()

        // 统一归一化替换区间为 (startLine,startCol)..(endLine,endCol)；无选区时区间退化为光标点。
        val startLine: Int
        val startCol: Int
        val endLine: Int
        val endCol: Int
        if (n == null) {
            val cl = currentState.cursorLine.coerceIn(0, lines.lastIndex.coerceAtLeast(0))
            val cc = currentState.cursorColumn.coerceIn(0, lines.getOrNull(cl)?.length ?: 0)
            startLine = cl
            startCol = cc
            endLine = cl
            endCol = cc
        } else {
            startLine = n.startLine.coerceIn(0, lines.lastIndex.coerceAtLeast(0))
            endLine = n.endLine.coerceIn(0, lines.lastIndex.coerceAtLeast(0))
            startCol = minOf(n.startCol, lines.getOrNull(startLine)?.length ?: 0)
            endCol = minOf(n.endCol, lines.getOrNull(endLine)?.length ?: 0)
        }

        val before = (lines.getOrNull(startLine) ?: "").substring(0, startCol)
        val after = (lines.getOrNull(endLine) ?: "").substring(endCol)
        val insertLines = replacement.split("\n")

        val replaced = mutableListOf<String>()
        replaced.addAll(lines.subList(0, startLine))
        val cursorLine: Int
        val cursorColumn: Int
        if (insertLines.size == 1) {
            // 单行替换/插入：首尾在同一行内合并，避免误拆成两行
            replaced.add(before + insertLines[0] + after)
            cursorLine = startLine
            cursorColumn = before.length + insertLines[0].length
        } else {
            replaced.add(before + insertLines.first())
            replaced.addAll(insertLines.subList(1, insertLines.size - 1))
            replaced.add(insertLines.last() + after)
            cursorLine = startLine + insertLines.size - 1
            cursorColumn = insertLines.last().length
        }
        replaced.addAll(lines.subList(endLine + 1, lines.size))

        val oldText = currentState.content.getText()
        val newText = replaced.joinToString("\n")
        val newContent = LineBuffer(newText)
        highlightCache.rebuild(newContent.getLines())
        undoManager.push(EditOp.ReplaceAll(oldText, newText))
        selectionGestureAnchor = null
        _state.value =
                currentState.copy(
                        content = newContent,
                        cursorLine = cursorLine,
                        cursorColumn = cursorColumn,
                        isModified = true,
                        selection = null,
                        highlightVersion = currentState.highlightVersion + 1,
                        canUndo = undoManager.canUndo,
                        canRedo = undoManager.canRedo
                )
    }

    private fun handleLoadFromUrl(url: String, fileName: String) {
        viewModelScope.launch(GlobalCrashState.handler) {
            _state.value = _state.value.copy(isLoading = true, error = null)
            try {
                val language = EditorLanguage.fromExtension(fileName.substringAfterLast('.', ""))
                val (content, metrics) = measureLoadPerformance(url, language)
                if (content == null) {
                    _state.value = _state.value.copy(isLoading = false, error = "下载文件失败")
                    return@launch
                }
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
                                filePath = "",
                                originalText = content,
                                canUndo = false,
                                canRedo = false,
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
