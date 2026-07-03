package zhiqiu.app.fileobservers.ui.screen.filelist

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import zhiqiu.app.fileobservers.core.archive.ArchiveManager
import zhiqiu.app.fileobservers.core.util.FileTypeUtils
import zhiqiu.app.fileobservers.core.util.FileUtils
import zhiqiu.app.fileobservers.domain.model.FileInfo
import zhiqiu.app.fileobservers.domain.model.FileListState
import zhiqiu.app.fileobservers.getTempDir
import java.io.File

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
        val destDir = File(provider.getPanel(otherIndex).path)
        scope.launch(Dispatchers.IO) {
            runCatching {
                FileUtils.copyFile(File(path), destDir)
            }.onFailure { e ->
                provider.showSnackbar("复制失败：${e.message}")
                return@launch
            }
            provider.reloadFiles(otherIndex, destDir.absolutePath)
            provider.showSnackbar("复制完成")
        }
    }

    fun moveFileToOtherPanel(panelIndex: Int, path: String) {
        val otherIndex = 1 - panelIndex
        val destDir = File(provider.getPanel(otherIndex).path)
        val panel = provider.getPanel(panelIndex)
        scope.launch(Dispatchers.IO) {
            val result = runCatching { FileUtils.moveFile(File(path), destDir) }
            result.onSuccess {
                cache.remove(panel.path)
                cache.remove(destDir.absolutePath)
                provider.updatePanel(panelIndex) {
                    it.copy(
                        selectedFiles = it.selectedFiles - path,
                        swipeAnchorPath = if (it.swipeAnchorPath == path) null else it.swipeAnchorPath
                    )
                }
                provider.reloadFiles(panelIndex, panel.path)
                provider.reloadFiles(otherIndex, destDir.absolutePath)
            }
            provider.showSnackbar(result.fold({ "移动完成" }, { "移动失败：${it.message}" }))
        }
    }

    fun copySelectionToOtherPanel(panelIndex: Int) {
        val otherIndex = 1 - panelIndex
        val destDir = File(provider.getPanel(otherIndex).path)
        val files = provider.getPanel(panelIndex).selectedFiles.map { File(it) }
        if (files.isEmpty()) return

        scope.launch(Dispatchers.IO) {
            val failures = files.mapNotNull { file ->
                runCatching { FileUtils.copyFile(file, destDir) }
                    .exceptionOrNull()?.let { "${file.name} (${it.message})" }
            }
            provider.reloadFiles(otherIndex, destDir.absolutePath)
            provider.showSnackbar(if (failures.isEmpty()) {
                "复制完成"
            } else {
                "${failures.size} 个文件复制失败：${failures.joinToString("、")}"
            })
        }
    }

    fun moveSelectionToOtherPanel(panelIndex: Int) {
        val otherIndex = 1 - panelIndex
        val destDir = File(provider.getPanel(otherIndex).path)
        val panel = provider.getPanel(panelIndex)
        val files = panel.selectedFiles.map { File(it) }
        if (files.isEmpty()) return

        scope.launch(Dispatchers.IO) {
            val failures = files.mapNotNull { file ->
                runCatching { FileUtils.moveFile(file, destDir) }
                    .exceptionOrNull()?.let { "${file.name} (${it.message})" }
            }
            cache.remove(panel.path)
            cache.remove(destDir.absolutePath)
            provider.updatePanel(panelIndex) {
                it.copy(selectedFiles = emptySet(), swipeAnchorPath = null, isMultiSelectMode = false)
            }
            provider.reloadFiles(panelIndex, panel.path)
            provider.reloadFiles(otherIndex, destDir.absolutePath)
            provider.showSnackbar(failures.takeIf { it.isNotEmpty() }?.let {
                "${it.size} 个文件移动失败：${it.joinToString("、")}"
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

        val destDir = File(targetDirectoryPath)
        if (!destDir.isDirectory) return

        val effectivePaths = paths.filter { path ->
            File(path).parentFile?.absolutePath != destDir.absolutePath
        }
        if (effectivePaths.isEmpty()) return

        scope.launch(Dispatchers.IO) {
            val failures = mutableListOf<String>()
            effectivePaths.forEach { path ->
                val file = File(path)
                if (!file.exists()) {
                    failures.add("${file.name} (文件不存在)")
                    return@forEach
                }
                val result = runCatching {
                    if (isCopy) FileUtils.copyFile(file, destDir)
                    else FileUtils.moveFile(file, destDir)
                }
                if (result.isFailure) {
                    failures.add("${file.name} (${result.exceptionOrNull()?.message})")
                }
            }

            cache.remove(destDir.absolutePath)
            provider.reloadFiles(targetPanelIndex, destDir.absolutePath)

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
