package zhiqiu.app.fileobservers.ui.screen.texteditor.components
import zhiqiu.applewidgets.kmp.theme.LocalContentColor
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.FormatAlignLeft
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WrapText
import zhiqiu.app.fileobservers.ui.component.liquidglass.LiquidGlassDropdownMenu
import zhiqiu.app.fileobservers.ui.component.liquidglass.LiquidGlassDropdownMenuItem
import zhiqiu.app.fileobservers.ui.m3.ExperimentalMaterial3Api
import zhiqiu.app.fileobservers.ui.m3.Icon
import zhiqiu.app.fileobservers.ui.m3.IconButton
import zhiqiu.app.fileobservers.ui.m3.TextField
import zhiqiu.app.fileobservers.ui.m3.TextFieldDefaults
import zhiqiu.app.fileobservers.ui.m3.TopAppBar
import zhiqiu.app.fileobservers.ui.m3.TopAppBarDefaults
import zhiqiu.app.fileobservers.ui.m3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.editor_read_only
import fileobserverskm.shared.generated.resources.editor_search
import fileobserverskm.shared.generated.resources.editor_untitled
import org.jetbrains.compose.resources.stringResource

import zhiqiu.codeeditor.displayName
import zhiqiu.codeeditor.EditorLanguage
import zhiqiu.codeeditor.NativeEditorEvent
import zhiqiu.codeeditor.NativeEditorState
import zhiqiu.codeeditor.NativeEditorViewModel
import zhiqiu.codeeditor.text.DocumentFormatter



@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TextEditorTopBar(
    editorState: NativeEditorState,
    editorViewModel: NativeEditorViewModel,
    onBackClick: () -> Unit,
    onSaveClick: () -> Unit,
    onOpenSearch: () -> Unit,
    onGoToLine: () -> Unit = {},
) {
    var showMoreMenu by remember { mutableStateOf(false) }
    var showLangMenu by remember { mutableStateOf(false) }
    var editingTitle by remember { mutableStateOf(false) }

    // 仅未命名（如从抽屉新建的临时文本）允许在顶栏改名；已有真实文件名时不提供改名入口
    val isUntitled = editorState.fileName.isBlank()

    TopAppBar(
        title = {
            if (editingTitle && isUntitled) {
                var draft by remember { mutableStateOf(editorState.fileName) }
                TextField(
                    value = draft,
                    onValueChange = { draft = it },
                    singleLine = true,
                    textStyle = OinkTheme.textStyles.label.copy(fontSize = 14.sp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions =
                        KeyboardActions(
                            onDone = {
                                editingTitle = false
                                editorViewModel.onEvent(NativeEditorEvent.RenameFile(draft))
                            },
                        ),
                    colors =
                        TextFieldDefaults.colors(
                            unfocusedContainerColor = OinkTheme.colors.card,
                            focusedContainerColor = OinkTheme.colors.card,
                        ),
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                val label =
                    if (isUntitled) {
                        stringResource(Res.string.editor_untitled)
                    } else {
                        editorState.fileName
                    }
                BasicText(
                    text = if (editorState.isModified) "$label *" else label,
                    modifier = if (isUntitled) {
                            Modifier.clickable { editingTitle = true }
                        } else {
                            Modifier
                        },
                    style = OinkTheme.textStyles.label.copy(fontSize = 14.sp, color = OinkTheme.colors.text),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        navigationIcon = {
            IconButton(onClick = onBackClick) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
        },
        actions = {
            // 语法解析语言选择：允许手动覆盖按扩展名推断的高亮语言
            Box {
                TextButton(onClick = { showLangMenu = true }) {
                    BasicText(
                        text = editorState.language.displayName,
                        style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text2)
                    )
                }
                LiquidGlassDropdownMenu(
                    expanded = showLangMenu,
                    onDismissRequest = { showLangMenu = false },
                ) {
                    EditorLanguage.entries.forEach { lang ->
                        LiquidGlassDropdownMenuItem(
                            text = { BasicText(
                                text = lang.displayName,
                                // 必须显式着色：LiquidGlass 弹出层不继承应用主题色，
                                // 依赖 LocalContentColor 会在深色模式落到 Color.Black
                                style = OinkTheme.textStyles.body.copy(color = OinkTheme.colors.text)
                            ) },
                            onClick = {
                                showLangMenu = false
                                editorViewModel.onEvent(NativeEditorEvent.LanguageChanged(lang))
                            },
                            leadingIcon =
                                if (lang == editorState.language) {
                                    { Icon(Icons.Default.Check, contentDescription = null) }
                                } else {
                                    null
                                },
                        )
                    }
                }
            }

            // 只读模式切换：只读时高亮锁定图标，可点按切换回可编辑
            IconButton(onClick = { editorViewModel.onEvent(NativeEditorEvent.ToggleReadOnly) }) {
                Icon(
                    Icons.Default.Lock,
                    contentDescription = stringResource(Res.string.editor_read_only),
                    tint = if (editorState.isReadOnly) OinkTheme.colors.accent
                    else OinkTheme.colors.text.copy(alpha = 0.38f),
                )
            }
            // 自动换行切换：开启后长行折行显示，无横向滚动；开启时图标高亮为白色（VSCode 语义）
            IconButton(onClick = { editorViewModel.onEvent(NativeEditorEvent.ToggleWordWrap) }) {
                Icon(
                    Icons.Default.WrapText,
                    contentDescription = "自动换行",
                    tint = if (editorState.isWordWrap) Color.White
                    else OinkTheme.colors.text.copy(alpha = 0.38f),
                )
            }
            IconButton(onClick = onOpenSearch) {
                Icon(
                    Icons.Default.Search,
                    contentDescription = stringResource(Res.string.editor_search),
                )
            }
            // 撤销/重做：FR-010 显式暴露到工具栏（此前仅藏于「更多」菜单）
            IconButton(
                onClick = { editorViewModel.onEvent(NativeEditorEvent.Undo) },
                enabled = editorState.canUndo,
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.Undo,
                    contentDescription = "Undo",
                    tint = if (editorState.canUndo) OinkTheme.colors.text
                    else OinkTheme.colors.text.copy(alpha = 0.38f),
                )
            }
            IconButton(
                onClick = { editorViewModel.onEvent(NativeEditorEvent.Redo) },
                enabled = editorState.canRedo,
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.Redo,
                    contentDescription = "Redo",
                    tint = if (editorState.canRedo) OinkTheme.colors.text
                    else OinkTheme.colors.text.copy(alpha = 0.38f),
                )
            }
            // 回编译：仅当本文件来自 APK 内二进制 XML 时可用，
            // 点击后把当前文本 XML 编码为二进制并写回来源 APK（用 testkey 重新签名）
            val canRecompile =
                !editorState.sourceApkPath.isNullOrBlank() &&
                    !editorState.sourceEntryName.isNullOrBlank()
            IconButton(
                onClick = { editorViewModel.onEvent(NativeEditorEvent.Recompile) },
                enabled = canRecompile,
            ) {
                Icon(
                    Icons.Default.Build,
                    contentDescription = "回编译",
                    tint = if (canRecompile) OinkTheme.colors.accent
                    else OinkTheme.colors.text.copy(alpha = 0.38f),
                )
            }
            IconButton(onClick = onSaveClick, enabled = editorState.isModified) {
                Icon(
                    Icons.Default.Save,
                    contentDescription = "Save",
                    tint = if (editorState.isModified) OinkTheme.colors.accent
                    else OinkTheme.colors.text.copy(alpha = 0.38f),
                )
            }
            Box {
                IconButton(onClick = { showMoreMenu = true }) {
                    Icon(
                        Icons.Default.MoreVert,
                        contentDescription = "More",
                    )
                }
                LiquidGlassDropdownMenu(
                    expanded = showMoreMenu,
                    onDismissRequest = { showMoreMenu = false },
                ) {
                    LiquidGlassDropdownMenuItem(
                        text = { BasicText(
                            text = "Undo",
                            style = OinkTheme.textStyles.body.copy(
                                color = if (editorState.canUndo) OinkTheme.colors.text else OinkTheme.colors.text3
                            )
                        ) },
                        onClick = {
                            showMoreMenu = false
                            editorViewModel.onEvent(NativeEditorEvent.Undo)
                        },
                        enabled = editorState.canUndo,
                        leadingIcon = {
                            Icon(
                                Icons.AutoMirrored.Filled.Undo,
                                contentDescription = null,
                            )
                        },
                    )
                    LiquidGlassDropdownMenuItem(
                        text = { BasicText(
                            text = "Redo",
                            style = OinkTheme.textStyles.body.copy(
                                color = if (editorState.canRedo) OinkTheme.colors.text else OinkTheme.colors.text3
                            )
                        ) },
                        onClick = {
                            showMoreMenu = false
                            editorViewModel.onEvent(NativeEditorEvent.Redo)
                        },
                        enabled = editorState.canRedo,
                        leadingIcon = {
                            Icon(
                                Icons.AutoMirrored.Filled.Redo,
                                contentDescription = null,
                            )
                        },
                    )
                    LiquidGlassDropdownMenuItem(
                        text = { BasicText(
                            text = stringResource(Res.string.editor_search),
                            style = OinkTheme.textStyles.body.copy(
                                color = if (editorState.performanceMode.enableSearch) OinkTheme.colors.text else OinkTheme.colors.text3
                            )
                        ) },
                        onClick = {
                            showMoreMenu = false
                            onOpenSearch()
                        },
                        // 超大文件降级后编辑器整体停用搜索，这里同步置灰而不是点了没反应
                        enabled = editorState.performanceMode.enableSearch,
                        leadingIcon = {
                            Icon(Icons.Default.Search, contentDescription = null)
                        },
                    )
                    LiquidGlassDropdownMenuItem(
                        text = { BasicText(
                            text = "Go to Line",
                            style = OinkTheme.textStyles.body.copy(color = OinkTheme.colors.text)
                        ) },
                        onClick = {
                            showMoreMenu = false
                            onGoToLine()
                        },
                        leadingIcon = {
                            Icon(Icons.Default.MoreVert, contentDescription = null)
                        },
                    )
                    LiquidGlassDropdownMenuItem(
                        text = { BasicText(
                            text = "Format Document",
                            style = OinkTheme.textStyles.body.copy(color = OinkTheme.colors.text)
                        ) },
                        onClick = {
                            showMoreMenu = false
                            editorViewModel.onEvent(NativeEditorEvent.FormatDocument)
                        },
                        // 仅 JSON/XML 有可靠的格式化实现，其余语言不给出可点项
                        enabled = DocumentFormatter.supports(editorState.language),
                        leadingIcon = {
                            Icon(
                                Icons.AutoMirrored.Filled.FormatAlignLeft,
                                contentDescription = null,
                            )
                        },
                    )
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = OinkTheme.colors.card,
        ),
    )
}
