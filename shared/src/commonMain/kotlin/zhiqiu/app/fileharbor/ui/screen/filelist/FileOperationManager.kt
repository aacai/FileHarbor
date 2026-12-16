package zhiqiu.app.fileharbor.ui.screen.filelist

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import zhiqiu.app.fileharbor.core.archive.ArchiveManager
import zhiqiu.app.fileharbor.core.saf.deleteSafPath
import zhiqiu.app.fileharbor.core.saf.isSafPath
import zhiqiu.app.fileharbor.core.saf.renameSafPath
import zhiqiu.app.fileharbor.core.saf.safDisplayName
import zhiqiu.app.fileharbor.core.ftp.FtpFileResolver
import zhiqiu.app.fileharbor.core.remote.RemoteFileManager
import zhiqiu.app.fileharbor.core.ftp.FtpProgressCallback
import zhiqiu.app.fileharbor.core.util.FileTypeUtils
import zhiqiu.app.fileharbor.core.util.FileUtils
import zhiqiu.app.fileharbor.core.util.LocalConflictChoice
import zhiqiu.app.fileharbor.core.util.LocalConflictResolver
import zhiqiu.app.fileharbor.core.util.FtpPathUtils
import zhiqiu.app.fileharbor.domain.model.FileInfo
import zhiqiu.app.fileharbor.domain.model.FileListState
import zhiqiu.app.fileharbor.getTempDir
import fileharbor.shared.generated.resources.Res
import fileharbor.shared.generated.resources.archive_add_failed
import fileharbor.shared.generated.resources.archive_add_no_files
import fileharbor.shared.generated.resources.archive_add_unsupported_format
import fileharbor.shared.generated.resources.archive_added_to
import fileharbor.shared.generated.resources.cancel
import fileharbor.shared.generated.resources.delete_cancelled
import fileharbor.shared.generated.resources.delete_failed_multi
import fileharbor.shared.generated.resources.delete_failed_single
import fileharbor.shared.generated.resources.delete_loading_message
import fileharbor.shared.generated.resources.delete_progress_title
import fileharbor.shared.generated.resources.delete_success
import fileharbor.shared.generated.resources.delete_success_single
import fileharbor.shared.generated.resources.rename_failed_multi
import fileharbor.shared.generated.resources.rename_target_exists
import fileharbor.shared.generated.resources.toast_copied_to
import fileharbor.shared.generated.resources.toast_moved_to
import fileharbor.shared.generated.resources.transfer_conflict_skipped_count
import fileharbor.shared.generated.resources.transfer_copy_done
import fileharbor.shared.generated.resources.transfer_copy_failed
import fileharbor.shared.generated.resources.transfer_copying
import fileharbor.shared.generated.resources.transfer_failed_multi
import fileharbor.shared.generated.resources.transfer_failed_single
import fileharbor.shared.generated.resources.transfer_files_count
import fileharbor.shared.generated.resources.transfer_remote_download_failed
import fileharbor.shared.generated.resources.transfer_remote_upload_failed
import fileharbor.shared.generated.resources.transfer_move_done
import fileharbor.shared.generated.resources.transfer_move_failed
import fileharbor.shared.generated.resources.transfer_moving
import org.jetbrains.compose.resources.getString
import java.io.File
import java.io.IOException
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.max

internal class FileOperationManager(
    private val scope: CoroutineScope,
    private val provider: PanelContextProvider,
) {
    data class TransferConflict(
        val target: File,
        val canReplace: Boolean,
        val answer: CompletableDeferred<Pair<LocalConflictChoice, Boolean>?> = CompletableDeferred(),
    )

    private val conflictLock = Mutex()
    val transferConflict = MutableStateFlow<TransferConflict?>(null)

    private fun conflictResolver(operation: Job, skipped: AtomicInteger): LocalConflictResolver {
        var remainingChoice: LocalConflictChoice? = null
        return { _, target, canReplace ->
            conflictLock.withLock {
                val preset = remainingChoice
                val chosen = if (preset != null && (preset != LocalConflictChoice.REPLACE || canReplace)) {
                    preset
                } else {
                    val request = TransferConflict(target, canReplace)
                    transferConflict.value = request
                    val answer = try {
                        request.answer.await()
                    } finally {
                        transferConflict.value = null
                    }
                    if (answer == null) {
                        operation.cancel()
                        throw CancellationException("Transfer cancelled")
                    }
                    if (answer.second) remainingChoice = answer.first
                    answer.first
                }
                if (chosen == LocalConflictChoice.SKIP) skipped.incrementAndGet()
                chosen
            }
        }
    }

    val cache: MutableMap<String, List<FileInfo>> = mutableMapOf()

    fun refreshPanel(panelIndex: Int) {
        val panel = provider.getPanel(panelIndex)
        if (panel.archivePreview != null) return
        cache.remove(panel.path)
        provider.loadFiles(panelIndex, panel.path, silent = true)
    }

    fun refreshActivePanel(activePanelIndex: () -> Int) {
        refreshPanel(activePanelIndex())
    }

    fun refreshPanelPath(panelIndex: Int, path: String) {
        cache.remove(path)
        provider.loadFiles(panelIndex, path)
    }

    private fun otherPanelIndex(panelIndex: Int): Int? {
        val other = 1 - panelIndex
        return other.takeIf { it in 0 until provider.panelCount() }
    }

    private fun isCoveredByDeleted(path: String, deletedPaths: List<String>): Boolean {
        if (path.isBlank()) return false
        if (isSafPath(path) || FtpPathUtils.isFtpPath(path)) return false
        val normalized = runCatching { File(path).absolutePath }.getOrDefault(path)
        return deletedPaths.any { deleted ->
            if (isSafPath(deleted) || FtpPathUtils.isFtpPath(deleted)) {
                false
            } else {
                val deletedPath = runCatching { File(deleted).absolutePath }.getOrDefault(deleted)
                normalized == deletedPath ||
                    normalized.startsWith(deletedPath + File.separator)
            }
        }
    }

    /** 若当前目录本身被删，退到最近的可用上级；否则原样返回。 */
    private fun nearestExistingPath(path: String, deletedPaths: List<String>): String? {
        if (path.isBlank()) return null
        if (isSafPath(path) || FtpPathUtils.isFtpPath(path)) return path
        var candidate = runCatching { File(path).absolutePath }.getOrDefault(path)
        while (isCoveredByDeleted(candidate, deletedPaths)) {
            val parent = File(candidate).parent ?: return null
            if (parent == candidate) return null
            candidate = parent
        }
        return candidate.takeIf { File(it).isDirectory }
    }

    private fun clearOtherPanelDeletedSelection(panelIndex: Int, deletedPaths: List<String>) {
        val other = otherPanelIndex(panelIndex) ?: return
        val deleted = deletedPaths.toSet()
        provider.updatePanel(other) { current ->
            val remaining = current.selectedFiles - deleted
            if (remaining.size == current.selectedFiles.size) {
                current
            } else {
                current.copy(
                    selectedFiles = remaining,
                    swipeAnchorPath = current.swipeAnchorPath
                        ?.takeIf { anchor -> anchor !in deleted && remaining.isNotEmpty() },
                    isMultiSelectMode = remaining.isNotEmpty(),
                )
            }
        }
    }

    /**
     * 删除后联动刷新另一侧：路径不变时用 silent 加载，保留 FilePanel 按 path 缓存的滚动状态；
     * 另一侧正停留在被删目录内时，退到最近可用上级再刷新。
     */
    private fun refreshOtherPanelAfterDelete(panelIndex: Int, deletedPaths: List<String>) {
        val other = otherPanelIndex(panelIndex) ?: return
        clearOtherPanelDeletedSelection(panelIndex, deletedPaths)
        val otherPanel = provider.getPanel(other)
        if (otherPanel.path.isBlank()) return

        val preview = otherPanel.archivePreview
        if (preview != null) {
            if (!isCoveredByDeleted(preview.archivePath, deletedPaths)) return
            val fallback =
                sequenceOf(preview.originPath, File(preview.archivePath).parent)
                    .mapNotNull { it?.takeIf { path -> path.isNotBlank() } }
                    .firstOrNull { path -> File(path).isDirectory }
                    ?: return
            provider.updatePanel(other) { panel ->
                panel.copy(
                    path = fallback,
                    archivePreview = null,
                    selectedFiles = emptySet(),
                    swipeAnchorPath = null,
                    isMultiSelectMode = false,
                    lastOpenedPath = null,
                    isReturningFromArchiveFile = false,
                )
            }
            cache.remove(fallback)
            provider.loadFiles(other, fallback, silent = true)
            return
        }

        val refreshPath = nearestExistingPath(otherPanel.path, deletedPaths) ?: return
        if (refreshPath != otherPanel.path) {
            provider.updatePanel(other) { panel ->
                panel.copy(
                    path = refreshPath,
                    selectedFiles = emptySet(),
                    swipeAnchorPath = null,
                    isMultiSelectMode = false,
                    lastOpenedPath = null,
                )
            }
        }
        cache.remove(refreshPath)
        provider.loadFiles(other, refreshPath, silent = true)
    }

    fun createNewFolder(panelIndex: Int) {
        val panel = provider.getPanel(panelIndex)
        val basePath = if (panel.archivePreview != null) {
            val tmp = getTempDir()
            File(tmp, "fileharbor_work").absolutePath
        } else {
            panel.path
        }
        val newFolderName = "New Folder"
        var newPath = File(basePath, newFolderName)
        var counter = 1
        while (newPath.exists()) {
            newPath = File(basePath, "$newFolderName ($counter)")
            counter++
        }
        runCatching {
            newPath.mkdirs()
            refreshPanel(panelIndex)
        }
    }

    fun getSelectedFilesInfo(panelIndex: Int): Pair<Int, Long> {
        val panel = provider.getPanel(panelIndex)
        val selectedPaths = panel.selectedFiles
        if (selectedPaths.isEmpty()) return Pair(0, 0L)

        val files = when (panel.fileListState) {
            is FileListState.Success -> panel.fileListState.files
            else -> cache[panel.path] ?: emptyList()
        }

        var totalSize = 0L
        files.filter { it.path in selectedPaths }.forEach { file ->
            if (file.isDirectory) {
                totalSize += java.io.File(file.path).walkTopDown().sumOf { it.length() }
            } else {
                totalSize += file.size
            }
        }
        return Pair(selectedPaths.size, totalSize)
    }

    fun isPreviewableArchive(path: String): Boolean = ArchiveManager.isPreviewableArchive(File(path))

    fun isSplitZipSelection(panelIndex: Int): Boolean {
        val files = provider.getPanel(panelIndex).selectedFiles.map { File(it) }
        return ArchiveManager.isSplitZipSet(files)
    }

    private fun isFtpPath(path: String): Boolean = FtpPathUtils.isFtpPath(path)

    private suspend fun downloadFtpToTemp(ftpPath: String, onProgress: FtpProgressCallback? = null): File? {
        val repo = FtpFileResolver.repository ?: return null
        val mountId = FtpPathUtils.getMountId(ftpPath) ?: return null
        val remotePath = FtpPathUtils.getRemotePath(ftpPath)
        val mount = repo.getById(mountId) ?: return null
        val tempDir = File(getTempDir(), "ftp_transfer").apply { mkdirs() }
        return withContext(Dispatchers.IO) {
            val tempFile = File.createTempFile("transfer-", ".part", tempDir)
            try {
                RemoteFileManager.downloadFile(mount, remotePath, tempFile, onProgress = onProgress).getOrThrow()
                tempFile
            } catch (failure: Exception) {
                tempFile.delete()
                throw failure
            }
        }
    }

    private suspend fun uploadTempToFtp(
        localFile: File,
        targetFtpDir: String,
        remoteName: String = localFile.name,
        onProgress: FtpProgressCallback? = null
    ): Boolean {
        val repo = FtpFileResolver.repository ?: return false
        val mountId = FtpPathUtils.getMountId(targetFtpDir) ?: return false
        val mount = repo.getById(mountId) ?: return false
        val remoteDir = FtpPathUtils.getRemotePath(targetFtpDir).trimEnd('/')
        val remotePath = "$remoteDir/$remoteName"
        return withContext(Dispatchers.IO) {
            RemoteFileManager.uploadFile(mount, remotePath, localFile, onProgress).isSuccess
        }
    }

    private fun formatSpeed(bytesPerSecond: Long): String {
        return when {
            bytesPerSecond >= 1_048_576 -> String.format("%.1f MB/s", bytesPerSecond / 1_048_576.0)
            bytesPerSecond >= 1024 -> String.format("%.1f KB/s", bytesPerSecond / 1024.0)
            else -> "$bytesPerSecond B/s"
        }
    }

    private class TransferMeter(private val singleItem: Boolean) {
        val bytes = AtomicLong()
        val percent = AtomicInteger(-1)

        fun remoteProgress(): FtpProgressCallback {
            var previous = 0L
            return { transferred, total, _ ->
                if (transferred >= previous) bytes.addAndGet(transferred - previous)
                previous = transferred
                if (singleItem && total > 0) {
                    percent.set((transferred * 100.0 / total).toInt().coerceIn(0, 100))
                }
            }
        }
    }

    private suspend fun withTransferProgress(singleItem: Boolean, transfer: suspend (TransferMeter) -> Unit) =
        coroutineScope {
            val meter = TransferMeter(singleItem)
            val reporter = launch {
                var previous = 0L
                var lastTime = System.nanoTime()
                while (true) {
                    delay(350)
                    val now = System.nanoTime()
                    val bytes = meter.bytes.get()
                    if (bytes != previous || bytes > 0) {
                        val speed = (bytes - previous) * 1_000_000_000.0 / (now - lastTime).coerceAtLeast(1)
                        provider.updateFileLoading(meter.percent.get(), formatSpeed(speed.toLong()))
                    }
                    previous = bytes
                    lastTime = now
                }
            }
            try {
                transfer(meter)
            } finally {
                try {
                    reporter.cancelAndJoin()
                } finally {
                    provider.hideFileLoading()
                }
            }
        }

    /**
     * 统一的单文件传输：复制与移动共用 FTP/本地四种组合的传输逻辑，
     * 仅通过 [deleteSource] 区分——为 true 时在本地→FTP 分支额外删除源文件（移动语义）。
     */
    private suspend fun transferSingleFile(
        sourcePath: String,
        targetDirectoryPath: String,
        deleteSource: Boolean,
        meter: TransferMeter,
        resolveConflict: LocalConflictResolver,
    ) {
        val name = sourcePath.substringAfterLast('/')
        when {
            isFtpPath(sourcePath) && isFtpPath(targetDirectoryPath) -> {
                val temp = downloadFtpToTemp(sourcePath, meter.remoteProgress())
                    ?: throw IOException(getString(Res.string.transfer_remote_download_failed))
                try {
                    if (!uploadTempToFtp(temp, targetDirectoryPath, remoteName = name, onProgress = meter.remoteProgress())) {
                        throw IOException(getString(Res.string.transfer_remote_upload_failed))
                    }
                } finally {
                    temp.delete()
                }
            }
            isFtpPath(sourcePath) && !isFtpPath(targetDirectoryPath) -> {
                val temp = downloadFtpToTemp(sourcePath, meter.remoteProgress())
                    ?: throw IOException(getString(Res.string.transfer_remote_download_failed))
                val targetFile = File(targetDirectoryPath, name)
                try {
                    FileUtils.copyFileContent(temp, targetFile)
                } finally {
                    temp.delete()
                }
            }
            !isFtpPath(sourcePath) && isFtpPath(targetDirectoryPath) -> {
                uploadTempToFtp(File(sourcePath), targetDirectoryPath, onProgress = meter.remoteProgress())
                    .takeIf { it } ?: throw IOException(getString(Res.string.transfer_remote_upload_failed))
                if (deleteSource) File(sourcePath).delete()
            }
            else -> {
                if (deleteSource) {
                    FileUtils.moveFile(File(sourcePath), File(targetDirectoryPath), localCopySlots, resolveConflict) { meter.bytes.addAndGet(it) }
                } else {
                    FileUtils.copyFile(File(sourcePath), File(targetDirectoryPath), localCopySlots, resolveConflict) { meter.bytes.addAndGet(it) }
                }
            }
        }
    }

    /** 计算批量删除的 (数量, 总大小)；无选中时返回 null，由 UI 决定是否弹确认框。 */
    fun requestBatchDelete(panelIndex: Int): Pair<Int, Long>? {
        val info = getSelectedFilesInfo(panelIndex)
        return if (info.first > 0) info else null
    }

    fun confirmBatchDelete(panelIndex: Int) {
        deleteSelectedFiles(panelIndex)
    }

    fun cancelBatchDelete() {
        // 对话框关闭由 UI 层重置
    }

    fun cancelDelete() {
        _deleteCancelled.value = true
    }

    private val _deleteCancelled = MutableStateFlow(false)

    /**
     * 逐个删除文件并通过通用加载弹窗汇报进度，支持中途取消。
     * 不负责刷新面板与提示，交由调用方处理。
     */
    private suspend fun deleteItemsWithProgress(panelIndex: Int, paths: List<String>): DeleteResult {
        if (paths.isEmpty()) return DeleteResult(emptyList(), 0, false)
        _deleteCancelled.value = false

        // SAF 与本地 File 可能混在同一批选中里，必须都删，不能只走一侧
        data class DeleteWork(val label: String, val delete: () -> Boolean)
        val works = ArrayList<DeleteWork>()
        for (p in paths) {
            if (isSafPath(p)) {
                works.add(DeleteWork(safDisplayName(p)) { deleteSafPath(p) })
            } else {
                val f = File(p)
                val files = if (f.isDirectory) f.walkBottomUp().toList() else listOf(f)
                files.forEach { file ->
                    works.add(
                        DeleteWork(file.name) {
                            file.delete() || !file.exists()
                        },
                    )
                }
            }
        }

        val total = works.size
        val step = max(1, total / 100)
        provider.showFileLoading(
            title = getString(Res.string.delete_progress_title),
            message =
                if (paths.size == 1) {
                    if (isSafPath(paths.first())) safDisplayName(paths.first())
                    else paths.first().substringAfterLast('/')
                } else {
                    getString(Res.string.delete_loading_message, paths.size)
                },
            progress = 0,
            cancellable = true,
            cancelLabel = getString(Res.string.cancel),
        ) { _deleteCancelled.value = true }

        val failures = mutableListOf<String>()
        var done = 0
        for (work in works) {
            if (_deleteCancelled.value) break
            if (!work.delete()) failures.add(work.label)
            done++
            if (done % step == 0 || done == total) {
                provider.updateFileLoading(progress = done * 100 / total.coerceAtLeast(1))
            }
        }
        provider.hideFileLoading()
        return DeleteResult(failures, done, _deleteCancelled.value)
    }

    private data class DeleteResult(
        val failures: List<String>,
        val processed: Int,
        val cancelled: Boolean
    )

    fun deleteSelectedFiles(panelIndex: Int) {
        scope.launch(Dispatchers.IO) {
            val panel = provider.getPanel(panelIndex)
            val paths = panel.selectedFiles.toList()
            val selectedCount = paths.size
            if (selectedCount == 0) return@launch
            val result = deleteItemsWithProgress(panelIndex, paths)
            cache.remove(panel.path)
            provider.updatePanel(panelIndex) {
                it.copy(selectedFiles = emptySet(), swipeAnchorPath = null, isMultiSelectMode = false)
            }
            provider.loadFiles(panelIndex, panel.path)
            val deleted = result.processed - result.failures.size
            if (deleted > 0) refreshOtherPanelAfterDelete(panelIndex, paths)
            when {
                result.failures.isEmpty() -> provider.toastState.show(getString(Res.string.delete_success, selectedCount))
                result.cancelled -> provider.toastState.show(
                    getString(Res.string.delete_cancelled, deleted, result.failures.size)
                )
                else -> provider.toastState.show(
                    getString(Res.string.delete_failed_multi, result.failures.size, result.failures.joinToString("、"))
                )
            }
        }
    }

    fun deleteFile(panelIndex: Int, path: String) {
        scope.launch(Dispatchers.IO) {
            val panel = provider.getPanel(panelIndex)
            val name = if (isSafPath(path)) safDisplayName(path) else File(path).name
            val result = deleteItemsWithProgress(panelIndex, listOf(path))
            cache.remove(panel.path)
            provider.updatePanel(panelIndex) {
                val selectedFiles = it.selectedFiles - path
                it.copy(
                    selectedFiles = selectedFiles,
                    swipeAnchorPath = it.swipeAnchorPath.takeIf { anchor -> anchor != path && selectedFiles.isNotEmpty() },
                    isMultiSelectMode = selectedFiles.isNotEmpty()
                )
            }
            provider.loadFiles(panelIndex, panel.path)
            val deleted = result.processed - result.failures.size
            if (deleted > 0) refreshOtherPanelAfterDelete(panelIndex, listOf(path))
            if (result.failures.isEmpty()) {
                provider.toastState.show(getString(Res.string.delete_success_single))
            } else {
                provider.toastState.show(
                    getString(Res.string.delete_failed_single, name, result.failures.first())
                )
            }
        }
    }

    fun batchRenameFiles(panelIndex: Int, template: String) {
        if (template.isBlank()) return
        scope.launch(Dispatchers.IO) {
            val panel = provider.getPanel(panelIndex)
            val files = when (panel.fileListState) {
                is FileListState.Success -> panel.fileListState.files
                else -> cache[panel.path] ?: emptyList()
            }
            val selectedFiles = files.filter { it.path in panel.selectedFiles }
            val failures = selectedFiles.mapIndexedNotNull { index, fileInfo ->
                val file = File(fileInfo.path)
                val stem = file.nameWithoutExtension
                val ext = file.extension
                val newName = template
                    .replace("{S}", stem)
                    .replace("{Index}", (index + 1).toString())
                    .replace("{P}", ext)
                if (newName == file.name) return@mapIndexedNotNull null
                val target = File(file.parentFile, newName)
                when {
                    target.exists() && target.absolutePath != file.absolutePath ->
                        getString(Res.string.rename_target_exists, file.name, newName)
                    !file.renameTo(target) -> file.name
                    else -> null
                }
            }

            cache.remove(panel.path)
            provider.updatePanel(panelIndex) {
                it.copy(selectedFiles = emptySet(), swipeAnchorPath = null, isMultiSelectMode = false)
            }
            provider.loadFiles(panelIndex, panel.path)

            failures.takeIf { it.isNotEmpty() }?.let {
                provider.toastState.show(getString(Res.string.rename_failed_multi, it.size, it.joinToString("、")))
            }
        }
    }

    fun renameFile(panelIndex: Int, path: String, newName: String) {
        val trimmedName = newName.trim()
        if (trimmedName.isBlank()) return

        scope.launch(Dispatchers.IO) {
            val panel = provider.getPanel(panelIndex)
            if (isSafPath(path)) {
                val newPath =
                    renameSafPath(path, trimmedName) ?: return@launch
                cache.remove(panel.path)
                provider.updatePanel(panelIndex) {
                    it.copy(
                        selectedFiles = it.selectedFiles - path + newPath,
                        swipeAnchorPath = if (it.swipeAnchorPath == path) newPath else it.swipeAnchorPath,
                    )
                }
                provider.loadFiles(panelIndex, panel.path)
                return@launch
            }
            val file = File(path)
            val target = File(file.parentFile, trimmedName)
            if (target.exists() || file.name == trimmedName) return@launch

            runCatching { file.renameTo(target) }
                .takeIf { it.getOrNull() == true }
                ?.also {
                    cache.remove(panel.path)
                    provider.updatePanel(panelIndex) {
                        it.copy(
                            selectedFiles = it.selectedFiles - path + target.absolutePath,
                            swipeAnchorPath = if (it.swipeAnchorPath == path) target.absolutePath else it.swipeAnchorPath
                        )
                    }
                    provider.loadFiles(panelIndex, panel.path)
                }
        }
    }

    fun copyFileToOtherPanel(panelIndex: Int, path: String) {
        val otherIndex = 1 - panelIndex
        val targetPath = provider.getPanel(otherIndex).path
        copyFileToPath(panelIndex, path, targetPath, extraRefreshPanelIndex = otherIndex)
    }

    fun moveFileToOtherPanel(panelIndex: Int, path: String) {
        val otherIndex = 1 - panelIndex
        val targetPath = provider.getPanel(otherIndex).path
        moveFileToPath(panelIndex, path, targetPath, extraRefreshPanelIndex = otherIndex)
    }

    fun copySelectionToOtherPanel(panelIndex: Int) {
        val otherIndex = 1 - panelIndex
        val targetPath = provider.getPanel(otherIndex).path
        copySelectionToPath(panelIndex, targetPath, extraRefreshPanelIndex = otherIndex)
    }

    fun moveSelectionToOtherPanel(panelIndex: Int) {
        val otherIndex = 1 - panelIndex
        val targetPath = provider.getPanel(otherIndex).path
        moveSelectionToPath(panelIndex, targetPath, extraRefreshPanelIndex = otherIndex)
    }

    /**
     * 批量传输的统一实现：复制与移动的加载/循环/刷新/提示脚手架完全一致，
     * 仅通过 [isCopy] 决定删除源（移动）以及提示文案；[selectionTransform] 用于移动后更新选择态。
     */
    /**
     * 批量复制/移动时的并发度。单文件无需并发；多文件（尤其 FTP 多小文件）用有界并发提升吞吐，
     * 同时避免打满磁盘 IO 或 FTP 连接。本地单盘若并发无收益会自然退化为接近串行。
     */
    private val copyConcurrency = 4
    private val localCopySlots = Semaphore(copyConcurrency)

    private fun transferBatch(
        panelIndex: Int,
        targetDirectoryPath: String,
        paths: List<String>,
        isCopy: Boolean,
        extraRefreshPanelIndex: Int? = null,
        selectionTransform: ((PanelState) -> PanelState)? = null,
    ) {
        if (paths.isEmpty()) return
        scope.launch(Dispatchers.IO) {
            val panel = provider.getPanel(panelIndex)
            val direction = transferDirection(paths.first(), targetDirectoryPath)
            val labels = transferProgressCopy(direction, isCopy)
            val loadingTitle = getString(labels.running)
            val loadingMessage = if (paths.size == 1) paths.first().substringAfterLast('/')
            else getString(Res.string.transfer_files_count, paths.size)
            provider.showFileLoading(title = loadingTitle, message = loadingMessage)
            val skipped = AtomicInteger()
            val resolveConflict = conflictResolver(coroutineContext[Job]!!, skipped)
            val failures = mutableListOf<String>()
            var singleError: Throwable? = null
            val lock = Any()
            val concurrency = if (paths.size <= 1) 1 else copyConcurrency
            val sem = Semaphore(concurrency)
            try {
                withTransferProgress(singleItem = paths.size == 1) { meter ->
                    coroutineScope {
                        paths.groupBy { it.substringAfterLast('/') }.values.forEach { matchingNames ->
                            launch {
                                sem.withPermit {
                                    for (path in matchingNames) {
                                        try {
                                            transferSingleFile(path, targetDirectoryPath, deleteSource = !isCopy, meter = meter, resolveConflict = resolveConflict)
                                        } catch (cancelled: CancellationException) {
                                            throw cancelled
                                        } catch (failure: Exception) {
                                            synchronized(lock) {
                                                if (paths.size == 1) singleError = failure
                                                failures.add("${path.substringAfterLast('/')} (${failure.message})")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } catch (cancelled: CancellationException) {
                cache.remove(panel.path)
                cache.remove(targetDirectoryPath)
                provider.reloadFiles(panelIndex, panel.path)
                extraRefreshPanelIndex?.let { provider.reloadFiles(it, targetDirectoryPath) }
                throw cancelled
            }
            cache.remove(panel.path)
            cache.remove(targetDirectoryPath)
            selectionTransform?.let { provider.updatePanel(panelIndex, it) }
            provider.reloadFiles(panelIndex, panel.path)
            extraRefreshPanelIndex?.let { provider.reloadFiles(it, targetDirectoryPath) }
            val failedPrefix = getString(labels.failed)
            provider.toastState.show(
                if (failures.isEmpty() && skipped.get() > 0) {
                    getString(Res.string.transfer_conflict_skipped_count, skipped.get())
                } else if (failures.isEmpty()) {
                    getString(labels.done)
                } else if (paths.size == 1 && singleError != null) {
                    getString(Res.string.transfer_failed_single, failedPrefix, singleError!!.message ?: "")
                } else {
                    getString(Res.string.transfer_failed_multi, failures.size, failedPrefix, failures.joinToString("、"))
                }
            )
        }
    }

    fun copyFileToPath(
        panelIndex: Int,
        path: String,
        targetDirectoryPath: String,
        extraRefreshPanelIndex: Int? = null
    ) {
        transferBatch(panelIndex, targetDirectoryPath, listOf(path), isCopy = true, extraRefreshPanelIndex = extraRefreshPanelIndex)
    }

    fun moveFileToPath(
        panelIndex: Int,
        path: String,
        targetDirectoryPath: String,
        extraRefreshPanelIndex: Int? = null
    ) {
        transferBatch(panelIndex, targetDirectoryPath, listOf(path), isCopy = false, extraRefreshPanelIndex = extraRefreshPanelIndex) { st ->
            val remaining = st.selectedFiles - path
            st.copy(
                selectedFiles = remaining,
                swipeAnchorPath = st.swipeAnchorPath.takeIf { anchor -> anchor != path && remaining.isNotEmpty() }
            )
        }
    }

    fun copySelectionToPath(
        panelIndex: Int,
        targetDirectoryPath: String,
        extraRefreshPanelIndex: Int? = null
    ) {
        val paths = provider.getPanel(panelIndex).selectedFiles.toList()
        transferBatch(panelIndex, targetDirectoryPath, paths, isCopy = true, extraRefreshPanelIndex = extraRefreshPanelIndex)
    }

    fun moveSelectionToPath(
        panelIndex: Int,
        targetDirectoryPath: String,
        extraRefreshPanelIndex: Int? = null
    ) {
        val paths = provider.getPanel(panelIndex).selectedFiles.toList()
        transferBatch(panelIndex, targetDirectoryPath, paths, isCopy = false, extraRefreshPanelIndex = extraRefreshPanelIndex) {
            it.copy(selectedFiles = emptySet(), swipeAnchorPath = null, isMultiSelectMode = false)
        }
    }

    fun dropFilesOntoPanel(
        targetPanelIndex: Int,
        paths: List<String>,
        isCopy: Boolean,
        sourcePanelIndex: Int?,
    ) {
        val targetPanel = provider.getPanel(targetPanelIndex)
        if (targetPanel.archivePreview != null) return
        dropFilesToPath(targetPanelIndex, targetPanel.path, paths, isCopy, sourcePanelIndex)
    }

    fun dropFilesToPath(
        targetPanelIndex: Int,
        targetDirectoryPath: String,
        paths: List<String>,
        isCopy: Boolean,
        sourcePanelIndex: Int?,
    ) {
        if (paths.isEmpty()) return

        val targetPanel = provider.getPanel(targetPanelIndex)
        if (targetPanel.archivePreview != null) return

        val isFtpTarget = isFtpPath(targetDirectoryPath)
        if (!isFtpTarget && !File(targetDirectoryPath).isDirectory) return

    val normTarget = targetDirectoryPath.trimEnd('/')
    val effectivePaths = paths.filter { path ->
        val p = path.trimEnd('/')
        p.substringBeforeLast('/', "") != normTarget &&
            p != normTarget &&
            !normTarget.startsWith("$p/")
    }
        if (effectivePaths.isEmpty()) return

        scope.launch(Dispatchers.IO) {
            val direction = transferDirection(effectivePaths.first(), targetDirectoryPath)
            val labels = transferProgressCopy(direction, isCopy)
            provider.showFileLoading(
                title = getString(labels.running),
                message = getString(Res.string.transfer_files_count, effectivePaths.size)
            )
            val skipped = AtomicInteger()
            val resolveConflict = conflictResolver(coroutineContext[Job]!!, skipped)
            val failures = mutableListOf<String>()
            try {
                withTransferProgress(singleItem = effectivePaths.size == 1) { meter ->
                    for (path in effectivePaths) {
                        try {
                            transferSingleFile(path, targetDirectoryPath, deleteSource = !isCopy, meter = meter, resolveConflict = resolveConflict)
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (failure: Exception) {
                            failures.add("${path.substringAfterLast('/')} (${failure.message})")
                        }
                    }
                }
            } catch (cancelled: CancellationException) {
                cache.remove(targetDirectoryPath)
                provider.reloadFiles(targetPanelIndex, targetPanel.path)
                sourcePanelIndex?.let { index ->
                    val sourcePanel = provider.getPanel(index)
                    cache.remove(sourcePanel.path)
                    provider.reloadFiles(index, sourcePanel.path)
                }
                throw cancelled
            }
            provider.cache().remove(targetDirectoryPath)
            // 仅刷新目标面板当前所在目录（落点的父目录），不进入/打开被拖入的目标目录
            provider.reloadFiles(targetPanelIndex, targetPanel.path)

            if (sourcePanelIndex != null) {
                val sourcePanel = provider.getPanel(sourcePanelIndex)
                cache.remove(sourcePanel.path)
                provider.updatePanel(sourcePanelIndex) {
                    it.copy(
                        selectedFiles = it.selectedFiles - effectivePaths.toSet(),
                        swipeAnchorPath = if (it.swipeAnchorPath in effectivePaths) null else it.swipeAnchorPath,
                    )
                }
                provider.reloadFiles(sourcePanelIndex, sourcePanel.path)
            }

            val dirName = normTarget.substringAfterLast('/').ifEmpty { normTarget }
            val failedPrefix = getString(labels.failed)
            provider.toastState.show(
                if (failures.isEmpty() && skipped.get() > 0) {
                    getString(Res.string.transfer_conflict_skipped_count, skipped.get())
                } else if (failures.isEmpty()) {
                    when (direction) {
                        TransferDirection.Upload -> getString(labels.done)
                        TransferDirection.Download -> getString(labels.done)
                        else ->
                            if (isCopy) getString(Res.string.toast_copied_to, dirName)
                            else getString(Res.string.toast_moved_to, dirName)
                    }
                } else {
                    getString(Res.string.transfer_failed_multi, failures.size, failedPrefix, failures.joinToString("、"))
                }
            )
        }
    }

    fun refreshPanelAfterExternalMove(panelIndex: Int, movedPaths: List<String>) {
        val panel = provider.getPanel(panelIndex)
        cache.remove(panel.path)
        val moved = movedPaths.toSet()
        provider.updatePanel(panelIndex) {
            val remaining = it.selectedFiles - moved
            it.copy(
                selectedFiles = remaining,
                isMultiSelectMode = it.isMultiSelectMode && remaining.isNotEmpty(),
                swipeAnchorPath = it.swipeAnchorPath?.takeIf { anchor -> remaining.isNotEmpty() && anchor !in moved },
            )
        }
        provider.reloadFiles(panelIndex, panel.path)
    }

    fun dropFilesOntoArchive(
        targetPanelIndex: Int,
        archivePath: String,
        paths: List<String>,
    ) {
        if (paths.isEmpty()) return

        val archiveFile = File(archivePath)
        if (!FileTypeUtils.isZipWritableArchive(archiveFile)) {
            scope.launch { provider.toastState.show(getString(Res.string.archive_add_unsupported_format)) }
            return
        }

        scope.launch(Dispatchers.IO) {
            val sources = paths.mapNotNull { path ->
                File(path).takeIf { it.exists() }
            }
            if (sources.isEmpty()) {
                provider.toastState.show(getString(Res.string.archive_add_no_files))
                return@launch
            }

            val result = runCatching {
                ArchiveManager.addFilesToArchive(archiveFile, sources)
            }

            val panel = provider.getPanel(targetPanelIndex)
            cache.remove(panel.path)
            provider.reloadFiles(targetPanelIndex, panel.path)

            provider.toastState.show(
                result.fold(
                    { getString(Res.string.archive_added_to, sources.size, archiveFile.name) },
                    { getString(Res.string.archive_add_failed, it.message ?: "") },
                )
            )
        }
    }
}
