package zhiqiu.app.fileharbor.ui.screen.smalinativeeditor.components
import zhiqiu.applewidgets.kmp.theme.LocalContentColor
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Comment
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Translate
import zhiqiu.app.fileharbor.ui.component.liquidglass.LiquidGlassDropdownMenu
import zhiqiu.app.fileharbor.ui.component.liquidglass.LiquidGlassDropdownMenuItem
import zhiqiu.app.fileharbor.ui.m3.ExperimentalMaterial3Api
import zhiqiu.app.fileharbor.ui.m3.HorizontalDivider
import zhiqiu.app.fileharbor.ui.m3.Icon
import zhiqiu.app.fileharbor.ui.m3.IconButton
import zhiqiu.app.fileharbor.ui.m3.TopAppBar
import zhiqiu.app.fileharbor.ui.m3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import fileharbor.shared.generated.resources.Res
import fileharbor.shared.generated.resources.action_ai
import fileharbor.shared.generated.resources.action_more
import fileharbor.shared.generated.resources.action_redo
import fileharbor.shared.generated.resources.action_undo
import fileharbor.shared.generated.resources.editor_read_only
import fileharbor.shared.generated.resources.editor_annotate_resources
import fileharbor.shared.generated.resources.editor_back
import fileharbor.shared.generated.resources.editor_copy_selection
import fileharbor.shared.generated.resources.editor_decompile_options
import fileharbor.shared.generated.resources.editor_go_to_line
import fileharbor.shared.generated.resources.editor_ir_analysis
import fileharbor.shared.generated.resources.editor_java_decompile
import fileharbor.shared.generated.resources.editor_resource_lookup
import fileharbor.shared.generated.resources.editor_save
import fileharbor.shared.generated.resources.editor_search
import fileharbor.shared.generated.resources.smali_edit_actions
import org.jetbrains.compose.resources.stringResource
import zhiqiu.app.fileharbor.getPlatform



import zhiqiu.app.fileharbor.ui.util.WindowSizeClass
import zhiqiu.codeeditor.NativeEditorEvent
import zhiqiu.codeeditor.NativeEditorState
import zhiqiu.codeeditor.NativeEditorViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmaliNativeEditorTopBar(
    editorState: NativeEditorState,
    editorViewModel: NativeEditorViewModel,
    onBackClick: () -> Unit,
    onSaveClick: () -> Unit,
    onDecompileClick: () -> Unit,
    onDecompileLongClick: () -> Unit,
    onIrAnalysisClick: () -> Unit = {},
    onTitleClick: () -> Unit = {},
    onAiClick: () -> Unit = {},
    onCopySelection: () -> Unit = {},
    onJumpToLine: () -> Unit = {},
    onOpenSearch: () -> Unit = {},
    annotateResources: Boolean = false,
    annotateEnabled: Boolean = false,
    hasApkResources: Boolean = false,
    onToggleAnnotate: () -> Unit = {},
    onResourceLookup: () -> Unit = {},
    onEditActions: () -> Unit = {},
    windowSizeClass: WindowSizeClass = WindowSizeClass.COMPACT
) {
    var showOverflow by remember { mutableStateOf(false) }
    val isDesktop = !getPlatform().name.startsWith("Android")

    // 高频操作始终显示在外层；低频操作按窗口尺寸收进「更多」
    val showAnnotateInline = hasApkResources && windowSizeClass != WindowSizeClass.COMPACT
    val showAiInline = windowSizeClass == WindowSizeClass.EXPANDED && isDesktop

    TopAppBar(
        title = {
            BasicText(
                text = if (editorState.isModified) "${editorState.fileName} *" else editorState.fileName,
                modifier = Modifier.clickable(onClick = onTitleClick),
                style = OinkTheme.textStyles.label.copy(fontSize = 14.sp).copy(color = LocalContentColor.current),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        navigationIcon = {
            IconButton(onClick = onBackClick) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(Res.string.editor_back)
                )
            }
        },
        actions = {
            // 始终显示：撤销 / 重做 / 保存 / 搜索
            IconButton(
                onClick = { editorViewModel.onEvent(NativeEditorEvent.Undo) },
                enabled = editorState.canUndo
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.Undo,
                    contentDescription = stringResource(Res.string.action_undo),
                    tint = if (editorState.canUndo) OinkTheme.colors.text
                    else OinkTheme.colors.text.copy(0.38f)
                )
            }
            IconButton(
                onClick = { editorViewModel.onEvent(NativeEditorEvent.Redo) },
                enabled = editorState.canRedo
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.Redo,
                    contentDescription = stringResource(Res.string.action_redo),
                    tint = if (editorState.canRedo) OinkTheme.colors.text
                    else OinkTheme.colors.text.copy(0.38f)
                )
            }
            IconButton(onClick = onSaveClick, enabled = editorState.isModified) {
                Icon(
                    Icons.Default.Save,
                    contentDescription = stringResource(Res.string.editor_save),
                    tint = if (editorState.isModified) OinkTheme.colors.accent
                    else OinkTheme.colors.text.copy(alpha = 0.38f)
                )
            }
            IconButton(onClick = onOpenSearch) {
                Icon(
                    Icons.Default.Search,
                    contentDescription = stringResource(Res.string.editor_search),
                    tint = OinkTheme.colors.text
                )
            }

            // 只读模式切换：只读时高亮锁定图标，可点按切换回可编辑
            IconButton(onClick = { editorViewModel.onEvent(NativeEditorEvent.ToggleReadOnly) }) {
                Icon(
                    Icons.Default.Lock,
                    contentDescription = stringResource(Res.string.editor_read_only),
                    tint = if (editorState.isReadOnly) OinkTheme.colors.accent
                    else OinkTheme.colors.text.copy(alpha = 0.38f)
                )
            }

            // 中/大屏：资源 ID 注释常驻外层
            if (showAnnotateInline) {
                IconButton(onClick = onToggleAnnotate, enabled = annotateEnabled) {
                    Icon(
                        Icons.Default.Comment,
                        contentDescription = stringResource(Res.string.editor_annotate_resources),
                        tint = when {
                            !annotateEnabled -> OinkTheme.colors.text.copy(0.38f)
                            annotateResources -> OinkTheme.colors.accent
                            else -> OinkTheme.colors.text
                        }
                    )
                }
            }

            // 大屏（桌面）：AI 常驻外层
            if (showAiInline) {
                IconButton(onClick = onAiClick) {
                    Icon(
                        Icons.Default.AutoAwesome,
                        contentDescription = stringResource(Res.string.action_ai),
                        tint = OinkTheme.colors.accent
                    )
                }
            }

            // 更多：低频操作汇总
            Box {
                IconButton(onClick = { showOverflow = true }) {
                    Icon(
                        Icons.Default.MoreVert,
                        contentDescription = stringResource(Res.string.action_more),
                        tint = OinkTheme.colors.text
                    )
                }
                LiquidGlassDropdownMenu(
                    expanded = showOverflow,
                    onDismissRequest = { showOverflow = false }
                ) {
                    LiquidGlassDropdownMenuItem(
                        text = { BasicText(
                            text = stringResource(Res.string.smali_edit_actions),
                            style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current),
                        ) },
                        onClick = {
                            showOverflow = false
                            onEditActions()
                        },
                        leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                        enabled = !editorState.isReadOnly && !editorState.isLoading,
                    )
                    // 窄屏：资源 ID 注释收到此处
                    if (windowSizeClass == WindowSizeClass.COMPACT && hasApkResources) {
                        LiquidGlassDropdownMenuItem(
                            text = { BasicText(
                                text = stringResource(Res.string.editor_annotate_resources),
                                style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                            ) },
                            onClick = { showOverflow = false; onToggleAnnotate() },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.Comment,
                                    contentDescription = null,
                                    tint = when {
                                        !annotateEnabled -> OinkTheme.colors.text.copy(0.38f)
                                        annotateResources -> OinkTheme.colors.accent
                                        else -> OinkTheme.colors.text
                                    }
                                )
                            },
                            enabled = annotateEnabled
                        )
                    }
                    if (hasApkResources) {
                        LiquidGlassDropdownMenuItem(
                            text = { BasicText(
                                text = stringResource(Res.string.editor_resource_lookup),
                                style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                            ) },
                            onClick = { showOverflow = false; onResourceLookup() },
                            leadingIcon = {
                                Icon(Icons.Default.Translate, contentDescription = null)
                            }
                        )
                    }
                    HorizontalDivider()
                    LiquidGlassDropdownMenuItem(
                        text = { BasicText(
                            text = stringResource(Res.string.editor_java_decompile),
                            style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                        ) },
                        onClick = { showOverflow = false; onDecompileClick() },
                        leadingIcon = { Icon(Icons.Default.Code, contentDescription = null) }
                    )
                    LiquidGlassDropdownMenuItem(
                        text = { BasicText(
                            text = stringResource(Res.string.editor_decompile_options),
                            style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                        ) },
                        onClick = { showOverflow = false; onDecompileLongClick() },
                        leadingIcon = { Icon(Icons.Default.Settings, contentDescription = null) }
                    )
                    LiquidGlassDropdownMenuItem(
                        text = { BasicText(
                            text = stringResource(Res.string.editor_ir_analysis),
                            style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                        ) },
                        onClick = { showOverflow = false; onIrAnalysisClick() },
                        leadingIcon = { Icon(Icons.Default.Insights, contentDescription = null) }
                    )
                    // 非大屏桌面：AI 收到此处
                    if (windowSizeClass != WindowSizeClass.EXPANDED || !isDesktop) {
                        LiquidGlassDropdownMenuItem(
                            text = { BasicText(
                                text = stringResource(Res.string.action_ai),
                                style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                            ) },
                            onClick = { showOverflow = false; onAiClick() },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = OinkTheme.colors.accent
                                )
                            }
                        )
                    }
                    HorizontalDivider()
                    LiquidGlassDropdownMenuItem(
                        text = { BasicText(
                            text = stringResource(Res.string.editor_go_to_line),
                            style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                        ) },
                        onClick = { showOverflow = false; onJumpToLine() },
                        leadingIcon = {
                            Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = null)
                        }
                    )
                    LiquidGlassDropdownMenuItem(
                        text = { BasicText(
                            text = stringResource(Res.string.editor_copy_selection),
                            style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                        ) },
                        onClick = { showOverflow = false; onCopySelection() },
                        leadingIcon = {
                            Icon(Icons.Default.ContentCopy, contentDescription = null)
                        }
                    )
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = OinkTheme.colors.card
        )
    )
}
