package zhiqiu.app.fileharbor.ui.screen.texteditor
import zhiqiu.applewidgets.kmp.theme.LocalContentColor
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import zhiqiu.app.fileharbor.ui.m3.AlertDialog
import zhiqiu.app.fileharbor.ui.m3.ExperimentalMaterial3Api
import zhiqiu.app.fileharbor.ui.m3.IconButton
import zhiqiu.app.fileharbor.ui.m3.Scaffold
import zhiqiu.app.fileharbor.ui.m3.TextButton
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
import fileharbor.shared.generated.resources.Res
import fileharbor.shared.generated.resources.cancel
import fileharbor.shared.generated.resources.confirm
import fileharbor.shared.generated.resources.xml_archive_update_title
import fileharbor.shared.generated.resources.xml_archive_update_message
import fileharbor.shared.generated.resources.xml_archive_auto_sign
import fileharbor.shared.generated.resources.copied_to_clipboard
import fileharbor.shared.generated.resources.editor_cut_done
import fileharbor.shared.generated.resources.editor_pasted
import fileharbor.shared.generated.resources.editor_discard_exit
import fileharbor.shared.generated.resources.editor_save_exit
import fileharbor.shared.generated.resources.editor_unsaved_changes
import fileharbor.shared.generated.resources.editor_unsaved_message
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
import zhiqiu.app.fileharbor.core.util.ApkXmlRecompiler
import zhiqiu.app.fileharbor.core.util.TranslateUtils
import zhiqiu.app.fileharbor.data.EditorDocuments
import zhiqiu.app.fileharbor.data.EditorSessionStore
import zhiqiu.app.fileharbor.getDefaultWorkDirPath
import zhiqiu.app.fileharbor.ui.component.AppDialog
import zhiqiu.app.fileharbor.ui.component.DialogPrimaryButton
import zhiqiu.app.fileharbor.ui.component.DialogTextButton
import zhiqiu.app.fileharbor.ui.component.DialogTitle
import zhiqiu.app.fileharbor.ui.component.ProgressOverlay
import zhiqiu.app.fileharbor.ui.component.rememberCustomToastState
import zhiqiu.app.fileharbor.ui.platform.PlatformBackHandler
import zhiqiu.codeeditor.render.EditorTheme
import zhiqiu.codeeditor.buffer.LargeFileStrategy

import zhiqiu.codeeditor.components.NativeCodeEditor
import zhiqiu.codeeditor.components.NativeEditorStatusBar
import zhiqiu.codeeditor.components.NativeGoToLineDialog
import zhiqiu.codeeditor.components.NativeSearchReplacePanel
import zhiqiu.codeeditor.components.TranslateResultDialog
import zhiqiu.codeeditor.components.autoTargetLang
import zhiqiu.codeeditor.components.detectSourceLang
import zhiqiu.codeeditor.render.isDarkTheme
import zhiqiu.app.fileharbor.ui.navigation.LocalSettingsRepository
import zhiqiu.app.fileharbor.ui.navigation.LocalKeystoreRepository
import zhiqiu.app.fileharbor.ui.screen.texteditor.components.TextEditorTopBar
import zhiqiu.codeeditor.NativeEditorEvent
import zhiqiu.codeeditor.SearchOption
import zhiqiu.codeeditor.toEditorEvent
import zhiqiu.app.fileharbor.core.util.AppEditorFileBridge
import zhiqiu.codeeditor.NativeEditorViewModel
import zhiqiu.codeeditor.text.EditorShortcut

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TextEditorScreenContent(
    onBack: () -> Unit,
    initialFilePath: String? = null,
    sourceApkPath: String? = null,
    sourceEntryName: String? = null,
    initialSearchQuery: String = "",
    initialSearchCaseSensitive: Boolean = false,
    initialSearchRegex: Boolean = false,
    viewModel: NativeEditorViewModel = remember { NativeEditorViewModel(fileBridge = AppEditorFileBridge) },
) {
    val state by viewModel.state.collectAsState()
    val isSaving by viewModel.isSaving.collectAsState()
    ApplyEditorFontSetting(viewModel)

    // APK 内解出的 XML 按「APK + 条目」记会话：每次解压的临时路径都不一样，按路径存等于每次都是新档
    val documentId =
        remember(initialFilePath, sourceApkPath, sourceEntryName) {
            if (initialFilePath != null) {
                EditorDocuments.file(initialFilePath, sourceApkPath, sourceEntryName)
            } else {
                EditorDocuments.NOTE
            }
        }
    // 恢复指令发出前不能自动落盘，否则空文档会话会覆盖掉刚读出来的那份
    var sessionRestoreIssued by remember { mutableStateOf(false) }
    // 放弃/保存退出后禁止再写草稿，否则去抖落盘会把刚清掉的草稿又写回去
    var suppressSessionPersist by remember { mutableStateOf(false) }

    val toastState = rememberCustomToastState()
    val clipboardManager = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val settingsRepository = LocalSettingsRepository.current

    var showExitDialog by remember { mutableStateOf(false) }
    var showArchiveUpdate by remember { mutableStateOf(false) }
    var updatingArchive by remember { mutableStateOf(false) }
    var autoSignArchive by remember { mutableStateOf(settingsRepository.apkAutoResignFirst) }
    var showGotoLine by remember { mutableStateOf(false) }

    fun requestExit() {
        if (updatingArchive || isSaving) return
        val current = viewModel.state.value
        if (!current.sourceApkPath.isNullOrBlank() && !current.sourceEntryName.isNullOrBlank() &&
            (current.isModified || viewModel.pendingArchiveContent() != null)
        ) {
            showArchiveUpdate = true
        } else if (current.isModified) {
            showExitDialog = true
        } else {
            onBack()
        }
    }

    /** 放弃未保存内容：清会话草稿，下次打开读磁盘原文件。 */
    suspend fun discardUnsavedSession() {
        suppressSessionPersist = true
        EditorSessionStore.store(
            documentId = documentId,
            session = viewModel.currentSession(),
            draft = null,
        )
    }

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

    val copiedMsg = stringResource(Res.string.copied_to_clipboard)
    val cutDoneMsg = stringResource(Res.string.editor_cut_done)
    val pastedMsg = stringResource(Res.string.editor_pasted)

    fun selectedText(): String {
        val sel = viewModel.state.value.selection ?: return ""
        return sel.getSelectedText(
            viewModel.state.value.content.getLines(),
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
            val text = sel.getSelectedText(state.content.getLines())
            clipboardManager.setText(AnnotatedString(text))
            viewModel.onEvent(NativeEditorEvent.CutSelection)
            if (text.isNotBlank()) toastState.show(cutDoneMsg)
        } else {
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

    val keyHandler: (KeyEvent) -> Boolean = { event ->
        if (event.type != KeyEventType.KeyDown) {
            false
        } else {
            val ctrl = event.isCtrlPressed || event.isMetaPressed
            when {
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
                    // 覆盖层（搜索/选区）优先收起，其次才是退出确认
                    if (viewModel.state.value.isSearchOpen || viewModel.state.value.selection != null) {
                        viewModel.onEvent(NativeEditorEvent.DismissOverlay)
                        true
                    } else {
                        requestExit()
                        true
                    }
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

    LaunchedEffect(initialFilePath, sourceApkPath, sourceEntryName) {
        viewModel.setSourceContext(sourceApkPath, sourceEntryName)
        // 仅当显式传入文件路径时才加载；无路径（便签态）只有草稿可恢复
        if (state.content.lineCount <= 1 && !state.isLoading) {
            val restored = EditorSessionStore.peek(documentId)
            val session = restored?.first
            val draft = restored?.second
            when {
                // 上次离开时有未保存改动：用草稿开路，基线仍是磁盘那份（便签则没有基线）
                draft != null -> viewModel.loadDraft(draft, initialFilePath ?: "", session)

                initialFilePath != null ->
                    viewModel.onEvent(NativeEditorEvent.LoadFile(initialFilePath, session))
            }
        }
        sessionRestoreIssued = true
    }

    // 从搜索结果跳转进来：文档装载完成后打开搜索栏、高亮关键词并定位到首个命中（编辑器会自动滚到光标行）
    val initialHighlightApplied = remember { mutableStateOf(false) }
    LaunchedEffect(
        initialFilePath,
        initialSearchQuery,
        initialSearchCaseSensitive,
        initialSearchRegex,
        state.isLoading,
        state.filePath,
    ) {
        if (initialHighlightApplied.value || initialSearchQuery.isEmpty()) return@LaunchedEffect
        if (initialFilePath == null || state.isLoading || state.filePath != initialFilePath) return@LaunchedEffect
        initialHighlightApplied.value = true
        viewModel.onEvent(NativeEditorEvent.OpenSearch)
        if (initialSearchCaseSensitive) {
            viewModel.onEvent(NativeEditorEvent.SearchOptionToggled(SearchOption.CASE))
        }
        if (initialSearchRegex) {
            viewModel.onEvent(NativeEditorEvent.SearchOptionToggled(SearchOption.REGEX))
        }
        viewModel.onEvent(NativeEditorEvent.SearchQueryChanged(initialSearchQuery))
    }

    EditorSessionAutosave(
        viewModel,
        documentId,
        enabled = sessionRestoreIssued && !suppressSessionPersist,
    )

    LaunchedEffect(Unit) {
        viewModel.uiEvents.collect { toastState.show(it) }
    }

    PlatformBackHandler { requestExit() }

    if (showArchiveUpdate) {
        val signingKeys = LocalKeystoreRepository.current
        AppDialog(
            onDismiss = { if (!updatingArchive) showArchiveUpdate = false },
            title = { DialogTitle(stringResource(Res.string.xml_archive_update_title)) },
            buttons = {
                DialogTextButton(
                    label = stringResource(Res.string.cancel),
                    onClick = {
                        if (!updatingArchive) {
                            showArchiveUpdate = false
                            scope.launch {
                                discardUnsavedSession()
                                onBack()
                            }
                        }
                    },
                )
                Spacer(Modifier.width(8.dp))
                DialogPrimaryButton(
                    label = stringResource(Res.string.confirm),
                    enabled = !updatingArchive,
                    onClick = {
                        updatingArchive = true
                        scope.launch {
                            try {
                                if (viewModel.state.value.isModified && !viewModel.save()) return@launch
                                val current = viewModel.state.value
                                val apk = current.sourceApkPath ?: return@launch
                                val entry = current.sourceEntryName ?: return@launch
                                val content = viewModel.pendingArchiveContent() ?: return@launch
                                val scheme = settingsRepository.apkSignSchemeFirst()
                                val key = signingKeys.activeKeystore.value
                                val sign = autoSignArchive
                                val result = withContext(Dispatchers.IO) {
                                    ApkXmlRecompiler.recompile(apk, entry, content, sign, key, scheme)
                                }
                                result.onSuccess {
                                    zhiqiu.app.fileharbor.ui.screen.filelist.ArchiveInPlaceDirtyBridge.committed(apk, entry)
                                    showArchiveUpdate = false
                                    discardUnsavedSession()
                                    onBack()
                                }.onFailure { toastState.show(it.message.orEmpty()) }
                            } finally {
                                updatingArchive = false
                            }
                        }
                    },
                )
            },
        ) {
            BasicText(
                stringResource(Res.string.xml_archive_update_message, state.fileName),
                style = OinkTheme.textStyles.body.copy(color = OinkTheme.colors.text2),
            )
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                zhiqiu.app.fileharbor.ui.m3.Checkbox(
                    checked = autoSignArchive,
                    onCheckedChange = { autoSignArchive = it },
                    enabled = !updatingArchive,
                )
                BasicText(
                    stringResource(Res.string.xml_archive_auto_sign),
                    style = OinkTheme.textStyles.body.copy(color = OinkTheme.colors.text),
                )
            }
        }
    }

    if (showExitDialog) {
        AppDialog(
            onDismiss = { showExitDialog = false },
            title = { DialogTitle(stringResource(Res.string.editor_unsaved_changes)) },
            buttons = {
                DialogTextButton(
                    label = stringResource(Res.string.editor_discard_exit),
                    onClick = {
                        showExitDialog = false
                        scope.launch {
                            discardUnsavedSession()
                            onBack()
                        }
                    },
                    isDestructive = true,
                )
                Spacer(modifier = Modifier.width(8.dp))
                DialogTextButton(
                    label = stringResource(Res.string.editor_save_exit),
                    onClick = {
                        showExitDialog = false
                        scope.launch {
                            if (!viewModel.save()) return@launch
                            suppressSessionPersist = true
                            EditorSessionStore.store(
                                documentId = documentId,
                                session = viewModel.currentSession(),
                                draft = null,
                            )
                            onBack()
                        }
                    },
                )
            },
        ) {
            BasicText(
                text = stringResource(Res.string.editor_unsaved_message),
                style = OinkTheme.textStyles.body.copy(color = OinkTheme.colors.text2)
            )
        }
    }

    state.showLargeFileWarning?.let { warning ->
        AlertDialog(
            onDismissRequest = { viewModel.onEvent(NativeEditorEvent.CancelLoadLargeFile) },
            title = { BasicText(
                text = "大文件警告",
                style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
            ) },
            text = {
                Column {
                    BasicText(
                        text = "文件大小: ${LargeFileStrategy.formatFileSize(warning.fileSize)}",
                        style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    BasicText(
                        text = "此文件较大，加载可能需要较长时间并占用较多内存。" +
                            "编辑器将以性能优化模式运行，部分功能可能受限。",
                        style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    BasicText(
                        text = "是否继续打开？",
                        style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { viewModel.onEvent(NativeEditorEvent.ConfirmLoadLargeFile) },
                ) {
                    BasicText(
                        text = "继续打开",
                        style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { viewModel.onEvent(NativeEditorEvent.CancelLoadLargeFile) },
                ) {
                    BasicText(
                        text = "取消",
                        style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                    )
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
        Scaffold(
            topBar = {
                TextEditorTopBar(
                    editorState = state,
                    editorViewModel = viewModel,
                    onBackClick = { requestExit() },
                    isSaving = isSaving,
                    onSaveClick = {
                        val s = viewModel.state.value
                        if (s.filePath.isBlank()) {
                            // 便签态无路径：直接落到默认工作目录，文件名取当前名或「未命名.txt」
                            val name = s.fileName.ifBlank { "未命名.txt" }
                            val path = "${getDefaultWorkDirPath().trimEnd('/')}/$name"
                            viewModel.onEvent(NativeEditorEvent.SaveAs(path))
                        } else {
                            viewModel.onEvent(NativeEditorEvent.Save)
                        }
                    },
                    onOpenSearch = { viewModel.onEvent(NativeEditorEvent.OpenSearch) },
                    onGoToLine = { showGotoLine = true },
                )
            },
        ) { innerPadding ->
            Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                val isDark = isDarkTheme()
                val editorTheme =
                    remember(isDark) {
                        if (isDark) EditorTheme.dark() else EditorTheme.light()
                    }

                Box(
                    modifier =
                        Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .focusable()
                            .onPreviewKeyEvent(keyHandler),
                ) {
                    NativeCodeEditor(
                        state = state,
                        cursor = viewModel.cursor,
                        onLineContentChange = { lineIndex, newLineText ->
                            viewModel.onEvent(
                                NativeEditorEvent.LineContentChanged(lineIndex, newLineText),
                            )
                        },
                        onCursorChange =
                            remember(viewModel) {
                                { line, column ->
                                    viewModel.onEvent(NativeEditorEvent.CursorMoved(line, column))
                                }
                            },
                        onEnterKey = { line, column ->
                            viewModel.onEvent(NativeEditorEvent.EnterPressed(line, column))
                        },
                        onEditorShortcut = { shortcut ->
                            if (shortcut == EditorShortcut.GoToLine) {
                                showGotoLine = true
                            } else {
                                shortcut.toEditorEvent()?.let(viewModel::onEvent)
                            }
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
                        onSelectionBoxChanged =
                            remember(viewModel) {
                                { anchorLine, anchorCol, focusLine, focusCol ->
                                    viewModel.onEvent(
                                        NativeEditorEvent.SelectionBoxChanged(anchorLine, anchorCol, focusLine, focusCol),
                                    )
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
                        onSelectionTyped = {
                            viewModel.onEvent(NativeEditorEvent.PasteSelection(it))
                        },
                        onSelectAll = {
                            viewModel.onEvent(NativeEditorEvent.SelectAll)
                        },
                        onSelectLine = {
                            viewModel.onEvent(NativeEditorEvent.SelectLine(it))
                        },
                        onToggleFold = {
                            viewModel.onEvent(NativeEditorEvent.ToggleFold(it))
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

                    if (state.isLoading) {
                        ProgressOverlay(
                            title = "正在加载文件…",
                            showCard = true,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }

                NativeSearchReplacePanel(
                    state = state,
                    viewModel = viewModel,
                )

                NativeEditorStatusBar(
                    state = state,
                    onPositionClick = { showGotoLine = true },
                    onLineSeparatorClick = {
                        viewModel.onEvent(
                            NativeEditorEvent.LineSeparatorChanged(state.lineSeparator.next),
                        )
                    },
                    onFontFamilyClick = {
                        cycleEditorFont(viewModel, settingsRepository, scope)
                    },
                )
            }
        }
    }
}
