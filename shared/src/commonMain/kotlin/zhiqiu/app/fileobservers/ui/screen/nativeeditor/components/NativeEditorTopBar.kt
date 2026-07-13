package zhiqiu.app.fileobservers.ui.screen.nativeeditor.components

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
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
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
import fileobserverskm.shared.generated.resources.editor_redo
import fileobserverskm.shared.generated.resources.editor_save
import fileobserverskm.shared.generated.resources.editor_undo
import org.jetbrains.compose.resources.stringResource
import zhiqiu.app.fileobservers.ui.screen.nativeeditor.EditorLanguage
import zhiqiu.app.fileobservers.ui.screen.nativeeditor.NativeEditorEvent
import zhiqiu.app.fileobservers.ui.screen.nativeeditor.NativeEditorState
import zhiqiu.app.fileobservers.ui.screen.nativeeditor.NativeEditorViewModel

/** 原生编辑器顶部应用栏：标题、返回、撤销/重做、保存、语言选择、只读切换与实时帧率 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NativeEditorTopBar(
        state: NativeEditorState,
        fps: Double,
        onBack: () -> Unit,
        onRequestExit: () -> Unit,
        viewModel: NativeEditorViewModel
) {
    var showLanguageMenu by remember { mutableStateOf(false) }

    TopAppBar(
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                            text = state.fileName.ifEmpty { "Native Editor" },
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontSize = 14.sp
                    )
                    if (state.isModified) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                                text = "●",
                                color = MaterialTheme.colorScheme.error,
                                fontSize = 10.sp
                        )
                    }
                }
            },
            navigationIcon = {
                IconButton(
                        onClick = {
                            if (state.isModified) onRequestExit() else onBack()
                        }
                ) {
                    Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "返回"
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
                            enabled = state.canUndo
                    ) {
                        Icon(
                                Icons.AutoMirrored.Filled.Undo,
                                contentDescription = undoDesc,
                                tint =
                                        if (state.canUndo)
                                                MaterialTheme.colorScheme.onSurface
                                        else
                                                MaterialTheme.colorScheme.onSurface
                                                        .copy(0.38f)
                        )
                    }
                    IconButton(
                            onClick = { viewModel.onEvent(NativeEditorEvent.Redo) },
                            enabled = state.canRedo
                    ) {
                        Icon(
                                Icons.AutoMirrored.Filled.Redo,
                                contentDescription = redoDesc,
                                tint =
                                        if (state.canRedo)
                                                MaterialTheme.colorScheme.onSurface
                                        else
                                                MaterialTheme.colorScheme.onSurface
                                                        .copy(0.38f)
                        )
                    }
                }

                // 保存
                val saveDesc = stringResource(Res.string.editor_save)
                IconButton(
                        onClick = { viewModel.onEvent(NativeEditorEvent.Save) },
                        enabled = state.isModified && state.filePath.isNotBlank()
                ) {
                    Icon(
                            Icons.Default.Save,
                            contentDescription = saveDesc,
                            tint =
                                    if (state.isModified)
                                            MaterialTheme.colorScheme.primary
                                    else
                                            MaterialTheme.colorScheme.onSurface
                                                    .copy(alpha = 0.38f)
                    )
                }

                Box {
                    TextButton(onClick = { showLanguageMenu = true }) {
                        Text(state.language.name, fontSize = 12.sp)
                    }
                    DropdownMenu(
                            expanded = showLanguageMenu,
                            onDismissRequest = { showLanguageMenu = false }
                    ) {
                        EditorLanguage.entries.forEach { language ->
                            DropdownMenuItem(
                                    text = { Text(language.name, fontSize = 12.sp) },
                                    onClick = {
                                        viewModel.onEvent(
                                                NativeEditorEvent.LanguageChanged(
                                                        language
                                                )
                                        )
                                        showLanguageMenu = false
                                    }
                            )
                        }
                    }
                }

                // 只读 / 编辑模式切换
                IconButton(
                        onClick = {
                            viewModel.onEvent(NativeEditorEvent.ToggleReadOnly)
                        }
                ) {
                    Icon(
                            imageVector =
                                    if (state.isReadOnly) Icons.Outlined.Lock
                                    else Icons.Outlined.Edit,
                            contentDescription =
                                    if (state.isReadOnly) "只读模式（点击切换为可编辑）"
                                    else "可编辑模式（点击切换为只读）",
                            tint = MaterialTheme.colorScheme.onSurface
                    )
                }

                // 实时帧率读数（仅在有实际渲染帧时显示，避免空闲时显示 0）
                if (fps > 0) {
                    Text(
                            text = "FPS: ${"%.0f".format(fps)}",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(end = 8.dp)
                    )
                }
            },
            colors =
                    TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer
                    )
    )
}
