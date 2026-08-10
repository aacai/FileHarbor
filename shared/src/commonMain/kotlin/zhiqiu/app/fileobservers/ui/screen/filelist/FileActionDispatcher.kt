package zhiqiu.app.fileobservers.ui.screen.filelist

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MergeType
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.TextSnippet
import androidx.compose.material.icons.filled.Transform
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import fileobserverskm.shared.generated.resources.Res
import org.jetbrains.compose.resources.getString
import fileobserverskm.shared.generated.resources.archive_compress
import fileobserverskm.shared.generated.resources.archive_extract
import fileobserverskm.shared.generated.resources.archive_preview
import fileobserverskm.shared.generated.resources.batch_rename
import fileobserverskm.shared.generated.resources.close
import fileobserverskm.shared.generated.resources.confirm
import fileobserverskm.shared.generated.resources.copy
import fileobserverskm.shared.generated.resources.delete
import fileobserverskm.shared.generated.resources.delete_confirm
import fileobserverskm.shared.generated.resources.delete_selected_confirm
import fileobserverskm.shared.generated.resources.diff_cancel_compare
import fileobserverskm.shared.generated.resources.diff_compare
import fileobserverskm.shared.generated.resources.diff_compare_with
import fileobserverskm.shared.generated.resources.diff_pick_compare
import fileobserverskm.shared.generated.resources.delete_selected_size
import fileobserverskm.shared.generated.resources.details
import fileobserverskm.shared.generated.resources.dex_action_convert_jar
import fileobserverskm.shared.generated.resources.dex_action_merge
import fileobserverskm.shared.generated.resources.dex_action_viewer
import fileobserverskm.shared.generated.resources.dex_convert_failed
import fileobserverskm.shared.generated.resources.dex_convert_success
import fileobserverskm.shared.generated.resources.dex_converting
import fileobserverskm.shared.generated.resources.dex_parsing
import fileobserverskm.shared.generated.resources.editor_back
import fileobserverskm.shared.generated.resources.ftp_download_failed
import fileobserverskm.shared.generated.resources.move
import fileobserverskm.shared.generated.resources.open_as_audio
import fileobserverskm.shared.generated.resources.open_as_hex
import fileobserverskm.shared.generated.resources.open_as_text
import fileobserverskm.shared.generated.resources.rename
import fileobserverskm.shared.generated.resources.rename_title
import fileobserverskm.shared.generated.resources.selected_count
import fileobserverskm.shared.generated.resources.input_name_invalid
import fileobserverskm.shared.generated.resources.speed_b
import fileobserverskm.shared.generated.resources.speed_kb
import fileobserverskm.shared.generated.resources.speed_mb
import fileobserverskm.shared.generated.resources.unsupported_preview_type
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
import zhiqiu.app.fileobservers.core.archive.ArchiveCreateOptions
import zhiqiu.app.fileobservers.core.ftp.FtpFileResolver
import zhiqiu.app.fileobservers.core.util.DexParser
import zhiqiu.app.fileobservers.core.util.FileTypeUtils
import zhiqiu.app.fileobservers.core.util.FileUtils
import zhiqiu.app.fileobservers.core.util.formatFileSize
import zhiqiu.app.fileobservers.core.util.FtpPathUtils
import zhiqiu.app.fileobservers.core.util.isAudioFile
import zhiqiu.app.fileobservers.core.util.isEditableTextFile
import zhiqiu.app.fileobservers.core.util.isImageFile
import zhiqiu.app.fileobservers.core.util.isSoFile
import zhiqiu.app.fileobservers.core.util.isVideoFile
import zhiqiu.app.fileobservers.domain.model.FileInfo
import zhiqiu.app.fileobservers.ui.component.ActionGridDialog
import zhiqiu.app.fileobservers.ui.component.ActionItem
import zhiqiu.app.fileobservers.ui.component.CustomToastState
import zhiqiu.app.fileobservers.ui.component.ArchiveOptionsDialog
import zhiqiu.app.fileobservers.ui.component.ArchivePasswordDialog
import zhiqiu.app.fileobservers.ui.component.ArchiveSaveConfirmDialog
import zhiqiu.app.fileobservers.ui.component.ArchiveTaskDialog
import zhiqiu.app.fileobservers.ui.component.BatchRenameDialog
import zhiqiu.app.fileobservers.ui.component.ConfirmDialog
import zhiqiu.app.fileobservers.ui.component.FileDetailDialog
import zhiqiu.app.fileobservers.ui.component.InputDialog
import zhiqiu.app.fileobservers.ui.component.filenameValidator
import zhiqiu.app.fileobservers.ui.component.JksImportDialog
import zhiqiu.app.fileobservers.ui.component.MessageDialog
import zhiqiu.app.fileobservers.ui.component.Pk8PemImportDialog
import zhiqiu.app.fileobservers.ui.component.ProgressLoadingDialog
import zhiqiu.app.fileobservers.ui.component.DirectoryPickerDialog
import zhiqiu.app.fileobservers.core.util.AndroidResourceDecoder
import zhiqiu.app.fileobservers.core.util.ResourceIdResolver
import zhiqiu.app.fileobservers.ui.screen.dexviewer.DexArchiveContext
import zhiqiu.app.fileobservers.ui.screen.dexviewer.DexFileSelectionDialog
import zhiqiu.app.fileobservers.data.SettingsRepository
import java.io.File

private fun File.totalSize(): Long =
    if (isFile) length() else walkTopDown().filter { it.isFile }.sumOf { it.length() }

class FileActionDispatcher(
    private val panelIndex: Int,
    private val viewModel: FileManagerViewModel,
    private val navigator: FileNavigator,
    private val settingsRepository: SettingsRepository,
    private val toastState: CustomToastState,
) {
    val isSplitZipSelection: Boolean
        get() = viewModel.isSplitZipSelection(panelIndex)

    fun isArchiveFile(path: String): Boolean {
        if (FtpPathUtils.isFtpPath(path)) {
            return FileTypeUtils.isArchiveFile(path.substringAfterLast('/'))
        }
        return FileTypeUtils.isArchiveFile(File(path))
    }

    fun isPreviewableArchive(path: String): Boolean {
        if (FtpPathUtils.isFtpPath(path)) {
            return FileTypeUtils.isPreviewableArchive(path.substringAfterLast('/'))
        }
        return viewModel.isPreviewableArchive(path)
    }

    // --- DEX file-level state ---
    var dexActionFile by mutableStateOf<File?>(null)
    var dexFromArchive by mutableStateOf(false)
    var dexDirectoryPath by mutableStateOf("")
    var dexFileSizeMap by mutableStateOf<Map<String, Long>>(emptyMap())
    var showDexSelectionDialog by mutableStateOf(false)
    var isConvertingDex by mutableStateOf(false)
    var dexConvertFile by mutableStateOf<File?>(null)
    var dexConvertResult by mutableStateOf<String?>(null)

    // --- JKS/PK8 state ---
    var jksImportPath by mutableStateOf<String?>(null)
    var pk8ImportPath by mutableStateOf<String?>(null)

    // --- Regular file state ---
    var regularFile by mutableStateOf<FileInfo?>(null)
    var pendingComparePath by mutableStateOf<String?>(null)

    private fun localPickerInitialPath(): String {
        val current = viewModel.panels.value[panelIndex].path
        return if (current.isNotBlank() && !FtpPathUtils.isFtpPath(current)) {
            current
        } else {
            FileUtils.getExternalStoragePath()
        }
    }

    // --- 统一决策类对话框状态机：同一时间仅一个待处理操作，互斥性自动保证 ---
    var actionFile by mutableStateOf<FileInfo?>(null)
    var fileDialog by mutableStateOf<FileDialog>(FileDialog.None)

    sealed class FileDialog {
        object None : FileDialog()
        data class Delete(val panelIndex: Int, val file: FileInfo) : FileDialog()
        data class Rename(val panelIndex: Int, val file: FileInfo) : FileDialog()
        data class BatchRename(val panelIndex: Int, val names: List<String>) : FileDialog()
        data class Compress(val panelIndex: Int, val file: FileInfo?, val isSelection: Boolean) : FileDialog()
        data class Extract(val panelIndex: Int, val file: FileInfo?, val isSelection: Boolean) : FileDialog()
        data class PickDirectory(val paths: List<String>, val isCopy: Boolean, val initialPath: String) : FileDialog()
        data class Detail(val file: FileInfo) : FileDialog()
        data class BatchDelete(val panelIndex: Int, val count: Int, val totalSize: Long) : FileDialog()
    }

    fun onFileClick(file: FileInfo) {
        val preview = viewModel.panels.value[panelIndex].archivePreview
        when {
            preview != null && file.isDirectory -> viewModel.openArchiveDirectory(panelIndex, file.path)
            preview != null && !file.isDirectory -> {
                FileManagerViewModel.isReturningFromArchiveFile = true
                viewModel.openArchiveFile(panelIndex, file) { resolvedFile ->
                    openResolvedFile(resolvedFile, archiveEntry = file)
                }
            }
            preview == null && FileTypeUtils.opensArchiveDirectoryOnClick(file.path) -> {
                if (FtpPathUtils.isFtpPath(file.path)) {
                    resolveAndOpenFtpFile(file, archiveEntry = null)
                } else {
                    viewModel.previewArchive(panelIndex, file.path)
                }
            }
            file.isDirectory -> viewModel.navigateTo(panelIndex, file.path)
            !file.isDirectory -> openResolvedFile(file)
        }
    }

    private fun openResolvedFile(file: FileInfo, archiveEntry: FileInfo? = null) {
        if (FtpPathUtils.isFtpPath(file.path)) {
            resolveAndOpenFtpFile(file, archiveEntry)
            return
        }
        openLocalResolvedFile(file, archiveEntry)
    }

    private fun resolveAndOpenFtpFile(file: FileInfo, archiveEntry: FileInfo?) {
        viewModel.scope.launch {
            val downloading = getString(Res.string.editor_back)
            val ftpFailed = getString(Res.string.ftp_download_failed)
            val speedMb = getString(Res.string.speed_mb)
            val speedKb = getString(Res.string.speed_kb)
            val speedB = getString(Res.string.speed_b)
            viewModel.showFileLoading(title = file.name, message = downloading)
            val localFile = withContext(Dispatchers.IO) {
                FtpFileResolver.resolve(
                    ftpPath = file.path,
                    totalBytes = file.size,
                    onProgress = { bytesRead, totalBytes, speed ->
                        val progress = if (totalBytes > 0) (bytesRead * 100 / totalBytes).toInt() else -1
                        viewModel.updateFileLoading(progress, formatSpeed(speed, speedMb, speedKb, speedB))
                    }
                )
            }
            viewModel.hideFileLoading()
            if (localFile != null) {
                openLocalResolvedFile(file.copy(path = localFile.absolutePath), archiveEntry)
            } else {
                toastState.show(ftpFailed)
            }
        }
    }

    private fun formatSpeed(bytesPerSecond: Long, mbUnit: String, kbUnit: String, bUnit: String): String {
        return when {
            bytesPerSecond >= 1_048_576 -> String.format("%.1f %s", bytesPerSecond / 1_048_576.0, mbUnit)
            bytesPerSecond >= 1024 -> String.format("%.1f %s", bytesPerSecond / 1024.0, kbUnit)
            else -> "$bytesPerSecond $bUnit"
        }
    }

    private fun openLocalResolvedFile(file: FileInfo, archiveEntry: FileInfo? = null) {
        when {
            file.mimeType == "application/vnd.android.package-archive" || FileTypeUtils.isApkFile(file.name) ->
                viewModel.loadApkInfoWithQuickPreview(panelIndex, file)
            FileTypeUtils.opensArchiveDirectoryOnClick(file.path) ->
                viewModel.previewArchive(panelIndex, file.path)
            isJksFile(file) -> onOpenJksFile(file)
            isPk8File(file) -> onOpenPk8File(file)
            isAudioFile(file.mimeType, file.name) -> viewModel.showAudioPreview(file)
            isVideoFile(file.mimeType, file.name) -> navigator.openVideoFile(file.path)
            isImageFile(file.mimeType, file.name) -> openImageFile(file, archiveEntry)
            isArscFile(file) -> navigator.openArscFile(file.path)
            isXmlFile(file) -> {
                val apkPath = viewModel.panels.value[panelIndex].archivePreview?.archivePath
                viewModel.openAndroidResourceFile(file, apkPath, archiveEntry?.path)
            }
            isDexFile(file) -> onOpenDexFile(file)
            isSoFile(file.name) -> navigator.openSoFile(file.path)
            isEditableTextFile(file.mimeType, file.name) -> navigator.openTextFile(file.path)
            archiveEntry != null -> viewModel.scope.launch {
                toastState.show(getString(Res.string.unsupported_preview_type))
            }
            else -> regularFile = file
        }
    }

    private fun openImageFile(file: FileInfo, archiveEntry: FileInfo?) {
        // 统一入口：走到这里时 file.path 已是可打开的本地路径（压缩包则为解压临时文件）
        val originalPath = FtpFileResolver.getOriginalFtpPath(file.path)
        if (originalPath != null && FtpPathUtils.isFtpPath(originalPath)) {
            navigator.openImageFile(listOf(file.path), 0)
            return
        }
        if (archiveEntry != null) {
            // 与视频一致：直接打开已解压文件，不再阻塞等待同目录全量解压
            val tempDir = File(file.path).parentFile
            val siblingTemps = if (tempDir != null) {
                viewModel.getImageFilesInDirectory(panelIndex, tempDir.absolutePath)
                    .map { File(tempDir, it.name).absolutePath }
                    .filter { path -> File(path).let { it.exists() && it.length() > 0L } }
            } else {
                emptyList()
            }
            val paths = (listOf(file.path) + siblingTemps).distinct()
            val index = paths.indexOf(file.path).coerceAtLeast(0)
            navigator.openImageFile(paths, index)
            return
        }
        val directoryPath = file.path.substringBeforeLast('/')
        val imageFiles = viewModel.getImageFilesInDirectory(panelIndex, directoryPath)
        val paths = imageFiles.map { it.path }.ifEmpty { listOf(file.path) }
        val initialIndex = paths.indexOf(file.path).coerceAtLeast(0)
        navigator.openImageFile(paths, initialIndex)
    }

    private fun onOpenDexFile(file: FileInfo) {
        dexActionFile = File(file.path)
        dexFromArchive = viewModel.panels.value[panelIndex].archivePreview != null
    }

    private fun buildDexArchiveContext(dexDir: String): DexArchiveContext? {
        if (!dexFromArchive) return null
        val preview = viewModel.panels.value[panelIndex].archivePreview ?: return null
        val innerPrefix = preview.innerPath.trim('/').let { if (it.isBlank()) "" else "$it/" }
        return DexArchiveContext(
            archivePath = preview.archivePath,
            dexEntryPaths = DexParser.findDexFilesInDirectory(dexDir).associate { file ->
                file.absolutePath to "$innerPrefix${file.name}".trim('/')
            }
        )
    }

    private fun openDexViewerFiles(files: List<String>, dexDir: String) {
        val ctx = buildDexArchiveContext(dexDir)
        ctx?.let { ResourceIdResolver.registerDexApkMapping(dexDir, it.archivePath) }
        navigator.openDexViewer(files, ctx)
    }

    private fun onOpenJksFile(file: FileInfo) {
        jksImportPath = file.path
    }

    private fun onOpenPk8File(file: FileInfo) {
        pk8ImportPath = file.path
    }

    private fun isXmlFile(file: FileInfo): Boolean = file.name.lowercase().endsWith(".xml")
    private fun isArscFile(file: FileInfo): Boolean = file.name.lowercase().endsWith(".arsc")
    private fun isDexFile(file: FileInfo): Boolean = file.name.lowercase().endsWith(".dex")
    private fun isJksFile(file: FileInfo): Boolean {
        val name = file.name.lowercase()
        return name.endsWith(".jks") || name.endsWith(".keystore") || name.endsWith(".bks")
    }
    private fun isPk8File(file: FileInfo): Boolean = file.name.lowercase().endsWith(".pk8")

    fun onSelectionToggle(path: String) = viewModel.toggleFileSelection(panelIndex, path)
    fun onNavigateUp() = viewModel.navigateUp(panelIndex)
    fun onSwipeSelect(path: String) = viewModel.toggleFileSelectionBySwipe(panelIndex, path)
    fun onRangeSelect(fromPath: String, toPath: String) = viewModel.selectRangeFiles(panelIndex, fromPath, toPath)
    fun onDeleteFile(path: String) = viewModel.deleteFile(panelIndex, path)
    fun onRenameFile(path: String, newName: String) = viewModel.renameFile(panelIndex, path, newName)
    fun onCopyFile(path: String) {
        val otherIndex = 1 - panelIndex
        val otherPanelPath = viewModel.panels.value[otherIndex].path
        if (otherPanelPath.isBlank()) {
            fileDialog = FileDialog.PickDirectory(
                paths = listOf(path),
                isCopy = true,
                initialPath = localPickerInitialPath()
            )
        } else {
            viewModel.copyFileToOtherPanel(panelIndex, path)
        }
    }
    fun onMoveFile(path: String) {
        val otherIndex = 1 - panelIndex
        val otherPanelPath = viewModel.panels.value[otherIndex].path
        if (otherPanelPath.isBlank()) {
            fileDialog = FileDialog.PickDirectory(
                paths = listOf(path),
                isCopy = false,
                initialPath = localPickerInitialPath()
            )
        } else {
            viewModel.moveFileToOtherPanel(panelIndex, path)
        }
    }
    fun onDropFiles(paths: List<String>, isCopy: Boolean, sourcePanelIndex: Int?) =
        viewModel.dropFilesOntoPanel(panelIndex, paths, isCopy, sourcePanelIndex)
    fun onDropFilesToPath(
        directoryPath: String,
        paths: List<String>,
        isCopy: Boolean,
        sourcePanelIndex: Int?,
    ) = viewModel.dropFilesToPath(panelIndex, directoryPath, paths, isCopy, sourcePanelIndex)
    fun onExternalMoveCompleted(movedPaths: List<String>) =
        viewModel.refreshPanelAfterExternalMove(panelIndex, movedPaths)
    fun onDropFilesOntoArchive(archivePath: String, paths: List<String>, sourcePanelIndex: Int?) =
        viewModel.dropFilesOntoArchive(panelIndex, archivePath, paths)
    fun onBatchDelete() {
        val info = viewModel.requestBatchDelete(panelIndex)
        if (info != null) fileDialog = FileDialog.BatchDelete(panelIndex, info.first, info.second)
    }
    fun onBatchRename(template: String) = viewModel.batchRenameFiles(panelIndex, template)
    fun onBatchCopy() {
        val otherIndex = 1 - panelIndex
        val otherPanelPath = viewModel.panels.value[otherIndex].path
        if (otherPanelPath.isBlank()) {
            fileDialog = FileDialog.PickDirectory(
                paths = viewModel.panels.value[panelIndex].selectedFiles.toList(),
                isCopy = true,
                initialPath = localPickerInitialPath()
            )
        } else {
            viewModel.copySelectionToOtherPanel(panelIndex)
        }
    }
    fun onBatchMove() {
        val otherIndex = 1 - panelIndex
        val otherPanelPath = viewModel.panels.value[otherIndex].path
        if (otherPanelPath.isBlank()) {
            fileDialog = FileDialog.PickDirectory(
                paths = viewModel.panels.value[panelIndex].selectedFiles.toList(),
                isCopy = false,
                initialPath = localPickerInitialPath()
            )
        } else {
            viewModel.moveSelectionToOtherPanel(panelIndex)
        }
    }
    fun onRefresh() = viewModel.refreshPanel(panelIndex)

    fun confirmDirectoryPicker(targetPath: String) {
        (fileDialog as? FileDialog.PickDirectory)?.let { request ->
            if (request.isCopy) {
                if (request.paths.size == 1) {
                    viewModel.copyFileToPath(panelIndex, request.paths.first(), targetPath)
                } else {
                    viewModel.copySelectionToPath(panelIndex, targetPath)
                }
            } else {
                if (request.paths.size == 1) {
                    viewModel.moveFileToPath(panelIndex, request.paths.first(), targetPath)
                } else {
                    viewModel.moveSelectionToPath(panelIndex, targetPath)
                }
            }
            fileDialog = FileDialog.None
        }
    }
    fun onPreviewArchive(path: String) = viewModel.previewArchive(panelIndex, path)
    fun onPreviewArchiveFile(file: FileInfo) {
        if (FtpPathUtils.isFtpPath(file.path)) {
            resolveAndOpenFtpFile(file, archiveEntry = null)
        } else {
            viewModel.previewArchive(panelIndex, file.path)
        }
    }
    fun onCompressFile(path: String, options: ArchiveCreateOptions) = viewModel.compressFile(panelIndex, path, options)
    fun onCompressSelection(options: ArchiveCreateOptions) = viewModel.compressSelection(panelIndex, options)
    fun onExtractArchive(path: String, password: String?) = viewModel.extractArchive(panelIndex, path, password)
    fun onExtractSelectedArchive(password: String?) = viewModel.extractSelectedArchive(panelIndex, password)
    fun onDeleteArchiveEntry(path: String) = viewModel.deleteArchiveEntry(panelIndex, path)
    fun onDeleteSelectedArchiveEntries() = viewModel.deleteSelectedArchiveEntries(panelIndex)
    fun onPanelClick() = viewModel.setActivePanel(panelIndex)

    fun onCreateNewFolder() = viewModel.createNewFolder(panelIndex)

    fun onRenameSelected() {
    }

    fun onPropertiesSelected() {
    }

    // --- File action dialog (moved from FilePanel) ---
    @Composable
    fun FileActionDialog(panelState: PanelState) {
        actionFile?.let { file ->
            val strDelete = stringResource(Res.string.delete)
            val strRename = stringResource(Res.string.rename)
            val strBatchRename = stringResource(Res.string.batch_rename)
            val strDetails = stringResource(Res.string.details)
            val strClose = stringResource(Res.string.close)
            val strCompress = stringResource(Res.string.archive_compress)
            val strPreview = stringResource(Res.string.archive_preview)
            val strExtract = stringResource(Res.string.archive_extract)
            val strCopy = stringResource(Res.string.copy)
            val strMove = stringResource(Res.string.move)
            val strSelectedCount = stringResource(Res.string.selected_count, panelState.selectedFiles.size)
            val isSelectionMode = panelState.isMultiSelectMode || panelState.selectedFiles.isNotEmpty()
            val isArchivePreview = panelState.archivePreview != null
            val canExtractSelection = panelState.selectedFiles
                .map { File(it) }
                .let { selectedFiles ->
                    selectedFiles.size == 1 && selectedFiles.firstOrNull()?.let { isArchiveFile(it.absolutePath) } == true ||
                        isSplitZipSelection
                }

            val archiveFile = isArchiveFile(file.path)
            val previewableArchive = isPreviewableArchive(file.path)

            val actions = buildList {
                add(ActionItem(Icons.Default.Archive, strCompress) {
                    fileDialog = if (isSelectionMode) FileDialog.Compress(panelIndex, null, true)
                    else FileDialog.Compress(panelIndex, file, false)
                    actionFile = null
                })
                if (isSelectionMode && canExtractSelection) {
                    add(ActionItem(Icons.Default.Unarchive, strExtract) {
                        fileDialog = FileDialog.Extract(panelIndex, null, true)
                        actionFile = null
                    })
                }
                if (!isSelectionMode && previewableArchive) {
                    add(ActionItem(Icons.Default.Visibility, strPreview) {
                        onPreviewArchiveFile(file)
                        actionFile = null
                    })
                }
                if (!isSelectionMode && archiveFile) {
                    add(ActionItem(Icons.Default.Unarchive, strExtract) {
                        fileDialog = FileDialog.Extract(panelIndex, file, false)
                        actionFile = null
                    })
                }
                add(ActionItem(Icons.Default.Delete, strDelete) {
                    if (isSelectionMode) {
                        if (isArchivePreview) onDeleteSelectedArchiveEntries() else onBatchDelete()
                    } else {
                        fileDialog = FileDialog.Delete(panelIndex, file)
                    }
                    actionFile = null
                })
                add(ActionItem(Icons.Default.Edit, if (isSelectionMode) strBatchRename else strRename) {
                    if (isSelectionMode) fileDialog = FileDialog.BatchRename(panelIndex, panelState.selectedFiles.map { File(it).name })
                    else fileDialog = FileDialog.Rename(panelIndex, file)
                    actionFile = null
                })
                add(ActionItem(Icons.Default.ContentCopy, strCopy) {
                    if (isSelectionMode) onBatchCopy() else onCopyFile(file.path)
                    actionFile = null
                })
                add(ActionItem(Icons.Default.DriveFileMove, strMove) {
                    if (isSelectionMode) onBatchMove() else onMoveFile(file.path)
                    actionFile = null
                })
                add(ActionItem(Icons.Default.Info, strDetails) {
                    fileDialog = FileDialog.Detail(file)
                    actionFile = null
                })
                // 文本对比入口：长按的文件与「另一个被选中的文件」组成对比对。
                // 来源可取自本面板（选中 2 个）或对面面板（左右各选中 1 个）。
                // 长按弹菜单时也可能已双面板选中，故不依赖 isSelectionMode。
                val otherIndex = if (panelIndex == 0) 1 else 0
                val otherSel = viewModel.panels.value.getOrNull(otherIndex)?.selectedFiles ?: emptySet()
                when (val compareAction = decideCompareAction(file.path, panelState.selectedFiles, otherSel, pendingComparePath)) {
                    is CompareAction.Compare -> add(ActionItem(Icons.Default.SwapHoriz, stringResource(Res.string.diff_compare), testTag = compareAction.tag) {
                        navigator.openDiff(compareAction.left, compareAction.right)
                        pendingComparePath = null
                        actionFile = null
                    })
                    is CompareAction.Pick -> add(ActionItem(Icons.Default.SwapHoriz, stringResource(Res.string.diff_pick_compare), testTag = compareAction.tag) {
                        pendingComparePath = file.path
                        actionFile = null
                    })
                    is CompareAction.Cancel -> add(ActionItem(Icons.Default.SwapHoriz, stringResource(Res.string.diff_cancel_compare), testTag = compareAction.tag) {
                        pendingComparePath = null
                        actionFile = null
                    })
                    is CompareAction.CompareWith -> {
                        val srcName = File(compareAction.src).name
                        add(ActionItem(Icons.Default.SwapHoriz, stringResource(Res.string.diff_compare_with, srcName), testTag = compareAction.tag) {
                            navigator.openDiff(compareAction.src, compareAction.target)
                            pendingComparePath = null
                            actionFile = null
                        })
                    }
                    null -> {}
                }
                add(ActionItem(Icons.Default.Refresh, strClose) {
                    actionFile = null
                })
            }

            ActionGridDialog(
                title = if (isSelectionMode) strSelectedCount else file.name,
                actions = actions,
                onDismiss = { actionFile = null }
            )
        }

        when (val dialog = fileDialog) {
            is FileDialog.None -> {}

            is FileDialog.Delete -> {
                val isArchivePreview = panelState.archivePreview != null
                ConfirmDialog(
                    title = stringResource(Res.string.delete),
                    message = stringResource(Res.string.delete_confirm, dialog.file.name),
                    confirmLabel = stringResource(Res.string.delete),
                    onConfirm = {
                        if (isArchivePreview) onDeleteArchiveEntry(dialog.file.path)
                        else onDeleteFile(dialog.file.path)
                        fileDialog = FileDialog.None
                    },
                    onDismiss = { fileDialog = FileDialog.None }
                )
            }

            is FileDialog.Rename -> {
                InputDialog(
                    title = stringResource(Res.string.rename_title),
                    initialValue = dialog.file.name,
                    positiveLabel = stringResource(Res.string.confirm),
                    validate = { if (filenameValidator(it)) null else stringResource(Res.string.input_name_invalid) },
                    onConfirm = { newName ->
                        onRenameFile(dialog.file.path, newName)
                        fileDialog = FileDialog.None
                    },
                    onDismiss = { fileDialog = FileDialog.None }
                )
            }

            is FileDialog.BatchRename -> {
                BatchRenameDialog(
                    fileNames = dialog.names,
                    onConfirm = { template ->
                        onBatchRename(template)
                        fileDialog = FileDialog.None
                    },
                    onDismiss = { fileDialog = FileDialog.None }
                )
            }

            is FileDialog.Compress -> {
                val compressSources = remember(dialog) {
                    if (dialog.isSelection) panelState.selectedFiles.map { File(it) }
                    else listOf(File(dialog.file!!.path))
                }
                var sourceTotalBytes by remember { mutableStateOf<Long?>(null) }
                LaunchedEffect(dialog) {
                    sourceTotalBytes = withContext(Dispatchers.IO) {
                        compressSources.sumOf { it.totalSize() }
                    }
                }
                ArchiveOptionsDialog(
                    title = stringResource(Res.string.archive_compress),
                    defaultName = if (dialog.isSelection) "archive.zip" else "${dialog.file!!.name}.zip",
                    sourceTotalBytes = sourceTotalBytes,
                    onConfirm = { options ->
                        if (dialog.isSelection) onCompressSelection(options)
                        else onCompressFile(dialog.file!!.path, options)
                        fileDialog = FileDialog.None
                    },
                    onDismiss = { fileDialog = FileDialog.None }
                )
            }

            is FileDialog.Extract -> {
                ArchivePasswordDialog(
                    title = stringResource(Res.string.archive_extract),
                    onConfirm = { password ->
                        if (dialog.isSelection) onExtractSelectedArchive(password)
                        else onExtractArchive(dialog.file!!.path, password)
                        fileDialog = FileDialog.None
                    },
                    onDismiss = { fileDialog = FileDialog.None }
                )
            }

            is FileDialog.PickDirectory -> {
                DirectoryPickerDialog(
                    initialPath = dialog.initialPath,
                    onDismiss = { fileDialog = FileDialog.None },
                    onConfirm = { targetPath -> confirmDirectoryPicker(targetPath) }
                )
            }

            is FileDialog.Detail -> {
                FileDetailDialog(
                    fileInfo = dialog.file,
                    onDismiss = { fileDialog = FileDialog.None }
                )
            }

            is FileDialog.BatchDelete -> {
                ConfirmDialog(
                    title = stringResource(Res.string.delete),
                    message = buildString {
                        appendLine(stringResource(Res.string.delete_selected_confirm, dialog.count))
                        append(stringResource(Res.string.delete_selected_size, dialog.totalSize.formatFileSize()))
                    },
                    confirmLabel = stringResource(Res.string.delete),
                    isDestructive = true,
                    onConfirm = {
                        viewModel.confirmBatchDelete(dialog.panelIndex)
                        fileDialog = FileDialog.None
                    },
                    onDismiss = {
                        viewModel.cancelBatchDelete()
                        fileDialog = FileDialog.None
                    }
                )
            }
        }
    }

    @Composable
    fun ArchiveHostDialogs(panelState: PanelState) {
        val archiveTaskState by viewModel.archiveTaskState.collectAsState()
        val archiveExitRequest by viewModel.archiveExitRequest.collectAsState()
        val archivePasswordRequest by viewModel.archivePasswordRequest.collectAsState()

        archiveTaskState?.let { task ->
            ArchiveTaskDialog(
                title = task.title,
                progress = task.progress,
                onCancel = { viewModel.cancelArchiveTask() }
            )
        }

        archivePasswordRequest?.let { request ->
            ArchivePasswordDialog(
                title = stringResource(Res.string.archive_preview),
                onConfirm = { password ->
                    viewModel.submitArchivePassword(password)
                },
                onDismiss = { viewModel.cancelArchivePasswordRequest() }
            )
        }

        archiveExitRequest?.let { request ->
            val panels by viewModel.panels.collectAsState()
            val requestPanel = panels.getOrElse(request.panelIndex) { panelState }
            val isApk = requestPanel.archivePreview?.archivePath?.lowercase()?.endsWith(".apk") == true
            ArchiveSaveConfirmDialog(
                isApk = isApk,
                hasDeletedEntries = request.hasDeletedEntries,
                modifiedFileNames = request.modifiedFileNames,
                onSave = { createBackup -> viewModel.confirmArchiveExitSave(createBackup) },
                onDiscard = { viewModel.confirmArchiveExitDiscard() },
                onCancel = { viewModel.cancelArchiveExit() }
            )
        }
    }

    var isAutoLoadingDex by mutableStateOf(false)

    @Composable
    fun DexActionDialog() {
        val autoLoadAllDex by settingsRepository.autoLoadAllDex.collectAsState(initial = SettingsRepository.VALUE_TRUE)
        val scope = rememberCoroutineScope()

        dexActionFile?.let { file ->
            fun autoLoadAndOpenDex(dir: String) {
                scope.launch {
                    isAutoLoadingDex = true
                    val result = withContext(Dispatchers.IO) {
                        val files = DexParser.findDexFilesInDirectory(dir)
                        DexParser.validateDexFiles(files)
                    }
                    isAutoLoadingDex = false
                    if (result.validFiles.isNotEmpty()) {
                        openDexViewerFiles(result.validFiles.map { it.absolutePath }, dir)
                    } else if (result.failedFiles.isNotEmpty()) {
                        dexDirectoryPath = dir
                        showDexSelectionDialog = true
                    }
                }
            }

            ActionGridDialog(
                title = file.name,
                columns = 1,
                actions = listOf(
                    ActionItem(
                        icon = Icons.Default.Code,
                        label = stringResource(Res.string.dex_action_viewer),
                        onClick = {
                            if (autoLoadAllDex == SettingsRepository.VALUE_TRUE) {
                                dexActionFile = null
                                if (dexFromArchive) {
                                    viewModel.extractAllDexFromArchive(panelIndex) { dir, _ ->
                                        autoLoadAndOpenDex(dir)
                                    }
                                } else {
                                    autoLoadAndOpenDex(file.parent ?: file.absolutePath)
                                }
                            } else {
                                if (dexFromArchive) {
                                    dexActionFile = null
                                    viewModel.extractAllDexFromArchive(panelIndex) { dir, sizeMap ->
                                        dexDirectoryPath = dir
                                        dexFileSizeMap = sizeMap
                                        showDexSelectionDialog = true
                                    }
                                } else {
                                    dexDirectoryPath = file.parent ?: file.absolutePath
                                    dexActionFile = null
                                    showDexSelectionDialog = true
                                }
                            }
                        }
                    ),
                    ActionItem(
                        icon = Icons.Default.Transform,
                        label = stringResource(Res.string.dex_action_convert_jar),
                        onClick = {
                            dexConvertFile = file
                            dexActionFile = null
                            isConvertingDex = true
                        }
                    ),
                    ActionItem(
                        icon = Icons.Default.MergeType,
                        label = stringResource(Res.string.dex_action_merge),
                        onClick = {
                            dexActionFile = null
                            navigator.requestDexMerge(file.parent ?: file.absolutePath)
                        }
                    ),
                ),
                onDismiss = { dexActionFile = null }
            )
        }

        if (showDexSelectionDialog) {
            DexFileSelectionDialog(
                directoryPath = dexDirectoryPath,
                fileSizeMap = dexFileSizeMap,
                onDismiss = { showDexSelectionDialog = false },
                onConfirm = { files ->
                    showDexSelectionDialog = false
                    openDexViewerFiles(files, dexDirectoryPath)
                }
            )
        }

        if (isAutoLoadingDex) {
            ProgressLoadingDialog(
                title = "",
                message = stringResource(Res.string.dex_parsing)
            )
        }

        if (isConvertingDex) {
            val file = dexConvertFile
            val successTemplate = stringResource(Res.string.dex_convert_success)
            val failedTemplate = stringResource(Res.string.dex_convert_failed)
            if (file != null) {
                LaunchedEffect(file) {
                    withContext(Dispatchers.IO) {
                        runCatching {
                            val outputName = file.nameWithoutExtension + "-dex2jar.jar"
                            val outputFile = File(file.parent, outputName)
                            DexParser.convertToJar(file, outputFile)
                            outputFile.absolutePath
                        }.onSuccess {
                            dexConvertResult = successTemplate.format(it)
                        }.onFailure {
                            dexConvertResult = failedTemplate.format(it.message)
                        }
                    }
                    isConvertingDex = false
                }
            }
            ProgressLoadingDialog(
                title = "",
                message = stringResource(Res.string.dex_converting)
            )
        }

        dexConvertResult?.let { result ->
            MessageDialog(
                message = result,
                confirmLabel = stringResource(Res.string.confirm),
                onConfirm = { dexConvertResult = null }
            )
        }
    }

    // --- Regular file action dialog ---
    @Composable
    fun RegularFileActionDialog() {
        regularFile?.let { file ->
            ActionGridDialog(
                title = file.name,
                columns = 2,
                actions = listOf(
                    ActionItem(
                        icon = Icons.Default.TextSnippet,
                        label = stringResource(Res.string.open_as_text),
                        onClick = {
                            regularFile = null
                            navigator.openTextFile(file.path)
                        }
                    ),
                    ActionItem(
                        icon = Icons.Default.Code,
                        label = stringResource(Res.string.open_as_hex),
                        onClick = {
                            regularFile = null
                            navigator.openSoFile(file.path)
                        }
                    ),
                    ActionItem(
                        icon = Icons.Default.MusicNote,
                        label = stringResource(Res.string.open_as_audio),
                        onClick = {
                            regularFile = null
                            viewModel.showAudioPreview(file)
                        }
                    )
                ),
                onDismiss = { regularFile = null }
            )
        }
    }

    // --- JKS/PK8 dialogs ---
    @Composable
    fun JksPk8Dialogs(
        onImportKeystore: (zhiqiu.app.fileobservers.data.KeystoreInfo) -> Unit
    ) {
        jksImportPath?.let { path ->
            JksImportDialog(
                sourcePath = path,
                onConfirm = { info ->
                    jksImportPath = null
                    onImportKeystore(info)
                },
                onDismiss = { jksImportPath = null }
            )
        }

        pk8ImportPath?.let { path ->
            Pk8PemImportDialog(
                pk8Path = path,
                onConfirm = { info ->
                    pk8ImportPath = null
                    onImportKeystore(info)
                },
                onDismiss = { pk8ImportPath = null }
            )
        }
    }

}

/**
 * 文本对比入口的纯决策逻辑（不依赖本地化资源，便于跨平台单元测试）。
 *
 * @param file 当前长按的文件路径
 * @param localSelected 本面板已选中的文件集合
 * @param otherSelected 对面面板已选中的文件集合
 * @param pendingComparePath 两步式里已选定的对比源（可能为 null）
 */
internal sealed interface CompareAction {
    val tag: String
    data class Compare(val left: String, val right: String) : CompareAction {
        override val tag: String get() = "action_compare"
    }
    data class Pick(val path: String) : CompareAction {
        override val tag: String get() = "action_compare_pick"
    }
    object Cancel : CompareAction {
        override val tag: String get() = "action_compare_cancel"
    }
    data class CompareWith(val src: String, val target: String) : CompareAction {
        override val tag: String get() = "action_compare_with"
    }
}

internal fun decideCompareAction(
    file: String,
    localSelected: Set<String>,
    otherSelected: Set<String>,
    pendingComparePath: String?,
): CompareAction? {
    val localOther = localSelected.filter { it != file }
    val pair: Pair<String, String>? = when {
        localOther.isNotEmpty() -> file to localOther.first()
        otherSelected.any { it != file } -> file to otherSelected.first { it != file }
        else -> null
    }
    return when {
        pair != null -> CompareAction.Compare(pair.first, pair.second)
        pendingComparePath == file -> CompareAction.Cancel
        pendingComparePath != null -> CompareAction.CompareWith(pendingComparePath, file)
        else -> CompareAction.Pick(file)
    }
}