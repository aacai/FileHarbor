package zhiqiu.app.fileobservers.ui.screen.finder.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import zhiqiu.app.fileobservers.core.archive.ArchiveManager
import zhiqiu.app.fileobservers.domain.model.FileInfo
import zhiqiu.app.fileobservers.ui.screen.filelist.dnd.fileArchiveDropTarget
import zhiqiu.app.fileobservers.ui.screen.filelist.dnd.fileItemDragSource
import zhiqiu.app.fileobservers.ui.screen.filelist.dnd.filePanelDropTarget
import java.io.File

/**
 * 访达文件行拖拽：拖出源 + 文件夹/压缩包放置目标。
 */
@Composable
internal fun Modifier.finderFileDragDrop(
    file: FileInfo,
    dragDropEnabled: Boolean,
    panelIndex: Int,
    dragPaths: List<String>,
    isArchiveDragOver: (Boolean) -> Unit,
    isFolderDragOver: (Boolean) -> Unit,
    onDropFilesToPath: (directoryPath: String, paths: List<String>, isCopy: Boolean, sourcePanelIndex: Int?) -> Unit,
    onDropFilesOntoArchive: (archivePath: String, paths: List<String>, sourcePanelIndex: Int?) -> Unit,
    onExternalMoveCompleted: (List<String>) -> Unit,
): Modifier {
    if (!dragDropEnabled) return this

    val isArchiveTarget = !file.isDirectory && ArchiveManager.isZipWritableArchive(File(file.path))
    val isFolderTarget = file.isDirectory

    var modifier = this

    if (isArchiveTarget) {
        modifier = modifier.then(
            Modifier.fileArchiveDropTarget(
                enabled = true,
                archivePath = file.path,
                panelIndex = panelIndex,
                onDrop = { paths, sourcePanel ->
                    onDropFilesOntoArchive(file.path, paths, sourcePanel)
                },
                onDragHighlightChange = isArchiveDragOver,
            )
        )
    }

    if (isFolderTarget) {
        modifier = modifier.then(
            Modifier.filePanelDropTarget(
                enabled = true,
                panelIndex = panelIndex,
                onDrop = { paths, isCopy, sourcePanel ->
                    onDropFilesToPath(file.path, paths, isCopy, sourcePanel)
                },
                onDragHighlightChange = isFolderDragOver,
            )
        )
    }

    return modifier.then(
        Modifier.fileItemDragSource(
            enabled = true,
            dragPaths = dragPaths,
            sourcePanelIndex = panelIndex,
            onExternalMoveCompleted = onExternalMoveCompleted,
        )
    )
}
