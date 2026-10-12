package zhiqiu.app.fileobservers.ui.screen.smalinativeeditor

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import zhiqiu.app.fileobservers.core.util.DexParser
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.focusable
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.core.screen.uniqueScreenKey
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.copied_to_clipboard
import fileobserverskm.shared.generated.resources.editor_cut_done
import fileobserverskm.shared.generated.resources.editor_pasted
import fileobserverskm.shared.generated.resources.editor_save_failed
import fileobserverskm.shared.generated.resources.editor_saved
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
import zhiqiu.app.fileobservers.core.util.DecompilerUtils
import zhiqiu.app.fileobservers.core.util.ResourceIdResolver
import zhiqiu.app.fileobservers.core.util.SmaliCodeHelper
import zhiqiu.app.fileobservers.core.util.SmaliMember
import zhiqiu.app.fileobservers.core.util.SmaliMemberType
import zhiqiu.app.fileobservers.core.util.TranslateUtils
import zhiqiu.app.fileobservers.data.EditorDocuments
import zhiqiu.app.fileobservers.data.EditorSessionStore
import zhiqiu.app.fileobservers.data.SettingsRepository
import zhiqiu.app.fileobservers.getPlatform
import zhiqiu.app.fileobservers.ui.component.MacProgressIndicator
import zhiqiu.app.fileobservers.ui.component.rememberCustomToastState
import zhiqiu.app.fileobservers.ui.component.rememberUnsavedExitHandler
import zhiqiu.app.fileobservers.ui.navigation.LocalSettingsRepository
import zhiqiu.app.fileobservers.ui.screen.ai.AiViewModelHolder
import zhiqiu.app.fileobservers.ui.screen.iranalyzer.IrAnalysisScreen
import zhiqiu.codeeditor.render.EditorTheme


import zhiqiu.codeeditor.components.NativeCodeEditor
import zhiqiu.codeeditor.components.NativeSearchReplacePanel
import zhiqiu.codeeditor.components.TranslateResultDialog
import zhiqiu.codeeditor.components.autoTargetLang
import zhiqiu.codeeditor.components.detectSourceLang
import zhiqiu.app.fileobservers.ui.screen.smalieditor.components.DecompileModeDialog
import zhiqiu.app.fileobservers.ui.screen.smalieditor.components.ResourceLookupDialog
import zhiqiu.app.fileobservers.ui.screen.smalieditor.components.SavingDialog
import zhiqiu.app.fileobservers.ui.screen.smalieditor.components.SmaliAiSidePanel
import zhiqiu.app.fileobservers.ui.screen.smalieditor.components.SmaliMembersDialog
import zhiqiu.app.fileobservers.ui.screen.texteditor.EditorSessionAutosave
import zhiqiu.codeeditor.components.NativeGoToLineDialog
import zhiqiu.app.fileobservers.ui.screen.smalinativeeditor.components.SmaliNativeEditorTopBar
import zhiqiu.app.fileobservers.ui.util.rememberWindowSizeClass
import zhiqiu.codeeditor.NativeEditorEvent
import zhiqiu.codeeditor.text.EditorShortcut
import zhiqiu.codeeditor.toEditorEvent
import zhiqiu.app.fileobservers.core.util.AppEditorFileBridge
import zhiqiu.codeeditor.NativeEditorViewModel

data class SmaliNativeEditorScreen(
        val dexPath: String,
        val className: String,
) : Screen {

    override val key = uniqueScreenKey

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val settingsRepository = LocalSettingsRepository.current
        val decompileType by
                settingsRepository.decompileType.collectAsState(
                        initial = SettingsRepository.VALUE_DECOMPILE_JADX
                )
        val decompileJadxMode by
                settingsRepository.decompileJadxMode.collectAsState(
                        initial = SettingsRepository.VALUE_JADX_MODE_AUTO
                )
        SmaliNativeEditorScreenContent(
                dexPath = dexPath,
                className = className,
                onBack = { navigator.pop() },
                onNavigateToDecompile = { type, mode ->
                    navigator.push(JavaDecompileNativeScreen(dexPath, className, type, mode))
                },
                onNavigateToIrAnalysis = { navigator.push(IrAnalysisScreen(dexPath, className)) },
                decompileType = decompileType,
                decompileJadxMode = decompileJadxMode
        )
    }
}

@Composable
fun SmaliNativeEditorScreenContent(
        dexPath: String,
        className: String,
        onBack: () -> Unit,
        onNavigateToDecompile: (DecompilerUtils.DecompilerType, DecompilerUtils.JadxMode) -> Unit =
                { _, _ ->
                },
        onNavigateToIrAnalysis: () -> Unit = {},
        decompileType: String = SettingsRepository.VALUE_DECOMPILE_JADX,
        decompileJadxMode: String = SettingsRepository.VALUE_JADX_MODE_AUTO,
        nativeEditorViewModel: NativeEditorViewModel = remember { NativeEditorViewModel(fileBridge = AppEditorFileBridge) },
        viewModel: SmaliNativeEditorViewModel =
                remember(nativeEditorViewModel) {
                    SmaliNativeEditorViewModel(nativeEditorViewModel)
                },
) {
    val state by nativeEditorViewModel.state.collectAsState()
    val smaliState by viewModel.state.collectAsState()
    val toastState = rememberCustomToastState()
    val scope = rememberCoroutineScope()
    val clipboardManager = LocalClipboardManager.current
    val isDesktop = !getPlatform().name.startsWith("Android")
    val settingsRepository = LocalSettingsRepository.current
    val aiViewModel = remember { AiViewModelHolder.getViewModel() }
    val windowSizeClass = rememberWindowSizeClass()

    var showDecompileDialog by remember { mutableStateOf(false) }
    var showMembersDialog by remember { mutableStateOf(false) }
    var showAiSidePanel by remember { mutableStateOf(false) }
    var showGotoLineDialog by remember { mutableStateOf(false) }
    var showResourceLookup by remember { mutableStateOf(false) }
    var isSavingAndExit by remember { mutableStateOf(false) }

    val apkPath = remember(dexPath) { ResourceIdResolver.findApkForDex(dexPath) }

    // 翻译弹窗状态
    var translateText by remember { mutableStateOf<String?>(null) }
    var translateSourceLang by remember { mutableStateOf("en") }
    var translateTargetLang by remember { mutableStateOf("zh-CN") }
    var translateResult by remember { mutableStateOf<String?>(null) }
    var translateIsLoading by remember { mutableStateOf(false) }
    var translateError by remember { mutableStateOf<String?>(null) }

    val savedMsg = stringResource(Res.string.editor_saved)
    val saveFailedMsg = stringResource(Res.string.editor_save_failed)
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

    val currentJadxMode =
            when (decompileJadxMode) {
                SettingsRepository.VALUE_JADX_MODE_RESTRUCTURE ->
                        DecompilerUtils.JadxMode.RESTRUCTURE
                SettingsRepository.VALUE_JADX_MODE_SIMPLE -> DecompilerUtils.JadxMode.SIMPLE
                SettingsRepository.VALUE_JADX_MODE_FALLBACK -> DecompilerUtils.JadxMode.FALLBACK
                else -> DecompilerUtils.JadxMode.AUTO
            }
    val navigateWithCurrentDecompileSettings = {
        onNavigateToDecompile(DecompilerUtils.DecompilerType.JADX, currentJadxMode)
    }

    // 生成的 smali 没有文本草稿：会话只记「上次看到哪」
    val sessionDocumentId = remember(dexPath, className) { EditorDocuments.smali(dexPath, className) }
    var sessionRestoreIssued by remember { mutableStateOf(false) }

    LaunchedEffect(dexPath, className) {
        val session = EditorSessionStore.peek(sessionDocumentId)?.first
        viewModel.loadSmaliFromDex(dexPath, className, session)
        sessionRestoreIssued = true
    }

    EditorSessionAutosave(
        viewModel = nativeEditorViewModel,
        documentId = sessionDocumentId,
        enabled = sessionRestoreIssued,
        persistDraft = false,
    )

    // 退出编辑器时确定性释放 dex 编辑会话缓存（大 ClassDef map 与临时目录），
    // 不依赖 ViewModel.onCleared（在 Voyager 导航中不一定触发），避免内存泄漏。
    DisposableEffect(dexPath) {
        onDispose { DexParser.clearDexEditContext(dexPath) }
    }

    LaunchedEffect(Unit) { nativeEditorViewModel.uiEvents.collect { toastState.show(it) } }

    LaunchedEffect(Unit) { viewModel.toastEvents.collect { toastState.show(it) } }

    // 编辑态与注释互斥（FR-006）：一旦用户编辑，关闭并禁用注释开关，保留缓冲内容
    LaunchedEffect(state.isModified) { if (state.isModified) viewModel.onEditStarted() }

    val handleBack = rememberUnsavedExitHandler(
        isModified = state.isModified,
        onBack = {
            if (state.isModified) {
                true // 有未保存修改：交由确认框处理（不退出页面）
            } else {
                onBack()
                false
            }
        },
        onSaveAndExit = {
            isSavingAndExit = true
            viewModel.saveSmaliToDex { success ->
                isSavingAndExit = false
                if (success) onBack()
            }
        },
        onDiscardAndExit = { onBack() }
    )

    val appendSmaliContext = { title: String, content: String ->
        aiViewModel.appendToInput("### $title\n```smali\n$content\n```")
        showAiSidePanel = true
    }
    val appendSelectionToAi = {
        val selection = selectedText()
        if (selection.isBlank()) {
            toastState.show("No selection")
        } else {
            appendSmaliContext("选区里的 smali 代码", selection)
        }
    }
    val appendCurrentMemberToAi = {
        val cursorLine = state.cursorLine
        val member =
                smaliState.members.lastOrNull {
                    it.type == SmaliMemberType.METHOD && it.line <= cursorLine
                }
        if (member == null) {
            toastState.show("当前光标不在方法里")
        } else {
            val content = nativeEditorViewModel.getText()
            val memberText = extractSmaliMemberText(content, member, smaliState.members)
            if (memberText.isBlank()) {
                toastState.show("没有拿到当前方法代码")
            } else {
                scope.launch {
                    toastState.show("正在反编译 Java...")
                    val targetClassName = smaliState.className.ifBlank { className }
                    val javaMethod =
                            runCatching {
                                        withContext(Dispatchers.IO) {
                                            val javaCode =
                                                    DecompilerUtils.decompileWithJadx(
                                                            dexFile = File(dexPath),
                                                            className = targetClassName,
                                                            mode = currentJadxMode
                                                    )
                                            SmaliCodeHelper.extractJavaMethod(
                                                    javaCode,
                                                    member,
                                                    targetClassName
                                            )
                                        }
                                    }
                                    .getOrNull()

                    val methodTitle = "${member.name}${member.descriptor}".trim()
                    aiViewModel.appendToInput(
                            buildString {
                                appendLine("### $methodTitle 方法的 smali 代码")
                                appendLine("```smali")
                                appendLine(memberText)
                                appendLine("```")
                                if (!javaMethod.isNullOrBlank()) {
                                    appendLine()
                                    appendLine("### $methodTitle 对应的 Java 代码")
                                    appendLine("```java")
                                    appendLine(javaMethod)
                                    appendLine("```")
                                }
                            }
                    )
                    showAiSidePanel = true
                    if (javaMethod.isNullOrBlank()) {
                        toastState.show("没匹配到对应的 Java 方法")
                    }
                }
                Unit
            }
        }
    }
    val appendCurrentFileToAi = {
        val content = nativeEditorViewModel.getText()
        if (content.isBlank()) {
            toastState.show("No file content")
        } else {
            appendSmaliContext(
                    "${state.fileName.ifBlank { smaliState.className }} 的 smali 代码",
                    content
            )
        }
    }

    if (isSavingAndExit) {
        SavingDialog()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
                topBar = {
                    SmaliNativeEditorTopBar(
                            editorState = state,
                            editorViewModel = nativeEditorViewModel,
                            onBackClick = handleBack,
                            onSaveClick = {
                                viewModel.saveSmaliToDex { success ->
                                    toastState.show(if (success) savedMsg else saveFailedMsg)
                                }
                            },
                            onDecompileClick = navigateWithCurrentDecompileSettings,
                            onDecompileLongClick = { showDecompileDialog = true },
                            onIrAnalysisClick = onNavigateToIrAnalysis,
                            onTitleClick = { showMembersDialog = true },
                            onAiClick = { showAiSidePanel = !showAiSidePanel },
                            onCopySelection = { copySelection() },
                            onJumpToLine = { showGotoLineDialog = true },
                            onOpenSearch = {
                                nativeEditorViewModel.onEvent(NativeEditorEvent.OpenSearch)
                            },
                            annotateResources = smaliState.annotateResources,
                            annotateEnabled = smaliState.annotateEnabled,
                            hasApkResources = apkPath != null,
                            onToggleAnnotate = {
                                viewModel.setAnnotateResources(!smaliState.annotateResources)
                            },
                            onResourceLookup = { showResourceLookup = true },
                            windowSizeClass = windowSizeClass
                    )
                }
        ) { innerPadding ->
            Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                if (state.isLoading) {
                    MacProgressIndicator(progress = null, modifier = Modifier.fillMaxWidth())
                }

                state.error?.let { error ->
                    Box(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            contentAlignment = Alignment.Center
                    ) { Text(error, color = MaterialTheme.colorScheme.error) }
                }
                        ?: run {
                            Row(modifier = Modifier.weight(1f)) {
                                val editorFocusRequester = remember { FocusRequester() }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .focusRequester(editorFocusRequester)
                                        .focusable()
                                        .onPreviewKeyEvent { event: KeyEvent ->
                                            val action = resolveSmaliEditorKeyAction(
                                                key = event.key,
                                                ctrlOrMetaDown = event.isCtrlPressed || event.isMetaPressed,
                                                shiftDown = event.isShiftPressed,
                                                type = event.type,
                                            )
                                            when (action) {
                                                SmaliEditorKeyAction.Save -> {
                                                    if (state.isModified) {
                                                        viewModel.saveSmaliToDex { success ->
                                                            toastState.show(if (success) savedMsg else saveFailedMsg)
                                                        }
                                                    }
                                                    true
                                                }
                                                SmaliEditorKeyAction.Undo -> {
                                                    nativeEditorViewModel.onEvent(NativeEditorEvent.Undo)
                                                    true
                                                }
                                                SmaliEditorKeyAction.Redo -> {
                                                    nativeEditorViewModel.onEvent(NativeEditorEvent.Redo)
                                                    true
                                                }
                                                SmaliEditorKeyAction.SelectAll -> {
                                                    nativeEditorViewModel.onEvent(NativeEditorEvent.SelectAll)
                                                    true
                                                }
                                                SmaliEditorKeyAction.OpenSearch -> {
                                                    nativeEditorViewModel.onEvent(NativeEditorEvent.OpenSearch)
                                                    true
                                                }
                                                SmaliEditorKeyAction.GotoLine -> {
                                                    showGotoLineDialog = true
                                                    true
                                                }
                                                SmaliEditorKeyAction.ToggleWordWrap -> {
                                                    nativeEditorViewModel.onEvent(NativeEditorEvent.ToggleWordWrap)
                                                    true
                                                }
                                                SmaliEditorKeyAction.RequestBack -> {
                                                    // 覆盖层（搜索/选区）优先收起，其次才是返回
                                                    if (state.isSearchOpen || state.selection != null) {
                                                        nativeEditorViewModel.onEvent(
                                                                NativeEditorEvent.DismissOverlay,
                                                        )
                                                    } else {
                                                        handleBack()
                                                    }
                                                    true
                                                }
                                                SmaliEditorKeyAction.None -> false
                                            }
                                        }
                                ) {
                                    val isDark = MaterialTheme.colorScheme.background.red < 0.5f
                                    val editorTheme =
                                            remember(isDark) {
                                                if (isDark) EditorTheme.dark()
                                                else EditorTheme.light()
                                            }
                                    NativeCodeEditor(
                                            state = state,
                                            cursor = nativeEditorViewModel.cursor,
                                            onLineContentChange = { lineIndex, newLineText ->
                                                nativeEditorViewModel.onEvent(
                                                        NativeEditorEvent.LineContentChanged(
                                                                lineIndex,
                                                                newLineText
                                                        )
                                                )
                                            },
                                            onCursorChange =
                                                    remember(nativeEditorViewModel) {
                                                        { line, column ->
                                                            nativeEditorViewModel.onEvent(
                                                                    NativeEditorEvent.CursorMoved(
                                                                            line,
                                                                            column
                                                                    )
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
                                                    showGotoLineDialog = true
                                                } else {
                                                    shortcut.toEditorEvent()?.let(
                                                            nativeEditorViewModel::onEvent,
                                                    )
                                                }
                                            },
                                            onSelectionStarted =
                                                    remember(nativeEditorViewModel) {
                                                        { line, col ->
                                                            nativeEditorViewModel.onEvent(
                                                                    NativeEditorEvent
                                                                            .SelectionStarted(
                                                                                    line,
                                                                                    col
                                                                            )
                                                            )
                                                        }
                                                    },
                                            onSelectionUpdated =
                                                    remember(nativeEditorViewModel) {
                                                        { line, col ->
                                                            nativeEditorViewModel.onEvent(
                                                                    NativeEditorEvent
                                                                            .SelectionUpdated(
                                                                                    line,
                                                                                    col
                                                                            )
                                                            )
                                                        }
                                                    },
                                            onSelectionBoxChanged =
                                                    remember(nativeEditorViewModel) {
                                                        { anchorLine, anchorCol, focusLine, focusCol ->
                                                            nativeEditorViewModel.onEvent(
                                                                    NativeEditorEvent
                                                                            .SelectionBoxChanged(
                                                                                    anchorLine,
                                                                                    anchorCol,
                                                                                    focusLine,
                                                                                    focusCol
                                                                            )
                                                            )
                                                        }
                                                    },
                                            onSelectWord = { line, col ->
                                                nativeEditorViewModel.onEvent(
                                                        NativeEditorEvent.SelectWord(line, col)
                                                )
                                            },
                                            onSelectionHandleDragged = {
                                                    anchorLine,
                                                    anchorCol,
                                                    dragLine,
                                                    dragCol ->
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
                                                                    NativeEditorEvent
                                                                            .SelectionCleared
                                                            )
                                                        }
                                                    },
                                            onFontSizeChanged = {
                                                nativeEditorViewModel.onEvent(
                                                        NativeEditorEvent.FontSizeChanged(it)
                                                )
                                            },
                                            onCopy = { copySelection() },
                                            onCut = { cutSelection() },
                                            onPaste = { pasteSelection() },
                                            onPasteText = {
                                                nativeEditorViewModel.onEvent(
                                                        NativeEditorEvent.PasteSelection(it)
                                                )
                                            },
                                            onSelectionTyped = {
                                                nativeEditorViewModel.onEvent(
                                                        NativeEditorEvent.PasteSelection(it)
                                                )
                                            },
                                            onSelectAll = {
                                                nativeEditorViewModel.onEvent(
                                                        NativeEditorEvent.SelectAll
                                                )
                                            },
                                            onSelectLine = {
                                                nativeEditorViewModel.onEvent(
                                                        NativeEditorEvent.SelectLine(it)
                                                )
                                            },
                                            onToggleFold = {
                                                nativeEditorViewModel.onEvent(
                                                        NativeEditorEvent.ToggleFold(it)
                                                )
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

                                    NativeSearchReplacePanel(
                                            state = state,
                                            viewModel = nativeEditorViewModel
                                    )
                                }
                                if (isDesktop && showAiSidePanel) {
                                    SmaliAiSidePanel(
                                            onClose = { showAiSidePanel = false },
                                            onAddSelection = appendSelectionToAi,
                                            onAddCurrentMember = appendCurrentMemberToAi,
                                            onAddCurrentFile = appendCurrentFileToAi,
                                            viewModel = aiViewModel
                                    )
                                }
                            }
                        }
            }
        }

        if (showDecompileDialog) {
            DecompileModeDialog(
                    className =
                            smaliState
                                    .className
                                    .removePrefix("L")
                                    .removeSuffix(";")
                                    .replace('/', '.'),
                    currentType = decompileType,
                    currentJadxMode = decompileJadxMode,
                    settingsRepository = settingsRepository,
                    onDismiss = { showDecompileDialog = false },
                    onSelect = { type, mode ->
                        showDecompileDialog = false
                        onNavigateToDecompile(type, mode)
                    }
            )
        }
        if (showMembersDialog) {
            SmaliMembersDialog(
                    members = smaliState.members,
                    onDismiss = { showMembersDialog = false },
                    onMemberClick = { line -> viewModel.goToLine(line - 1) }
            )
        }
        if (showGotoLineDialog) {
            NativeGoToLineDialog(
                    lineCount = state.content.lineCount,
                    onDismiss = { showGotoLineDialog = false },
                    onConfirm = { line ->
                        showGotoLineDialog = false
                        viewModel.goToLine(line - 1)
                    }
            )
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
                    onDismiss = { translateText = null },
            )
        }
    }
}

private fun extractSmaliMemberText(
        content: String,
        member: SmaliMember,
        members: List<SmaliMember>
): String {
    val lines = content.lines()
    if (lines.isEmpty()) return ""
    val startIndex = (member.line - 1).coerceIn(0, lines.lastIndex)
    val nextMemberLine = members.filter { it.line > member.line }.minOfOrNull { it.line }
    val endExclusive = nextMemberLine?.let { (it - 1).coerceAtLeast(startIndex + 1) } ?: lines.size
    return lines.subList(startIndex, endExclusive.coerceAtMost(lines.size))
            .joinToString("\n")
            .trimEnd()
}
