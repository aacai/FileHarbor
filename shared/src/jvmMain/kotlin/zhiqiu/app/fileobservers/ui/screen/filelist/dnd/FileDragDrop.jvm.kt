package zhiqiu.app.fileobservers.ui.screen.filelist.dnd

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

    val files = remember(dragPaths) {
        dragPaths.mapNotNull { path -> File(path).takeIf { it.exists() } }
    }
    if (files.isEmpty()) return this

    return dragAndDropSource { offset ->
        FileDragSession.start(sourcePanelIndex, dragPaths)
        DragAndDropTransferData(
            transferable = DragAndDropTransferable(FileListTransferable(files)),
            supportedActions = listOf(
                DragAndDropTransferAction.Copy,
                DragAndDropTransferAction.Move,
            ),
            dragDecorationOffset = offset,
            onTransferCompleted = { action ->
                if (action == DragAndDropTransferAction.Move) {
                    onExternalMoveCompleted(dragPaths)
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
    onDrop: (paths: List<String>, isCopy: Boolean, sourcePanelIndex: Int?) -> Unit,
    onDragHighlightChange: (Boolean) -> Unit,
): Modifier {
    if (!enabled) return this
    return dndTargetImpl(
        allowCopy = false,
        markHandled = false,
        onDragHighlightChange = onDragHighlightChange,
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
    onDragHighlightChange: (Boolean) -> Unit,
): Modifier {
    if (!enabled) return this
    val hl: (Boolean) -> Unit = remember(onDragHighlightChange) {
        { highlighted ->
            if (highlighted) {
                FileDragSession.setHoveredArchive(archivePath)
            } else if (FileDragSession.hoveredArchivePath == archivePath) {
                FileDragSession.setHoveredArchive(null)
            }
            onDragHighlightChange(highlighted)
        }
    }
    return dndTargetImpl(
        allowCopy = true,
        markHandled = true,
        onDragHighlightChange = hl,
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
    onDragHighlightChange: (Boolean) -> Unit,
): Modifier {
    if (!enabled) return this
    val isInvalid = remember(directoryPath) {
        { paths: List<String> ->
            val dp = directoryPath.trimEnd('/')
            paths.any { dragged ->
                val dd = dragged.trimEnd('/')
                dd == dp || dp.startsWith("$dd/")
            }
        }
    }
    val hl: (Boolean) -> Unit = remember(onDragHighlightChange) {
        { highlighted ->
            if (highlighted) {
                if (!isInvalid(FileDragSession.paths)) {
                    FileDragSession.setHovered(directoryPath)
                    onDragHighlightChange(true)
                }
            } else {
                if (FileDragSession.hoveredDropPath == directoryPath) {
                    FileDragSession.setHovered(null)
                }
                onDragHighlightChange(false)
            }
        }
    }
    return dndTargetImpl(
        allowCopy = false,
        markHandled = true,
        onDragHighlightChange = hl,
    ) { paths, isCopy, src ->
        if (!isInvalid(paths)) onDrop(paths, isCopy, src)
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun Modifier.dndTargetImpl(
    allowCopy: Boolean,
    markHandled: Boolean,
    onDragHighlightChange: (Boolean) -> Unit,
    onDrop: (List<String>, Boolean, Int?) -> Unit,
): Modifier {
    val target = remember(allowCopy, markHandled, onDragHighlightChange, onDrop) {
        object : DragAndDropTarget {
            override fun onStarted(event: DragAndDropEvent) {
                onDragHighlightChange(true)
            }

            override fun onEnded(event: DragAndDropEvent) {
                onDragHighlightChange(false)
                if (!FileDragSession.dropHandled) FileDragSession.clear()
            }

            override fun onExited(event: DragAndDropEvent) {
                onDragHighlightChange(false)
            }

            override fun onEntered(event: DragAndDropEvent) {
                onDragHighlightChange(true)
            }

            override fun onDrop(event: DragAndDropEvent): Boolean {
                onDragHighlightChange(false)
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
