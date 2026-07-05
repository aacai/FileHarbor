package zhiqiu.app.fileobservers.ui.screen.smalieditor.components

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Comment
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.ViewHeadline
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
import androidx.compose.ui.unit.sp
import zhiqiu.app.fileobservers.getPlatform
import zhiqiu.app.fileobservers.ui.screen.texteditor.TextEditorState
import zhiqiu.app.fileobservers.ui.screen.texteditor.TextEditorViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JavaDecompileTopBar(
    editorState: TextEditorState,
    editorViewModel: TextEditorViewModel,
    fileName: String,
    actionsEnabled: Boolean,
    annotateResources: Boolean,
    hasApkResources: Boolean,
    onBackClick: () -> Unit,
    onMenuClick: () -> Unit,
    onToggleAnnotate: () -> Unit,
    onResourceLookup: () -> Unit
) {
    var showMoreMenu by remember { mutableStateOf(false) }
    val isDesktop = !getPlatform().name.startsWith("Android")

    TopAppBar(
        title = {
            Text(
                text = fileName.ifBlank { editorState.fileName },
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
            if (isDesktop) {
                IconButton(
                    onClick = { editorViewModel.openSearch() },
                    enabled = actionsEnabled
                ) {
                    Icon(
                        Icons.Default.Search,
                        contentDescription = "Search",
                        tint = if (actionsEnabled) MaterialTheme.colorScheme.onSurface
                        else MaterialTheme.colorScheme.onSurface.copy(0.38f)
                    )
                }
                IconButton(onClick = onMenuClick, enabled = actionsEnabled) {
                    Icon(
                        Icons.Default.MoreVert,
                        contentDescription = "Menu",
                        tint = if (actionsEnabled) MaterialTheme.colorScheme.onSurface
                        else MaterialTheme.colorScheme.onSurface.copy(0.38f)
                    )
                }
            } else {
                if (hasApkResources) {
                    IconButton(onClick = onToggleAnnotate, enabled = actionsEnabled) {
                        Icon(
                            Icons.Default.Comment,
                            contentDescription = "资源 ID 注释",
                            tint = when {
                                !actionsEnabled -> MaterialTheme.colorScheme.onSurface.copy(0.38f)
                                annotateResources -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.onSurface
                            }
                        )
                    }
                    IconButton(onClick = onResourceLookup, enabled = actionsEnabled) {
                        Icon(
                            Icons.Default.Translate,
                            contentDescription = "Resource Lookup",
                            tint = if (actionsEnabled) MaterialTheme.colorScheme.onSurface
                            else MaterialTheme.colorScheme.onSurface.copy(0.38f)
                        )
                    }
                }
                IconButton(
                    onClick = { editorViewModel.openSearch() },
                    enabled = actionsEnabled
                ) {
                    Icon(
                        Icons.Default.Search,
                        contentDescription = "Search",
                        tint = if (actionsEnabled) MaterialTheme.colorScheme.onSurface
                        else MaterialTheme.colorScheme.onSurface.copy(0.38f)
                    )
                }
                Box {
                    IconButton(onClick = { showMoreMenu = true }, enabled = actionsEnabled) {
                        Icon(Icons.Default.ViewHeadline, contentDescription = "More")
                    }
                    DropdownMenu(
                        expanded = showMoreMenu,
                        onDismissRequest = { showMoreMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Go to Line") },
                            onClick = {
                                showMoreMenu = false
                                editorViewModel.jumpToLine()
                            }
                        )
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text(if (editorState.isWordWrap) "Word Wrap On" else "Word Wrap Off") },
                            onClick = {
                                showMoreMenu = false
                                editorViewModel.toggleWordWrap()
                            }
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
