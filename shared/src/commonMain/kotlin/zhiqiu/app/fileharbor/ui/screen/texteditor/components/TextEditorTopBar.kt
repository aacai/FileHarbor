package zhiqiu.app.fileharbor.ui.screen.texteditor.components

import zhiqiu.app.fileharbor.ui.util.ResponsiveLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.FormatAlignLeft
import androidx.compose.material.icons.automirrored.outlined.Redo
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.automirrored.outlined.ShortText
import androidx.compose.material.icons.automirrored.outlined.WrapText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import fileharbor.shared.generated.resources.Res
import fileharbor.shared.generated.resources.action_more
import fileharbor.shared.generated.resources.action_redo
import fileharbor.shared.generated.resources.action_undo
import fileharbor.shared.generated.resources.editor_back
import fileharbor.shared.generated.resources.editor_format_document
import fileharbor.shared.generated.resources.editor_go_to_line
import fileharbor.shared.generated.resources.editor_read_only
import fileharbor.shared.generated.resources.editor_recompile
import fileharbor.shared.generated.resources.editor_save
import fileharbor.shared.generated.resources.editor_saving
import fileharbor.shared.generated.resources.editor_search
import fileharbor.shared.generated.resources.editor_syntax_language
import fileharbor.shared.generated.resources.editor_untitled
import fileharbor.shared.generated.resources.editor_word_wrap
import fileharbor.shared.generated.resources.rename
import org.jetbrains.compose.resources.stringResource
import zhiqiu.app.fileharbor.ui.component.liquidglass.LiquidGlassDropdownMenu
import zhiqiu.app.fileharbor.ui.component.liquidglass.LiquidGlassDropdownMenuItem
import zhiqiu.app.fileharbor.ui.m3.AppIcon
import zhiqiu.app.fileharbor.ui.m3.HorizontalDivider
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import zhiqiu.codeeditor.EditorLanguage
import zhiqiu.codeeditor.NativeEditorEvent
import zhiqiu.codeeditor.NativeEditorState
import zhiqiu.codeeditor.NativeEditorViewModel
import zhiqiu.codeeditor.displayName
import zhiqiu.codeeditor.text.DocumentFormatter

@Composable
fun TextEditorTopBar(
    editorState: NativeEditorState,
    editorViewModel: NativeEditorViewModel,
    onBackClick: () -> Unit,
    onSaveClick: () -> Unit,
    isSaving: Boolean = false,
    onOpenSearch: () -> Unit,
    onGoToLine: () -> Unit = {},
) {
    var showMoreMenu by remember { mutableStateOf(false) }
    var showLanguageMenu by remember { mutableStateOf(false) }
    var editingTitle by remember { mutableStateOf(false) }
    val isUntitled = editorState.fileName.isBlank()
    val undo = stringResource(Res.string.action_undo)
    val redo = stringResource(Res.string.action_redo)
    val wrap = stringResource(Res.string.editor_word_wrap)
    val searchEnabled = editorState.performanceMode.enableSearch
    val canRecompile = !editorState.sourceApkPath.isNullOrBlank() && !editorState.sourceEntryName.isNullOrBlank()

    EditorToolbar(
        onBack = onBackClick,
        title = {
            if (editingTitle && isUntitled) {
                EditorTitleField(
                    onCommit = { title ->
                        editingTitle = false
                        editorViewModel.onEvent(NativeEditorEvent.RenameFile(title))
                    },
                    onCancel = { editingTitle = false },
                )
            } else {
                EditorToolbarTitle(
                    text = editorState.fileName.ifBlank { stringResource(Res.string.editor_untitled) },
                    modified = editorState.isModified,
                    onClick = if (isUntitled) ({ editingTitle = true }) else null,
                )
            }
        },
    ) { width ->
        val showHistory = width >= ResponsiveLayout.EditorHistoryWidth
        if (showHistory) {
            EditorToolbarAction(Icons.AutoMirrored.Outlined.Undo, undo, {
                editorViewModel.onEvent(NativeEditorEvent.Undo)
            }, enabled = editorState.canUndo)
            EditorToolbarAction(Icons.AutoMirrored.Outlined.Redo, redo, {
                editorViewModel.onEvent(NativeEditorEvent.Redo)
            }, enabled = editorState.canRedo)
            EditorToolbarDivider()
            EditorToolbarAction(
                icon = Icons.AutoMirrored.Outlined.WrapText,
                label = wrap,
                active = editorState.isWordWrap,
                onClick = { editorViewModel.onEvent(NativeEditorEvent.ToggleWordWrap) },
            )
        }
        EditorToolbarAction(
            icon = Icons.Outlined.Search,
            label = stringResource(Res.string.editor_search),
            onClick = onOpenSearch,
            enabled = searchEnabled,
        )
        Box {
            EditorToolbarAction(Icons.Outlined.MoreHoriz, stringResource(Res.string.action_more), {
                showLanguageMenu = false
                showMoreMenu = true
            }, active = showMoreMenu)
            LiquidGlassDropdownMenu(
                expanded = showMoreMenu,
                onDismissRequest = { showMoreMenu = false },
            ) {
                val scroll = remember(showLanguageMenu) { ScrollState(0) }
                Column(Modifier.heightIn(max = 380.dp).verticalScroll(scroll)) {
                    fun runAction(action: () -> Unit) {
                        showMoreMenu = false
                        action()
                    }

                    if (showLanguageMenu) {
                        EditorMenuItem(
                            Icons.AutoMirrored.Outlined.ArrowBack,
                            stringResource(Res.string.editor_back),
                            onClick = { showLanguageMenu = false },
                        )
                        HorizontalDivider()
                        EditorLanguage.entries.forEach { language ->
                            EditorMenuItem(
                                icon = Icons.Outlined.Code,
                                label = language.displayName,
                                checked = language == editorState.language,
                                onClick = {
                                    runAction { editorViewModel.onEvent(NativeEditorEvent.LanguageChanged(language)) }
                                },
                            )
                        }
                    } else {
                        if (!showHistory) {
                            EditorMenuItem(Icons.AutoMirrored.Outlined.Undo, undo, enabled = editorState.canUndo) {
                                runAction { editorViewModel.onEvent(NativeEditorEvent.Undo) }
                            }
                            EditorMenuItem(Icons.AutoMirrored.Outlined.Redo, redo, enabled = editorState.canRedo) {
                                runAction { editorViewModel.onEvent(NativeEditorEvent.Redo) }
                            }
                            HorizontalDivider()
                        }
                        EditorMenuItem(Icons.AutoMirrored.Outlined.ShortText, stringResource(Res.string.editor_go_to_line)) {
                            runAction(onGoToLine)
                        }
                        EditorMenuItem(
                            Icons.Outlined.Code,
                            stringResource(Res.string.editor_syntax_language, editorState.language.displayName),
                        ) { showLanguageMenu = true }
                        if (!showHistory) {
                            EditorMenuItem(Icons.AutoMirrored.Outlined.WrapText, wrap, checked = editorState.isWordWrap) {
                                runAction { editorViewModel.onEvent(NativeEditorEvent.ToggleWordWrap) }
                            }
                        }
                        EditorMenuItem(
                            Icons.Outlined.Lock,
                            stringResource(Res.string.editor_read_only),
                            checked = editorState.isReadOnly,
                        ) { runAction { editorViewModel.onEvent(NativeEditorEvent.ToggleReadOnly) } }
                        HorizontalDivider()
                        EditorMenuItem(
                            Icons.AutoMirrored.Outlined.FormatAlignLeft,
                            stringResource(Res.string.editor_format_document),
                            enabled = DocumentFormatter.supports(editorState.language),
                        ) { runAction { editorViewModel.onEvent(NativeEditorEvent.FormatDocument) } }
                        if (canRecompile) {
                            EditorMenuItem(Icons.Outlined.Build, stringResource(Res.string.editor_recompile)) {
                                runAction { editorViewModel.onEvent(NativeEditorEvent.Recompile) }
                            }
                        }
                    }
                }
            }
        }
        EditorToolbarAction(
            icon = Icons.Outlined.Save,
            label = stringResource(Res.string.editor_save),
            onClick = onSaveClick,
            enabled = editorState.isModified && !isSaving,
            loadingLabel = if (isSaving) stringResource(Res.string.editor_saving) else null,
            primary = true,
            showLabel = width >= ResponsiveLayout.EditorSaveLabelWidth,
        )
    }
}

@Composable
internal fun EditorMenuItem(
    icon: ImageVector,
    label: String,
    enabled: Boolean = true,
    checked: Boolean = false,
    onClick: () -> Unit,
) {
    val colors = OinkTheme.colors
    LiquidGlassDropdownMenuItem(
        text = { BasicText(label, style = OinkTheme.textStyles.body.copy(color = if (enabled) colors.text else colors.text3)) },
        onClick = onClick,
        enabled = enabled,
        leadingIcon = { AppIcon(icon, null, tint = if (enabled) colors.text2 else colors.text3, size = 18.dp) },
        trailingIcon = if (checked) {
            { AppIcon(Icons.Outlined.Check, null, tint = colors.accentText, size = 16.dp) }
        } else null,
    )
}

@Composable
private fun EditorTitleField(onCommit: (String) -> Unit, onCancel: () -> Unit) {
    val draft = rememberTextFieldState()
    val focusRequester = remember { FocusRequester() }
    val colors = OinkTheme.colors
    val label = stringResource(Res.string.rename)
    LaunchedEffect(Unit) { focusRequester.requestFocus() }
    BasicTextField(
        state = draft,
        modifier = Modifier.fillMaxWidth()
            .background(colors.well, RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 7.dp)
            .focusRequester(focusRequester)
            .semantics { contentDescription = label }
            .onPreviewKeyEvent {
                if (it.type == KeyEventType.KeyDown && it.key == Key.Escape) {
                    onCancel()
                    true
                } else false
            },
        textStyle = OinkTheme.textStyles.label.copy(color = colors.text),
        cursorBrush = SolidColor(colors.accent),
        lineLimits = TextFieldLineLimits.SingleLine,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        onKeyboardAction = { onCommit(draft.text.toString()) },
    )
}
