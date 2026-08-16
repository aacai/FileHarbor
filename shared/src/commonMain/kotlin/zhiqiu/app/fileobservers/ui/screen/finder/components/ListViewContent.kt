package zhiqiu.app.fileobservers.ui.screen.finder.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.RowScope
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import zhiqiu.app.fileobservers.core.util.formatDateTime
import zhiqiu.app.fileobservers.core.util.formatFileSize
import zhiqiu.app.fileobservers.domain.model.FileInfo
import zhiqiu.app.fileobservers.domain.model.FileListState
import zhiqiu.app.fileobservers.core.util.FileTypeUtils.isArchiveFile
import zhiqiu.app.fileobservers.ui.screen.filelist.dnd.FileDragSession
import zhiqiu.app.fileobservers.ui.screen.filelist.dnd.filePanelDropTarget

private enum class SortColumn { NAME, MODIFIED, SIZE, KIND }
private enum class SortDirection { ASC, DESC }

/**
 * 访达列表视图：可排序表格
 * @param onFileLongClick 长按文件，用于显示操作菜单
 * @param onFileSwipeSelect 滑动选择文件（多选模式）
 */
@Composable
internal fun ListViewContent(
    state: FileListState,
    onFileClick: (FileInfo) -> Unit,
    onFileDoubleClick: (FileInfo) -> Unit,
    onFileLongClick: (FileInfo) -> Unit,
    selectedPath: String?,
    selectedFiles: Set<String>,
    isMultiSelectMode: Boolean,
    onSelectionChange: (String?) -> Unit,
    onFileSwipeSelect: (String) -> Unit,
    dragDropEnabled: Boolean = false,
    panelIndex: Int = 0,
    selectedFilesForDrag: Set<String> = emptySet(),
    onDropFiles: (List<String>, Boolean, Int?) -> Unit = { _, _, _ -> },
    onDropFilesToPath: (String, List<String>, Boolean, Int?) -> Unit = { _, _, _, _ -> },
    onDropFilesOntoArchive: (String, List<String>, Int?) -> Unit = { _, _, _ -> },
    onExternalMoveCompleted: (List<String>) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var sortColumn by remember { mutableStateOf(SortColumn.NAME) }
    var sortDirection by remember { mutableStateOf(SortDirection.ASC) }
    // 面板高亮从拖拽会话派生：本面板被悬停且没有更具体的行级落点时才点亮
    val isPanelDragOver = dragDropEnabled &&
        FileDragSession.isPanelDropHighlighted("finderList:$panelIndex")

    Surface(
        modifier = modifier
            .fillMaxSize()
            .then(
                if (dragDropEnabled) {
                    Modifier.filePanelDropTarget(
                        enabled = true,
                        panelIndex = panelIndex,
                        dropKey = "finderList:$panelIndex",
                        onDrop = onDropFiles,
                    )
                } else {
                    Modifier
                }
            ),
        color = MaterialTheme.colorScheme.surface,
        border = if (isPanelDragOver) {
            BorderStroke(2.dp, MaterialTheme.colorScheme.tertiary)
        } else {
            BorderStroke(0.dp, Color.Transparent)
        },
    ) {
    Column(modifier = Modifier.fillMaxSize()) {
        // 表头
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            HeaderCell("名称", SortColumn.NAME, sortColumn, sortDirection, weight = 1f) {
                if (sortColumn == SortColumn.NAME) {
                    sortDirection = if (sortDirection == SortDirection.ASC) SortDirection.DESC else SortDirection.ASC
                } else {
                    sortColumn = SortColumn.NAME
                    sortDirection = SortDirection.ASC
                }
            }
            HeaderCell("修改日期", SortColumn.MODIFIED, sortColumn, sortDirection, weight = 0.7f) {
                if (sortColumn == SortColumn.MODIFIED) {
                    sortDirection = if (sortDirection == SortDirection.ASC) SortDirection.DESC else SortDirection.ASC
                } else {
                    sortColumn = SortColumn.MODIFIED
                    sortDirection = SortDirection.DESC
                }
            }
            HeaderCell("大小", SortColumn.SIZE, sortColumn, sortDirection, weight = 0.4f) {
                if (sortColumn == SortColumn.SIZE) {
                    sortDirection = if (sortDirection == SortDirection.ASC) SortDirection.DESC else SortDirection.ASC
                } else {
                    sortColumn = SortColumn.SIZE
                    sortDirection = SortDirection.DESC
                }
            }
            HeaderCell("种类", SortColumn.KIND, sortColumn, sortDirection, weight = 0.4f) {
                if (sortColumn == SortColumn.KIND) {
                    sortDirection = if (sortDirection == SortDirection.ASC) SortDirection.DESC else SortDirection.ASC
                } else {
                    sortColumn = SortColumn.KIND
                    sortDirection = SortDirection.ASC
                }
            }
        }

        when (state) {
            is FileListState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("加载中…", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            is FileListState.Error -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("错误：${state.message}", color = MaterialTheme.colorScheme.error)
            }
            is FileListState.Empty -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("文件夹为空", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            is FileListState.Success -> {
                val sortedFiles = remember(state.files, sortColumn, sortDirection) {
                    sortFiles(state.files, sortColumn, sortDirection)
                }
                val listState = rememberLazyListState()
                LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
                    items(sortedFiles, key = { it.path }) { file ->
                        val isSelected = if (isMultiSelectMode) file.path in selectedFiles else selectedPath == file.path
                        ListRow(
                            file = file,
                            selected = isSelected,
                            dragDropEnabled = dragDropEnabled,
                            panelIndex = panelIndex,
                            dragPaths = when {
                                file.path in selectedFilesForDrag -> selectedFilesForDrag.toList()
                                else -> listOf(file.path)
                            },
                            onDropFilesToPath = onDropFilesToPath,
                            onDropFilesOntoArchive = onDropFilesOntoArchive,
                            onExternalMoveCompleted = onExternalMoveCompleted,
                            onClick = {
                                if (isMultiSelectMode) {
                                    onFileSwipeSelect(file.path)
                                } else {
                                    onSelectionChange(file.path)
                                    onFileClick(file)
                                }
                            },
                            onDoubleClick = { onFileDoubleClick(file) },
                            onLongClick = { onFileLongClick(file) }
                        )
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun RowScope.HeaderCell(
    label: String,
    column: SortColumn,
    currentColumn: SortColumn,
    currentDirection: SortDirection,
    weight: Float,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .weight(weight)
            .pointerHoverIcon(PointerIcon.Hand)
            .clickable(onClick = onClick)
            .padding(end = 8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (column == currentColumn) {
            Icon(
                imageVector = if (currentDirection == SortDirection.ASC) Icons.Default.ArrowUpward else Icons.Default.ArrowDropDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@Composable
private fun ListRow(
    file: FileInfo,
    selected: Boolean,
    dragDropEnabled: Boolean,
    panelIndex: Int,
    dragPaths: List<String>,
    onDropFilesToPath: (String, List<String>, Boolean, Int?) -> Unit,
    onDropFilesOntoArchive: (String, List<String>, Int?) -> Unit,
    onExternalMoveCompleted: (List<String>) -> Unit,
    onClick: () -> Unit,
    onDoubleClick: () -> Unit,
    onLongClick: () -> Unit
) {
    // 行高亮从拖拽会话派生；无效落点（拖目录自身/其子孙）不高亮
    val isArchiveDragOver = dragDropEnabled && FileDragSession.hoveredArchivePath == file.path
    val isFolderDragOver = dragDropEnabled && file.isDirectory &&
        FileDragSession.hoveredFolderPath == file.path && FileDragSession.hoveredFolderValid
    val backgroundColor = when {
        isArchiveDragOver -> MaterialTheme.colorScheme.tertiaryContainer
        isFolderDragOver -> MaterialTheme.colorScheme.secondaryContainer
        selected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
        else -> Color.Transparent
    }
    val contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .finderFileDragDrop(
                file = file,
                dragDropEnabled = dragDropEnabled,
                panelIndex = panelIndex,
                dragPaths = dragPaths,
                onDropFilesToPath = onDropFilesToPath,
                onDropFilesOntoArchive = onDropFilesOntoArchive,
                onExternalMoveCompleted = onExternalMoveCompleted,
            )
            .background(backgroundColor)
            .pointerHoverIcon(PointerIcon.Hand)
            .combinedClickable(
                onClick = onClick,
                onDoubleClick = onDoubleClick,
                onLongClick = onLongClick
            )
            .padding(horizontal = 12.dp, vertical = 5.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = fileKindIcon(file),
                contentDescription = null,
                tint = if (selected) contentColor else fileKindTint(file),
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = file.name,
                style = MaterialTheme.typography.bodyMedium,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 6.dp)
            )
        }
        Text(
            text = file.lastModified.formatDateTime(),
            style = MaterialTheme.typography.bodySmall,
            color = contentColor.copy(alpha = 0.8f),
            modifier = Modifier.weight(0.7f)
        )
        Text(
            text = if (file.isDirectory) "--" else file.size.formatFileSize(),
            style = MaterialTheme.typography.bodySmall,
            color = contentColor.copy(alpha = 0.8f),
            modifier = Modifier.weight(0.4f)
        )
        Text(
            text = fileKindLabel(file),
            style = MaterialTheme.typography.bodySmall,
            color = contentColor.copy(alpha = 0.8f),
            modifier = Modifier.weight(0.4f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun sortFiles(files: List<FileInfo>, column: SortColumn, direction: SortDirection): List<FileInfo> {
    val comparator = when (column) {
        SortColumn.NAME -> compareBy<FileInfo> { it.name.lowercase() }
        SortColumn.MODIFIED -> compareBy<FileInfo> { it.lastModified }
        SortColumn.SIZE -> compareBy<FileInfo> { it.size }
        SortColumn.KIND -> compareBy<FileInfo> { fileKindLabel(it) }
    }
    // 文件夹永远在前：分组排序，各组内部按方向升降序
    val ordered = if (direction == SortDirection.ASC) comparator else comparator.reversed()
    val dirs = files.filter { it.isDirectory }.sortedWith(ordered)
    val others = files.filterNot { it.isDirectory }.sortedWith(ordered)
    return dirs + others
}

internal fun fileKindIcon(file: FileInfo): androidx.compose.ui.graphics.vector.ImageVector {
    val name = file.name.lowercase()
    return when {
        file.isDirectory -> Icons.Default.Folder
        isArchiveFile(name) -> Icons.Default.FolderZip
        name.endsWith(".png") || name.endsWith(".jpg") || name.endsWith(".jpeg") ||
            name.endsWith(".gif") || name.endsWith(".webp") || name.endsWith(".bmp") -> Icons.Default.Image
        name.endsWith(".mp4") || name.endsWith(".mkv") || name.endsWith(".avi") ||
            name.endsWith(".mov") || name.endsWith(".3gp") -> Icons.Default.Movie
        name.endsWith(".mp3") || name.endsWith(".wav") || name.endsWith(".flac") ||
            name.endsWith(".ogg") || name.endsWith(".m4a") -> Icons.Default.MusicNote
        else -> Icons.Default.Description
    }
}

@Composable
internal fun fileKindTint(file: FileInfo): Color {
    return if (file.isDirectory) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
}

internal fun fileKindLabel(file: FileInfo): String {
    if (file.isDirectory) return "文件夹"
    val name = file.name.lowercase()
    val ext = name.substringAfterLast('.', "")
    return when {
        isArchiveFile(name) -> "压缩包"
        ext.isEmpty() -> "文件"
        ext == "apk" -> "APK 安装包"
        ext == "dex" -> "DEX 文件"
        ext == "so" -> "共享库"
        ext == "xml" -> "XML 文档"
        ext == "json" -> "JSON 文档"
        ext == "md" -> "Markdown"
        ext == "txt" -> "纯文本"
        ext in setOf("png", "jpg", "jpeg", "gif", "webp", "bmp") -> "图像"
        ext in setOf("mp4", "mkv", "avi", "mov", "3gp") -> "视频"
        ext in setOf("mp3", "wav", "flac", "ogg", "m4a") -> "音频"
        ext == "arsc" -> "资源表"
        ext == "jks" || ext == "keystore" || ext == "bks" -> "密钥库"
        ext == "pk8" -> "私钥"
        else -> "${ext.uppercase()} 文件"
    }
}
