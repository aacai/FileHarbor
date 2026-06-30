package zhiqiu.app.fileobservers.ui.screen.smalieditor.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import zhiqiu.app.fileobservers.getPlatform
import zhiqiu.app.fileobservers.ui.component.AppDialog
import zhiqiu.app.fileobservers.ui.component.DialogTextButton
import zhiqiu.app.fileobservers.ui.component.DialogTitle
import zhiqiu.app.fileobservers.ui.screen.texteditor.TextEditorState
import zhiqiu.app.fileobservers.ui.screen.texteditor.TextEditorViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmaliEditorTopBar(
    editorState: TextEditorState,
    editorViewModel: TextEditorViewModel,
    onBackClick: () -> Unit,
    onDecompileClick: () -> Unit,
    onDecompileLongClick: () -> Unit,
    onIrAnalysisClick: () -> Unit = {},
    onTitleClick: () -> Unit = {}
) {
    var showCodeMenu by remember { mutableStateOf(false) }
    val isDesktop = !getPlatform().name.startsWith("Android")

    TopAppBar(
        title = {
            Text(
                text = if (editorState.isModified) "${editorState.fileName} *" else editorState.fileName,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                fontSize = 14.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onTitleClick)
            )
        },
        navigationIcon = {
            IconButton(onClick = onBackClick) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
        },
        actions = {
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

            // Code 功能菜单：反编译 + 分析 + 编辑器设置
            if (isDesktop) {
                IconButton(onClick = { showCodeMenu = true }) {
                    Icon(
                        Icons.Default.Code,
                        contentDescription = "Code",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (showCodeMenu) {
                    SmaliCodeMenuDialog(
                        onDismiss = { showCodeMenu = false },
                        onDecompileClick = {
                            showCodeMenu = false
                            onDecompileClick()
                        },
                        onDecompileLongClick = {
                            showCodeMenu = false
                            onDecompileLongClick()
                        },
                        onIrAnalysisClick = {
                            showCodeMenu = false
                            onIrAnalysisClick()
                        },
                        onCopySelection = {
                            showCodeMenu = false
                            editorViewModel.copySelection()
                        },
                        onJumpToLine = {
                            showCodeMenu = false
                            editorViewModel.jumpToLine()
                        }
                    )
                }
            } else {
                Box {
                    IconButton(onClick = { showCodeMenu = true }) {
                        Icon(
                            Icons.Default.Code,
                            contentDescription = "Code",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    DropdownMenu(
                        expanded = showCodeMenu,
                        onDismissRequest = { showCodeMenu = false }
                    ) {
                        SmaliCodeMenuItems(
                            onDismiss = { showCodeMenu = false },
                            onDecompileClick = onDecompileClick,
                            onDecompileLongClick = onDecompileLongClick,
                            onIrAnalysisClick = onIrAnalysisClick,
                            onCopySelection = { editorViewModel.copySelection() },
                            onJumpToLine = { editorViewModel.jumpToLine() }
                        )
                    }
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        )
    )
}

@Composable
private fun SmaliCodeMenuItems(
    onDismiss: () -> Unit,
    onDecompileClick: () -> Unit,
    onDecompileLongClick: () -> Unit,
    onIrAnalysisClick: () -> Unit,
    onCopySelection: () -> Unit,
    onJumpToLine: () -> Unit
) {
    DropdownMenuItem(
        text = { Text("Java") },
        onClick = { onDismiss(); onDecompileClick() },
        leadingIcon = { Icon(Icons.Default.Code, contentDescription = null) }
    )
    DropdownMenuItem(
        text = { Text("Decompile Options") },
        onClick = { onDismiss(); onDecompileLongClick() },
        leadingIcon = { Icon(Icons.Default.Settings, contentDescription = null) }
    )
    DropdownMenuItem(
        text = { Text("IR Analysis") },
        onClick = { onDismiss(); onIrAnalysisClick() },
        leadingIcon = { Icon(Icons.Default.Insights, contentDescription = null) }
    )
    HorizontalDivider()
    DropdownMenuItem(
        text = { Text("Copy Selection") },
        onClick = { onDismiss(); onCopySelection() },
        leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null) }
    )
    DropdownMenuItem(
        text = { Text("Go to Line") },
        onClick = { onDismiss(); onJumpToLine() },
        leadingIcon = { Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = null) }
    )
}

@Composable
private fun SmaliCodeMenuDialog(
    onDismiss: () -> Unit,
    onDecompileClick: () -> Unit,
    onDecompileLongClick: () -> Unit,
    onIrAnalysisClick: () -> Unit,
    onCopySelection: () -> Unit,
    onJumpToLine: () -> Unit
) {
    AppDialog(
        onDismiss = onDismiss,
        title = { DialogTitle("Code") },
        buttons = {
            DialogTextButton(label = "Cancel", onClick = onDismiss)
        },
        content = {
            listOf(
                "Java" to onDecompileClick,
                "Decompile Options" to onDecompileLongClick,
                "IR Analysis" to onIrAnalysisClick,
                "Copy Selection" to onCopySelection,
                "Go to Line" to onJumpToLine
            ).forEach { (label, action) ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { action() }
                        .padding(vertical = 10.dp)
                )
            }
        }
    )
}