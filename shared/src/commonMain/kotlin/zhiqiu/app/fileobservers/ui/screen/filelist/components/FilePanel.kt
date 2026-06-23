package zhiqiu.app.fileobservers.ui.screen.filelist.components

import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.rename_title
import fileobserverskm.shared.generated.resources.archive_compress
import fileobserverskm.shared.generated.resources.archive_extract
import fileobserverskm.shared.generated.resources.archive_preview
import fileobserverskm.shared.generated.resources.batch_rename
import fileobserverskm.shared.generated.resources.close
import fileobserverskm.shared.generated.resources.confirm
import fileobserverskm.shared.generated.resources.copy
import fileobserverskm.shared.generated.resources.delete
import fileobserverskm.shared.generated.resources.delete_confirm
import fileobserverskm.shared.generated.resources.details
import fileobserverskm.shared.generated.resources.empty_dir
import fileobserverskm.shared.generated.resources.loading
import fileobserverskm.shared.generated.resources.move
import fileobserverskm.shared.generated.resources.rename
import fileobserverskm.shared.generated.resources.selected_count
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material.icons.filled.Visibility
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
import zhiqiu.app.fileobservers.ui.component.ActionGridDialog
import zhiqiu.app.fileobservers.ui.component.ActionItem
import zhiqiu.app.fileobservers.ui.component.ArchiveOptionsDialog
import zhiqiu.app.fileobservers.ui.component.ArchivePasswordDialog
import zhiqiu.app.fileobservers.ui.component.BatchRenameDialog
import zhiqiu.app.fileobservers.ui.component.ConfirmDialog
import zhiqiu.app.fileobservers.ui.component.FileDetailDialog
import zhiqiu.app.fileobservers.ui.component.InputDialog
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
    modifier: Modifier = Modifier
) {
    var actionFile by remember { mutableStateOf<FileInfo?>(null) }
    var detailFile by remember { mutableStateOf<FileInfo?>(null) }
    var renameFile by remember { mutableStateOf<FileInfo?>(null) }
    var deleteFile by remember { mutableStateOf<FileInfo?>(null) }
    var batchRenameFileNames by remember { mutableStateOf<List<String>?>(null) }
    var compressFile by remember { mutableStateOf<FileInfo?>(null) }
    var compressSelection by remember { mutableStateOf(false) }
    var extractFile by remember { mutableStateOf<FileInfo?>(null) }
    var extractSelection by remember { mutableStateOf(false) }
    val isSelectionMode = isMultiSelectMode || panelState.selectedFiles.isNotEmpty()
    val isArchivePreview = panelState.archivePreview != null
    val strLoading = stringResource(Res.string.loading)
    val strEmptyDir = stringResource(Res.string.empty_dir)
    var isRefreshing by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    Surface(
        modifier = modifier
            .fillMaxSize()
            .clickable(onClick = dispatcher::onPanelClick),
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
                modifier = Modifier.fillMaxWidth()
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
                        ?: File(panelState.path).parent
                        ?: panelState.path,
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
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(strLoading, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                is FileListState.Empty -> {
                    if (isRefreshing) {
                        isRefreshing = false
                    }
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(strEmptyDir, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                is FileListState.Error -> {
                    if (isRefreshing) {
                        isRefreshing = false
                    }
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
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
                                        actionFile = file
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

    actionFile?.let { file ->
        val strDelete = stringResource(Res.string.delete)
        val strRename = stringResource(Res.string.rename)
        val strBatchRename = stringResource(Res.string.batch_rename)
        val strDetails = stringResource(Res.string.details)
        val strClose = stringResource(Res.string.close)
        val strCompress = stringResource(Res.string.archive_compress)
        val strPreview = stringResource(Res.string.archive_preview)
        val strExtract = stringResource(Res.string.archive_extract)
        val strCopy = stringResource(Res.string.copy)
        val strMove = stringResource(Res.string.move)
        val strSelectedCount = stringResource(Res.string.selected_count, panelState.selectedFiles.size)
        val canExtractSelection = panelState.selectedFiles
            .map { File(it) }
            .let { selectedFiles ->
                selectedFiles.size == 1 && selectedFiles.firstOrNull()?.let { dispatcher.isArchiveFile(it.absolutePath) } == true ||
                    dispatcher.isSplitZipSelection
            }

        if (isSelectionMode) {
            ActionGridDialog(
                title = strSelectedCount,
                actions = buildList {
                    add(ActionItem(Icons.Default.Archive, strCompress) {
                        compressSelection = true
                        actionFile = null
                    })
                    if (canExtractSelection) {
                        add(ActionItem(Icons.Default.Unarchive, strExtract) {
                            extractSelection = true
                            actionFile = null
                        })
                    }
                    add(
                        ActionItem(Icons.Default.Delete, strDelete) {
                            if (isArchivePreview) {
                                dispatcher.onDeleteSelectedArchiveEntries()
                            } else {
                                dispatcher.onBatchDelete()
                            }
                            actionFile = null
                        })
                    add(
                        ActionItem(Icons.Default.Edit, strBatchRename) {
                            batchRenameFileNames = panelState.selectedFiles.map { File(it).name }
                            actionFile = null
                        })
                    add(
                        ActionItem(Icons.Default.ContentCopy, strCopy) {
                            dispatcher.onBatchCopy()
                            actionFile = null
                        })
                    add(
                        ActionItem(Icons.Default.DriveFileMove, strMove) {
                            dispatcher.onBatchMove()
                            actionFile = null
                        })
                    add(
                        ActionItem(Icons.Default.Info, strDetails) {
                            detailFile = file
                            actionFile = null
                        })
                    add(
                        ActionItem(Icons.Default.Refresh, strClose) {
                            actionFile = null
                        })
                },
                onDismiss = { actionFile = null }
            )
        } else {
            val archiveFile = dispatcher.isArchiveFile(file.path)
            ActionGridDialog(
                title = file.name,
                actions = buildList {
                    add(ActionItem(Icons.Default.Archive, strCompress) {
                        compressFile = file
                        actionFile = null
                    })
                    if (archiveFile) {
                        add(ActionItem(Icons.Default.Visibility, strPreview) {
                            dispatcher.onPreviewArchive(file.path)
                            actionFile = null
                        })
                        add(ActionItem(Icons.Default.Unarchive, strExtract) {
                            extractFile = file
                            actionFile = null
                        })
                    }
                    add(
                        ActionItem(Icons.Default.Delete, strDelete) {
                            deleteFile = file
                            actionFile = null
                        })
                    add(
                        ActionItem(Icons.Default.Edit, strRename) {
                            renameFile = file
                            actionFile = null
                        })
                    add(
                        ActionItem(Icons.Default.ContentCopy, strCopy) {
                            dispatcher.onCopyFile(file.path)
                            actionFile = null
                        })
                    add(
                        ActionItem(Icons.Default.DriveFileMove, strMove) {
                            dispatcher.onMoveFile(file.path)
                            actionFile = null
                        })
                    add(
                        ActionItem(Icons.Default.Info, strDetails) {
                            detailFile = file
                            actionFile = null
                        })
                    add(
                        ActionItem(Icons.Default.Refresh, strClose) {
                            actionFile = null
                        })
                },
                onDismiss = { actionFile = null }
            )
        }
    }

    deleteFile?.let { file ->
        ConfirmDialog(
            title = stringResource(Res.string.delete),
            message = stringResource(Res.string.delete_confirm, file.name),
            confirmLabel = stringResource(Res.string.delete),
            onConfirm = {
                if (isArchivePreview) {
                    dispatcher.onDeleteArchiveEntry(file.path)
                } else {
                    dispatcher.onDeleteFile(file.path)
                }
                deleteFile = null
            },
            onDismiss = { deleteFile = null }
        )
    }

    renameFile?.let { file ->
        InputDialog(
            title = stringResource(Res.string.rename_title),
            initialValue = file.name,
            positiveLabel = stringResource(Res.string.confirm),
            onConfirm = { newName ->
                dispatcher.onRenameFile(file.path, newName)
                renameFile = null
            },
            onDismiss = { renameFile = null }
        )
    }

    detailFile?.let { file ->
        FileDetailDialog(
            fileInfo = file,
            onDismiss = { detailFile = null }
        )
    }

    batchRenameFileNames?.let { names ->
        BatchRenameDialog(
            fileNames = names,
            onConfirm = { template ->
                dispatcher.onBatchRename(template)
                batchRenameFileNames = null
            },
            onDismiss = { batchRenameFileNames = null }
        )
    }

    compressFile?.let { file ->
        ArchiveOptionsDialog(
            title = stringResource(Res.string.archive_compress),
            defaultName = "${file.name}.zip",
            onConfirm = { options ->
                dispatcher.onCompressFile(file.path, options)
                compressFile = null
            },
            onDismiss = { compressFile = null }
        )
    }

    if (compressSelection) {
        ArchiveOptionsDialog(
            title = stringResource(Res.string.archive_compress),
            defaultName = "archive.zip",
            onConfirm = { options ->
                dispatcher.onCompressSelection(options)
                compressSelection = false
            },
            onDismiss = { compressSelection = false }
        )
    }

    extractFile?.let { file ->
        ArchivePasswordDialog(
            title = stringResource(Res.string.archive_extract),
            onConfirm = { password ->
                dispatcher.onExtractArchive(file.path, password)
                extractFile = null
            },
            onDismiss = { extractFile = null }
        )
    }

    if (extractSelection) {
        ArchivePasswordDialog(
            title = stringResource(Res.string.archive_extract),
            onConfirm = { password ->
                dispatcher.onExtractSelectedArchive(password)
                extractSelection = false
            },
            onDismiss = { extractSelection = false }
        )
    }
}