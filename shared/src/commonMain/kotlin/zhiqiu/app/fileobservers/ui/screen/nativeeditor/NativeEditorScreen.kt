package zhiqiu.app.fileobservers.ui.screen.nativeeditor

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import zhiqiu.app.fileobservers.ui.component.MacProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.core.screen.uniqueScreenKey
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.copied_to_clipboard
import fileobserverskm.shared.generated.resources.editor_cut_done
import fileobserverskm.shared.generated.resources.editor_pasted
import fileobserverskm.shared.generated.resources.editor_save_exit
import fileobserverskm.shared.generated.resources.editor_unsaved_changes
import fileobserverskm.shared.generated.resources.editor_unsaved_message
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import zhiqiu.app.fileobservers.core.util.TranslateUtils
import zhiqiu.app.fileobservers.ui.component.ConfirmDialog
import zhiqiu.app.fileobservers.ui.component.rememberCustomToastState
import zhiqiu.app.fileobservers.ui.screen.nativeeditor.components.NativeCodeEditor
import zhiqiu.app.fileobservers.ui.screen.nativeeditor.components.NativeEditorTopBar
import zhiqiu.app.fileobservers.ui.screen.nativeeditor.components.NativeEditorStatusBar
import zhiqiu.app.fileobservers.ui.screen.nativeeditor.components.NativeGoToLineDialog
import zhiqiu.app.fileobservers.ui.screen.nativeeditor.components.NativeSearchReplacePanel
import zhiqiu.app.fileobservers.ui.screen.nativeeditor.components.PerformancePanel
import zhiqiu.app.fileobservers.ui.screen.texteditor.components.TranslateResultDialog
import zhiqiu.app.fileobservers.ui.screen.texteditor.components.autoTargetLang
import zhiqiu.app.fileobservers.ui.screen.texteditor.components.detectSourceLang

/** 原生编辑器屏幕 整合编辑器组件、下载功能、性能面板与选中操作 */
class NativeEditorScreen(
    private val filePath: String? = null,
) : Screen {
    override val key = uniqueScreenKey

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        NativeEditorScreenContent(onBack = { navigator.pop() }, initialFilePath = filePath)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NativeEditorScreenContent(
    onBack: () -> Unit,
    initialFilePath: String? = null,
    viewModel: NativeEditorViewModel = remember { NativeEditorViewModel() },
) {
    val state by viewModel.state.collectAsState()

    val toastState = rememberCustomToastState()
    val clipboardManager = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val editorFocusRequester = remember { FocusRequester() }

    var showLanguageMenu by remember { mutableStateOf(false) }
    var showExitDialog by remember { mutableStateOf(false) }
    var showGotoLine by remember { mutableStateOf(false) }

    // 翻译弹窗状态
    var translateText by remember { mutableStateOf<String?>(null) }
    var translateSourceLang by remember { mutableStateOf("en") }
    var translateTargetLang by remember { mutableStateOf("zh-CN") }
    var translateResult by remember { mutableStateOf<String?>(null) }
    var translateIsLoading by remember { mutableStateOf(false) }
    var translateError by remember { mutableStateOf<String?>(null) }

    fun runTranslate(text: String) {
        translateIsLoading = true
        translateError = null
        translateResult = null
        scope.launch {
            TranslateUtils
                .translate(text, translateSourceLang, translateTargetLang)
                .onSuccess { translateResult = it }
                .onFailure { translateError = it.message ?: "translate failed" }
            translateIsLoading = false
        }
    }

    fun startTranslate(text: String) {
        translateText = text
        translateSourceLang = detectSourceLang(text)
        translateTargetLang = autoTargetLang(translateSourceLang)
        runTranslate(text)
    }

    // stringResource 只能在 @Composable 上下文调用，故在此提前取值，供下方普通局部函数使用
    val copiedMsg = stringResource(Res.string.copied_to_clipboard)
    val cutDoneMsg = stringResource(Res.string.editor_cut_done)
    val pastedMsg = stringResource(Res.string.editor_pasted)

    fun selectedText(): String {
        val sel = viewModel.state.value.selection ?: return ""
        return sel.getSelectedText(
            viewModel.state.value.content
                .getLines(),
        )
    }

    fun copySelection() {
        val text = selectedText()
        if (text.isNotBlank()) {
            clipboardManager.setText(AnnotatedString(text))
            toastState.show(copiedMsg)
        }
    }

    fun cutSelection() {
        val state = viewModel.state.value
        val sel = state.selection

        if (sel != null && sel.isNotEmpty()) {
            // 有选区：剪切选区内容
            val text = sel.getSelectedText(state.content.getLines())
            clipboardManager.setText(AnnotatedString(text))
            viewModel.onEvent(NativeEditorEvent.CutSelection)
            if (text.isNotBlank()) toastState.show(cutDoneMsg)
        } else {
            // 无选区：剪切当前行
            val currentLine = state.cursorLine.coerceIn(0, state.content.lineCount - 1)
            val lineText = state.content.getLine(currentLine)
            clipboardManager.setText(AnnotatedString(lineText))
            viewModel.onEvent(NativeEditorEvent.CutCurrentLine)
            toastState.show(cutDoneMsg)
        }
    }

    fun pasteSelection() {
        val clip = clipboardManager.getText()?.text ?: return
        if (clip.isNotBlank()) {
            viewModel.onEvent(NativeEditorEvent.PasteSelection(clip))
            toastState.show(pastedMsg)
        }
    }

    fun pasteText(text: String) {
        if (text.isNotBlank()) {
            viewModel.onEvent(NativeEditorEvent.PasteSelection(text))
            toastState.show(pastedMsg)
        }
    }

    // 热键：Ctrl/Cmd+S 保存，Ctrl/Cmd+Z 撤销（Shift 重做），Ctrl/Cmd+Y 重做，
    // Esc 退出（有改动则弹确认），Ctrl/Cmd+C/X/V 复制/剪切/粘贴（V 无需选区）。
    val keyHandler: (KeyEvent) -> Boolean = { event ->
        if (event.type != KeyEventType.KeyDown) {
            false
        } else {
            val ctrl = event.isCtrlPressed || event.isMetaPressed
            when {
                ctrl && event.key == Key.S -> {
                    viewModel.onEvent(NativeEditorEvent.Save)
                    true
                }

                ctrl && event.key == Key.Z -> {
                    if (event.isShiftPressed) {
                        viewModel.onEvent(NativeEditorEvent.Redo)
                    } else {
                        viewModel.onEvent(NativeEditorEvent.Undo)
                    }
                    true
                }

                ctrl && event.key == Key.Y -> {
                    viewModel.onEvent(NativeEditorEvent.Redo)
                    true
                }

                ctrl && event.key == Key.A -> {
                    viewModel.onEvent(NativeEditorEvent.SelectAll)
                    true
                }

                ctrl && event.key == Key.F -> {
                    viewModel.onEvent(NativeEditorEvent.OpenSearch)
                    true
                }

                ctrl && event.key == Key.G -> {
                    showGotoLine = true
                    true
                }

                ctrl && event.key == Key.W -> {
                    viewModel.onEvent(NativeEditorEvent.ToggleWordWrap)
                    true
                }

                event.key == Key.Escape -> {
                    if (viewModel.state.value.isModified) showExitDialog = true else onBack()
                    true
                }

                ctrl && event.key == Key.X -> {
                    cutSelection()
                    true
                }

                ctrl && event.key == Key.V -> {
                    pasteSelection()
                    true
                }

                ctrl && event.key == Key.C -> {
                    val sel = viewModel.state.value.selection
                    if (sel != null && sel.isNotEmpty()) {
                        copySelection()
                        true
                    } else {
                        false
                    }
                }

                else -> {
                    false
                }
            }
        }
    }

    // 首次进入时加载传入的文件；若未指定则回退到项目根目录的 TextView.java
    LaunchedEffect(initialFilePath) {
        if (state.content.lineCount <= 1 && !state.isLoading) {
            viewModel.onEvent(NativeEditorEvent.LoadFile(initialFilePath ?: "TextView.java"))
        }
    }

    // 选区从无到有时请求一次焦点（供快捷键）；拖动手柄期间选区对象每帧变化，不可作为 key。
    LaunchedEffect(state.selection != null) {
        if (state.selection != null) {
            runCatching { editorFocusRequester.requestFocus() }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.uiEvents.collect { toastState.show(it) }
    }

    if (showExitDialog) {
        ConfirmDialog(
            title = stringResource(Res.string.editor_unsaved_changes),
            message = stringResource(Res.string.editor_unsaved_message),
            confirmLabel = stringResource(Res.string.editor_save_exit),
            onConfirm = {
                showExitDialog = false
                scope.launch {
                    viewModel.save()
                    onBack()
                }
            },
            onDismiss = {
                showExitDialog = false
                onBack()
            },
        )
    }

    // 大文件警告对话框
    state.showLargeFileWarning?.let { warning ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { viewModel.onEvent(NativeEditorEvent.CancelLoadLargeFile) },
            title = { Text("大文件警告") },
            text = {
                Column {
                    Text("文件大小: ${LargeFileStrategy.formatFileSize(warning.fileSize)}")
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "此文件较大，加载可能需要较长时间并占用较多内存。" +
                            "编辑器将以性能优化模式运行，部分功能可能受限。",
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("是否继续打开？")
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { viewModel.onEvent(NativeEditorEvent.ConfirmLoadLargeFile) },
                ) {
                    Text("继续打开")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { viewModel.onEvent(NativeEditorEvent.CancelLoadLargeFile) },
                ) {
                    Text("取消")
                }
            },
        )
    }

    translateText?.let { src ->
        TranslateResultDialog(
            sourceText = src,
            translatedResult = translateResult,
            isTranslating = translateIsLoading,
            error = translateError,
            sourceLang = translateSourceLang,
            targetLang = translateTargetLang,
            onSourceLangChange = {
                translateSourceLang = it
                runTranslate(src)
            },
            onTargetLangChange = {
                translateTargetLang = it
                runTranslate(src)
            },
            onSwapLangs = {
                val t = translateSourceLang
                translateSourceLang = translateTargetLang
                translateTargetLang = t
                runTranslate(src)
            },
            onSplitText = { startTranslate(it) },
            onDismiss = { translateText = null },
        )
    }

    if (showGotoLine) {
        NativeGoToLineDialog(
            lineCount = state.content.lineCount,
            onConfirm = { line ->
                showGotoLine = false
                viewModel.onEvent(NativeEditorEvent.GoToLine(line))
            },
            onDismiss = { showGotoLine = false },
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        // Window Size Class：在屏幕根（约束必为窗口尺寸，不会无限）一次性算出，
        // 下传给 PerformancePanel，使手机与缩小的桌面窗口都判为 compact 只显示「P」。
        val windowWidthSizeClass =
            zhiqiu.app.fileobservers.ui.screen.nativeeditor.components.windowWidthSizeClassOf(maxWidth)
        Scaffold(
            topBar = {
                NativeEditorTopBar(
                    state = state,
                    onBack = onBack,
                    onRequestExit = { showExitDialog = true },
                    viewModel = viewModel,
                    onOpenSearch = { viewModel.onEvent(NativeEditorEvent.OpenSearch) },
                    onGoToLine = { showGotoLine = true },
                )
            },
        ) { innerPadding ->
            Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                // 主题实例必须跨重组稳定：否则每次光标移动都新建 EditorTheme，
                // 会击破 ReadOnlyLine 内 remember(highlightVersion, lineIndex, line, theme) 的高亮缓存，
                // 导致所有可见行重新 build AnnotatedString + 重新布局 → 点击行卡顿。
                val isDark = isDarkTheme()
                val editorTheme =
                    remember(isDark) {
                        if (isDark) EditorTheme.dark() else EditorTheme.light()
                    }
                if (state.isLoading) {
                    MacProgressIndicator(progress = null, modifier = Modifier.fillMaxWidth())
                }

                state.error?.let { error ->
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.errorContainer)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = error,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodySmall,
                            modifier =
                                Modifier
                                    .weight(1f)
                                    .heightIn(max = 160.dp)
                                    .verticalScroll(rememberScrollState()),
                        )
                        IconButton(
                            onClick = { viewModel.onEvent(NativeEditorEvent.DismissError) },
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "关闭错误提示",
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                            )
                        }
                    }
                }

                Box(
                    modifier =
                        Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .focusRequester(editorFocusRequester)
                            .focusable()
                            .onPreviewKeyEvent(keyHandler),
                ) {
                    NativeCodeEditor(
                        state = state,
                        onLineContentChange = { lineIndex, newLineText ->
                            viewModel.onEvent(
                                NativeEditorEvent.LineContentChanged(lineIndex, newLineText),
                            )
                        },
                        // 以下回调纯委托 viewModel.onEvent，用 remember(viewModel) 固定引用，
                        // 避免 Screen 因 state 变化每次重组都生成新 lambda，从而击破
                        // ReadOnlyLine 的可跳过性导致 30+ 行 Text 全部重新测量而卡顿。
                        onCursorChange =
                            remember(viewModel) {
                                { line, column ->
                                    viewModel.onEvent(NativeEditorEvent.CursorMoved(line, column))
                                }
                            },
                        onEnterKey = { line, column ->
                            viewModel.onEvent(NativeEditorEvent.EnterPressed(line, column))
                        },
                        onSelectionStarted =
                            remember(viewModel) {
                                { line, col ->
                                    viewModel.onEvent(NativeEditorEvent.SelectionStarted(line, col))
                                }
                            },
                        onSelectionUpdated =
                            remember(viewModel) {
                                { line, col ->
                                    viewModel.onEvent(NativeEditorEvent.SelectionUpdated(line, col))
                                }
                            },
                        onSelectWord =
                            remember(viewModel) {
                                { line, col ->
                                    viewModel.onEvent(NativeEditorEvent.SelectWord(line, col))
                                }
                            },
                        onSelectionHandleDragged = { anchorLine, anchorCol, dragLine, dragCol ->
                            viewModel.onEvent(
                                NativeEditorEvent.SelectionHandleDragged(
                                    anchorLine,
                                    anchorCol,
                                    dragLine,
                                    dragCol,
                                ),
                            )
                        },
                        onSelectionCleared =
                            remember(viewModel) {
                                { viewModel.onEvent(NativeEditorEvent.SelectionCleared) }
                            },
                        onFontSizeChanged = {
                            viewModel.onEvent(NativeEditorEvent.FontSizeChanged(it))
                        },
                        onCopy = { copySelection() },
                        onCut = { cutSelection() },
                        onPaste = { pasteSelection() },
                        onPasteText = { pasteText(it) },
                        onSelectAll = {
                            viewModel.onEvent(NativeEditorEvent.SelectAll)
                        },
                        onSelectLine = {
                            viewModel.onEvent(NativeEditorEvent.SelectLine(it))
                        },
                        onTranslate = {
                            val text = selectedText()
                            if (text.isNotBlank()) startTranslate(text)
                        },
                        searchMatches = state.searchMatches,
                        searchCurrentIndex = state.searchCurrentIndex,
                        highlightCache = viewModel.highlightCache,
                        theme = editorTheme,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                NativeSearchReplacePanel(
                    state = state,
                    viewModel = viewModel,
                )

                if (state.performanceMetrics.lineCount > 0) {
                    Spacer(modifier = Modifier.height(8.dp))
                    PerformancePanel(
                        metrics = state.performanceMetrics,
                        theme = editorTheme,
                        windowWidthSizeClass = windowWidthSizeClass,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                NativeEditorStatusBar(state = state)
            }
        }
    }
}
