package zhiqiu.app.fileobservers.ui.screen.texteditor.components

import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.editor_back
import fileobserverskm.shared.generated.resources.editor_more
import fileobserverskm.shared.generated.resources.editor_redo
import fileobserverskm.shared.generated.resources.editor_save
import fileobserverskm.shared.generated.resources.editor_undo
import fileobserverskm.shared.generated.resources.search
import org.jetbrains.compose.resources.stringResource

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Redo
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material.icons.filled.ViewHeadline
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import zhiqiu.app.fileobservers.ui.screen.texteditor.TextEditorState
import zhiqiu.app.fileobservers.ui.screen.texteditor.TextEditorViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorTopBar(
    state: TextEditorState,
    viewModel: TextEditorViewModel,
    onBackClick: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }

    val backDesc = stringResource(Res.string.editor_back)
    val undoDesc = stringResource(Res.string.editor_undo)
    val redoDesc = stringResource(Res.string.editor_redo)
    val searchDesc = stringResource(Res.string.search)
    val saveDesc = stringResource(Res.string.editor_save)
    val moreDesc = stringResource(Res.string.editor_more)

    TopAppBar(
        title = {
            Text(
                text = if (state.isModified) "${state.fileName} *" else state.fileName,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                fontSize = 14.sp
            )
        },
        navigationIcon = {
            IconButton(onClick = onBackClick) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = backDesc)
            }
        },
        actions = {
            if (!state.isReadOnly) {
                IconButton(onClick = { viewModel.undo() }, enabled = state.canUndo) {
                    Icon(
                        Icons.AutoMirrored.Filled.Undo,
                        contentDescription = undoDesc,
                        tint = if (state.canUndo) MaterialTheme.colorScheme.onSurface
                        else MaterialTheme.colorScheme.onSurface.copy(0.38f)
                    )
                }
                IconButton(onClick = { viewModel.redo() }, enabled = state.canRedo) {
                    Icon(
                        Icons.AutoMirrored.Filled.Redo,
                        contentDescription = redoDesc,
                        tint = if (state.canRedo) MaterialTheme.colorScheme.onSurface
                        else MaterialTheme.colorScheme.onSurface.copy(0.38f)
                    )
                }
            }
            IconButton(onClick = { viewModel.openSearch() }, enabled = state.isEditorReady) {
                Icon(
                    Icons.Default.Search,
                    contentDescription = searchDesc,
                    tint = if (state.isEditorReady) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurface.copy(0.38f)
                )
            }
            if (!state.isReadOnly) {
                IconButton(
                    onClick = { viewModel.saveFile() },
                    enabled = state.isModified
                ) {
                    Icon(
                        Icons.Default.Save,
                        contentDescription = saveDesc,
                        tint = if (state.isModified) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                    )
                }
            }
            Box {
                IconButton(onClick = { showMenu = true }) {
                    Icon(Icons.Default.ViewHeadline, contentDescription = moreDesc)
                }
                EditorMoreMenu(
                    expanded = showMenu,
                    onDismiss = { showMenu = false },
                    state = state,
                    viewModel = viewModel
                )
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        )
    )
}