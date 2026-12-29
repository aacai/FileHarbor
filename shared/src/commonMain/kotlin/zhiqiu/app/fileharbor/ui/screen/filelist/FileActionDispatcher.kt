package zhiqiu.app.fileharbor.ui.screen.filelist

import androidx.compose.material.icons.filled.Delete
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import fileharbor.shared.generated.resources.Res
import fileharbor.shared.generated.resources.java_decompile_failed_detail
import fileharbor.shared.generated.resources.archive_add_failed
import fileharbor.shared.generated.resources.dex_decompiling
import fileharbor.shared.generated.resources.transfer_conflict_replace
import zhiqiu.app.fileharbor.core.util.PackageWorkflow
import zhiqiu.app.fileharbor.getTempDir
import org.jetbrains.compose.resources.getString
import fileharbor.shared.generated.resources.copy
import fileharbor.shared.generated.resources.transfer_downloading
import fileharbor.shared.generated.resources.remote_download_failed
import fileharbor.shared.generated.resources.speed_b
import fileharbor.shared.generated.resources.speed_kb
import fileharbor.shared.generated.resources.speed_mb
import fileharbor.shared.generated.resources.unsupported_preview_type
import fileharbor.shared.generated.resources.system_open_failed
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import zhiqiu.app.fileharbor.core.archive.ArchiveCreateOptions
import zhiqiu.app.fileharbor.core.ftp.FtpFileResolver
import zhiqiu.app.fileharbor.core.util.DexParser
import zhiqiu.app.fileharbor.core.util.FileTypeUtils
import zhiqiu.app.fileharbor.core.util.FileUtils
import zhiqiu.app.fileharbor.core.util.FtpPathUtils
import zhiqiu.app.fileharbor.core.util.isAudioFile
import zhiqiu.app.fileharbor.core.util.isEditableTextFile
import zhiqiu.app.fileharbor.core.util.isImageFile
import zhiqiu.app.fileharbor.core.util.isSoFile
import zhiqiu.app.fileharbor.core.util.isVideoFile
import zhiqiu.app.fileharbor.openFileWithSystem
import zhiqiu.app.fileharbor.domain.model.FileInfo
import zhiqiu.app.fileharbor.domain.model.FileListState
import zhiqiu.app.fileharbor.ui.component.CustomToastState
import zhiqiu.app.fileharbor.core.util.ResourceIdResolver
import zhiqiu.app.fileharbor.ui.screen.dexviewer.DexArchiveContext
import zhiqiu.app.fileharbor.ui.screen.filelist.components.FilePanel
import zhiqiu.app.fileharbor.data.SettingsRepository
import java.io.File

/**
 * 按面板索引记录最后打开的文件路径（从子页面返回时恢复选中 + 滚动）。
 * 顶级静态 Map，不受导航 push/pop 影响：open* 前写入，FilePanel 在返回后一次性消费并移除。
 */
internal val lastOpenedFileByPanel = mutableMapOf<Int, String>()

private fun File.totalSize(): Long =
    if (isFile) length() else walkTopDown().filter { it.isFile }.sumOf { it.length() }

class FileActionDispatcher(
    internal val panelIndex: Int,
    internal val viewModel: FileManagerViewModel,
    internal val navigator: FileNavigator,
    internal val settingsRepository: SettingsRepository,
    internal val toastState: CustomToastState,
) {
    internal fun openSmaliJava(file: FileInfo) {
        viewModel.scope.launch {
            viewModel.showFileLoading(title = file.name, message = getString(Res.string.dex_decompiling))
            try {
                val result = withContext(Dispatchers.IO) { PackageWorkflow.javaPreview(File(file.path), File(getTempDir())) }
                navigator.openTextFile(result.path)
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                toastState.show(getString(Res.string.java_decompile_failed_detail, e.message.orEmpty()))
            } finally {
                viewModel.hideFileLoading()
            }
        }
    }

    internal fun replaceHap(archive: String, file: FileInfo, replacement: String) {
        viewModel.scope.launch {
            viewModel.showFileLoading(title = file.name, message = getString(Res.string.transfer_conflict_replace))
            try {
                val result = withContext(Dispatchers.IO) {
                    PackageWorkflow.replaceHapEntry(File(archive), file.path, File(replacement))
                }
                toastState.show(result.absolutePath)
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                toastState.show(getString(Res.string.archive_add_failed, e.message.orEmpty()))
            } finally {
                viewModel.hideFileLoading()
            }
        }
    }

    val isSplitZipSelection: Boolean
        get() = viewModel.isSplitZipSelection(panelIndex)

    internal fun isArchiveFile(path: String): Boolean {
        if (FtpPathUtils.isFtpPath(path)) {
            return FileTypeUtils.isArchiveFile(path.substringAfterLast('/'))
        }
        return FileTypeUtils.isArchiveFile(File(path))
    }

    internal fun isPreviewableArchive(path: String): Boolean {
        if (FtpPathUtils.isFtpPath(path)) {
            return FileTypeUtils.isPreviewableArchive(path.substringAfterLast('/'))
        }
        return viewModel.isPreviewableArchive(path)
    }

    // --- DEX file-level state ---
    var dexActionFile by mutableStateOf<File?>(null)
    var dexFromArchive by mutableStateOf(false)
    var isAutoLoadingDex by mutableStateOf(false)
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

    // --- 平台安装包：Android APK 应用内安装，其余交给系统打开 ---
    var installerFile by mutableStateOf<FileInfo?>(null)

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
        data class PickDirectory(
            val paths: List<String>,
            val isCopy: Boolean,
            val initialPath: String,
            val isArchiveEntries: Boolean = false,
        ) : FileDialog()
        data class Detail(val file: FileInfo) : FileDialog()
        data class BatchDelete(val panelIndex: Int, val count: Int, val totalSize: Long) : FileDialog()
        data class ArchiveBatchDelete(val archivePath: String, val entries: Set<String>) : FileDialog()
        data class BatchProcess(val panelIndex: Int) : FileDialog()
    }

    fun onFileClick(file: FileInfo) {
        val preview = viewModel.panels.value[panelIndex].archivePreview
        when {
            preview != null && file.isDirectory -> viewModel.openArchiveDirectory(panelIndex, file.path)
            preview != null && !file.isDirectory -> {
                viewModel.markReturningFromArchive(panelIndex)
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
            file.isDirectory -> viewModel.navigateToFolder(panelIndex, file.path)
            !file.isDirectory -> openResolvedFile(file)
        }
    }

    private fun openResolvedFile(file: FileInfo, archiveEntry: FileInfo? = null) {
        // 记录最后打开的文件路径，从子页面返回时恢复选中 + 滚动
        lastOpenedFileByPanel[panelIndex] = file.path
        if (FtpPathUtils.isFtpPath(file.path)) {
            resolveAndOpenFtpFile(file, archiveEntry)
            return
        }
        openLocalResolvedFile(file, archiveEntry)
    }

    private fun resolveAndOpenFtpFile(file: FileInfo, archiveEntry: FileInfo?) {
        viewModel.scope.launch {
            val downloading = getString(Res.string.transfer_downloading)
            val ftpFailed = getString(Res.string.remote_download_failed)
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
            FileTypeUtils.isHapFile(file.name) ->
                viewModel.loadHapInfoWithQuickPreview(panelIndex, file)
            FileTypeUtils.isInstallerFile(file.name) -> installerFile = file
            FileTypeUtils.opensArchiveDirectoryOnClick(file.path) ->
                viewModel.previewArchive(panelIndex, file.path)
            isJksFile(file) -> onOpenJksFile(file)
            isPk8File(file) -> onOpenPk8File(file)
            isAudioFile(file.mimeType, file.name) -> viewModel.showAudioPreview(file)
            isImageFile(file.mimeType, file.name) -> openImageFile(file, archiveEntry)
            isArscFile(file) -> navigator.openArscFile(file.path)
            isAbcFile(file) -> navigator.openAbcFile(file.path)
            isXmlFile(file) -> {
                val apkPath = viewModel.panels.value[panelIndex].archivePreview?.archivePath
                viewModel.openAndroidResourceFile(file, apkPath, archiveEntry?.path)
            }
            isDexFile(file) -> onOpenDexFile(file)
            isSqliteFile(file) && archiveEntry == null -> navigator.openSqliteFile(file.path)
            isSoFile(file.name) -> navigator.openSoFile(file.path)
            isEditableTextFile(file.mimeType, file.name) -> navigator.openTextFile(file.path)
            archiveEntry != null -> viewModel.scope.launch {
                toastState.show(getString(Res.string.unsupported_preview_type))
            }
            else -> regularFile = file
        }
    }

    /** 非 Android 安装包统一交给系统安装器；安装由系统接管，应用不自行提权。 */
    internal fun openInstallerWithSystem(file: FileInfo) {
        installerFile = null
        viewModel.scope.launch {
            // 只负责提交给系统。UAC / Gatekeeper 弹窗被用户取消是正常结果，不报失败；
            // 仅在文件本身已不存在时提示。
            if (!File(file.path).exists()) {
                toastState.show(getString(Res.string.system_open_failed))
                return@launch
            }
            withContext(Dispatchers.IO) { openFileWithSystem(file.path) }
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

    internal fun openDexViewerFiles(files: List<String>, dexDir: String) {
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
    private fun isAbcFile(file: FileInfo): Boolean = file.name.lowercase().endsWith(".abc")
    private fun isDexFile(file: FileInfo): Boolean = file.name.lowercase().endsWith(".dex")
    private fun isSqliteFile(file: FileInfo): Boolean {
        val lower = file.name.lowercase()
        return lower.endsWith(".db") || lower.endsWith(".sqlite") || lower.endsWith(".sqlite3")
    }
    private fun isJksFile(file: FileInfo): Boolean {
        val name = file.name.lowercase()
        return name.endsWith(".jks") || name.endsWith(".keystore") || name.endsWith(".bks")
    }
    private fun isPk8File(file: FileInfo): Boolean = file.name.lowercase().endsWith(".pk8")

    /** 桌面端单击：只聚焦目标项，不改变其它项的选择状态。 */
    fun onFocusFile(path: String) = viewModel.focusFile(panelIndex, path)

    /**
     * 空格键：文件夹弹出详情对话框（不直接进目录），文件按既有逻辑打开。
     */
    fun onOpenFocusedWithSpace() {
        val panel = viewModel.panels.value.getOrElse(panelIndex) { return }
        val files = (panel.fileListState as? FileListState.Success)?.files ?: return
        val focused = files.firstOrNull { it.path in panel.selectedFiles } ?: return
        if (focused.isDirectory) {
            fileDialog = FileDialog.Detail(focused)
        } else {
            onFileClick(focused)
        }
    }

    fun onSelectionToggle(path: String) = viewModel.toggleFileSelection(panelIndex, path)
    fun onSelectFileForHighlight(path: String) = viewModel.selectFile(panelIndex, path)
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
    fun onCopyArchiveEntriesToOtherPanel(paths: List<String>) {
        if (paths.isEmpty()) return
        val otherPanelPath = viewModel.panels.value[1 - panelIndex].path
        if (otherPanelPath.isBlank()) {
            fileDialog = FileDialog.PickDirectory(
                paths = paths,
                isCopy = true,
                initialPath = localPickerInitialPath(),
                isArchiveEntries = true,
            )
        } else {
            viewModel.extractArchiveEntriesToDirectory(panelIndex, paths, otherPanelPath)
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

    fun onBatchProcess() {
        fileDialog = FileDialog.BatchProcess(panelIndex)
    }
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
            if (request.isArchiveEntries) {
                viewModel.extractArchiveEntriesToDirectory(panelIndex, request.paths, targetPath)
                fileDialog = FileDialog.None
                return
            }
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
    fun onDeleteSelectedArchiveEntries() {
        val panel = viewModel.panels.value[panelIndex]
        val archive = panel.archivePreview ?: return
        if (panel.selectedFiles.isNotEmpty()) {
            fileDialog = FileDialog.ArchiveBatchDelete(archive.archivePath, panel.selectedFiles.toSet())
        }
    }

    fun confirmDeleteSelectedArchiveEntries(dialog: FileDialog.ArchiveBatchDelete) {
        val panel = viewModel.panels.value[panelIndex]
        if (panel.archivePreview?.archivePath == dialog.archivePath && panel.selectedFiles == dialog.entries) {
            viewModel.deleteSelectedArchiveEntries(panelIndex)
        }
        fileDialog = FileDialog.None
    }
    fun onPanelClick() = viewModel.setActivePanel(panelIndex)

    fun onCreateNewFolder() = viewModel.createNewFolder(panelIndex)
}
