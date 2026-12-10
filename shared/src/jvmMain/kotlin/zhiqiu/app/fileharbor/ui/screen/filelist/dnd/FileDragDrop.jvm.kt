package zhiqiu.app.fileharbor.ui.screen.filelist.dnd

import androidx.compose.foundation.draganddrop.dragAndDropSource
import androidx.compose.foundation.draganddrop.dragAndDropTarget
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draganddrop.DragAndDropEvent
import androidx.compose.ui.draganddrop.DragAndDropTarget
import androidx.compose.ui.draganddrop.DragAndDropTransferAction
import androidx.compose.ui.draganddrop.DragAndDropTransferData
import androidx.compose.ui.draganddrop.DragAndDropTransferable
import androidx.compose.ui.draganddrop.awtTransferable
import androidx.compose.ui.draganddrop.dragData
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.Transferable
import java.awt.datatransfer.UnsupportedFlavorException
import java.io.File
import java.net.URI

@OptIn(ExperimentalComposeUiApi::class)
@Composable
actual fun Modifier.fileItemDragSource(
    enabled: Boolean,
    dragPaths: List<String>,
    sourcePanelIndex: Int,
    onExternalMoveCompleted: (List<String>) -> Unit,
): Modifier {
    if (!enabled || dragPaths.isEmpty()) return this

    return dragAndDropSource { offset ->
        // 同组选区可以由多行发起，文件检查集中到真正开始拖放时。
        val files = dragPaths.mapNotNull { path -> File(path).takeIf { it.exists() } }
        if (files.isEmpty()) return@dragAndDropSource null

        val paths = files.map { it.path }
        FileDragSession.start(sourcePanelIndex, paths)
        DragAndDropTransferData(
            transferable = DragAndDropTransferable(FileListTransferable(files)),
            supportedActions = listOf(
                DragAndDropTransferAction.Copy,
                DragAndDropTransferAction.Move,
            ),
            dragDecorationOffset = offset,
            onTransferCompleted = { action ->
                if (action == DragAndDropTransferAction.Move) {
                    onExternalMoveCompleted(paths)
                }
                FileDragSession.clear()
            },
        )
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
actual fun Modifier.filePanelDropTarget(
    enabled: Boolean,
    panelIndex: Int,
    dropKey: String,
    onDrop: (paths: List<String>, isCopy: Boolean, sourcePanelIndex: Int?) -> Unit,
): Modifier {
    if (!enabled) return this
    val onHover = remember(dropKey) {
        { hovered: Boolean ->
            if (hovered) {
                FileDragSession.setHoveredPanel(dropKey)
            } else if (FileDragSession.hoveredPanelKey == dropKey) {
                FileDragSession.setHoveredPanel(null)
            }
        }
    }
    return dndTargetImpl(
        allowCopy = false,
        markHandled = false,
        onHover = onHover,
    ) { paths, isCopy, src ->
        onDrop(paths, isCopy, src?.takeIf { it != panelIndex })
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
actual fun Modifier.fileArchiveDropTarget(
    enabled: Boolean,
    archivePath: String,
    panelIndex: Int,
    onDrop: (paths: List<String>, sourcePanelIndex: Int?) -> Unit,
): Modifier {
    if (!enabled) return this
    val onHover = remember(archivePath) {
        { hovered: Boolean ->
            if (hovered) {
                FileDragSession.setHoveredArchive(archivePath)
            } else if (FileDragSession.hoveredArchivePath == archivePath) {
                FileDragSession.setHoveredArchive(null)
            }
        }
    }
    return dndTargetImpl(
        allowCopy = true,
        markHandled = true,
        onHover = onHover,
    ) { paths, _, src ->
        onDrop(paths, src?.takeIf { it != panelIndex })
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
actual fun Modifier.fileFolderDropTarget(
    enabled: Boolean,
    directoryPath: String,
    onDrop: (paths: List<String>, isCopy: Boolean, sourcePanelIndex: Int?) -> Unit,
): Modifier {
    if (!enabled) return this
    val (isInvalid, onHover) = remember(directoryPath) {
        val isInvalid: (List<String>) -> Boolean = { paths ->
            val dp = directoryPath.trimEnd('/')
            paths.any { dragged ->
                val dd = dragged.trimEnd('/')
                dd == dp || dp.startsWith("$dd/")
            }
        }
        val onHover: (Boolean) -> Unit = { hovered ->
            if (hovered) {
                // 无效落点也记录悬停（抑制面板高亮），只是行自身不高亮
                FileDragSession.setHoveredFolder(directoryPath, !isInvalid(FileDragSession.paths))
            } else if (FileDragSession.hoveredFolderPath == directoryPath) {
                FileDragSession.setHoveredFolder(null)
            }
        }
        isInvalid to onHover
    }
    return dndTargetImpl(
        allowCopy = false,
        markHandled = true,
        onHover = onHover,
    ) { paths, isCopy, src ->
        if (!isInvalid(paths)) onDrop(paths, isCopy, src)
    }
}

/**
 * 通用放置目标。高亮只在 onEntered/onExited 写入悬停状态；
 * onStarted 是拖拽开始的广播事件（Android 上会广播给所有 target），
 * 绝不能据此高亮，否则会出现指针不在场却高亮的“幽灵目录”。
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun Modifier.dndTargetImpl(
    allowCopy: Boolean,
    markHandled: Boolean,
    onHover: (Boolean) -> Unit,
    onDrop: (List<String>, Boolean, Int?) -> Unit,
): Modifier {
    val target = remember(allowCopy, markHandled, onHover, onDrop) {
        object : DragAndDropTarget {
            override fun onEnded(event: DragAndDropEvent) {
                onHover(false)
                if (!FileDragSession.dropHandled) FileDragSession.clear()
            }

            override fun onExited(event: DragAndDropEvent) {
                onHover(false)
            }

            override fun onEntered(event: DragAndDropEvent) {
                onHover(true)
            }

            override fun onDrop(event: DragAndDropEvent): Boolean {
                onHover(false)
                if (FileDragSession.dropHandled) return false
                val paths = FileDragSession.paths.takeIf { it.isNotEmpty() }
                    ?: event.readDroppedFilePaths()
                if (paths.isEmpty()) return false
                val isCopy = if (allowCopy) true else event.action != DragAndDropTransferAction.Move
                val sourcePanel = FileDragSession.sourcePanelIndex
                onDrop(paths, isCopy, sourcePanel)
                if (markHandled) FileDragSession.markDropHandled()
                FileDragSession.clear()
                return true
            }
        }
    }
    return dragAndDropTarget(
        shouldStartDragAndDrop = { event -> event.readDroppedFilePaths().isNotEmpty() },
        target = target,
    )
}

@OptIn(ExperimentalComposeUiApi::class)
private fun DragAndDropEvent.readDroppedFilePaths(): List<String> {
    val fromDragData = (dragData() as? androidx.compose.ui.draganddrop.DragData.FilesList)
        ?.readFiles()
        ?.mapNotNull(::uriStringToPath)
        .orEmpty()
    if (fromDragData.isNotEmpty()) return fromDragData

    return runCatching {
        val transferable = awtTransferable
        if (!transferable.isDataFlavorSupported(DataFlavor.javaFileListFlavor)) {
            return emptyList()
        }
        @Suppress("UNCHECKED_CAST")
        val files = transferable.getTransferData(DataFlavor.javaFileListFlavor) as List<File>
        files.map { it.absolutePath }
    }.getOrDefault(emptyList())
}

private fun uriStringToPath(uriString: String): String? {
    return runCatching {
        when {
            uriString.startsWith("file:") -> File(URI(uriString)).absolutePath
            else -> File(uriString).takeIf { it.exists() }?.absolutePath ?: uriString
        }
    }.getOrNull()
}

private class FileListTransferable(
    private val files: List<File>,
) : Transferable {
    override fun getTransferDataFlavors(): Array<DataFlavor> =
        arrayOf(DataFlavor.javaFileListFlavor)

    override fun isDataFlavorSupported(flavor: DataFlavor): Boolean =
        flavor == DataFlavor.javaFileListFlavor

    override fun getTransferData(flavor: DataFlavor): Any {
        if (!isDataFlavorSupported(flavor)) {
            throw UnsupportedFlavorException(flavor)
        }
        return files
    }
}
