package zhiqiu.app.fileobservers.ui.screen.finder.components

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.unit.dp
import zhiqiu.app.fileobservers.domain.model.FileInfo
import zhiqiu.app.fileobservers.ui.screen.filelist.dnd.FileDragSession
import androidx.compose.material3.MaterialTheme

/**
 * 访达两种视图（分栏 / 列表）文件行共用的交互与高亮逻辑：
 * 拖拽落点派生的高亮、选中着色、以及拖拽 + 点击组合手势。
 * 各视图仅传入不同的圆角与内边距以适配自身排版，行为保持一致。
 *
 * @return 行 [Modifier] 与选中态文字颜色 [contentColor]，供行内文本/图标着色。
 */
@Composable
internal fun fileRowVisual(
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
    onLongClick: () -> Unit,
    shape: Shape = RoundedCornerShape(0.dp),
    padding: PaddingValues = PaddingValues(0.dp),
): FileRowVisual {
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

    val modifier = Modifier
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
        .background(backgroundColor, shape)
        .pointerHoverIcon(PointerIcon.Hand)
        .combinedClickable(
            onClick = onClick,
            onDoubleClick = onDoubleClick,
            onLongClick = onLongClick
        )
        .padding(padding)

    return FileRowVisual(modifier, contentColor)
}

internal data class FileRowVisual(
    val modifier: Modifier,
    val contentColor: Color,
)
