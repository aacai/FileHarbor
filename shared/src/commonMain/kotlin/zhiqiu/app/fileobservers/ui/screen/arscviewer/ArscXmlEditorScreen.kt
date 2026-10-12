package zhiqiu.app.fileobservers.ui.screen.arscviewer

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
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
import fileobserverskm.shared.generated.resources.arsc_discard
import fileobserverskm.shared.generated.resources.arsc_unsaved_message
import fileobserverskm.shared.generated.resources.arsc_unsaved_title
import fileobserverskm.shared.generated.resources.arsc_xml_edit_hint
import fileobserverskm.shared.generated.resources.cancel
import fileobserverskm.shared.generated.resources.copied_to_clipboard
import fileobserverskm.shared.generated.resources.editor_cut_done
import fileobserverskm.shared.generated.resources.editor_pasted
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import zhiqiu.app.fileobservers.ui.component.MessageDialog
import zhiqiu.app.fileobservers.ui.component.MacProgressIndicator
import zhiqiu.app.fileobservers.ui.component.rememberCustomToastState
import zhiqiu.app.fileobservers.ui.screen.arscviewer.components.ArscXmlEditorTopBar

import zhiqiu.codeeditor.render.EditorTheme


import zhiqiu.codeeditor.components.NativeCodeEditor
import zhiqiu.codeeditor.components.NativeEditorStatusBar
import zhiqiu.codeeditor.components.NativeGoToLineDialog
import zhiqiu.codeeditor.components.NativeSearchReplacePanel
import zhiqiu.codeeditor.components.TranslateResultDialog
import zhiqiu.codeeditor.components.autoTargetLang
import zhiqiu.codeeditor.components.detectSourceLang
import zhiqiu.codeeditor.render.isDarkTheme
import zhiqiu.app.fileobservers.core.util.TranslateUtils
import zhiqiu.app.fileobservers.data.EditorDocuments
import zhiqiu.app.fileobservers.data.EditorSessionStore
import zhiqiu.app.fileobservers.ui.screen.texteditor.EditorSessionAutosave
import zhiqiu.codeeditor.EditorLanguage
import zhiqiu.codeeditor.NativeEditorEvent
import zhiqiu.codeeditor.text.EditorShortcut
import zhiqiu.codeeditor.toEditorEvent
import zhiqiu.app.fileobservers.core.util.AppEditorFileBridge
import zhiqiu.codeeditor.NativeEditorViewModel

/**
 * ARSC 类型 content XML 全屏编辑页。
 *
 * 与 Dex→Smali / 普通 XML 一样走 [NativeCodeEditor]；✓ 应用只回写 Viewer 的 edits，
 * 真正写盘仍在 ArscViewer 顶栏 Save。
 */
data class ArscXmlEditorScreen(
    val viewModel: ArscViewerViewModel,
    val type: ArscType,
    val pkgId: Int,
) : Screen {

    override val key = uniqueScreenKey

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        ArscXmlEditorScreenContent(
            viewModel = viewModel,
            type = type,
            pkgId = pkgId,
            onBack = { navigator.pop() },
        )
    }
}

@Composable
fun ArscXmlEditorScreenContent(
    viewModel: ArscViewerViewModel,
    type: ArscType,
    pkgId: Int,
    onBack: () -> Unit,
    editorViewModel: NativeEditorViewModel = remember { NativeEditorViewModel(fileBridge = AppEditorFileBridge) },
) {
    val state by editorViewModel.state.collectAsState()
    val toastState = rememberCustomToastState()
    val clipboardManager = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val editorFocusRequester = remember { FocusRequester() }

    var showDiscardDialog by remember { mutableStateOf(false) }
    var showGotoLine by remember { mutableStateOf(false) }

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

    fun selectedText(): String {
        val sel = editorViewModel.state.value.selection ?: return ""
        return sel.getSelectedText(editorViewModel.state.value.content.getLines())
    }

    fun copySelection() {
        val text = selectedText()
        if (text.isNotBlank()) {
            clipboardManager.setText(AnnotatedString(text))
            toastState.show(copiedMsg)
        }
    }

    fun cutSelection() {
        val s = editorViewModel.state.value
        val sel = s.selection
        if (sel != null && sel.isNotEmpty()) {
            val text = sel.getSelectedText(s.content.getLines())
            clipboardManager.setText(AnnotatedString(text))
            editorViewModel.onEvent(NativeEditorEvent.CutSelection)
            if (text.isNotBlank()) toastState.show(cutDoneMsg)
        } else {
            val currentLine = s.cursorLine.coerceIn(0, s.content.lineCount - 1)
            val lineText = s.content.getLine(currentLine)
            clipboardManager.setText(AnnotatedString(lineText))
            editorViewModel.onEvent(NativeEditorEvent.CutCurrentLine)
            toastState.show(cutDoneMsg)
        }
    }

    fun pasteSelection() {
        val clip = clipboardManager.getText()?.text ?: return
        if (clip.isNotBlank()) {
            editorViewModel.onEvent(NativeEditorEvent.PasteSelection(clip))
            toastState.show(pastedMsg)
        }
    }

    fun pasteText(text: String) {
        if (text.isNotBlank()) {
            editorViewModel.onEvent(NativeEditorEvent.PasteSelection(text))
            toastState.show(pastedMsg)
        }
    }

    fun applyAndBack() {
        viewModel.applyContentXmlEdit(type, editorViewModel.getText())
        viewModel.refreshSelected()
        editorViewModel.markAsSaved()
        onBack()
    }

    fun requestBack() {
        if (state.isModified) showDiscardDialog = true else onBack()
    }

    val keyHandler: (KeyEvent) -> Boolean = { event ->
        if (event.type != KeyEventType.KeyDown) {
            false
        } else {
            val ctrl = event.isCtrlPressed || event.isMetaPressed
            when {
                ctrl && event.key == Key.Z -> {
                    if (event.isShiftPressed) {
                        editorViewModel.onEvent(NativeEditorEvent.Redo)
                    } else {
                        editorViewModel.onEvent(NativeEditorEvent.Undo)
                    }
                    true
                }
                ctrl && event.key == Key.Y -> {
                    editorViewModel.onEvent(NativeEditorEvent.Redo)
                    true
                }
                ctrl && event.key == Key.A -> {
                    editorViewModel.onEvent(NativeEditorEvent.SelectAll)
                    true
                }
                ctrl && event.key == Key.F -> {
                    editorViewModel.onEvent(NativeEditorEvent.OpenSearch)
                    true
                }
                ctrl && event.key == Key.G -> {
                    showGotoLine = true
                    true
                }
                ctrl && event.key == Key.W -> {
                    editorViewModel.onEvent(NativeEditorEvent.ToggleWordWrap)
                    true
                }
                ctrl && event.key == Key.S -> {
                    if (state.isModified && !state.isReadOnly) applyAndBack()
                    true
                }
                event.key == Key.Escape -> {
                    if (state.isSearchOpen || state.selection != null) {
                        editorViewModel.onEvent(NativeEditorEvent.DismissOverlay)
                        true
                    } else {
                        requestBack()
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
                    val sel = editorViewModel.state.value.selection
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

    // 生成的 XML 每次进来重排一遍，改的其实是 edits 表：会话只记「上次看到哪」。
    // filePath 也要进 key，否则解析未完成时拿到空路径，不同 APK 的同名 type 会串到同一档
    val sessionDocumentId = remember(viewModel.state.value.filePath, pkgId, type.name) {
        EditorDocuments.arsc(viewModel.state.value.filePath, pkgId, type.name)
    }
    var sessionRestoreIssued by remember { mutableStateOf(false) }

    // 载入该 type 的 content XML；pkgId 参与 key，避免同名 type 串内容
    LaunchedEffect(type.id, type.name, pkgId) {
        val session = EditorSessionStore.peek(sessionDocumentId)?.first
        val xml = viewModel.generateTypeContentXml(type)
        editorViewModel.loadContent(
            text = xml,
            fileName = "${type.name}.xml",
            language = EditorLanguage.XML,
            readOnly = false,
            session = session,
        )
        sessionRestoreIssued = true
    }

    EditorSessionAutosave(
        viewModel = editorViewModel,
        documentId = sessionDocumentId,
        enabled = sessionRestoreIssued,
        persistDraft = false,
    )

    LaunchedEffect(Unit) {
        editorViewModel.uiEvents.collect { toastState.show(it) }
    }

    LaunchedEffect(state.selection != null) {
        if (state.selection != null) {
            runCatching { editorFocusRequester.requestFocus() }
        }
    }

    if (showDiscardDialog) {
        MessageDialog(
            title = stringResource(Res.string.arsc_unsaved_title),
            message = stringResource(Res.string.arsc_unsaved_message),
            confirmLabel = stringResource(Res.string.arsc_discard),
            dismissLabel = stringResource(Res.string.cancel),
            onConfirm = {
                showDiscardDialog = false
                onBack()
            },
            onDismiss = { showDiscardDialog = false },
        )
    }

    if (showGotoLine) {
        NativeGoToLineDialog(
            lineCount = state.content.lineCount,
            onConfirm = { line ->
                showGotoLine = false
                editorViewModel.onEvent(NativeEditorEvent.GoToLine(line))
            },
            onDismiss = { showGotoLine = false },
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

    Scaffold(
        topBar = {
            ArscXmlEditorTopBar(
                typeName = type.name,
                editorState = state,
                editorViewModel = editorViewModel,
                onBack = { requestBack() },
                onApply = { applyAndBack() },
                onOpenSearch = { editorViewModel.onEvent(NativeEditorEvent.OpenSearch) },
                onGoToLine = { showGotoLine = true },
            )
        },
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(Res.string.arsc_xml_edit_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }

            val isDark = isDarkTheme()
            val editorTheme =
                remember(isDark) {
                    if (isDark) EditorTheme.dark() else EditorTheme.light()
                }

            if (state.isLoading) {
                MacProgressIndicator(progress = null, modifier = Modifier.fillMaxWidth())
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
                    cursor = editorViewModel.cursor,
                    onLineContentChange = { lineIndex, newLineText ->
                        editorViewModel.onEvent(
                            NativeEditorEvent.LineContentChanged(lineIndex, newLineText),
                        )
                    },
                    onCursorChange =
                        remember(editorViewModel) {
                            { line, column ->
                                editorViewModel.onEvent(
                                    NativeEditorEvent.CursorMoved(line, column),
                                )
                            }
                        },
                    onEnterKey = { line, column ->
                        editorViewModel.onEvent(NativeEditorEvent.EnterPressed(line, column))
                    },
                    onEditorShortcut = { shortcut ->
                        when (shortcut) {
                            EditorShortcut.GoToLine -> showGotoLine = true
                            EditorShortcut.Save ->
                                if (state.isModified && !state.isReadOnly) applyAndBack()
                            else -> shortcut.toEditorEvent()?.let(editorViewModel::onEvent)
                        }
                    },
                    onSelectionStarted =
                        remember(editorViewModel) {
                            { line, col ->
                                editorViewModel.onEvent(
                                    NativeEditorEvent.SelectionStarted(line, col),
                                )
                            }
                        },
                    onSelectionUpdated =
                        remember(editorViewModel) {
                            { line, col ->
                                editorViewModel.onEvent(
                                    NativeEditorEvent.SelectionUpdated(line, col),
                                )
                            }
                        },
                    onSelectionBoxChanged =
                        remember(editorViewModel) {
                            { anchorLine, anchorCol, focusLine, focusCol ->
                                editorViewModel.onEvent(
                                    NativeEditorEvent.SelectionBoxChanged(
                                        anchorLine,
                                        anchorCol,
                                        focusLine,
                                        focusCol,
                                    ),
                                )
                            }
                        },
                    onSelectWord =
                        remember(editorViewModel) {
                            { line, col ->
                                editorViewModel.onEvent(NativeEditorEvent.SelectWord(line, col))
                            }
                        },
                    onSelectionHandleDragged = { anchorLine, anchorCol, dragLine, dragCol ->
                        editorViewModel.onEvent(
                            NativeEditorEvent.SelectionHandleDragged(
                                anchorLine,
                                anchorCol,
                                dragLine,
                                dragCol,
                            ),
                        )
                    },
                    onSelectionCleared =
                        remember(editorViewModel) {
                            { editorViewModel.onEvent(NativeEditorEvent.SelectionCleared) }
                        },
                    onFontSizeChanged = {
                        editorViewModel.onEvent(NativeEditorEvent.FontSizeChanged(it))
                    },
                    onCopy = { copySelection() },
                    onCut = { cutSelection() },
                    onPaste = { pasteSelection() },
                    onPasteText = { pasteText(it) },
                    onSelectionTyped = {
                        editorViewModel.onEvent(NativeEditorEvent.PasteSelection(it))
                    },
                    onSelectAll = {
                        editorViewModel.onEvent(NativeEditorEvent.SelectAll)
                    },
                    onSelectLine = {
                        editorViewModel.onEvent(NativeEditorEvent.SelectLine(it))
                    },
                    onToggleFold = {
                        editorViewModel.onEvent(NativeEditorEvent.ToggleFold(it))
                    },
                    onTranslate = {
                        val text = selectedText()
                        if (text.isNotBlank()) startTranslate(text)
                    },
                    searchMatches = state.searchMatches,
                    searchCurrentIndex = state.searchCurrentIndex,
                    highlightCache = editorViewModel.highlightCache,
                    theme = editorTheme,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            NativeSearchReplacePanel(
                state = state,
                viewModel = editorViewModel,
            )

            NativeEditorStatusBar(
                state = state,
                onLineSeparatorClick = {
                    editorViewModel.onEvent(
                        NativeEditorEvent.LineSeparatorChanged(state.lineSeparator.next),
                    )
                },
            )
        }
    }
}
