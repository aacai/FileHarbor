package zhiqiu.app.fileobservers.ui.screen.smalinativeeditor

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Comment
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WrapText
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.sp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.core.screen.uniqueScreenKey
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.copied_to_clipboard
import fileobserverskm.shared.generated.resources.editor_annotate_resources
import fileobserverskm.shared.generated.resources.editor_cut_done
import fileobserverskm.shared.generated.resources.editor_go_to_line
import fileobserverskm.shared.generated.resources.editor_pasted
import fileobserverskm.shared.generated.resources.editor_resource_lookup
import fileobserverskm.shared.generated.resources.editor_search_hint
import fileobserverskm.shared.generated.resources.editor_word_wrap_off
import fileobserverskm.shared.generated.resources.editor_word_wrap_on
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import zhiqiu.app.fileobservers.core.util.DecompilerUtils
import zhiqiu.app.fileobservers.core.util.ResourceIdResolver
import zhiqiu.app.fileobservers.core.util.TranslateUtils
import zhiqiu.app.fileobservers.data.EditorDocuments
import zhiqiu.app.fileobservers.data.EditorSessionStore
import zhiqiu.app.fileobservers.getPlatform
import zhiqiu.app.fileobservers.ui.component.rememberCustomToastState
import zhiqiu.app.fileobservers.ui.component.ResponsiveTopBarActions
import zhiqiu.app.fileobservers.ui.component.TopBarItem
import zhiqiu.app.fileobservers.ui.navigation.LocalSettingsRepository
import zhiqiu.codeeditor.render.EditorTheme


import zhiqiu.codeeditor.components.NativeCodeEditor
import zhiqiu.codeeditor.components.NativeEditorStatusBar
import zhiqiu.codeeditor.components.NativeGoToLineDialog
import zhiqiu.codeeditor.components.NativeSearchReplacePanel
import zhiqiu.codeeditor.components.TranslateResultDialog
import zhiqiu.codeeditor.components.autoTargetLang
import zhiqiu.codeeditor.components.detectSourceLang
import zhiqiu.app.fileobservers.ui.screen.smalieditor.components.DecompileErrorDialog
import zhiqiu.app.fileobservers.ui.screen.smalieditor.components.DecompilingDialog
import zhiqiu.app.fileobservers.ui.screen.smalieditor.components.ResourceLookupDialog
import zhiqiu.app.fileobservers.ui.screen.texteditor.EditorSessionAutosave
import zhiqiu.codeeditor.NativeEditorEvent
import zhiqiu.codeeditor.text.EditorShortcut
import zhiqiu.codeeditor.toEditorEvent
import zhiqiu.app.fileobservers.core.util.AppEditorFileBridge
import zhiqiu.codeeditor.NativeEditorViewModel

/**
 * 原生编辑器版「Java 反编译结果查看」（对应 [zhiqiu.app.fileobservers.ui.screen.smalieditor.JavaDecompileScreen]）。
 *
 * 与 web view 版本的差异只是编辑器实现：这里用 [NativeCodeEditor] + [NativeEditorViewModel] 取代
 * [zhiqiu.app.fileobservers.ui.screen.texteditor.components.EditorWebView] + TextEditorViewModel，
 * 其余反编译/资源注释/资源查找逻辑完全一致（复用 [JavaDecompileNativeViewModel]）。
 */
data class JavaDecompileNativeScreen(
        val dexPath: String,
        val className: String,
        val decompileType: DecompilerUtils.DecompilerType = DecompilerUtils.DecompilerType.JADX,
        val jadxMode: DecompilerUtils.JadxMode = DecompilerUtils.JadxMode.AUTO
) : Screen {

    override val key = uniqueScreenKey

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        JavaDecompileNativeScreenContent(
                dexPath = dexPath,
                className = className,
                decompileType = decompileType,
                jadxMode = jadxMode,
                onBack = { navigator.pop() }
        )
    }
}

@Composable
fun JavaDecompileNativeScreenContent(
        dexPath: String,
        className: String,
        decompileType: DecompilerUtils.DecompilerType,
        jadxMode: DecompilerUtils.JadxMode,
        onBack: () -> Unit,
        nativeEditorViewModel: NativeEditorViewModel = remember { NativeEditorViewModel(fileBridge = AppEditorFileBridge) },
        viewModel: JavaDecompileNativeViewModel =
                remember(nativeEditorViewModel) {
                    JavaDecompileNativeViewModel(nativeEditorViewModel)
                }
) {
    val state by nativeEditorViewModel.state.collectAsState()
    val decompileState by viewModel.state.collectAsState()
    val toastState = rememberCustomToastState()
    val scope = rememberCoroutineScope()
    val clipboardManager = LocalClipboardManager.current
    val isDesktop = !getPlatform().name.startsWith("Android")
    val settingsRepository = LocalSettingsRepository.current

    var showResourceLookup by remember { mutableStateOf(false) }
    var showGotoLine by remember { mutableStateOf(false) }

    val apkPath = remember(dexPath) { ResourceIdResolver.findApkForDex(dexPath) }
    val actionsEnabled = decompileState.rawJavaCode != null && !decompileState.isDecompiling

    // 翻译弹窗状态
    var translateText by remember { mutableStateOf<String?>(null) }
    var translateSourceLang by remember { mutableStateOf("en") }
    var translateTargetLang by remember { mutableStateOf("zh-CN") }
    var translateResult by remember { mutableStateOf<String?>(null) }
    var translateIsLoading by remember { mutableStateOf(false) }
    var translateError by remember { mutableStateOf<String?>(null) }

    val copiedMsg = stringResource(Res.string.copied_to_clipboard)
    val cutDoneMsg = stringResource(Res.string.editor_cut_done)
    val pastedMsg = stringResource(Res.string.editor_pasted)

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

    fun selectedText(): String {
        val sel = nativeEditorViewModel.state.value.selection ?: return ""
        return sel.getSelectedText(nativeEditorViewModel.state.value.content.getLines())
    }

    fun copySelection() {
        val text = selectedText()
        if (text.isNotBlank()) {
            clipboardManager.setText(AnnotatedString(text))
            toastState.show(copiedMsg)
        }
    }

    fun cutSelection() {
        val s = nativeEditorViewModel.state.value
        val sel = s.selection
        if (sel != null && sel.isNotEmpty()) {
            val text = sel.getSelectedText(s.content.getLines())
            clipboardManager.setText(AnnotatedString(text))
            nativeEditorViewModel.onEvent(NativeEditorEvent.CutSelection)
            if (text.isNotBlank()) toastState.show(cutDoneMsg)
        } else {
            val currentLine = s.cursorLine.coerceIn(0, s.content.lineCount - 1)
            val lineText = s.content.getLine(currentLine)
            clipboardManager.setText(AnnotatedString(lineText))
            nativeEditorViewModel.onEvent(NativeEditorEvent.CutCurrentLine)
            toastState.show(cutDoneMsg)
        }
    }

    fun pasteSelection() {
        val clip = clipboardManager.getText()?.text ?: return
        if (clip.isNotBlank()) {
            nativeEditorViewModel.onEvent(NativeEditorEvent.PasteSelection(clip))
            toastState.show(pastedMsg)
        }
    }

    // 反编译结果只读，会话只记「上次看到哪」；两种反编译模式内容不同，各记各的
    val sessionDocumentId =
        remember(dexPath, className, decompileType, jadxMode) {
            EditorDocuments.java(dexPath, className, decompileType.name, jadxMode.name)
        }
    var sessionRestoreIssued by remember { mutableStateOf(false) }

    LaunchedEffect(dexPath, className, apkPath) {
        val session = EditorSessionStore.peek(sessionDocumentId)?.first
        viewModel.decompile(dexPath, className, decompileType, jadxMode, apkPath, session)
        sessionRestoreIssued = true
    }

    EditorSessionAutosave(
        viewModel = nativeEditorViewModel,
        documentId = sessionDocumentId,
        enabled = sessionRestoreIssued,
        persistDraft = false,
    )

    LaunchedEffect(Unit) { nativeEditorViewModel.uiEvents.collect { toastState.show(it) } }

    LaunchedEffect(Unit) { viewModel.toastEvents.collect { toastState.show(it) } }

    val isDark = MaterialTheme.colorScheme.background.red < 0.5f
    val editorTheme = remember(isDark) { if (isDark) EditorTheme.dark() else EditorTheme.light() }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
                topBar = {
                    JavaDecompileNativeTopBar(
                            isWordWrap = state.isWordWrap,
                            fileName = decompileState.fileName,
                            actionsEnabled = actionsEnabled,
                            annotateResources = decompileState.annotateResources,
                            hasApkResources = apkPath != null,
                            onBackClick = onBack,
                            onOpenSearch = {
                                nativeEditorViewModel.onEvent(NativeEditorEvent.OpenSearch)
                            },
                            onGoToLine = { showGotoLine = true },
                            onToggleWordWrap = {
                                nativeEditorViewModel.onEvent(NativeEditorEvent.ToggleWordWrap)
                            },
                            onToggleAnnotate = {
                                viewModel.setAnnotateResources(!decompileState.annotateResources)
                            },
                            onResourceLookup = { showResourceLookup = true }
                    )
                },
                bottomBar = { NativeEditorStatusBar(state = state) }
        ) { innerPadding ->
            Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                if (decompileState.isDecompiling) {
                    androidx.compose.material3.LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth()
                    )
                }

                Box(modifier = Modifier.weight(1f)) {
                    NativeCodeEditor(
                            state = state,
                            cursor = nativeEditorViewModel.cursor,
                            onLineContentChange = { lineIndex, newLineText ->
                                nativeEditorViewModel.onEvent(
                                        NativeEditorEvent.LineContentChanged(lineIndex, newLineText)
                                )
                            },
                            onCursorChange =
                                    remember(nativeEditorViewModel) {
                                        { line, column ->
                                            nativeEditorViewModel.onEvent(
                                                    NativeEditorEvent.CursorMoved(line, column)
                                            )
                                        }
                                    },
                            onEnterKey = { line, column ->
                                nativeEditorViewModel.onEvent(
                                        NativeEditorEvent.EnterPressed(line, column)
                                )
                            },
                            onEditorShortcut = { shortcut ->
                                if (shortcut == EditorShortcut.GoToLine) {
                                    showGotoLine = true
                                } else {
                                    shortcut.toEditorEvent()?.let(nativeEditorViewModel::onEvent)
                                }
                            },
                            onSelectionStarted =
                                    remember(nativeEditorViewModel) {
                                        { line, col ->
                                            nativeEditorViewModel.onEvent(
                                                    NativeEditorEvent.SelectionStarted(line, col)
                                            )
                                        }
                                    },
                            onSelectionUpdated =
                                    remember(nativeEditorViewModel) {
                                        { line, col ->
                                            nativeEditorViewModel.onEvent(
                                                    NativeEditorEvent.SelectionUpdated(line, col)
                                            )
                                        }
                                    },
                            onSelectionBoxChanged =
                                    remember(nativeEditorViewModel) {
                                        { anchorLine, anchorCol, focusLine, focusCol ->
                                            nativeEditorViewModel.onEvent(
                                                    NativeEditorEvent.SelectionBoxChanged(
                                                            anchorLine,
                                                            anchorCol,
                                                            focusLine,
                                                            focusCol,
                                                    )
                                            )
                                        }
                                    },
                            onSelectWord = { line, col ->
                                nativeEditorViewModel.onEvent(
                                        NativeEditorEvent.SelectWord(line, col)
                                )
                            },
                            onSelectionHandleDragged = { anchorLine, anchorCol, dragLine, dragCol ->
                                nativeEditorViewModel.onEvent(
                                        NativeEditorEvent.SelectionHandleDragged(
                                                anchorLine,
                                                anchorCol,
                                                dragLine,
                                                dragCol
                                        )
                                )
                            },
                            onSelectionCleared =
                                    remember(nativeEditorViewModel) {
                                        {
                                            nativeEditorViewModel.onEvent(
                                                    NativeEditorEvent.SelectionCleared
                                            )
                                        }
                                    },
                            onFontSizeChanged = {
                                nativeEditorViewModel.onEvent(NativeEditorEvent.FontSizeChanged(it))
                            },
                            onCopy = { copySelection() },
                            onCut = { cutSelection() },
                            onPaste = { pasteSelection() },
                            onPasteText = {
                                nativeEditorViewModel.onEvent(NativeEditorEvent.PasteSelection(it))
                            },
                            onSelectionTyped = {
                                nativeEditorViewModel.onEvent(
                                        NativeEditorEvent.PasteSelection(it)
                                )
                            },
                            onSelectAll = {
                                nativeEditorViewModel.onEvent(NativeEditorEvent.SelectAll)
                            },
                            onSelectLine = {
                                nativeEditorViewModel.onEvent(NativeEditorEvent.SelectLine(it))
                            },
                            onToggleFold = {
                                nativeEditorViewModel.onEvent(NativeEditorEvent.ToggleFold(it))
                            },
                            onTranslate = {
                                val text = selectedText()
                                if (text.isNotBlank()) startTranslate(text)
                            },
                            searchMatches = state.searchMatches,
                            searchCurrentIndex = state.searchCurrentIndex,
                            highlightCache = nativeEditorViewModel.highlightCache,
                            theme = editorTheme,
                            modifier = Modifier.fillMaxSize()
                    )

                    NativeSearchReplacePanel(state = state, viewModel = nativeEditorViewModel)
                }
            }
        }

        if (showGotoLine) {
            NativeGoToLineDialog(
                    lineCount = state.content.lineCount,
                    onConfirm = { line ->
                        showGotoLine = false
                        nativeEditorViewModel.onEvent(NativeEditorEvent.GoToLine(line))
                    },
                    onDismiss = { showGotoLine = false }
            )
        }

        decompileState.error?.let { error ->
            DecompileErrorDialog(
                    error = error,
                    onDismiss = {
                        viewModel.clearError()
                        onBack()
                    }
            )
        }

        if (decompileState.isDecompiling) {
            DecompilingDialog()
        }

        if (showResourceLookup && apkPath != null) {
            ResourceLookupDialog(
                    onDismiss = { showResourceLookup = false },
                    onSearch = { query -> ResourceIdResolver.search(apkPath, query) },
                    onLookupId = { hex -> ResourceIdResolver.lookupHex(apkPath, hex) }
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
                    onDismiss = { translateText = null }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun JavaDecompileNativeTopBar(
        isWordWrap: Boolean,
        fileName: String,
        actionsEnabled: Boolean,
        annotateResources: Boolean,
        hasApkResources: Boolean,
        onBackClick: () -> Unit,
        onOpenSearch: () -> Unit,
        onGoToLine: () -> Unit,
        onToggleWordWrap: () -> Unit,
        onToggleAnnotate: () -> Unit,
        onResourceLookup: () -> Unit,
) {
    // 获取 i18n 字符串
    val searchText = stringResource(Res.string.editor_search_hint)
    val annotateText = stringResource(Res.string.editor_annotate_resources)
    val lookupText = stringResource(Res.string.editor_resource_lookup)
    val goToLineText = stringResource(Res.string.editor_go_to_line)
    val wordWrapText = stringResource(
        if (isWordWrap) Res.string.editor_word_wrap_on else Res.string.editor_word_wrap_off
    )

    val items = buildList {
        add(TopBarItem("search", Icons.Filled.Search, searchText, onOpenSearch, actionsEnabled))
        if (hasApkResources) {
            add(
                TopBarItem(
                    key = "annotate",
                    icon = Icons.Filled.Comment,
                    label = annotateText,
                    onClick = onToggleAnnotate,
                    enabled = actionsEnabled,
                    tint = if (annotateResources) MaterialTheme.colorScheme.primary else null,
                )
            )
            add(TopBarItem("lookup", Icons.Filled.AutoStories, lookupText, onResourceLookup, actionsEnabled))
        }
        add(TopBarItem("goto", Icons.AutoMirrored.Filled.KeyboardArrowRight, goToLineText, onGoToLine, actionsEnabled))
        add(TopBarItem("wrap", Icons.Filled.WrapText, wordWrapText, onToggleWordWrap))
    }

    TopAppBar(
            title = {
                Text(
                        text = fileName,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        fontSize = 14.sp
                )
            },
            navigationIcon = {
                IconButton(onClick = onBackClick) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            },
            actions = { ResponsiveTopBarActions(items = items) },
            colors =
                    TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer
                    )
    )
}
