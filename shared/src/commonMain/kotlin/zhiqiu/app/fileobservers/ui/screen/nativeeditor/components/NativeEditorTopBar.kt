package zhiqiu.app.fileobservers.ui.screen.nativeeditor.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ViewHeadline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.editor_go_to_line
import fileobserverskm.shared.generated.resources.editor_redo
import fileobserverskm.shared.generated.resources.editor_save
import fileobserverskm.shared.generated.resources.editor_undo
import fileobserverskm.shared.generated.resources.editor_word_wrap_off
import fileobserverskm.shared.generated.resources.editor_word_wrap_on
import fileobserverskm.shared.generated.resources.search
import org.jetbrains.compose.resources.stringResource
import zhiqiu.app.fileobservers.ui.screen.nativeeditor.EditorLanguage
import zhiqiu.app.fileobservers.ui.screen.nativeeditor.NativeEditorEvent
import zhiqiu.app.fileobservers.ui.screen.nativeeditor.NativeEditorState
import zhiqiu.app.fileobservers.ui.screen.nativeeditor.NativeEditorViewModel
import zhiqiu.app.fileobservers.ui.screen.nativeeditor.PerformanceMode

/** 原生编辑器顶部应用栏：标题、返回、撤销/重做、保存、语言选择、只读切换 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NativeEditorTopBar(
    state: NativeEditorState,
    onBack: () -> Unit,
    onRequestExit: () -> Unit,
    viewModel: NativeEditorViewModel,
    onOpenSearch: () -> Unit = {},
    onGoToLine: () -> Unit = {},
) {
    var showLanguageMenu by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }

    TopAppBar(
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = state.fileName.ifEmpty { "Native Editor" },
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = 14.sp,
                )
                if (state.isModified) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "●",
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 10.sp,
                    )
                }
                // 性能模式提示：非 FULL 模式时显示
                if (state.performanceMode != PerformanceMode.FULL) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "[${state.performanceMode.name}]",
                        color = MaterialTheme.colorScheme.secondary,
                        fontSize = 10.sp,
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
        },
        navigationIcon = {
            IconButton(
                onClick = {
                    if (state.isModified) onRequestExit() else onBack()
                },
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "返回",
                )
            }
        },
        actions = {
            // 撤销 / 重做（只读模式不显示）
            if (!state.isReadOnly) {
                val undoDesc = stringResource(Res.string.editor_undo)
                val redoDesc = stringResource(Res.string.editor_redo)
                IconButton(
                    onClick = { viewModel.onEvent(NativeEditorEvent.Undo) },
                    enabled = state.canUndo,
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.Undo,
                        contentDescription = undoDesc,
                        tint =
                            if (state.canUndo) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurface
                                    .copy(0.38f)
                            },
                    )
                }
                IconButton(
                    onClick = { viewModel.onEvent(NativeEditorEvent.Redo) },
                    enabled = state.canRedo,
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.Redo,
                        contentDescription = redoDesc,
                        tint =
                            if (state.canRedo) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurface
                                    .copy(0.38f)
                            },
                    )
                }
            }

            // 保存
            val saveDesc = stringResource(Res.string.editor_save)
            IconButton(
                onClick = { viewModel.onEvent(NativeEditorEvent.Save) },
                enabled = state.isModified && state.filePath.isNotBlank(),
            ) {
                Icon(
                    Icons.Default.Save,
                    contentDescription = saveDesc,
                    tint =
                        if (state.isModified) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                                .copy(alpha = 0.38f)
                        },
                )
            }

            Box {
                TextButton(onClick = { showLanguageMenu = true }) {
                    Text(state.language.name, fontSize = 12.sp)
                }
                DropdownMenu(
                    expanded = showLanguageMenu,
                    onDismissRequest = { showLanguageMenu = false },
                ) {
                    EditorLanguage.entries.forEach { language ->
                        DropdownMenuItem(
                            text = { Text(language.name, fontSize = 12.sp) },
                            onClick = {
                                viewModel.onEvent(
                                    NativeEditorEvent.LanguageChanged(
                                        language,
                                    ),
                                )
                                showLanguageMenu = false
                            },
                        )
                    }
                }
            }

            // 只读 / 编辑模式切换
            IconButton(
                onClick = {
                    viewModel.onEvent(NativeEditorEvent.ToggleReadOnly)
                },
            ) {
                Icon(
                    imageVector =
                        if (state.isReadOnly) {
                            Icons.Outlined.Lock
                        } else {
                            Icons.Outlined.Edit
                        },
                    contentDescription =
                        if (state.isReadOnly) {
                            "只读模式（点击切换为可编辑）"
                        } else {
                            "可编辑模式（点击切换为只读）"
                        },
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }

            // 搜索
            val searchDesc = stringResource(Res.string.search)
            IconButton(
                onClick = onOpenSearch,
                enabled = !state.isLoading,
            ) {
                Icon(
                    Icons.Default.Search,
                    contentDescription = searchDesc,
                    tint = if (!state.isLoading) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                    },
                )
            }

            // 更多菜单：跳转行 / 自动换行
            Box {
                IconButton(onClick = { showMoreMenu = true }) {
                    Icon(Icons.Default.ViewHeadline, contentDescription = "更多")
                }
                DropdownMenu(
                    expanded = showMoreMenu,
                    onDismissRequest = { showMoreMenu = false },
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(Res.string.editor_go_to_line)) },
                        onClick = {
                            showMoreMenu = false
                            onGoToLine()
                        },
                    )
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = {
                            Text(
                                stringResource(
                                    if (state.isWordWrap) {
                                        Res.string.editor_word_wrap_on
                                    } else {
                                        Res.string.editor_word_wrap_off
                                    },
                                ),
                            )
                        },
                        onClick = {
                            showMoreMenu = false
                            viewModel.onEvent(NativeEditorEvent.ToggleWordWrap)
                        },
                    )
                }
            }
        },
        colors =
            TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
            ),
    )
}
