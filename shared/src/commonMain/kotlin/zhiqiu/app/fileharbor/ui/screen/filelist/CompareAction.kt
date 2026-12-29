package zhiqiu.app.fileharbor.ui.screen.filelist

import zhiqiu.app.fileharbor.core.saf.isSafPath
import zhiqiu.app.fileharbor.core.util.FtpPathUtils
import zhiqiu.app.fileharbor.core.util.isEditableTextFile
import zhiqiu.app.fileharbor.domain.model.FileInfo
import zhiqiu.app.fileharbor.domain.model.FileListState

/** 文本对比页直接打开本地文件，远程和归档条目需要先由宿主解析到本地。 */
internal fun decideTextCompareAction(
    file: FileInfo,
    panel: PanelState,
    otherPanel: PanelState?,
    fromRightPanel: Boolean,
): CompareAction? {
    if (panel.archivePreview != null || !file.isLocalTextFile()) return null
    val otherSelected = otherPanel?.selectedFiles.orEmpty()
    val action = decideCompareAction(file.path, panel.selectedFiles, otherSelected, fromRightPanel)
        ?: return null
    val sourcePanel = if (otherSelected.isEmpty()) panel else otherPanel ?: return null
    if (sourcePanel.archivePreview != null) return null
    val counterpartPath = if (action.left == file.path) action.right else action.left
    val counterpart = (sourcePanel.fileListState as? FileListState.Success)
        ?.files?.firstOrNull { it.path == counterpartPath }
    return action.takeIf { counterpart?.isLocalTextFile() == true }
}

private fun FileInfo.isLocalTextFile(): Boolean =
    !isDirectory && !FtpPathUtils.isFtpPath(path) && !isSafPath(path) &&
        (mimeType.startsWith("text/", ignoreCase = true) || isEditableTextFile(mimeType, name))
