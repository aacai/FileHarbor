package zhiqiu.app.fileobservers.ui.screen.texteditor.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.editor_search
import org.jetbrains.compose.resources.stringResource
import zhiqiu.app.fileobservers.ui.screen.nativeeditor.NativeEditorEvent
import zhiqiu.app.fileobservers.ui.screen.nativeeditor.NativeEditorState
import zhiqiu.app.fileobservers.ui.screen.nativeeditor.NativeEditorViewModel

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

    TopAppBar(
        title = {
            Text(
                text = if (editorState.isModified) "${editorState.fileName} *" else editorState.fileName,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                fontSize = 14.sp,
            )
        },
        navigationIcon = {
            IconButton(onClick = onBackClick) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
        },
        actions = {
            IconButton(onClick = onOpenSearch) {
                Icon(
                    Icons.Default.Search,
                    contentDescription = stringResource(Res.string.editor_search),
                )
            }
            IconButton(onClick = onSaveClick, enabled = editorState.isModified) {
                Icon(
                    Icons.Default.Save,
                    contentDescription = "Save",
                    tint = if (editorState.isModified) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                )
            }
            Box {
                IconButton(onClick = { showMoreMenu = true }) {
                    Icon(
                        Icons.Default.MoreVert,
                        contentDescription = "More",
                    )
                }
                DropdownMenu(
                    expanded = showMoreMenu,
                    onDismissRequest = { showMoreMenu = false },
                ) {
                    DropdownMenuItem(
                        text = { Text("Undo") },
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
                    DropdownMenuItem(
                        text = { Text("Redo") },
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
                    DropdownMenuItem(
                        text = { Text(stringResource(Res.string.editor_search)) },
                        onClick = {
                            showMoreMenu = false
                            onOpenSearch()
                        },
                        leadingIcon = {
                            Icon(Icons.Default.Search, contentDescription = null)
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Go to Line") },
                        onClick = {
                            showMoreMenu = false
                            onGoToLine()
                        },
                        leadingIcon = {
                            Icon(Icons.Default.MoreVert, contentDescription = null)
                        },
                    )
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
    )
}