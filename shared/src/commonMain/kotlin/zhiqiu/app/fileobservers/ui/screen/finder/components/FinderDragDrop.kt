package zhiqiu.app.fileobservers.ui.screen.finder.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import zhiqiu.app.fileobservers.core.archive.ArchiveManager
import zhiqiu.app.fileobservers.domain.model.FileInfo
import zhiqiu.app.fileobservers.ui.screen.filelist.dnd.fileArchiveDropTarget
import zhiqiu.app.fileobservers.ui.screen.filelist.dnd.fileFolderDropTarget
import zhiqiu.app.fileobservers.ui.screen.filelist.dnd.fileItemDragSource
import java.io.File

/**
 * 访达文件行拖拽：拖出源 + 文件夹/压缩包放置目标。
 * 悬停高亮由 FileDragSession 统一派生（目录行/压缩包行），
 * 不再经回调下发，避免与面板级高亮互相打架。
 */
@Composable
internal fun Modifier.finderFileDragDrop(
    file: FileInfo,
    dragDropEnabled: Boolean,
    panelIndex: Int,
    dragPaths: List<String>,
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
            )
        )
    }

    if (isFolderTarget) {
        modifier = modifier.then(
            Modifier.fileFolderDropTarget(
                enabled = true,
                directoryPath = file.path,
                onDrop = { paths, isCopy, sourcePanel ->
                    onDropFilesToPath(file.path, paths, isCopy, sourcePanel)
                },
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
