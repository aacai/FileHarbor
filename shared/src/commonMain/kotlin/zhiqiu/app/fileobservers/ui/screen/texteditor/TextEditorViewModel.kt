package zhiqiu.app.fileobservers.ui.screen.texteditor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import zhiqiu.app.fileobservers.core.ftp.FtpFileResolver
import zhiqiu.app.fileobservers.core.util.AppLogger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import zhiqiu.app.fileobservers.ui.screen.texteditor.components.languageDisplayNameForExtension

data class CursorInfo(
    val line: Int = 1,
    val column: Int = 1,
    val lineCount: Int = 1,
    val charCount: Int = 0,
    val languageName: String = "Plain Text"
)

data class SelectionInfo(
    val text: String = "",
    val startLine: Int = 0,
    val startColumn: Int = 0,
    val endLine: Int = 0,
    val endColumn: Int = 0
)

sealed class EditorError {
    data class ReadFailed(val message: String) : EditorError()
}

data class TextEditorState(
    val filePath: String = "",
    val fileName: String = "",
    val isLoading: Boolean = true,
    val isModified: Boolean = false,
    val isDarkTheme: Boolean = false,
    val isReadOnly: Boolean = false,
    val isWordWrap: Boolean = false,
    val fontSize: Int = 14,
    val tabSize: Int = 4,
    val error: EditorError? = null,
    val isEditorReady: Boolean = false,
    val isContentPushed: Boolean = false,
    val cursorInfo: CursorInfo = CursorInfo(),
    val encoding: String = "UTF-8",
    val currentLanguage: String = "Plain Text",
    val searchQuery: String = "",
    val replaceQuery: String = "",
    val isSearchOpen: Boolean = false,
    val isReplaceExpanded: Boolean = false,
    val searchMatchCount: Int = 0,
    val searchCurrentIndex: Int = 0,
    val isCaseSensitive: Boolean = false,
    val isWholeWord: Boolean = false,
    val isRegex: Boolean = false,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val selectionInfo: SelectionInfo? = null
)

interface EditorJsBridge {
    fun onEditorReady()
    fun onContentChanged()
    fun onContentReverted()
    fun onHistoryChanged(canUndo: Boolean, canRedo: Boolean)
    fun onSaveRequest()
    fun onCursorInfo(line: Int, column: Int, lineCount: Int, charCount: Int, languageName: String)
    fun onSelectionChanged(hasSelection: Boolean, selectedText: String, startLine: Int, startColumn: Int, endLine: Int, endColumn: Int)
    fun onSearchResult(count: Int, currentIndex: Int)
    fun onTranslateRequest(selectedText: String)
    fun onCopyRequest(selectedText: String) {}
}

class TextEditorViewModel(
    initialFilePath: String = ""
) : ViewModel() {

    private val _state = MutableStateFlow(TextEditorState(filePath = initialFilePath))
    val state: StateFlow<TextEditorState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<EditorEvent>(extraBufferCapacity = 5)
    val events: SharedFlow<EditorEvent> = _events.asSharedFlow()

    private val _translateRequest = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val translateRequest: SharedFlow<String> = _translateRequest.asSharedFlow()

    internal var originalContent: String = ""
        private set

    private var retryCount = 0
    private val maxRetries = 5

    internal var jsExecutor: ((String) -> Unit)? = null
    internal var jsEvaluator: ((String, (String?) -> Unit) -> Unit)? = null

    /** 无 filePath 时（如 Smali 编辑器）由外部注入保存逻辑 */
    var customSaveHandler: (() -> Unit)? = null

    val bridge = object : EditorJsBridge {
        override fun onEditorReady() {
            val s = _state.value
            AppLogger.logger.d(tag = "TextEditorVM") { "onEditorReady: isEditorReady=${s.isEditorReady}, isContentPushed=${s.isContentPushed}" }
            _state.value = _state.value.copy(isEditorReady = true)
            pushContentIfReady()
        }

        override fun onContentChanged() {
            _state.value = _state.value.copy(isModified = true)
        }

        override fun onContentReverted() {
            _state.value = _state.value.copy(isModified = false)
        }

        override fun onHistoryChanged(canUndo: Boolean, canRedo: Boolean) {
            _state.value = _state.value.copy(canUndo = canUndo, canRedo = canRedo)
        }

        override fun onSaveRequest() {
            saveFile()
        }

        override fun onCursorInfo(line: Int, column: Int, lineCount: Int, charCount: Int, languageName: String) {
            AppLogger.logger.v(tag = "TextEditorVM") { "onCursorInfo: line=$line, column=$column, lineCount=$lineCount, charCount=$charCount, languageName=$languageName" }
            _state.value = _state.value.copy(
                cursorInfo = CursorInfo(line, column, lineCount, charCount, languageName),
                currentLanguage = languageName
            )
            checkAndRetryContentPush()
        }

        override fun onSelectionChanged(hasSelection: Boolean, selectedText: String, startLine: Int, startColumn: Int, endLine: Int, endColumn: Int) {
            val preview = if (selectedText.length > 50) selectedText.take(50) + "..." else selectedText
            AppLogger.logger.v(tag = "TextEditorVM") { 
                "onSelectionChanged: hasSelection=$hasSelection, textLen=${selectedText.length}, start=($startLine,$startColumn), end=($endLine,$endColumn), text=$preview" 
            }
            _state.value = _state.value.copy(
                selectionInfo = if (hasSelection) SelectionInfo(selectedText, startLine, startColumn, endLine, endColumn) else null
            )
        }

        override fun onSearchResult(count: Int, currentIndex: Int) {
            _state.value = _state.value.copy(
                searchMatchCount = count,
                searchCurrentIndex = currentIndex
            )
        }

        override fun onTranslateRequest(selectedText: String) {
            _translateRequest.tryEmit(selectedText)
        }
    }

    sealed class EditorEvent {
        data class ShowSnackbar(val message: String) : EditorEvent()
        data class NavigateBack(val saved: Boolean) : EditorEvent()
    }

    init {
        if (initialFilePath.isNotBlank()) {
            loadFile(initialFilePath)
        }
    }

    fun loadFile(path: String) {
        AppLogger.logger.d(tag = "TextEditorVM") { "loadFile: path=$path" }
        if (_state.value.filePath == path && !_state.value.isLoading) return

        retryCount = 0
        viewModelScope.launch {
            _state.value = _state.value.copy(
                filePath = path,
                fileName = File(path).name,
                isLoading = true,
                isContentPushed = false,
                isReadOnly = false
            )
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    File(path).readText(Charsets.UTF_8)
                }
            }
            result.onSuccess { content ->
                originalContent = content
                AppLogger.logger.d(tag = "TextEditorVM") { "loadFile success: contentLength=${content.length}" }
                _state.value = _state.value.copy(isLoading = false, error = null)
                pushContentIfReady()
            }.onFailure { e ->
                _state.value = _state.value.copy(isLoading = false, error = EditorError.ReadFailed(e.message ?: ""))
            }
        }
    }

    fun loadContent(content: String, title: String, readOnly: Boolean) {
        val ext = title.substringAfterLast('.', "").lowercase()
            .takeIf { title.contains('.') && title.lastIndexOf('.') > 0 } ?: ""
        originalContent = content
        retryCount = 0
        _state.value = _state.value.copy(
            filePath = "",
            fileName = title,
            isLoading = false,
            isReadOnly = readOnly,
            isContentPushed = false,
            error = null,
            currentLanguage = languageDisplayNameForExtension(ext)
        )
        pushContentIfReady()
    }

    fun replaceContent(content: String) {
        originalContent = content
        retryCount = 0
        _state.value = _state.value.copy(isContentPushed = false)
        pushContentIfReady()
    }

    private fun pushContentIfReady() {
        val s = _state.value
        if (s.isEditorReady && !s.isLoading && !s.isContentPushed && (s.filePath.isNotBlank() || s.fileName.isNotBlank())) {
            pushContentToWebView()
        }
    }

    fun pushContentToWebView() {
        val s = _state.value
        if (s.isContentPushed) return

        val contentJson = JsonPrimitive(originalContent).toString()
        val js = buildString {
            append("editorSetContent(JSON.stringify({c:$contentJson}));")
            append("editorSetLanguage('${getFileExtension()}');")
            append("editorSetFontSize(${s.fontSize});")
            append("editorSetTabSize(${s.tabSize});")
            append("editorSetLineWrapping(${s.isWordWrap});")
            if (s.isReadOnly) append("editorSetReadOnly(true);")
        }
        postJs(js)
        postJs("editorSetTheme(${s.isDarkTheme})")
        _state.value = _state.value.copy(isContentPushed = true)
    }

    private fun checkAndRetryContentPush() {
        val s = _state.value
        if (originalContent.isNotEmpty() && s.isEditorReady && s.cursorInfo.charCount == 0 && retryCount < maxRetries) {
            retryCount++
            _state.value = _state.value.copy(isContentPushed = false)
            pushContentIfReady()
        }
    }

    fun onWebViewReady() {
        val s = _state.value
        AppLogger.logger.d(tag = "TextEditorVM") { "onWebViewReady: isEditorReady=${s.isEditorReady}, isContentPushed=${s.isContentPushed}" }
        retryCount = 0
        _state.value = _state.value.copy(isContentPushed = false)
        pushContentIfReady()
    }

    fun getCurrentContent(callback: (String?) -> Unit) {
        evaluateJavascript("editorGetContent()") { result ->
            val content = result?.trim()?.removeSurrounding("\"")
                ?.replace("\\n", "\n")
                ?.replace("\\t", "\t")
                ?.replace("\\r", "\r")
                ?.replace("\\\\", "\\")
            callback(content)
        }
    }

    fun getSelectedText(callback: (String?) -> Unit) {
        evaluateJavascript("editorGetSelection()") { result ->
            val text = result?.trim()?.removeSurrounding("\"")
                ?.replace("\\n", "\n")
                ?.replace("\\t", "\t")
                ?.replace("\\r", "\r")
                ?.replace("\\\\", "\\")
            callback(text)
        }
    }

    fun copySelection() {
        getSelectedText { text ->
            if (!text.isNullOrBlank()) {
                copyToClipboard(text)
            }
        }
    }

    var copyToClipboard: (String) -> Unit = { }

    fun saveFile() {
        val path = _state.value.filePath
        if (path.isBlank()) {
            customSaveHandler?.invoke()
            return
        }

        getCurrentContent { content ->
            if (content == null) {
                _events.tryEmit(EditorEvent.ShowSnackbar("Save failed: cannot read content"))
                return@getCurrentContent
            }

            viewModelScope.launch {
                val saveResult = runCatching {
                    withContext(Dispatchers.IO) {
                        File(path).writeText(content, Charsets.UTF_8)
                        FtpFileResolver.uploadBack(path)
                    }
                }
                saveResult.onSuccess { uploaded ->
                    originalContent = content
                    _state.value = _state.value.copy(isModified = false)
                    val message = if (uploaded == true) "已保存并上传到 FTP" else "Saved"
                    _events.tryEmit(EditorEvent.ShowSnackbar(message))
                }.onFailure { e ->
                    _events.tryEmit(EditorEvent.ShowSnackbar("Save failed: ${e.message}"))
                }
            }
        }
    }

    fun setDarkTheme(isDark: Boolean) {
        val changed = _state.value.isDarkTheme != isDark
        _state.value = _state.value.copy(isDarkTheme = isDark)
        if (_state.value.isEditorReady && changed) {
            postJs("editorSetTheme($isDark)")
        }
    }

    fun toggleReadOnly() {
        val newValue = !_state.value.isReadOnly
        _state.value = _state.value.copy(isReadOnly = newValue)
        postJs("editorSetReadOnly($newValue)")
    }

    fun toggleWordWrap() {
        val newValue = !_state.value.isWordWrap
        _state.value = _state.value.copy(isWordWrap = newValue)
        postJs("editorSetLineWrapping($newValue)")
    }

    fun setFontSize(size: Int) {
        _state.value = _state.value.copy(fontSize = size.coerceIn(8, 32))
        postJs("editorSetFontSize(${_state.value.fontSize})")
    }

    fun setTabSize(size: Int) {
        _state.value = _state.value.copy(tabSize = size)
        postJs("editorSetTabSize($size)")
    }

    fun markAsSaved() {
        getCurrentContent { content ->
            if (content != null) {
                originalContent = content
                _state.value = _state.value.copy(isModified = false)
                postJs("editorMarkSaved()")
            }
        }
    }

    fun undo() { postJs("editorUndo()") }
    fun redo() { postJs("editorRedo()") }

    fun openSearch() {
        _state.value = _state.value.copy(isSearchOpen = true, isReplaceExpanded = false)
        if (_state.value.searchQuery.isNotBlank()) {
            performSearch()
        }
    }

    fun closeSearch() {
        _state.value = _state.value.copy(
            isSearchOpen = false,
            isReplaceExpanded = false,
            searchQuery = "",
            replaceQuery = "",
            searchMatchCount = 0,
            searchCurrentIndex = 0
        )
        postJs("editorCloseSearch()")
    }

    fun toggleReplace() {
        _state.value = _state.value.copy(isReplaceExpanded = !_state.value.isReplaceExpanded)
    }

    fun toggleCaseSensitive() {
        _state.value = _state.value.copy(isCaseSensitive = !_state.value.isCaseSensitive)
        performSearch()
    }

    fun toggleRegex() {
        _state.value = _state.value.copy(isRegex = !_state.value.isRegex)
        performSearch()
    }

    fun toggleWholeWord() {
        _state.value = _state.value.copy(isWholeWord = !_state.value.isWholeWord)
        performSearch()
    }

    fun updateSearchQuery(query: String) {
        _state.value = _state.value.copy(searchQuery = query)
        performSearch()
    }

    fun updateReplaceQuery(query: String) {
        _state.value = _state.value.copy(replaceQuery = query)
    }

    fun performSearch() {
        val query = _state.value.searchQuery
        if (query.isBlank()) {
            _state.value = _state.value.copy(searchMatchCount = 0, searchCurrentIndex = 0)
            postJs("editorClearSearch()")
            return
        }
        val escaped = query.replace("\\", "\\\\").replace("'", "\\'")
        val s = _state.value
        postJs("editorPerformSearch('$escaped', ${s.isCaseSensitive}, ${s.isRegex}, ${s.isWholeWord})")
    }

    fun findNext() { postJs("editorFindNext()") }
    fun findPrev() { postJs("editorFindPrev()") }

    fun replaceNext() {
        val query = _state.value.replaceQuery
        val escaped = query.replace("\\", "\\\\").replace("'", "\\'")
        postJs("editorReplaceNext('$escaped')")
    }

    fun replaceAll() {
        val query = _state.value.replaceQuery
        val escaped = query.replace("\\", "\\\\").replace("'", "\\'")
        postJs("editorReplaceAll('$escaped')")
    }

    fun setLanguage(ext: String) {
        postJs("editorSetLanguage('$ext')")
    }

    fun jumpToLine() { postJs("editorJumpToLine()") }
    fun goToLine(line: Int) { postJs("editorGoToLine($line)") }
    fun toggleComment() { postJs("editorToggleComment()") }

    fun saveAndExit() {
        saveFile()
        _events.tryEmit(EditorEvent.NavigateBack(saved = true))
    }

    fun discardAndExit() {
        _events.tryEmit(EditorEvent.NavigateBack(saved = false))
    }

    internal fun getFileExtension(): String {
        val name = _state.value.fileName
        val lastDot = name.lastIndexOf('.')
        return if (lastDot > 0) name.substring(lastDot + 1).lowercase() else ""
    }

    private fun postJs(js: String) {
        if (jsExecutor == null) {
            AppLogger.logger.w(tag = "TextEditorVM") { "postJs: jsExecutor is null" }
        }
        jsExecutor?.invoke(js)
    }

    private fun evaluateJavascript(js: String, callback: (String?) -> Unit) {
        if (jsEvaluator == null) {
            AppLogger.logger.w(tag = "TextEditorVM") { "evaluateJavascript: jsEvaluator is null" }
        }
        jsEvaluator?.invoke(js, callback) ?: callback(null)
    }
}