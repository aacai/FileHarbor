package zhiqiu.app.fileobservers.ui.screen.filelist.dnd

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * Android 端关闭文件拖拽。
 *
 * 原因：Compose `dragAndDropSource` 在部分机型（HWUI RenderThread）会触发
 * prepareTree 无限递归 → 栈溢出闪退（tombstone: stack overflow / SIGSEGV）。
 * 触摸端用底部操作栏做复制/移动即可。
 */
@Composable
actual fun Modifier.fileItemDragSource(
    enabled: Boolean,
    dragPaths: List<String>,
    sourcePanelIndex: Int,
    onExternalMoveCompleted: (List<String>) -> Unit,
): Modifier = this

@Composable
actual fun Modifier.filePanelDropTarget(
    enabled: Boolean,
    panelIndex: Int,
    dropKey: String,
    onDrop: (paths: List<String>, isCopy: Boolean, sourcePanelIndex: Int?) -> Unit,
): Modifier = this

@Composable
actual fun Modifier.fileArchiveDropTarget(
    enabled: Boolean,
    archivePath: String,
    panelIndex: Int,
    onDrop: (paths: List<String>, sourcePanelIndex: Int?) -> Unit,
): Modifier = this

@Composable
actual fun Modifier.fileFolderDropTarget(
    enabled: Boolean,
    directoryPath: String,
    onDrop: (paths: List<String>, isCopy: Boolean, sourcePanelIndex: Int?) -> Unit,
): Modifier = this
