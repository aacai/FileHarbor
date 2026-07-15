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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import zhiqiu.app.fileobservers.domain.model.FileInfo
import zhiqiu.app.fileobservers.domain.model.FileListState
import zhiqiu.app.fileobservers.core.util.FileTypeUtils
import zhiqiu.app.fileobservers.core.util.FtpPathUtils
import zhiqiu.app.fileobservers.getPlatform
import zhiqiu.app.fileobservers.ui.component.LazyColumnScrollbar
import zhiqiu.app.fileobservers.ui.screen.filelist.ApkIconRepository
import zhiqiu.app.fileobservers.ui.screen.filelist.FileActionDispatcher
import zhiqiu.app.fileobservers.ui.screen.filelist.PanelState
import zhiqiu.app.fileobservers.ui.screen.filelist.dnd.filePanelDropTarget
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FilePanel(
    panelIndex: Int,
    panelState: PanelState,
    isActive: Boolean,
    isMultiSelectMode: Boolean,
    dispatcher: FileActionDispatcher,
    onActivate: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isSelectionMode = isMultiSelectMode
    val strLoading = stringResource(Res.string.loading)
    val strEmptyDir = stringResource(Res.string.empty_dir)
    var isRefreshing by remember { mutableStateOf(false) }
    var isDragOver by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val apkIcons by ApkIconRepository.icons.collectAsState()
    val dragDropEnabled = panelState.archivePreview == null &&
        !FtpPathUtils.isFtpPath(panelState.path)
    val isDesktop = remember { !getPlatform().name.startsWith("Android") }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(onActivate, isDesktop) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        if (isDesktop && event.type == PointerEventType.Enter) {
                            onActivate()
                        } else if (!isDesktop && event.type == PointerEventType.Press) {
                            onActivate()
                        }
                    }
                }
            }
            .then(
                Modifier.filePanelDropTarget(
                    enabled = dragDropEnabled,
                    panelIndex = panelIndex,
                    onDrop = dispatcher::onDropFiles,
                    onDragHighlightChange = { isDragOver = it },
                )
            ),
        color = if (isActive) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
        else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = when {
                isDragOver -> 3.dp
                isActive -> 1.5.dp
                else -> 1.dp
            },
            color = when {
                isDragOver -> MaterialTheme.colorScheme.tertiary
                isActive -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.outlineVariant
            }
        ),
        shadowElevation = if (isActive) 2.dp else 0.dp
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 移除顶部路径显示 section，直接显示文件列表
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
                onClick = { onActivate(); dispatcher.onNavigateUp() },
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
                    LazyColumnScrollbar(
                        listState = listState,
                        autoHide = true,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        PullToRefreshBox(
                            isRefreshing = isRefreshing,
                            onRefresh = {
                                isRefreshing = true
                                dispatcher.onRefresh()
                            },
                            modifier = Modifier.fillMaxSize()
                        ) {
                            val selectedFiles = panelState.selectedFiles
                            val selectedFilesList = remember(selectedFiles) { selectedFiles.toList() }
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                state = listState
                            ) {
                                items(
                                    items = state.files,
                                    key = { file -> file.path }
                                ) { file ->
                                    val isSelected = file.path in selectedFiles
                                    val dragPaths = remember(file.path, selectedFilesList) {
                                        if (file.path in selectedFiles) selectedFilesList else listOf(file.path)
                                    }
                                    val isArchiveDropTarget = dragDropEnabled &&
                                        !file.isDirectory &&
                                        FileTypeUtils.isZipWritableArchive(file.path)
                                    val onFileClick = remember(file.path, isSelectionMode) {
                                        {
                                            onActivate()
                                            if (isSelectionMode) {
                                                dispatcher.onSelectionToggle(file.path)
                                            } else {
                                                dispatcher.onFileClick(file)
                                            }
                                        }
                                    }
                                    val onFileLongClick = remember(file.path) {
                                        {
                                            onActivate()
                                            dispatcher.actionFile = file
                                        }
                                    }
                                    val onSwipeSelect = remember(file.path) {
                                        { dispatcher.onSwipeSelect(file.path) }
                                    }
                                    val onDropOntoArchive = remember(file.path) {
                                        { paths: List<String>, sourcePanel: Int? ->
                                            dispatcher.onDropFilesOntoArchive(file.path, paths, sourcePanel)
                                        }
                                    }
                                    val onExternalMoveCompleted = remember(dispatcher) {
                                        { paths: List<String> -> dispatcher.onExternalMoveCompleted(paths) }
                                    }
                                    FileItem(
                                        fileInfo = file,
                                        isSelected = isSelected,
                                        onClick = onFileClick,
                                        onLongClick = onFileLongClick,
                                        onSwipeSelect = onSwipeSelect,
                                        modifier = Modifier.animateItem(),
                                        dragEnabled = dragDropEnabled && !isSelectionMode && file.name != "..",
                                        dragPaths = dragPaths,
                                        sourcePanelIndex = panelIndex,
                                        onExternalMoveCompleted = onExternalMoveCompleted,
                                        archiveDropEnabled = isArchiveDropTarget,
                                        onDropOntoArchive = onDropOntoArchive,
                                        thumbnail = apkIcons[file.path],
                                    )
                                }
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