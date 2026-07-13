package zhiqiu.app.fileobservers.ui.screen.nativeeditor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.foundation.focusable
import androidx.compose.ui.Alignment
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.Modifier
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.core.screen.uniqueScreenKey
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import kotlinx.coroutines.launch
import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.close
import fileobserverskm.shared.generated.resources.copy
import fileobserverskm.shared.generated.resources.copied_to_clipboard
import fileobserverskm.shared.generated.resources.editor_cut_done
import fileobserverskm.shared.generated.resources.editor_pasted
import fileobserverskm.shared.generated.resources.editor_save_exit
import fileobserverskm.shared.generated.resources.editor_unsaved_changes
import fileobserverskm.shared.generated.resources.editor_unsaved_message
import org.jetbrains.compose.resources.stringResource
import zhiqiu.app.fileobservers.core.util.TranslateUtils
import zhiqiu.app.fileobservers.ui.component.ConfirmDialog
import zhiqiu.app.fileobservers.ui.component.rememberCustomToastState
import zhiqiu.app.fileobservers.ui.screen.texteditor.components.TranslateResultDialog
import zhiqiu.app.fileobservers.ui.screen.texteditor.components.autoTargetLang
import zhiqiu.app.fileobservers.ui.screen.texteditor.components.detectSourceLang
import zhiqiu.app.fileobservers.ui.screen.nativeeditor.components.NativeCodeEditor
import zhiqiu.app.fileobservers.ui.screen.nativeeditor.components.NativeEditorTopBar
import zhiqiu.app.fileobservers.ui.screen.nativeeditor.components.PerformancePanel
import zhiqiu.app.fileobservers.ui.screen.nativeeditor.components.rememberFpsMonitor

/** 原生编辑器屏幕 整合编辑器组件、下载功能、性能面板与选中操作 */
class NativeEditorScreen(private val filePath: String? = null) : Screen {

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
        viewModel: NativeEditorViewModel = remember { NativeEditorViewModel() }
) {
    val state by viewModel.state.collectAsState()

    // 实时帧率（真实渲染帧，来自 rememberFpsMonitor 的 withFrameNanos 采样）
    val fps by rememberFpsMonitor(true)

    val toastState = rememberCustomToastState()
    val clipboardManager = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val editorFocusRequester = remember { FocusRequester() }

    var showLanguageMenu by remember { mutableStateOf(false) }
    var showExitDialog by remember { mutableStateOf(false) }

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
            TranslateUtils.translate(text, translateSourceLang, translateTargetLang)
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
        return sel.getSelectedText(viewModel.state.value.content.getLines())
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
                else -> false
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
                }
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
                onSourceLangChange = { translateSourceLang = it; runTranslate(src) },
                onTargetLangChange = { translateTargetLang = it; runTranslate(src) },
                onSwapLangs = {
                    val t = translateSourceLang
                    translateSourceLang = translateTargetLang
                    translateTargetLang = t
                    runTranslate(src)
                },
                onSplitText = { startTranslate(it) },
                onDismiss = { translateText = null }
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
                topBar = {
                    NativeEditorTopBar(
                            state = state,
                            fps = fps,
                            onBack = onBack,
                            onRequestExit = { showExitDialog = true },
                            viewModel = viewModel
                    )
                }
        ) { innerPadding ->
            Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                if (state.isLoading) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }

                state.error?.let { error ->
                    Row(
                            modifier =
                                    Modifier.fillMaxWidth()
                                            .background(MaterialTheme.colorScheme.errorContainer)
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                                text = error,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodySmall,
                                modifier =
                                        Modifier.weight(1f)
                                                .heightIn(max = 160.dp)
                                                .verticalScroll(rememberScrollState())
                        )
                        IconButton(
                            onClick = { viewModel.onEvent(NativeEditorEvent.DismissError) }
                        ) {
                            Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "关闭错误提示",
                                    tint = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }

                Box(
                        modifier =
                                Modifier.weight(1f)
                                        .fillMaxWidth()
                                        .focusRequester(editorFocusRequester)
                                        .focusable()
                                        .onPreviewKeyEvent(keyHandler)
                ) {
                    NativeCodeEditor(
                            state = state,
                            onLineContentChange = { lineIndex, newLineText ->
                                viewModel.onEvent(
                                        NativeEditorEvent.LineContentChanged(lineIndex, newLineText)
                                )
                            },
                            onCursorChange = { line, column ->
                                viewModel.onEvent(NativeEditorEvent.CursorMoved(line, column))
                            },
                            onEnterKey = { line, column ->
                                viewModel.onEvent(NativeEditorEvent.EnterPressed(line, column))
                            },
                            onSelectionStarted = { line, col ->
                                viewModel.onEvent(NativeEditorEvent.SelectionStarted(line, col))
                            },
                            onSelectionUpdated = { line, col ->
                                viewModel.onEvent(NativeEditorEvent.SelectionUpdated(line, col))
                            },
                            onSelectWord = { line, col ->
                                viewModel.onEvent(NativeEditorEvent.SelectWord(line, col))
                            },
                            onSelectionHandleDragged = { anchorLine, anchorCol, dragLine, dragCol ->
                                viewModel.onEvent(
                                        NativeEditorEvent.SelectionHandleDragged(
                                                anchorLine,
                                                anchorCol,
                                                dragLine,
                                                dragCol
                                        )
                                )
                            },
                            onSelectionCleared = {
                                viewModel.onEvent(NativeEditorEvent.SelectionCleared)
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
                            onTranslate = {
                                val text = selectedText()
                                if (text.isNotBlank()) startTranslate(text)
                            },
                            highlightCache = viewModel.highlightCache,
                            theme = if (isDarkTheme()) EditorTheme.dark() else EditorTheme.light(),
                            modifier = Modifier.fillMaxSize()
                    )
                }

                if (state.performanceMetrics.lineCount > 0) {
                    Spacer(modifier = Modifier.height(8.dp))
                    PerformancePanel(
                            metrics = state.performanceMetrics,
                            theme = if (isDarkTheme()) EditorTheme.dark() else EditorTheme.light(),
                            modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

    }
}
