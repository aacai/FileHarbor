package zhiqiu.app.fileobservers.ui.screen.finder.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ArrowUpward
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
import zhiqiu.app.fileobservers.ui.screen.filelist.dnd.FileDragSession
import zhiqiu.app.fileobservers.ui.screen.filelist.dnd.filePanelDropTarget
import zhiqiu.app.fileobservers.ui.component.FileListStatePlaceholder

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

        FileListStatePlaceholder(
            state = state,
            modifier = Modifier.fillMaxSize(),
            loadingText = "加载中…",
            errorText = { "错误：$it" },
            emptyText = "文件夹为空",
        ) { files ->
            val sortedFiles = remember(files, sortColumn, sortDirection) {
                sortFiles(files, sortColumn, sortDirection)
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
    val visual = fileRowVisual(
        file = file,
        selected = selected,
        dragDropEnabled = dragDropEnabled,
        panelIndex = panelIndex,
        dragPaths = dragPaths,
        onDropFilesToPath = onDropFilesToPath,
        onDropFilesOntoArchive = onDropFilesOntoArchive,
        onExternalMoveCompleted = onExternalMoveCompleted,
        onClick = onClick,
        onDoubleClick = onDoubleClick,
        onLongClick = onLongClick,
        padding = PaddingValues(horizontal = 12.dp, vertical = 5.dp),
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = visual.modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = fileKindIcon(file),
                contentDescription = null,
                tint = if (selected) visual.contentColor else fileKindTint(file),
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = file.name,
                style = MaterialTheme.typography.bodyMedium,
                color = visual.contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 6.dp)
            )
        }
        Text(
            text = file.lastModified.formatDateTime(),
            style = MaterialTheme.typography.bodySmall,
            color = visual.contentColor.copy(alpha = 0.8f),
            modifier = Modifier.weight(0.7f)
        )
        Text(
            text = if (file.isDirectory) "--" else file.size.formatFileSize(),
            style = MaterialTheme.typography.bodySmall,
            color = visual.contentColor.copy(alpha = 0.8f),
            modifier = Modifier.weight(0.4f)
        )
        Text(
            text = fileKindLabel(file),
            style = MaterialTheme.typography.bodySmall,
            color = visual.contentColor.copy(alpha = 0.8f),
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
