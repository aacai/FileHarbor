package zhiqiu.app.fileobservers.ui.screen.filelist.components

import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.empty_dir
import fileobserverskm.shared.generated.resources.loading
import org.jetbrains.compose.resources.stringResource

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import zhiqiu.app.fileobservers.domain.model.FileInfo
import zhiqiu.app.fileobservers.domain.model.FileListState
import zhiqiu.app.fileobservers.core.util.FtpPathUtils
import zhiqiu.app.fileobservers.ui.screen.filelist.FileActionDispatcher
import zhiqiu.app.fileobservers.ui.screen.filelist.PanelState
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FilePanel(
    panelState: PanelState,
    isActive: Boolean,
    isMultiSelectMode: Boolean,
    dispatcher: FileActionDispatcher,
    onActivate: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isSelectionMode = isMultiSelectMode || panelState.selectedFiles.isNotEmpty()
    val strLoading = stringResource(Res.string.loading)
    val strEmptyDir = stringResource(Res.string.empty_dir)
    var isRefreshing by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    Surface(
        modifier = modifier
            .fillMaxSize(),
        color = if (isActive) MaterialTheme.colorScheme.surface
        else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = if (isActive) 2.dp else 1.dp,
            color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Surface(
                color = if (isActive) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onActivate)
            ) {
                Text(
                    text = panelState.path.substringAfterLast("/").ifBlank { panelState.path },
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }

            FileItem(
                fileInfo = FileInfo(
                    name = "..",
                    path = panelState.archivePreview?.archivePath
                        ?: computeParentPath(panelState.path),
                    size = 0L,
                    lastModified = 0L,
                    isDirectory = true,
                    mimeType = ""
                ),
                isSelected = false,
                onClick = dispatcher::onNavigateUp,
                onLongClick = {},
                onSwipeSelect = null
            )

            when (val state = panelState.fileListState) {
                is FileListState.Loading -> {
                    if (isRefreshing) {
                        isRefreshing = false
                    }
                    Box(
                        Modifier
                            .fillMaxSize()
                            .clickable(onClick = onActivate),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(strLoading, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                is FileListState.Empty -> {
                    if (isRefreshing) {
                        isRefreshing = false
                    }
                    Box(
                        Modifier
                            .fillMaxSize()
                            .clickable(onClick = onActivate),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(strEmptyDir, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                is FileListState.Error -> {
                    if (isRefreshing) {
                        isRefreshing = false
                    }
                    Box(
                        Modifier
                            .fillMaxSize()
                            .clickable(onClick = onActivate),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(state.message, color = MaterialTheme.colorScheme.error)
                    }
                }
                is FileListState.Success -> {
                    if (isRefreshing) {
                        isRefreshing = false
                    }
                    PullToRefreshBox(
                        isRefreshing = isRefreshing,
                        onRefresh = {
                            isRefreshing = true
                            dispatcher.onRefresh()
                        },
                        modifier = Modifier.fillMaxSize()
                    ) {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            state = listState
                        ) {
                            items(state.files, key = { it.path }) { file ->
                                FileItem(
                                    fileInfo = file,
                                    isSelected = file.path in panelState.selectedFiles,
                                    onClick = {
                                        if (isSelectionMode) {
                                            dispatcher.onSelectionToggle(file.path)
                                        } else {
                                            dispatcher.onFileClick(file)
                                        }
                                    },
                                    onLongClick = {
                                        dispatcher.actionFile = file
                                    },
                                    onSwipeSelect = { dispatcher.onSwipeSelect(file.path) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun computeParentPath(path: String): String {
    if (FtpPathUtils.isFtpPath(path)) {
        return FtpPathUtils.getParentPath(path) ?: path
    }
    return File(path).parent ?: path
}