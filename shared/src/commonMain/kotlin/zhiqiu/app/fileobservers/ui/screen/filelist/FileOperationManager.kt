package zhiqiu.app.fileobservers.ui.screen.filelist

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import zhiqiu.app.fileobservers.core.archive.ArchiveManager
import zhiqiu.app.fileobservers.core.ftp.FtpClientManager
import zhiqiu.app.fileobservers.core.ftp.FtpFileResolver
import zhiqiu.app.fileobservers.core.ftp.FtpProgressCallback
import zhiqiu.app.fileobservers.core.util.FileTypeUtils
import zhiqiu.app.fileobservers.core.util.FileUtils
import zhiqiu.app.fileobservers.core.util.FtpPathUtils
import zhiqiu.app.fileobservers.domain.model.FileInfo
import zhiqiu.app.fileobservers.domain.model.FileListState
import zhiqiu.app.fileobservers.getTempDir
import java.io.File
import java.io.IOException

internal class FileOperationManager(
    private val scope: CoroutineScope,
    private val provider: PanelContextProvider,
) {
    private val _batchDeleteRequest = MutableStateFlow<Pair<Int, Pair<Int, Long>>?>(null)
    val batchDeleteRequest: StateFlow<Pair<Int, Pair<Int, Long>>?> = _batchDeleteRequest.asStateFlow()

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

    fun createNewFolder(panelIndex: Int) {
        val panel = provider.getPanel(panelIndex)
        val basePath = if (panel.archivePreview != null) {
            val tmp = getTempDir()
            File(tmp, "fileobservers_work").absolutePath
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
        val name = ftpPath.substringAfterLast('/').takeIf { it.isNotBlank() } ?: "ftp_file"
        val hash = ftpPath.hashCode().toString(16).padStart(8, '0')
        val tempDir = File(getTempDir(), "ftp_transfer").apply { mkdirs() }
        val tempFile = File(tempDir, "${hash}_$name")
        return withContext(Dispatchers.IO) {
            FtpClientManager.downloadFile(mount, remotePath, tempFile, onProgress = onProgress)
                .map { tempFile }
                .getOrNull()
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
            FtpClientManager.uploadFile(mount, remotePath, localFile, onProgress).isSuccess
        }
    }

    private fun formatSpeed(bytesPerSecond: Long): String {
        return when {
            bytesPerSecond >= 1_048_576 -> String.format("%.1f MB/s", bytesPerSecond / 1_048_576.0)
            bytesPerSecond >= 1024 -> String.format("%.1f KB/s", bytesPerSecond / 1024.0)
            else -> "$bytesPerSecond B/s"
        }
    }

    private fun ftpProgressHandler(name: String): FtpProgressCallback {
        return { bytesRead, totalBytes, speed ->
            val progress = if (totalBytes > 0) (bytesRead * 100 / totalBytes).toInt() else -1
            provider.updateFileLoading(progress, formatSpeed(speed))
        }
    }

    private suspend fun copySingleFile(sourcePath: String, targetDirectoryPath: String) {
        val name = sourcePath.substringAfterLast('/')
        when {
            isFtpPath(sourcePath) && isFtpPath(targetDirectoryPath) -> {
                val temp = downloadFtpToTemp(sourcePath, ftpProgressHandler(name))
                    ?: throw IOException("FTP 下载失败")
                uploadTempToFtp(temp, targetDirectoryPath, remoteName = name).also { temp.delete() }
                    .takeIf { it } ?: throw IOException("FTP 上传失败")
            }
            isFtpPath(sourcePath) && !isFtpPath(targetDirectoryPath) -> {
                val temp = downloadFtpToTemp(sourcePath, ftpProgressHandler(name))
                    ?: throw IOException("FTP 下载失败")
                val targetFile = File(targetDirectoryPath, name)
                targetFile.parentFile?.mkdirs()
                temp.copyTo(targetFile, overwrite = true)
                temp.delete()
            }
            !isFtpPath(sourcePath) && isFtpPath(targetDirectoryPath) -> {
                uploadTempToFtp(File(sourcePath), targetDirectoryPath, onProgress = ftpProgressHandler(name))
                    .takeIf { it } ?: throw IOException("FTP 上传失败")
            }
            else -> FileUtils.copyFile(File(sourcePath), File(targetDirectoryPath))
        }
    }

    private suspend fun moveSingleFile(sourcePath: String, targetDirectoryPath: String) {
        val name = sourcePath.substringAfterLast('/')
        when {
            isFtpPath(sourcePath) && isFtpPath(targetDirectoryPath) -> {
                val temp = downloadFtpToTemp(sourcePath, ftpProgressHandler(name))
                    ?: throw IOException("FTP 下载失败")
                uploadTempToFtp(temp, targetDirectoryPath, remoteName = name).also { temp.delete() }
                    .takeIf { it } ?: throw IOException("FTP 上传失败")
            }
            isFtpPath(sourcePath) && !isFtpPath(targetDirectoryPath) -> {
                val temp = downloadFtpToTemp(sourcePath, ftpProgressHandler(name))
                    ?: throw IOException("FTP 下载失败")
                val targetFile = File(targetDirectoryPath, name)
                targetFile.parentFile?.mkdirs()
                temp.copyTo(targetFile, overwrite = true)
                temp.delete()
            }
            !isFtpPath(sourcePath) && isFtpPath(targetDirectoryPath) -> {
                val file = File(sourcePath)
                uploadTempToFtp(file, targetDirectoryPath, onProgress = ftpProgressHandler(name))
                    .takeIf { it } ?: throw IOException("FTP 上传失败")
                file.delete()
            }
            else -> FileUtils.moveFile(File(sourcePath), File(targetDirectoryPath))
        }
    }

    fun requestBatchDelete(panelIndex: Int) {
        val info = getSelectedFilesInfo(panelIndex)
        if (info.first > 0) {
            _batchDeleteRequest.value = Pair(panelIndex, info)
        }
    }

    fun confirmBatchDelete() {
        val request = _batchDeleteRequest.value ?: return
        _batchDeleteRequest.value = null
        deleteSelectedFiles(request.first)
    }

    fun cancelBatchDelete() {
        _batchDeleteRequest.value = null
    }

    fun deleteSelectedFiles(panelIndex: Int) {
        scope.launch(Dispatchers.IO) {
            val panel = provider.getPanel(panelIndex)
            val failures = panel.selectedFiles.mapNotNull { path ->
                val name = File(path).name
                runCatching {
                    require(File(path).exists()) { "文件不存在" }
                    val file = File(path)
                    val success = if (file.isDirectory) file.deleteRecursively() else file.delete()
                    require(success) { diagnoseDeleteFailure(file) }
                }.exceptionOrNull()?.let { "$name (${it.message})" }
            }
            cache.remove(panel.path)
            provider.updatePanel(panelIndex) {
                it.copy(selectedFiles = emptySet(), swipeAnchorPath = null, isMultiSelectMode = false)
            }
            provider.loadFiles(panelIndex, panel.path)
            failures.takeIf { it.isNotEmpty() }?.let {
                provider.showSnackbar("${it.size} 个文件删除失败：${it.joinToString("、")}")
            }
        }
    }

    fun deleteFile(panelIndex: Int, path: String) {
        scope.launch(Dispatchers.IO) {
            val panel = provider.getPanel(panelIndex)
            val file = File(path)
            val name = file.name
            val result = runCatching {
                val file = File(path)
                require(file.exists()) { "文件不存在" }
                if (file.isDirectory) file.deleteRecursively() else file.delete()
            }
            result.onFailure { e ->
                provider.showSnackbar("删除失败：$name (${e.message})")
                return@launch
            }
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
        }
    }

    private fun diagnoseDeleteFailure(file: File): String {
        val reasons = mutableListOf<String>()
        if (!file.exists()) reasons += "File does not exist"
        if (file.isDirectory) {
            val children = file.listFiles()
            if (children != null && children.isNotEmpty()) reasons += "Directory not empty (${children.size} items)"
        }
        if (!file.canWrite()) reasons += "No write permission"
        if (!file.canRead()) reasons += "No read permission"
        if (file.isHidden) reasons += "Hidden file"
        if (reasons.isEmpty()) reasons += "Unknown reason (may be in use)"
        return reasons.joinToString(", ")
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
                        "${file.name} → $newName (目标已存在)"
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
                provider.showSnackbar("${it.size} 个文件重命名失败：${it.joinToString("、")}")
            }
        }
    }

    fun renameFile(panelIndex: Int, path: String, newName: String) {
        val trimmedName = newName.trim()
        if (trimmedName.isBlank()) return

        scope.launch(Dispatchers.IO) {
            val panel = provider.getPanel(panelIndex)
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

    fun copyFileToPath(
        panelIndex: Int,
        path: String,
        targetDirectoryPath: String,
        extraRefreshPanelIndex: Int? = null
    ) {
        val panel = provider.getPanel(panelIndex)
        val name = path.substringAfterLast('/')
        scope.launch(Dispatchers.IO) {
            provider.showFileLoading(title = "复制中", message = name)
            val result = runCatching { copySingleFile(path, targetDirectoryPath) }
            provider.hideFileLoading()
            provider.cache().remove(targetDirectoryPath)
            provider.cache().remove(panel.path)
            provider.reloadFiles(panelIndex, panel.path)
            extraRefreshPanelIndex?.let { provider.reloadFiles(it, targetDirectoryPath) }
            provider.showSnackbar(result.fold({ "复制完成" }, { "复制失败：${it.message}" }))
        }
    }

    fun moveFileToOtherPanel(panelIndex: Int, path: String) {
        val otherIndex = 1 - panelIndex
        val targetPath = provider.getPanel(otherIndex).path
        moveFileToPath(panelIndex, path, targetPath, extraRefreshPanelIndex = otherIndex)
    }

    fun moveFileToPath(
        panelIndex: Int,
        path: String,
        targetDirectoryPath: String,
        extraRefreshPanelIndex: Int? = null
    ) {
        val panel = provider.getPanel(panelIndex)
        val name = path.substringAfterLast('/')
        scope.launch(Dispatchers.IO) {
            provider.showFileLoading(title = "移动中", message = name)
            val result = runCatching { moveSingleFile(path, targetDirectoryPath) }
            provider.hideFileLoading()
            cache.remove(panel.path)
            cache.remove(targetDirectoryPath)
            provider.updatePanel(panelIndex) {
                it.copy(
                    selectedFiles = it.selectedFiles - path,
                    swipeAnchorPath = if (it.swipeAnchorPath == path) null else it.swipeAnchorPath
                )
            }
            provider.reloadFiles(panelIndex, panel.path)
            extraRefreshPanelIndex?.let { provider.reloadFiles(it, targetDirectoryPath) }
            provider.showSnackbar(result.fold({ "移动完成" }, { "移动失败：${it.message}" }))
        }
    }

    fun copySelectionToOtherPanel(panelIndex: Int) {
        val otherIndex = 1 - panelIndex
        val targetPath = provider.getPanel(otherIndex).path
        copySelectionToPath(panelIndex, targetPath, extraRefreshPanelIndex = otherIndex)
    }

    fun copySelectionToPath(
        panelIndex: Int,
        targetDirectoryPath: String,
        extraRefreshPanelIndex: Int? = null
    ) {
        val panel = provider.getPanel(panelIndex)
        val paths = panel.selectedFiles.toList()
        if (paths.isEmpty()) return

        scope.launch(Dispatchers.IO) {
            provider.showFileLoading(title = "复制中", message = "${paths.size} 个文件")
            val failures = mutableListOf<String>()
            paths.forEach { path ->
                val name = path.substringAfterLast('/')
                runCatching { copySingleFile(path, targetDirectoryPath) }
                    .exceptionOrNull()?.let { failures.add("$name (${it.message})") }
            }
            provider.hideFileLoading()
            provider.cache().remove(targetDirectoryPath)
            provider.cache().remove(panel.path)
            provider.reloadFiles(panelIndex, panel.path)
            extraRefreshPanelIndex?.let { provider.reloadFiles(it, targetDirectoryPath) }
            provider.showSnackbar(if (failures.isEmpty()) {
                "复制完成"
            } else {
                "${failures.size} 个文件复制失败：${failures.joinToString("、")}"
            })
        }
    }

    fun moveSelectionToOtherPanel(panelIndex: Int) {
        val otherIndex = 1 - panelIndex
        val targetPath = provider.getPanel(otherIndex).path
        moveSelectionToPath(panelIndex, targetPath, extraRefreshPanelIndex = otherIndex)
    }

    fun moveSelectionToPath(
        panelIndex: Int,
        targetDirectoryPath: String,
        extraRefreshPanelIndex: Int? = null
    ) {
        val panel = provider.getPanel(panelIndex)
        val paths = panel.selectedFiles.toList()
        if (paths.isEmpty()) return

        scope.launch(Dispatchers.IO) {
            provider.showFileLoading(title = "移动中", message = "${paths.size} 个文件")
            val failures = mutableListOf<String>()
            paths.forEach { path ->
                val name = path.substringAfterLast('/')
                runCatching { moveSingleFile(path, targetDirectoryPath) }
                    .exceptionOrNull()?.let { failures.add("$name (${it.message})") }
            }
            provider.hideFileLoading()
            cache.remove(panel.path)
            cache.remove(targetDirectoryPath)
            provider.updatePanel(panelIndex) {
                it.copy(selectedFiles = emptySet(), swipeAnchorPath = null, isMultiSelectMode = false)
            }
            provider.reloadFiles(panelIndex, panel.path)
            extraRefreshPanelIndex?.let { provider.reloadFiles(it, targetDirectoryPath) }
            provider.showSnackbar(failures.takeIf { it.isNotEmpty() }?.let {
                "${it.size} 个文件移动失败：${failures.joinToString("、")}"
            } ?: "移动完成")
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

        val effectivePaths = paths.filter { path ->
            path.substringBeforeLast('/', "") != targetDirectoryPath.trimEnd('/')
        }
        if (effectivePaths.isEmpty()) return

        scope.launch(Dispatchers.IO) {
            provider.showFileLoading(title = if (isCopy) "复制中" else "移动中", message = "${effectivePaths.size} 个文件")
            val failures = mutableListOf<String>()
            effectivePaths.forEach { path ->
                val name = path.substringAfterLast('/')
                val result = runCatching {
                    if (isCopy) {
                        copySingleFile(path, targetDirectoryPath)
                    } else {
                        moveSingleFile(path, targetDirectoryPath)
                    }
                }
                if (result.isFailure) {
                    failures.add("$name (${result.exceptionOrNull()?.message})")
                }
            }
            provider.hideFileLoading()

            provider.cache().remove(targetDirectoryPath)
            provider.reloadFiles(targetPanelIndex, targetDirectoryPath)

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

            val actionLabel = if (isCopy) "复制" else "移动"
            provider.showSnackbar(
                if (failures.isEmpty()) {
                    "$actionLabel 完成"
                } else {
                    "${failures.size} 个文件${actionLabel}失败：${failures.joinToString("、")}"
                }
            )
        }
    }

    fun refreshPanelAfterExternalMove(panelIndex: Int, movedPaths: List<String>) {
        val panel = provider.getPanel(panelIndex)
        cache.remove(panel.path)
        provider.updatePanel(panelIndex) {
            it.copy(
                selectedFiles = it.selectedFiles - movedPaths.toSet(),
                swipeAnchorPath = if (it.swipeAnchorPath in movedPaths) null else it.swipeAnchorPath,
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
            provider.showSnackbar("暂不支持写入该压缩包格式")
            return
        }

        scope.launch(Dispatchers.IO) {
            val sources = paths.mapNotNull { path ->
                File(path).takeIf { it.exists() }
            }
            if (sources.isEmpty()) {
                provider.showSnackbar("没有可添加的文件")
                return@launch
            }

            val result = runCatching {
                ArchiveManager.addFilesToArchive(archiveFile, sources)
            }

            val panel = provider.getPanel(targetPanelIndex)
            cache.remove(panel.path)
            provider.reloadFiles(targetPanelIndex, panel.path)

            provider.showSnackbar(
                result.fold(
                    { "已添加 ${sources.size} 项到 ${archiveFile.name}" },
                    { "添加到压缩包失败：${it.message}" },
                )
            )
        }
    }
}
