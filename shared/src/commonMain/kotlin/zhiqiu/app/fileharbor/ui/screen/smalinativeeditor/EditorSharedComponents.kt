package zhiqiu.app.fileharbor.ui.screen.smalinativeeditor

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipboardManager
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import fileharbor.shared.generated.resources.Res
import fileharbor.shared.generated.resources.copied_to_clipboard
import fileharbor.shared.generated.resources.editor_cut_done
import fileharbor.shared.generated.resources.editor_pasted
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import zhiqiu.app.fileharbor.core.util.TranslateUtils
import zhiqiu.app.fileharbor.ui.component.CustomToastState
import zhiqiu.codeeditor.NativeEditorEvent
import zhiqiu.codeeditor.NativeEditorState
import zhiqiu.codeeditor.NativeEditorViewModel
import zhiqiu.codeeditor.components.NativeCodeEditor
import zhiqiu.codeeditor.components.TranslateResultDialog
import zhiqiu.codeeditor.components.autoTargetLang
import zhiqiu.codeeditor.components.detectSourceLang
import zhiqiu.codeeditor.render.EditorTheme
import zhiqiu.codeeditor.text.EditorShortcut
import zhiqiu.codeeditor.toEditorEvent

/**
 * smali 编辑器与 Java 反编译页共用的编辑器操作：剪贴板、翻译状态与翻译弹窗。
 * 两页只保留各自的加载/保存/导航差异。
 */
internal class EditorActions(
    val viewModel: NativeEditorViewModel,
    private val toastState: CustomToastState,
    private val clipboardManager: ClipboardManager,
    private val scope: CoroutineScope,
    private val copiedMsg: String,
    private val cutDoneMsg: String,
    private val pastedMsg: String,
) {
    var translateText by mutableStateOf<String?>(null)
    var translateSourceLang by mutableStateOf("en")
    var translateTargetLang by mutableStateOf("zh-CN")
    var translateResult by mutableStateOf<String?>(null)
    var translateIsLoading by mutableStateOf(false)
    var translateError by mutableStateOf<String?>(null)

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
        val s = viewModel.state.value
        val sel = s.selection
        if (sel != null && sel.isNotEmpty()) {
            val text = sel.getSelectedText(s.content.getLines())
            clipboardManager.setText(AnnotatedString(text))
            viewModel.onEvent(NativeEditorEvent.CutSelection)
            if (text.isNotBlank()) toastState.show(cutDoneMsg)
        } else {
            val currentLine = s.cursorLine.coerceIn(0, s.content.lineCount - 1)
            val lineText = s.content.getLine(currentLine)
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
}

@Composable
internal fun rememberEditorActions(
    viewModel: NativeEditorViewModel,
    toastState: CustomToastState,
): EditorActions {
    val clipboardManager = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val copiedMsg = stringResource(Res.string.copied_to_clipboard)
    val cutDoneMsg = stringResource(Res.string.editor_cut_done)
    val pastedMsg = stringResource(Res.string.editor_pasted)
    return remember(viewModel, toastState, clipboardManager, scope, copiedMsg, cutDoneMsg, pastedMsg) {
        EditorActions(viewModel, toastState, clipboardManager, scope, copiedMsg, cutDoneMsg, pastedMsg)
    }
}

@Composable
internal fun EditorActions.TranslateDialog() {
    val source = translateText ?: return
    TranslateResultDialog(
        sourceText = source,
        translatedResult = translateResult,
        isTranslating = translateIsLoading,
        error = translateError,
        sourceLang = translateSourceLang,
        targetLang = translateTargetLang,
        onSourceLangChange = {
            translateSourceLang = it
            runTranslate(source)
        },
        onTargetLangChange = {
            translateTargetLang = it
            runTranslate(source)
        },
        onSwapLangs = {
            val previous = translateSourceLang
            translateSourceLang = translateTargetLang
            translateTargetLang = previous
            runTranslate(source)
        },
        onSplitText = { startTranslate(it) },
        onDismiss = { translateText = null },
    )
}

/** 两页共用的 NativeCodeEditor 回调接线；宿主只需提供「跳到行」弹窗的入口。 */
@Composable
internal fun SharedCodeEditor(
    state: NativeEditorState,
    actions: EditorActions,
    theme: EditorTheme,
    onGotoLine: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel = actions.viewModel
    NativeCodeEditor(
        state = state,
        cursor = viewModel.cursor,
        onLineContentChange = { lineIndex, newLineText ->
            viewModel.onEvent(NativeEditorEvent.LineContentChanged(lineIndex, newLineText))
        },
        onCursorChange =
            remember(viewModel) {
                { line, column -> viewModel.onEvent(NativeEditorEvent.CursorMoved(line, column)) }
            },
        onEnterKey = { line, column ->
            viewModel.onEvent(NativeEditorEvent.EnterPressed(line, column))
        },
        onEditorShortcut = { shortcut ->
            if (shortcut == EditorShortcut.GoToLine) {
                onGotoLine()
            } else {
                shortcut.toEditorEvent()?.let(viewModel::onEvent)
            }
        },
        onSelectionStarted =
            remember(viewModel) {
                { line, col -> viewModel.onEvent(NativeEditorEvent.SelectionStarted(line, col)) }
            },
        onSelectionUpdated =
            remember(viewModel) {
                { line, col -> viewModel.onEvent(NativeEditorEvent.SelectionUpdated(line, col)) }
            },
        onSelectionBoxChanged =
            remember(viewModel) {
                { anchorLine, anchorCol, focusLine, focusCol ->
                    viewModel.onEvent(
                        NativeEditorEvent.SelectionBoxChanged(
                            anchorLine,
                            anchorCol,
                            focusLine,
                            focusCol,
                        ),
                    )
                }
            },
        onSelectWord = { line, col ->
            viewModel.onEvent(NativeEditorEvent.SelectWord(line, col))
        },
        onSelectionHandleDragged = { anchorLine, anchorCol, dragLine, dragCol ->
            viewModel.onEvent(
                NativeEditorEvent.SelectionHandleDragged(anchorLine, anchorCol, dragLine, dragCol),
            )
        },
        onSelectionCleared =
            remember(viewModel) { { viewModel.onEvent(NativeEditorEvent.SelectionCleared) } },
        onFontSizeChanged = { viewModel.onEvent(NativeEditorEvent.FontSizeChanged(it)) },
        onCopy = { actions.copySelection() },
        onCut = { actions.cutSelection() },
        onPaste = { actions.pasteSelection() },
        onPasteText = { viewModel.onEvent(NativeEditorEvent.PasteSelection(it)) },
        onSelectionTyped = { viewModel.onEvent(NativeEditorEvent.PasteSelection(it)) },
        onSelectAll = { viewModel.onEvent(NativeEditorEvent.SelectAll) },
        onSelectLine = { viewModel.onEvent(NativeEditorEvent.SelectLine(it)) },
        onToggleFold = { viewModel.onEvent(NativeEditorEvent.ToggleFold(it)) },
        onTranslate = {
            val text = actions.selectedText()
            if (text.isNotBlank()) actions.startTranslate(text)
        },
        searchMatches = state.searchMatches,
        searchCurrentIndex = state.searchCurrentIndex,
        highlightCache = viewModel.highlightCache,
        theme = theme,
        modifier = modifier,
    )
}
