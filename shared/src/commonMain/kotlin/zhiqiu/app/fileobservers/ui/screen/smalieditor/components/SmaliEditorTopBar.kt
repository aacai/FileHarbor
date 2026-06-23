package zhiqiu.app.fileobservers.ui.screen.smalieditor.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import zhiqiu.app.fileobservers.ui.screen.smalieditor.SmaliEditorState
import zhiqiu.app.fileobservers.ui.screen.texteditor.TextEditorState
import zhiqiu.app.fileobservers.ui.screen.texteditor.TextEditorViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun SmaliEditorTopBar(
    editorState: TextEditorState,
    smaliState: SmaliEditorState,
    editorViewModel: TextEditorViewModel,
    onBackClick: () -> Unit,
    onDecompileClick: () -> Unit,
    onDecompileLongClick: () -> Unit,
    onIrAnalysisClick: () -> Unit = {}
) {
    var showMenu by remember { mutableStateOf(false) }

    TopAppBar(
        title = {
            Text(
                text = if (editorState.isModified) "${editorState.fileName} *" else editorState.fileName,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                fontSize = 14.sp
            )
        },
        navigationIcon = {
            IconButton(onClick = onBackClick) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
        },
        actions = {
            IconButton(
                onClick = onDecompileClick,
                modifier = Modifier.combinedClickable(
                    onClick = {},
                    onLongClick = onDecompileLongClick
                )
            ) {
                Icon(
                    Icons.Default.Code,
                    contentDescription = "Decompile",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
            IconButton(onClick = onIrAnalysisClick) {
                Icon(
                    Icons.Default.Insights,
                    contentDescription = "IR Analysis",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
            IconButton(onClick = { editorViewModel.undo() }, enabled = editorState.canUndo) {
                Icon(
                    Icons.AutoMirrored.Filled.Undo,
                    contentDescription = "Undo",
                    tint = if (editorState.canUndo) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurface.copy(0.38f)
                )
            }
            IconButton(onClick = { editorViewModel.redo() }, enabled = editorState.canRedo) {
                Icon(
                    Icons.AutoMirrored.Filled.Redo,
                    contentDescription = "Redo",
                    tint = if (editorState.canRedo) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurface.copy(0.38f)
                )
            }
            IconButton(onClick = { editorViewModel.openSearch() }, enabled = editorState.isEditorReady) {
                Icon(
                    Icons.Default.Search,
                    contentDescription = "Search",
                    tint = if (editorState.isEditorReady) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurface.copy(0.38f)
                )
            }
            IconButton(
                onClick = { editorViewModel.saveFile() },
                enabled = editorState.isModified
            ) {
                Icon(
                    Icons.Default.Save,
                    contentDescription = "Save",
                    tint = if (editorState.isModified) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                )
            }
            IconButton(onClick = { showMenu = true }) {
                Icon(Icons.Default.ViewHeadline, contentDescription = "More")
            }
            SmaliMoreMenu(
                expanded = showMenu,
                onDismiss = { showMenu = false },
                state = editorState,
                viewModel = editorViewModel
            )
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        )
    )
}