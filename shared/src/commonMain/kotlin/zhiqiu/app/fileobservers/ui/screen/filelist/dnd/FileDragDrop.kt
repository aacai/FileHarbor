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
 *
 * 悬停高亮统一由 [FileDragSession.isPanelDropHighlighted] 派生，不再经回调下发：
 * 只有指针真正悬停在本目标上（onEntered）才写悬停状态，拖拽开始/结束等
 * 广播事件不产生高亮；[dropKey] 用于区分多个面板级目标（双面板、访达列）。
 */
@Composable
expect fun Modifier.filePanelDropTarget(
    enabled: Boolean,
    panelIndex: Int,
    dropKey: String = "panel:$panelIndex",
    onDrop: (paths: List<String>, isCopy: Boolean, sourcePanelIndex: Int?) -> Unit,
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
): Modifier

/**
 * 为目录文件项添加放置目标：将拖入内容移入（或复制进）该目录。
 *
 * 悬停到无效落点（被拖目录自身或其子孙目录）时行不高亮，drop 被吞掉不误移动。
 */
@Composable
expect fun Modifier.fileFolderDropTarget(
    enabled: Boolean,
    directoryPath: String,
    onDrop: (paths: List<String>, isCopy: Boolean, sourcePanelIndex: Int?) -> Unit,
): Modifier
