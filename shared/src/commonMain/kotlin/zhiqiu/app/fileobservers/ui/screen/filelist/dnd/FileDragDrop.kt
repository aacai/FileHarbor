package zhiqiu.app.fileobservers.ui.screen.filelist.dnd

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * 为文件列表项添加拖拽源（Desktop：鼠标拖动；Android：长按拖动）。
 */
@Composable
expect fun Modifier.fileItemDragSource(
    enabled: Boolean,
    dragPaths: List<String>,
    sourcePanelIndex: Int,
    onExternalMoveCompleted: (List<String>) -> Unit,
): Modifier

/**
 * 为文件面板添加放置目标（应用内跨面板 + Desktop 外部文件管理器拖入）。
 */
@Composable
expect fun Modifier.filePanelDropTarget(
    enabled: Boolean,
    panelIndex: Int,
    onDrop: (paths: List<String>, isCopy: Boolean, sourcePanelIndex: Int?) -> Unit,
    onDragHighlightChange: (Boolean) -> Unit,
): Modifier

/**
 * 为压缩包文件项添加放置目标：将拖入内容 copy 写入压缩包，不移动源文件。
 */
@Composable
expect fun Modifier.fileArchiveDropTarget(
    enabled: Boolean,
    archivePath: String,
    panelIndex: Int,
    onDrop: (paths: List<String>, sourcePanelIndex: Int?) -> Unit,
    onDragHighlightChange: (Boolean) -> Unit = {},
): Modifier

/**
 * 为目录文件项添加放置目标：将拖入内容移入（或复制进）该目录。
 */
@Composable
expect fun Modifier.fileFolderDropTarget(
    enabled: Boolean,
    directoryPath: String,
    onDrop: (paths: List<String>, isCopy: Boolean, sourcePanelIndex: Int?) -> Unit,
    onDragHighlightChange: (Boolean) -> Unit = {},
): Modifier
