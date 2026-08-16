package zhiqiu.app.fileobservers.ui.screen.finder.components

import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import zhiqiu.app.fileobservers.ui.screen.filelist.dnd.FileDragSession
import zhiqiu.app.fileobservers.ui.screen.filelist.dnd.filePanelDropTarget
import zhiqiu.app.fileobservers.domain.model.FileInfo
import zhiqiu.app.fileobservers.domain.model.FileListState
import java.io.File

/**
 * 访达分栏视图：级联列，点击文件夹向右展开
 *
 * @param columns 每一列对应一个路径及其文件列表，从左到右排列
 * @param onColumnFolderClick 点击某列中的文件夹，传入列索引与文件夹路径
 * @param onFileOpen 双击/回车打开文件
 * @param onFileLongClick 长按文件，用于显示操作菜单
 * @param onFileSwipeSelect 滑动选择文件（多选模式）
 */
@Composable
internal fun ColumnViewContent(
    columns: List<ColumnData>,
    onColumnFolderClick: (columnIndex: Int, folderPath: String) -> Unit,
    onFileOpen: (FileInfo) -> Unit,
    onFileLongClick: (FileInfo) -> Unit,
    onSelectionChange: (String?) -> Unit,
    selectedPath: String?,
    selectedFiles: Set<String>,
    isMultiSelectMode: Boolean,
    onFileSwipeSelect: (String) -> Unit,
    dragDropEnabled: Boolean = false,
    panelIndex: Int = 0,
    selectedFilesForDrag: Set<String> = emptySet(),
    onDropFilesToPath: (String, List<String>, Boolean, Int?) -> Unit = { _, _, _, _ -> },
    onDropFilesOntoArchive: (String, List<String>, Int?) -> Unit = { _, _, _ -> },
    onExternalMoveCompleted: (List<String>) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val scrollState = rememberLazyListState()
    LazyRow(
        state = scrollState,
        modifier = modifier.fillMaxSize()
    ) {
        items(columns.size) { index ->
            val column = columns[index]
            ColumnPane(
                data = column,
                isLast = index == columns.lastIndex,
                selectedPath = selectedPath,
                selectedFiles = selectedFiles,
                isMultiSelectMode = isMultiSelectMode,
                dragDropEnabled = dragDropEnabled,
                panelIndex = panelIndex,
                selectedFilesForDrag = selectedFilesForDrag,
                onDropFilesToPath = onDropFilesToPath,
                onDropFilesOntoArchive = onDropFilesOntoArchive,
                onExternalMoveCompleted = onExternalMoveCompleted,
                onFolderClick = { folderPath -> onColumnFolderClick(index, folderPath) },
                onFileOpen = onFileOpen,
                onFileLongClick = onFileLongClick,
                onSelectionChange = onSelectionChange,
                onFileSwipeSelect = onFileSwipeSelect,
                modifier = Modifier.fillMaxHeight().width(240.dp)
            )
        }
    }
}

/** 一列数据：路径 + 文件列表状态 */
internal data class ColumnData(
    val path: String,
    val state: FileListState
)

@Composable
private fun ColumnPane(
    data: ColumnData,
    isLast: Boolean,
    selectedPath: String?,
    selectedFiles: Set<String>,
    isMultiSelectMode: Boolean,
    dragDropEnabled: Boolean,
    panelIndex: Int,
    selectedFilesForDrag: Set<String>,
    onDropFilesToPath: (String, List<String>, Boolean, Int?) -> Unit,
    onDropFilesOntoArchive: (String, List<String>, Int?) -> Unit,
    onExternalMoveCompleted: (List<String>) -> Unit,
    onFolderClick: (String) -> Unit,
    onFileOpen: (FileInfo) -> Unit,
    onFileLongClick: (FileInfo) -> Unit,
    onSelectionChange: (String?) -> Unit,
    onFileSwipeSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    // 列高亮从拖拽会话派生：本列被悬停且没有更具体的行级落点时才点亮
    val isColumnDragOver = dragDropEnabled &&
        FileDragSession.isPanelDropHighlighted("finderColumn:${data.path}")
    val dividerColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    Surface(
        modifier = modifier
            .then(
                if (dragDropEnabled) {
                    Modifier.filePanelDropTarget(
                        enabled = true,
                        panelIndex = panelIndex,
                        dropKey = "finderColumn:${data.path}",
                        onDrop = { paths, isCopy, sourcePanel ->
                            onDropFilesToPath(data.path, paths, isCopy, sourcePanel)
                        },
                    )
                } else {
                    Modifier
                }
            )
            .drawBehind {
                if (!isLast) {
                    drawLine(
                        color = dividerColor,
                        start = Offset(size.width, 0f),
                        end = Offset(size.width, size.height),
                        strokeWidth = 1.dp.toPx()
                    )
                }
            },
        color = if (isColumnDragOver) {
            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.35f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = if (isColumnDragOver) {
            BorderStroke(2.dp, MaterialTheme.colorScheme.tertiary)
        } else {
            BorderStroke(0.dp, Color.Transparent)
        },
    ) {
    Box(modifier = Modifier.fillMaxSize()) {
        when (data.state) {
            is FileListState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("加载中…", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
            is FileListState.Error -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("错误", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            is FileListState.Empty -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("空", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
            is FileListState.Success -> {
                LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
                    items(data.state.files, key = { it.path }) { file ->
                        val isSelected = if (isMultiSelectMode) file.path in selectedFiles else selectedPath == file.path
                        ColumnRow(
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
                                    if (file.isDirectory) onFolderClick(file.path)
                                    else onFileOpen(file)
                                }
                            },
                            onDoubleClick = { onFileOpen(file) },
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
private fun ColumnRow(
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
            .background(backgroundColor, RoundedCornerShape(4.dp))
            .pointerHoverIcon(PointerIcon.Hand)
            .combinedClickable(
                onClick = onClick,
                onDoubleClick = onDoubleClick,
                onLongClick = onLongClick
            )
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Icon(
            imageVector = fileKindIcon(file),
            contentDescription = null,
            tint = if (selected) contentColor else fileKindTint(file),
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = file.name,
            style = MaterialTheme.typography.bodySmall,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(start = 6.dp)
        )
        if (file.isDirectory) {
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = contentColor.copy(alpha = 0.6f),
                modifier = Modifier.size(14.dp)
            )
        }
    }
}
