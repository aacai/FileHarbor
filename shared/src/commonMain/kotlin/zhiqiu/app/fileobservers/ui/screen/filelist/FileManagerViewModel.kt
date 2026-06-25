package zhiqiu.app.fileobservers.ui.screen.filelist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import zhiqiu.app.fileobservers.SignatureMismatchInfo
import zhiqiu.app.fileobservers.core.archive.ArchiveCreateOptions
import zhiqiu.app.fileobservers.core.archive.ArchiveManager
import zhiqiu.app.fileobservers.core.util.AndroidResourceDecoder
import zhiqiu.app.fileobservers.core.util.ApkInfo
import zhiqiu.app.fileobservers.core.util.ApkSigner
import zhiqiu.app.fileobservers.core.util.AppLogger
import zhiqiu.app.fileobservers.core.util.FileUtils
import zhiqiu.app.fileobservers.core.util.SortConfig
import zhiqiu.app.fileobservers.core.util.isAudioFile
import java.security.MessageDigest
import zhiqiu.app.fileobservers.core.util.isEditableTextFile
import zhiqiu.app.fileobservers.core.util.isImageFile
import zhiqiu.app.fileobservers.data.KeystoreInfo
import zhiqiu.app.fileobservers.data.KeystoreRepository
import zhiqiu.app.fileobservers.domain.model.FileInfo
import zhiqiu.app.fileobservers.domain.model.FileListState
import zhiqiu.app.fileobservers.installApk
import zhiqiu.app.fileobservers.uninstallApp
import java.io.File
import java.io.IOException

data class PanelState(
    val path: String = "",
    val fileListState: FileListState = FileListState.Loading,
    val selectedFiles: Set<String> = emptySet(),
    val searchQuery: String = "",
    val swipeAnchorPath: String? = null,
    val isMultiSelectMode: Boolean = false,
    val archivePreview: ArchivePreviewState? = null
)

data class ArchivePreviewState(
    val archivePath: String,
    val innerPath: String = "",
    val originPath: String,
    val deletedEntries: Set<String> = emptySet(),
    val extractedEntries: Map<String, ExtractedEntry> = emptyMap(),
    val tempExtractDir: String = ""
) {
    val hasChanges: Boolean get() = deletedEntries.isNotEmpty() || extractedEntries.values.any { it.hasChanged }
}

data class ExtractedEntry(
    val entryPath: String,
    val tempPath: String,
    val originalHash: String,
    val originalSize: Long
) {
    val hasChanged: Boolean
        get() {
            val tempFile = File(tempPath)
            AppLogger.logger.i(tag = "ExtractedEntry") { "Check changed: path=$tempPath, exists=${tempFile.exists()}, size=${tempFile.length()}/$originalSize" }
            // If file doesn't exist, it may have been deleted/moved by editor
            // Consider it changed to be safe
            if (!tempFile.exists()) {
                AppLogger.logger.i(tag = "ExtractedEntry") { "File not found, mark as changed" }
                return true
            }
            val currentHash = computeHash(tempFile)
            val changed = tempFile.length() != originalSize || currentHash != originalHash
            AppLogger.logger.i(tag = "ExtractedEntry") { "Hash check: current=$currentHash, original=$originalHash, changed=$changed" }
            return changed
        }
}

private fun computeHash(file: File): String {
    val digest = MessageDigest.getInstance("MD5")
    file.inputStream().use { input ->
        val buffer = ByteArray(8192)
        var bytesRead: Int
        while (input.read(buffer).also { bytesRead = it } != -1) {
            digest.update(buffer, 0, bytesRead)
        }
    }
    return digest.digest().joinToString("") { "%02x".format(it) }
}

private const val ENTRIES_METADATA_FILENAME = ".fileobservers_entries"

private fun getEntriesMetadataFile(tempDir: String): File =
    File(tempDir, ENTRIES_METADATA_FILENAME)

private fun saveExtractedEntriesMetadata(tempDir: String, entries: Map<String, ExtractedEntry>) {
    if (tempDir.isBlank()) return
    val file = getEntriesMetadataFile(tempDir)
    try {
        file.writeText(entries.values.joinToString("\n") { e ->
            "${e.entryPath}|${e.tempPath}|${e.originalHash}|${e.originalSize}"
        })
    } catch (e: Exception) {
        AppLogger.logger.e(tag = "FileManagerVM") { "Failed to save entries metadata: ${e.message}" }
    }
}

private fun loadExtractedEntriesMetadata(tempDir: String): Map<String, ExtractedEntry> {
    if (tempDir.isBlank()) return emptyMap()
    val file = getEntriesMetadataFile(tempDir)
    if (!file.exists()) return emptyMap()
    return try {
        file.readLines().mapNotNull { line ->
            val parts = line.split("|", limit = 4)
            if (parts.size != 4) return@mapNotNull null
            val size = parts[3].toLongOrNull() ?: return@mapNotNull null
            val entry = ExtractedEntry(
                entryPath = parts[0],
                tempPath = parts[1],
                originalHash = parts[2],
                originalSize = size
            )
            entry.entryPath to entry
        }.toMap()
    } catch (e: Exception) {
        AppLogger.logger.e(tag = "FileManagerVM") { "Failed to load entries metadata: ${e.message}" }
        emptyMap()
    }
}

data class ArchiveExitRequest(
    val panelIndex: Int,
    val hasDeletedEntries: Boolean = false,
    val modifiedFileNames: List<String> = emptyList()
)

data class ArchiveTaskState(
    val title: String,
    val progress: Int = 0,
    val canCancel: Boolean = true
)

@OptIn(FlowPreview::class)
class FileManagerViewModel : ViewModel() {

    companion object {
        const val PANEL_LEFT = 0
        const val PANEL_RIGHT = 1
    }

    private val _panels = MutableStateFlow(List(2) { PanelState() })
    val panels: StateFlow<List<PanelState>> = _panels.asStateFlow()

    private val _sortConfig = MutableStateFlow(SortConfig())
    val sortConfig: StateFlow<SortConfig> = _sortConfig.asStateFlow()

    private val _activePanel = MutableStateFlow(PANEL_LEFT)
    val activePanel: StateFlow<Int> = _activePanel.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _isDecodingResource = MutableStateFlow(false)
    val isDecodingResource: StateFlow<Boolean> = _isDecodingResource.asStateFlow()

    private val _batchDeleteRequest = MutableStateFlow<Pair<Int, Pair<Int, Long>>?>(null)
    val batchDeleteRequest: StateFlow<Pair<Int, Pair<Int, Long>>?> = _batchDeleteRequest.asStateFlow()

    private val _archiveTaskState = MutableStateFlow<ArchiveTaskState?>(null)
    val archiveTaskState: StateFlow<ArchiveTaskState?> = _archiveTaskState.asStateFlow()

    private val _showHiddenFiles = MutableStateFlow(true)
    val showHiddenFiles: StateFlow<Boolean> = _showHiddenFiles.asStateFlow()

    private val _apkInfoState = MutableStateFlow<ApkInfo?>(null)
    val apkInfoState: StateFlow<ApkInfo?> = _apkInfoState.asStateFlow()

    private val _apkInfoPanelIndex = MutableStateFlow(-1)
    val apkInfoPanelIndex: StateFlow<Int> = _apkInfoPanelIndex.asStateFlow()

    private val _showApkFeatures = MutableStateFlow(false)
    val showApkFeatures: StateFlow<Boolean> = _showApkFeatures.asStateFlow()

    private val _showApkSignDialog = MutableStateFlow(false)
    val showApkSignDialog: StateFlow<Boolean> = _showApkSignDialog.asStateFlow()

    private val _isSigningApk = MutableStateFlow(false)
    val isSigningApk: StateFlow<Boolean> = _isSigningApk.asStateFlow()

    private val _showApkUnsignedWarning = MutableStateFlow(false)
    val showApkUnsignedWarning: StateFlow<Boolean> = _showApkUnsignedWarning.asStateFlow()

    private val _signatureMismatchInfo = MutableStateFlow<SignatureMismatchInfo?>(null)
    val signatureMismatchInfo: StateFlow<SignatureMismatchInfo?> = _signatureMismatchInfo.asStateFlow()

    private var _pendingInstallApk: String? = null

    private val _archiveExitRequest = MutableStateFlow<ArchiveExitRequest?>(null)
    val archiveExitRequest: StateFlow<ArchiveExitRequest?> = _archiveExitRequest.asStateFlow()

    private val _audioPreviewFile = MutableStateFlow<FileInfo?>(null)
    val audioPreviewFile: StateFlow<FileInfo?> = _audioPreviewFile.asStateFlow()

    private val _openTextFileEvent = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val openTextFileEvent: SharedFlow<String> = _openTextFileEvent.asSharedFlow()

    fun showAudioPreview(file: FileInfo) {
        _audioPreviewFile.value = file
    }

    fun clearAudioPreview() {
        _audioPreviewFile.value = null
    }

    fun getImageFilesInDirectory(panelIndex: Int, directoryPath: String): List<FileInfo> {
        val panel = _panels.value.getOrElse(panelIndex) { return emptyList() }
        val files = when (panel.fileListState) {
            is FileListState.Success -> (panel.fileListState as FileListState.Success).files
            else -> return emptyList()
        }
        return files.filter { !it.isDirectory && isImageFile(it.mimeType, it.name) }
    }

    fun loadApkInfo(panelIndex: Int, path: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val info = ApkInfo.loadFromFile(path)
            if (info != null) {
                _apkInfoPanelIndex.value = panelIndex
                _apkInfoState.value = info
            } else {
                showSnackbar("Cannot read APK info")
            }
        }
    }

    fun clearApkInfo() {
        _apkInfoState.value = null
        _apkInfoPanelIndex.value = -1
    }

    fun previewApkAsArchive() {
        val info = _apkInfoState.value ?: return
        val panelIndex = _apkInfoPanelIndex.value
        if (panelIndex < 0) return
        clearApkInfo()
        previewArchive(panelIndex, info.filePath)
    }

    fun showApkFeatures() {
        _showApkFeatures.value = true
    }

    fun clearApkFeatures() {
        _showApkFeatures.value = false
    }

    fun showApkSignDialog() {
        _showApkSignDialog.value = true
    }

    fun clearApkSignDialog() {
        _showApkSignDialog.value = false
    }

    fun showApkUnsignedWarning() {
        _showApkUnsignedWarning.value = true
    }

    fun clearApkUnsignedWarning() {
        _showApkUnsignedWarning.value = false
    }

    fun showSignatureMismatch(info: SignatureMismatchInfo, apkPath: String) {
        _pendingInstallApk = apkPath
        _signatureMismatchInfo.value = info
    }

    fun dismissSignatureMismatch() {
        _signatureMismatchInfo.value = null
        _pendingInstallApk = null
    }

    fun forceInstallDespiteSignatureMismatch() {
        val apkPath = _pendingInstallApk ?: return
        _signatureMismatchInfo.value = null
        _pendingInstallApk = null
        viewModelScope.launch(Dispatchers.IO) {
            val success = installApk(apkPath)
            withContext(Dispatchers.Main) {
                if (!success) {
                    showSnackbar("Cannot install this APK")
                }
                clearApkInfo()
            }
        }
    }

    fun uninstallThenInstall() {
        val info = _signatureMismatchInfo.value ?: return
        val apkPath = _pendingInstallApk ?: return
        _signatureMismatchInfo.value = null
        _pendingInstallApk = null
        viewModelScope.launch(Dispatchers.IO) {
            uninstallApp(info.packageName)
            delay(1000)
            val success = installApk(apkPath)
            withContext(Dispatchers.Main) {
                if (!success) {
                    showSnackbar("Cannot install this APK")
                }
                clearApkInfo()
            }
        }
    }

    fun signApkWithConfig(
        v1Enabled: Boolean,
        v2Enabled: Boolean,
        v3Enabled: Boolean,
        keystoreRepository: KeystoreRepository? = null
    ) {
        val info = _apkInfoState.value ?: return
        val inputApk = File(info.filePath)
        if (!inputApk.exists()) {
            showSnackbar("APK file does not exist")
            return
        }

        _showApkSignDialog.value = false
        _isSigningApk.value = true

        val keystoreInfo = keystoreRepository?.activeKeystore?.value

        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val outputName = "${inputApk.nameWithoutExtension}_signed.${inputApk.extension}"
                val outputApk = File(inputApk.parentFile, outputName)
                ApkSigner.signApk(
                    inputApk = inputApk.absolutePath,
                    outputApk = outputApk.absolutePath,
                    keystoreInfo = keystoreInfo,
                    v1SigningEnabled = v1Enabled,
                    v2SigningEnabled = v2Enabled,
                    v3SigningEnabled = v3Enabled
                )
                outputApk.absolutePath
            }.onSuccess { path ->
                _apkInfoState.value = null
                refreshActivePanel()
            }.onFailure {
                showSnackbar("APK signing failed: ${it.message}")
            }
            _isSigningApk.value = false
        }
    }

    suspend fun importKeystore(keystoreRepository: KeystoreRepository, info: KeystoreInfo) {
        keystoreRepository.addKeystore(info)
    }

    suspend fun deleteKeystore(keystoreRepository: KeystoreRepository, id: String) {
        keystoreRepository.removeKeystore(id)
    }

    suspend fun selectKeystore(keystoreRepository: KeystoreRepository, id: String?) {
        keystoreRepository.setActiveKeystore(id)
    }

    fun setShowHiddenFiles(show: Boolean) {
        _showHiddenFiles.value = show
        _panels.value.forEachIndexed { index, panel ->
            if (panel.path.isBlank()) return@forEachIndexed
            if (panel.archivePreview != null) {
                loadArchivePreview(index, panel.archivePreview.archivePath, panel.archivePreview.innerPath, panel.archivePreview.originPath)
            } else {
                loadFiles(index, panel.path, silent = true)
            }
        }
    }

    private val _searchQueries = MutableSharedFlow<Pair<Int, String>>(extraBufferCapacity = 1)

    private var archiveTask: Job? = null
    @Volatile
    private var archiveTaskCancelled = false

    fun clearSnackbar() { _snackbarMessage.value = null }

    fun showSnackbar(message: String) {
        _snackbarMessage.value = message
    }

    private fun getPanel(index: Int): PanelState = _panels.value[index]

    private fun refreshPanelPath(panelIndex: Int, path: String) {
        cache.remove(path)
        loadFiles(panelIndex, path)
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

    private val cache = mutableMapOf<String, List<FileInfo>>()

    init {
        _sortConfig
            .onEach { config ->
                _panels.value.forEachIndexed { index, panel ->
                    if (panel.fileListState is FileListState.Success) {
                        val files = panel.fileListState.files
                        val filtered = if (_showHiddenFiles.value) files else files.filterNot { it.name.startsWith(".") }
                        val sorted = FileUtils.sortFiles(
                            filtered,
                            config.field, config.order
                        )
                        updatePanel(index) { it.copy(fileListState = FileListState.Success(sorted)) }
                    }
                }
            }
            .launchIn(viewModelScope)

        _searchQueries
            .debounce(300)
            .onEach { (panelIndex, query) ->
                val panel = _panels.value[panelIndex]
                if (query.isBlank()) {
                    loadFiles(panelIndex, panel.path)
                } else {
                    searchFiles(panelIndex, query)
                }
            }
            .launchIn(viewModelScope)
    }

    fun loadInitialPath() {
        val sdcardPath = FileUtils.getExternalStoragePath()
        _panels.value.indices.forEach { panelIndex ->
            navigateTo(panelIndex, sdcardPath)
        }
    }

    fun navigateTo(panelIndex: Int, path: String) {
        AppLogger.logger.i(tag = "navigateTo") { "panelIndex=$panelIndex, path=$path" }
        updatePanel(panelIndex) {
            it.copy(
                path = path,
                selectedFiles = emptySet(),
                searchQuery = "",
                swipeAnchorPath = null,
                isMultiSelectMode = false,
                archivePreview = null
            )
        }
        loadFiles(panelIndex, path)
    }

    fun navigateUp(panelIndex: Int) {
        val panel = _panels.value[panelIndex]
        val preview = panel.archivePreview
        AppLogger.logger.i(tag = "FileManagerVM") { "navigateUp: panel=$panelIndex, hasPreview=${preview != null}, innerPath=${preview?.innerPath}" }
        if (preview != null) {
            if (preview.innerPath.isBlank()) {
                AppLogger.logger.i(tag = "FileManagerVM") { "Check changes: deleted=${preview.deletedEntries.size}, extracted=${preview.extractedEntries.size}" }
                preview.extractedEntries.forEach { (path, entry) ->
                    AppLogger.logger.i(tag = "FileManagerVM") { "Entry: $path -> ${entry.tempPath}" }
                }
                if (preview.hasChanges) {
                    val modifiedFiles = preview.extractedEntries.values
                        .filter { it.hasChanged }
                        .map { it.entryPath.substringAfterLast('/') }
                    AppLogger.logger.i(tag = "FileManagerVM") { "Has changes, modifiedFiles=$modifiedFiles" }
                    _archiveExitRequest.value = ArchiveExitRequest(
                        panelIndex = panelIndex,
                        hasDeletedEntries = preview.deletedEntries.isNotEmpty(),
                        modifiedFileNames = modifiedFiles
                    )
                    return
                }
                AppLogger.logger.i(tag = "FileManagerVM") { "No changes, exit archive preview" }
                exitArchivePreview(panelIndex)
                return
            } else {
                val parent = preview.innerPath.trim('/').substringBeforeLast('/', "")
                loadArchivePreview(panelIndex, preview.archivePath, parent, preview.originPath)
            }
            return
        }

        val parent = File(panel.path).parent
        if (parent != null) {
            navigateTo(panelIndex, parent)
        }
    }

    private fun exitArchivePreview(panelIndex: Int) {
        val panel = _panels.value[panelIndex]
        val preview = panel.archivePreview ?: return
        // Clean up sidecar metadata file so stale entries don't leak into next session
        if (preview.tempExtractDir.isNotBlank()) {
            getEntriesMetadataFile(preview.tempExtractDir).delete()
        }
        updatePanel(panelIndex) {
            it.copy(archivePreview = null, path = preview.originPath)
        }
        loadFiles(panelIndex, preview.originPath)
    }

    fun confirmArchiveExitSave(createBackup: Boolean = false) {
        val request = _archiveExitRequest.value ?: return
        val panelIndex = request.panelIndex
        val preview = _panels.value[panelIndex].archivePreview ?: return
        _archiveExitRequest.value = null

        val isApk = preview.archivePath.lowercase().endsWith(".apk")
        val archiveFile = File(preview.archivePath)
        
        AppLogger.logger.i(tag = "FileManagerVM") { "confirmArchiveExitSave: panel=$panelIndex, archive=${preview.archivePath}, extracted=${preview.extractedEntries.size}" }
        preview.extractedEntries.forEach { (path, entry) ->
            AppLogger.logger.i(tag = "FileManagerVM") { "Entry: $path -> ${entry.tempPath}, exists=${File(entry.tempPath).exists()}" }
        }

        startArchiveTask(if (isApk) "Saving & signing..." else "Saving...") {
            if (createBackup) {
                val backupFile = File(archiveFile.parentFile, "${archiveFile.name}.bak")
                archiveFile.copyTo(backupFile, overwrite = true)
            }

            // Collect modified entries
            val modifiedEntries = preview.extractedEntries.values.filter { it.hasChanged }
            AppLogger.logger.i(tag = "FileManagerVM") { "Modified entries: ${modifiedEntries.size}" }
            val replacements = modifiedEntries.associate { entry ->
                AppLogger.logger.i(tag = "FileManagerVM") { "Will replace: ${entry.entryPath} with ${entry.tempPath}" }
                entry.entryPath to File(entry.tempPath)
            }

            if (replacements.isNotEmpty()) {
                AppLogger.logger.i(tag = "FileManagerVM") { "Updating ${replacements.size} entries in zip" }
                ArchiveManager.updateZipEntries(
                    archiveFile = archiveFile,
                    replacements = replacements,
                    onProgress = { progress ->
                        updateArchiveProgress("Updating modified files...", progress)
                    },
                    shouldCancel = { archiveTaskCancelled }
                )
            }

            if (preview.deletedEntries.isNotEmpty()) {
                ArchiveManager.rebuildZipWithoutEntries(
                    archiveFile = archiveFile,
                    deletedEntries = preview.deletedEntries,
                    onProgress = { progress ->
                        val title = if (isApk) "Removing deleted entries..." else "Removing deleted entries..."
                        updateArchiveProgress(title, progress)
                    },
                    shouldCancel = { archiveTaskCancelled }
                )
            }

            if (isApk) {
                updateArchiveProgress("Signing APK...", -1)
                signApkFile(archiveFile)
            }

            exitArchivePreview(panelIndex)
            showSnackbar(if (isApk) "APK saved and signed" else "Archive saved")
        }
    }

    fun confirmArchiveExitDiscard() {
        val request = _archiveExitRequest.value ?: return
        _archiveExitRequest.value = null
        exitArchivePreview(request.panelIndex)
    }

    fun cancelArchiveExit() {
        _archiveExitRequest.value = null
    }

    fun deleteArchiveEntry(panelIndex: Int, entryPath: String) {
        val panel = _panels.value[panelIndex]
        val preview = panel.archivePreview ?: return
        val normalizedPath = entryPath.trim('/')
        updatePanel(panelIndex) {
            it.copy(
                archivePreview = preview.copy(
                    deletedEntries = preview.deletedEntries + normalizedPath
                )
            )
        }
        loadArchivePreview(panelIndex, preview.archivePath, preview.innerPath, preview.originPath)
        showSnackbar("已从压缩包中删除")
    }

    fun deleteSelectedArchiveEntries(panelIndex: Int) {
        val panel = _panels.value[panelIndex]
        val preview = panel.archivePreview ?: return
        val newDeleted = preview.deletedEntries + panel.selectedFiles.map { it.trim('/') }
        updatePanel(panelIndex) {
            it.copy(
                archivePreview = preview.copy(deletedEntries = newDeleted),
                selectedFiles = emptySet(),
                swipeAnchorPath = null,
                isMultiSelectMode = false
            )
        }
        loadArchivePreview(panelIndex, preview.archivePath, preview.innerPath, preview.originPath)
        showSnackbar("已从压缩包中删除")
    }

    private fun signApkFile(apkFile: File) {
        val signedApk = File(apkFile.parentFile, "${apkFile.nameWithoutExtension}_signed.${apkFile.extension}")
        ApkSigner.signApk(apkFile.absolutePath, signedApk.absolutePath)

        val backup = File(apkFile.parentFile, "${apkFile.name}.bak")
        apkFile.renameTo(backup)
        signedApk.renameTo(apkFile)
        backup.delete()
    }

    fun setActivePanel(panelIndex: Int) {
        _activePanel.value = panelIndex
    }

    fun updateSearchQuery(panelIndex: Int, query: String) {
        updatePanel(panelIndex) { it.copy(searchQuery = query) }
        if (_panels.value[panelIndex].archivePreview != null) return
        _searchQueries.tryEmit(Pair(panelIndex, query))
    }

    fun updateSortConfig(config: SortConfig) {
        _sortConfig.value = config
    }

    fun toggleFileSelection(panelIndex: Int, path: String) {
        updatePanel(panelIndex) { panel ->
            val current = panel.selectedFiles
            val selectedFiles = if (path in current) current - path else current + path
            panel.copy(
                selectedFiles = selectedFiles,
                isMultiSelectMode = selectedFiles.isNotEmpty(),
                swipeAnchorPath = panel.swipeAnchorPath.takeIf { selectedFiles.isNotEmpty() }
            )
        }
    }

    fun toggleFileSelectionBySwipe(panelIndex: Int, path: String) {
        updatePanel(panelIndex) { panel ->
            val files = when (panel.fileListState) {
                is FileListState.Success -> (panel.fileListState as FileListState.Success).files
                else -> return@updatePanel panel
            }
            val current = panel.selectedFiles
            val targetIndex = files.indexOfFirst { it.path == path }
            if (targetIndex == -1) return@updatePanel panel

            val shouldSelect = path !in current
            val anchorIndex = panel.swipeAnchorPath
                ?.let { anchor -> files.indexOfFirst { it.path == anchor } }
                ?.takeIf { it != -1 }

            val selectedFiles = if (anchorIndex != null && anchorIndex != targetIndex) {
                val range = if (anchorIndex <= targetIndex) anchorIndex..targetIndex else targetIndex..anchorIndex
                val pathsInRange = files.slice(range).map { it.path }
                val middlePaths = pathsInRange.drop(1).dropLast(1)
                val hasSameStateInMiddle = if (shouldSelect) {
                    middlePaths.any { it in current }
                } else {
                    middlePaths.any { it !in current }
                }

                if (hasSameStateInMiddle) {
                    if (shouldSelect) current + path else current - path
                } else {
                    if (shouldSelect) current + pathsInRange else current - pathsInRange.toSet()
                }
            } else {
                if (shouldSelect) current + path else current - path
            }

            panel.copy(
                selectedFiles = selectedFiles,
                swipeAnchorPath = path.takeIf { selectedFiles.isNotEmpty() },
                isMultiSelectMode = selectedFiles.isNotEmpty()
            )
        }
    }

    fun refreshPanel(panelIndex: Int) {
        val panel = _panels.value[panelIndex]
        val preview = panel.archivePreview
        if (preview != null) {
            loadArchivePreview(panelIndex, preview.archivePath, preview.innerPath, preview.originPath)
            return
        }

        cache.remove(panel.path)
        loadFiles(panelIndex, panel.path, silent = true)
    }

    fun createNewFolder(panelIndex: Int) {
        val panel = _panels.value[panelIndex]
        val basePath = if (panel.archivePreview != null) {
            val tmp = System.getProperty("java.io.tmpdir") ?: "/tmp"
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

    fun selectAllFiles(panelIndex: Int) {
        updatePanel(panelIndex) { panel ->
            val files = when (panel.fileListState) {
                is FileListState.Success -> panel.fileListState.files
                else -> return@updatePanel panel
            }
            panel.copy(
                selectedFiles = files.map { it.path }.toSet(),
                isMultiSelectMode = true
            )
        }
    }

    fun clearSelection(panelIndex: Int) {
        updatePanel(panelIndex) { panel ->
            panel.copy(
                selectedFiles = emptySet(),
                isMultiSelectMode = false,
                swipeAnchorPath = null
            )
        }
    }

    fun invertSelection(panelIndex: Int) {
        updatePanel(panelIndex) { panel ->
            val files = when (panel.fileListState) {
                is FileListState.Success -> panel.fileListState.files
                else -> return@updatePanel panel
            }
            val allPaths = files.map { it.path }.toSet()
            val inverted = allPaths - panel.selectedFiles
            panel.copy(
                selectedFiles = inverted,
                isMultiSelectMode = inverted.isNotEmpty()
            )
        }
    }

    fun refreshActivePanel() {
        refreshPanel(_activePanel.value)
    }

    fun getSelectedFilesInfo(panelIndex: Int): Pair<Int, Long> {
        val panel = _panels.value[panelIndex]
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
        return getSelectedFiles(panelIndex).let { ArchiveManager.isSplitZipSet(it) }
    }

    fun previewArchive(panelIndex: Int, archivePath: String, password: String? = null) {
        val panel = _panels.value[panelIndex]
        loadArchivePreview(panelIndex, archivePath, "", panel.path, password)
    }

    fun previewArchive(panelIndex: Int, archivePath: String, innerPath: String, originPath: String, password: String? = null) {
        loadArchivePreview(panelIndex, archivePath, innerPath, originPath, password)
    }

    fun openArchiveDirectory(panelIndex: Int, innerPath: String) {
        val preview = _panels.value[panelIndex].archivePreview ?: return
        loadArchivePreview(panelIndex, preview.archivePath, innerPath, preview.originPath)
    }

    fun openArchiveFile(panelIndex: Int, file: FileInfo, onResolved: (FileInfo) -> Unit) {
        val preview = _panels.value[panelIndex].archivePreview ?: return
        AppLogger.logger.i(tag = "FileManagerVM") { "openArchiveFile: panel=$panelIndex, file=${file.name}, tempDir=${preview.tempExtractDir}" }

        // Reuse already-extracted temp file if present (avoids overwriting user edits on screen recreation)
        val existingEntry = preview.extractedEntries[file.path]
        if (existingEntry != null && File(existingEntry.tempPath).exists()) {
            AppLogger.logger.i(tag = "FileManagerVM") { "Reusing extracted temp file: ${existingEntry.tempPath}" }
            val tempFile = File(existingEntry.tempPath)
            val resolvedFile = file.copy(
                path = tempFile.absolutePath,
                size = tempFile.length(),
                lastModified = tempFile.lastModified()
            )
            onResolved(resolvedFile)
            return
        }

        viewModelScope.launch(Dispatchers.IO) {
            // Use the fixed temp directory from preview state
            val tempDir = preview.tempExtractDir.takeIf { it.isNotBlank() }
                ?.let { File(it) }
                ?: File(System.getProperty("java.io.tmpdir"), "archive_preview_${System.currentTimeMillis()}")
            tempDir.mkdirs()
            AppLogger.logger.i(tag = "FileManagerVM") { "Extracting to: ${tempDir.absolutePath}" }
            val result = runCatching {
                extractArchiveEntry(preview, file, File(tempDir, file.name))
            }
            result.fold(
                onSuccess = { tempFile ->
                    val hash = computeHash(tempFile)
                    AppLogger.logger.i(tag = "FileManagerVM") { "Extracted: ${tempFile.absolutePath}, size=${tempFile.length()}, hash=$hash" }
                    val extractedEntry = ExtractedEntry(
                        entryPath = file.path,
                        tempPath = tempFile.absolutePath,
                        originalHash = hash,
                        originalSize = tempFile.length()
                    )
                    updatePanel(panelIndex) { panel ->
                        val currentPreview = panel.archivePreview ?: return@updatePanel panel
                        val newEntries = currentPreview.extractedEntries + (file.path to extractedEntry)
                        saveExtractedEntriesMetadata(currentPreview.tempExtractDir, newEntries)
                        panel.copy(
                            archivePreview = currentPreview.copy(
                                extractedEntries = newEntries
                            )
                        )
                    }
                    val resolvedFile = file.copy(
                        path = tempFile.absolutePath,
                        size = tempFile.length(),
                        lastModified = tempFile.lastModified()
                    )
                    withContext(Dispatchers.Main) {
                        onResolved(resolvedFile)
                    }
                },
                onFailure = {
                    AppLogger.logger.e(tag = "FileManagerVM") { "Extract failed: ${it.message}" }
                    showSnackbar("无法从压缩包中提取文件：${it.message}")
                }
            )
        }
    }

    fun prepareArchiveImagePreview(
        panelIndex: Int,
        selectedEntry: FileInfo,
        resolvedFile: FileInfo,
        onReady: (directoryPath: String, initialIndex: Int) -> Unit
    ) {
        val preview = _panels.value[panelIndex].archivePreview ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val tempDir = File(resolvedFile.path).parentFile ?: return@launch
            val panel = _panels.value[panelIndex]
            val files = when (panel.fileListState) {
                is FileListState.Success -> panel.fileListState.files
                else -> emptyList()
            }
            val imageFiles = files.filter { !it.isDirectory && isImageFile(it.mimeType, it.name) }
            imageFiles.forEach { imageEntry ->
                val imageTemp = File(tempDir, imageEntry.name)
                if (!imageTemp.exists()) {
                    runCatching {
                        extractArchiveEntry(preview, imageEntry, imageTemp)
                    }
                }
            }
            val imageIndex = imageFiles.indexOfFirst { it.path == selectedEntry.path }.coerceAtLeast(0)
            withContext(Dispatchers.Main) {
                onReady(tempDir.absolutePath, imageIndex)
            }
        }
    }

    private fun extractArchiveEntry(preview: ArchivePreviewState, file: FileInfo, outputFile: File): File {
        ArchiveManager.extractSingleEntry(
            archiveFile = File(preview.archivePath),
            entryPath = file.path,
            outputFile = outputFile
        )
        return outputFile
    }

    fun extractAllDexFromArchive(panelIndex: Int, onResult: (String, Map<String, Long>) -> Unit) {
        val preview = _panels.value[panelIndex].archivePreview ?: return
        val panel = _panels.value[panelIndex]
        val files = when (panel.fileListState) {
            is FileListState.Success -> panel.fileListState.files
            else -> emptyList()
        }
        val dexEntries = files.filter { !it.isDirectory && it.name.lowercase().endsWith(".dex") }
        if (dexEntries.isEmpty()) return

        viewModelScope.launch(Dispatchers.IO) {
            val tempDir = File(System.getProperty("java.io.tmpdir"), "dex_preview_${System.currentTimeMillis()}")
            tempDir.mkdirs()
            val sizeMap = mutableMapOf<String, Long>()
            dexEntries.forEach { entry ->
                runCatching {
                    extractArchiveEntry(preview, entry, File(tempDir, entry.name))
                    sizeMap[entry.name] = entry.size
                }
            }
            withContext(Dispatchers.Main) {
                onResult(tempDir.absolutePath, sizeMap)
            }
        }
    }

    fun openAndroidResourceFile(file: FileInfo) {
        _isDecodingResource.value = true
        viewModelScope.launch(Dispatchers.IO) {
            val srcFile = File(file.path)
            val decodedFile = decodeAndroidResourceIfNeeded(srcFile)
            _openTextFileEvent.tryEmit(decodedFile.absolutePath)
            _isDecodingResource.value = false
        }
    }

    private fun decodeAndroidResourceIfNeeded(file: File): File {
        if (AndroidResourceDecoder.isBinaryXml(file)) {
            val decoded = AndroidResourceDecoder.decodeBinaryXml(file)
            val tempDir = File(System.getProperty("java.io.tmpdir"), "decoded_res_${System.currentTimeMillis()}")
            tempDir.mkdirs()
            val tempFile = File(tempDir, file.name)
            tempFile.writeText(decoded)
            return tempFile
        }
        if (AndroidResourceDecoder.isArscFile(file)) {
            val decoded = AndroidResourceDecoder.decodeArsc(file)
            val tempDir = File(System.getProperty("java.io.tmpdir"), "decoded_res_${System.currentTimeMillis()}")
            tempDir.mkdirs()
            val tempFile = File(tempDir, file.name)
            tempFile.writeText(decoded)
            return tempFile
        }
        return file
    }

    fun compressFile(panelIndex: Int, path: String, options: ArchiveCreateOptions) {
        startArchiveTask("正在压缩...") {
            val file = File(path)
            ArchiveManager.createArchive(
                sources = listOf(file),
                outputDirectory = file.parentFile ?: File(_panels.value[panelIndex].path),
                options = options,
                onProgress = { progress -> updateArchiveProgress("正在压缩...", progress) },
                shouldCancel = { archiveTaskCancelled }
            )
            refreshPanelPath(panelIndex, _panels.value[panelIndex].path)
            showSnackbar("压缩完成")
        }
    }

    fun compressSelection(panelIndex: Int, options: ArchiveCreateOptions) {
        val panel = _panels.value[panelIndex]
        val files = getSelectedFiles(panelIndex)
        if (files.isEmpty()) return

        startArchiveTask("正在压缩...") {
            ArchiveManager.createArchive(
                sources = files,
                outputDirectory = File(panel.path),
                options = options,
                onProgress = { progress -> updateArchiveProgress("正在压缩...", progress) },
                shouldCancel = { archiveTaskCancelled }
            )
            updatePanel(panelIndex) {
                it.copy(selectedFiles = emptySet(), swipeAnchorPath = null, isMultiSelectMode = false)
            }
            refreshPanelPath(panelIndex, panel.path)
            showSnackbar("压缩完成")
        }
    }

    fun extractArchive(panelIndex: Int, archivePath: String, password: String? = null) {
        val archiveFile = File(archivePath)
        val outputDir = File(archiveFile.parentFile, archiveFile.nameWithoutExtension)

        startArchiveTask("正在解压...") {
            ArchiveManager.extractZip(
                archiveFile = archiveFile,
                outputDirectory = outputDir,
                password = password,
                onProgress = { progress -> updateArchiveProgress("正在解压...", progress) },
                shouldCancel = { archiveTaskCancelled }
            )
            refreshPanelPath(panelIndex, _panels.value[panelIndex].path)
            showSnackbar("解压完成")
        }
    }

    fun extractSelectedArchive(panelIndex: Int, password: String? = null) {
        val archive = getSelectedFiles(panelIndex).firstOrNull { ArchiveManager.isArchiveFile(it) } ?: return
        extractArchive(panelIndex, archive.absolutePath, password)
    }

    fun cancelArchiveTask() {
        archiveTaskCancelled = true
        archiveTask?.cancel()
        _archiveTaskState.value = null
        showSnackbar("任务已取消")
    }

    fun deleteSelectedFiles(panelIndex: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            val panel = _panels.value[panelIndex]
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
            updatePanel(panelIndex) {
                it.copy(selectedFiles = emptySet(), swipeAnchorPath = null, isMultiSelectMode = false)
            }
            loadFiles(panelIndex, panel.path)
            failures.takeIf { it.isNotEmpty() }?.let {
                showSnackbar("${it.size} 个文件删除失败：${it.joinToString("、")}")
            }
        }
    }

    fun deleteFile(panelIndex: Int, path: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val panel = _panels.value[panelIndex]
            val file = File(path)
            val name = file.name
            val result = runCatching {
                val file = File(path)
                require(file.exists()) { "文件不存在" }
                if (file.isDirectory) file.deleteRecursively() else file.delete()
            }
            result.onFailure { e ->
                showSnackbar("删除失败：$name (${e.message})")
                return@launch
            }
            cache.remove(panel.path)
            updatePanel(panelIndex) {
                val selectedFiles = it.selectedFiles - path
                it.copy(
                    selectedFiles = selectedFiles,
                    swipeAnchorPath = it.swipeAnchorPath.takeIf { anchor -> anchor != path && selectedFiles.isNotEmpty() },
                    isMultiSelectMode = selectedFiles.isNotEmpty()
                )
            }
            loadFiles(panelIndex, panel.path)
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
        viewModelScope.launch(Dispatchers.IO) {
            val panel = _panels.value[panelIndex]
            val files = when (panel.fileListState) {
                is FileListState.Success -> (panel.fileListState as FileListState.Success).files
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
            updatePanel(panelIndex) {
                it.copy(selectedFiles = emptySet(), swipeAnchorPath = null, isMultiSelectMode = false)
            }
            loadFiles(panelIndex, panel.path)

            failures.takeIf { it.isNotEmpty() }?.let {
                showSnackbar("${it.size} 个文件重命名失败：${it.joinToString("、")}")
            }
        }
    }

    fun renameFile(panelIndex: Int, path: String, newName: String) {
        val trimmedName = newName.trim()
        if (trimmedName.isBlank()) return

        viewModelScope.launch(Dispatchers.IO) {
            val panel = _panels.value[panelIndex]
            val file = File(path)
            val target = File(file.parentFile, trimmedName)
            if (target.exists() || file.name == trimmedName) return@launch

            runCatching { file.renameTo(target) }
                .takeIf { it.getOrNull() == true }
                ?.also {
                    cache.remove(panel.path)
                    updatePanel(panelIndex) {
                        it.copy(
                            selectedFiles = it.selectedFiles - path + target.absolutePath,
                            swipeAnchorPath = if (it.swipeAnchorPath == path) target.absolutePath else it.swipeAnchorPath
                        )
                    }
                    loadFiles(panelIndex, panel.path)
                }
        }
    }

    fun copyFileToOtherPanel(panelIndex: Int, path: String) {
        val otherIndex = 1 - panelIndex
        val destDir = File(_panels.value[otherIndex].path)
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                FileUtils.copyFile(File(path), destDir)
            }.onFailure { e ->
                showSnackbar("复制失败：${e.message}")
                return@launch
            }
            refreshPanelPath(otherIndex, destDir.absolutePath)
            showSnackbar("复制完成")
        }
    }

    fun moveFileToOtherPanel(panelIndex: Int, path: String) {
        val otherIndex = 1 - panelIndex
        val destDir = File(_panels.value[otherIndex].path)
        val panel = _panels.value[panelIndex]
        viewModelScope.launch(Dispatchers.IO) {
            val result = runCatching { FileUtils.moveFile(File(path), destDir) }
            result.onSuccess {
                cache.remove(panel.path)
                cache.remove(destDir.absolutePath)
                updatePanel(panelIndex) {
                    it.copy(
                        selectedFiles = it.selectedFiles - path,
                        swipeAnchorPath = if (it.swipeAnchorPath == path) null else it.swipeAnchorPath
                    )
                }
                refreshPanelPath(panelIndex, panel.path)
                refreshPanelPath(otherIndex, destDir.absolutePath)
            }
            showSnackbar(result.fold({ "移动完成" }, { "移动失败：${it.message}" }))
        }
    }

    fun copySelectionToOtherPanel(panelIndex: Int) {
        val otherIndex = 1 - panelIndex
        val destDir = File(_panels.value[otherIndex].path)
        val files = getSelectedFiles(panelIndex)
        if (files.isEmpty()) return

        viewModelScope.launch(Dispatchers.IO) {
            val failures = files.mapNotNull { file ->
                runCatching { FileUtils.copyFile(file, destDir) }
                    .exceptionOrNull()?.let { "${file.name} (${it.message})" }
            }
            refreshPanelPath(otherIndex, destDir.absolutePath)
            showSnackbar(if (failures.isEmpty()) {
                "复制完成"
            } else {
                "${failures.size} 个文件复制失败：${failures.joinToString("、")}"
            })
        }
    }

    fun moveSelectionToOtherPanel(panelIndex: Int) {
        val otherIndex = 1 - panelIndex
        val destDir = File(_panels.value[otherIndex].path)
        val panel = _panels.value[panelIndex]
        val files = getSelectedFiles(panelIndex)
        if (files.isEmpty()) return

        viewModelScope.launch(Dispatchers.IO) {
            val failures = files.mapNotNull { file ->
                runCatching { FileUtils.moveFile(file, destDir) }
                    .exceptionOrNull()?.let { "${file.name} (${it.message})" }
            }
            cache.remove(panel.path)
            cache.remove(destDir.absolutePath)
            updatePanel(panelIndex) {
                it.copy(selectedFiles = emptySet(), swipeAnchorPath = null, isMultiSelectMode = false)
            }
            refreshPanelPath(panelIndex, panel.path)
            refreshPanelPath(otherIndex, destDir.absolutePath)
            showSnackbar(failures.takeIf { it.isNotEmpty() }?.let {
                "${it.size} 个文件移动失败：${it.joinToString("、")}"
            } ?: "移动完成")
        }
    }

    private fun loadFiles(panelIndex: Int, path: String, silent: Boolean = false) {
        AppLogger.logger.i(tag = "loadFiles") { "panelIndex=$panelIndex, path=$path, silent=$silent" }
        viewModelScope.launch(Dispatchers.IO) {
            if (!silent) {
                updatePanel(panelIndex) { it.copy(fileListState = FileListState.Loading) }
            }
            val result = runCatching {
                val dir = File(path)
                require(dir.exists() && dir.isDirectory) { "路径无效或不是目录" }
                FileUtils.scanDirectory(dir).also { cache[path] = it }
            }
            result.fold(
                onSuccess = { files ->
                    AppLogger.logger.i(tag = "loadFiles") { "success: panelIndex=$panelIndex, path=$path, fileCount=${files.size}" }
                    val filtered = if (_showHiddenFiles.value) files else files.filterNot { it.name.startsWith(".") }
                    val config = _sortConfig.value
                    val sorted = FileUtils.sortFiles(filtered, config.field, config.order)
                    val state = if (sorted.isEmpty()) FileListState.Empty else FileListState.Success(sorted)
                    updatePanel(panelIndex) { it.copy(fileListState = state) }
                },
                onFailure = { e ->
                    AppLogger.logger.e(tag = "loadFiles") { "failed: panelIndex=$panelIndex, path=$path, error=${e.message}" }
                    val msg = when (e) {
                        is SecurityException -> "无权限访问该目录"
                        is IOException -> "读取文件失败: ${e.message}"
                        else -> e.message ?: "未知错误"
                    }
                    updatePanel(panelIndex) { it.copy(fileListState = FileListState.Error(msg)) }
                }
            )
        }
    }

    private fun loadArchivePreview(
        panelIndex: Int,
        archivePath: String,
        innerPath: String,
        originPath: String,
        password: String? = null
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            updatePanel(panelIndex) {
                it.copy(fileListState = FileListState.Loading)
            }
            val result = runCatching {
                ArchiveManager.listZipEntries(File(archivePath), innerPath, password)
            }
            result.fold(
                onSuccess = { files ->
                    val currentPreview = _panels.value[panelIndex].archivePreview
                    val preservedDeleted = currentPreview?.deletedEntries ?: emptySet()
                    // Generate a fixed temp directory based on archive path (stable across restarts)
                    val tempDir = currentPreview?.tempExtractDir?.takeIf { it.isNotBlank() }
                        ?: File(System.getProperty("java.io.tmpdir"), "archive_extract_${archivePath.hashCode()}").absolutePath
                    File(tempDir).mkdirs()
                    // Restore extractedEntries from in-memory state, or from sidecar metadata file
                    // when the screen was recreated (currentPreview is null)
                    val preservedEntries = currentPreview?.extractedEntries
                        ?: loadExtractedEntriesMetadata(tempDir)
                    val filteredFiles = files.filterNot { file ->
                        val entryPath = if (innerPath.isBlank()) file.name else "$innerPath/${file.name}"
                        val normalized = entryPath.trim('/')
                        preservedDeleted.any { deleted ->
                            normalized == deleted || normalized.startsWith("$deleted/")
                        }
                    }
                    val sortedFiles = FileUtils.sortFiles(filteredFiles, _sortConfig.value.field, _sortConfig.value.order)
                    updatePanel(panelIndex) {
                        it.copy(
                            path = ArchiveManager.archiveDisplayPath(archivePath, innerPath),
                            fileListState = if (sortedFiles.isEmpty()) FileListState.Empty else FileListState.Success(sortedFiles),
                            selectedFiles = emptySet(),
                            swipeAnchorPath = null,
                            isMultiSelectMode = false,
                            archivePreview = ArchivePreviewState(
                                archivePath = archivePath,
                                innerPath = innerPath,
                                originPath = originPath,
                                deletedEntries = preservedDeleted,
                                extractedEntries = preservedEntries,
                                tempExtractDir = tempDir
                            )
                        )
                    }
                },
                onFailure = { e ->
                    showSnackbar("预览失败：${e.message}")
                    updatePanel(panelIndex) {
                        it.copy(
                            fileListState = cache[it.path]?.let { files ->
                                val filtered = if (_showHiddenFiles.value) files else files.filterNot { f -> f.name.startsWith(".") }
                                val sorted = FileUtils.sortFiles(filtered, _sortConfig.value.field, _sortConfig.value.order)
                                if (sorted.isEmpty()) FileListState.Empty else FileListState.Success(sorted)
                            } ?: FileListState.Error("预览失败：${e.message}")
                        )
                    }
                }
            )
        }
    }

    private fun searchFiles(panelIndex: Int, query: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val panel = _panels.value[panelIndex]
            val allFiles = when (panel.fileListState) {
                is FileListState.Success -> (panel.fileListState as FileListState.Success).files
                else -> cache[panel.path] ?: return@launch
            }
            val filtered = allFiles
                .let { if (_showHiddenFiles.value) it else it.filterNot { f -> f.name.startsWith(".") } }
                .filter { it.name.contains(query, ignoreCase = true) }
            val config = _sortConfig.value
            val sorted = FileUtils.sortFiles(filtered, config.field, config.order)
            val state = if (sorted.isEmpty()) FileListState.Empty else FileListState.Success(sorted)
            updatePanel(panelIndex) { it.copy(fileListState = state) }
        }
    }

    private fun updatePanel(index: Int, transform: (PanelState) -> PanelState) {
        _panels.update { list ->
            if (index !in list.indices) return@update list
            list.toMutableList().apply { this[index] = transform(this[index]) }
        }
    }

    private fun getSelectedFiles(panelIndex: Int): List<File> {
        val panel = _panels.value[panelIndex]
        return panel.selectedFiles.map { File(it) }
    }

    private fun startArchiveTask(title: String, block: suspend () -> Unit) {
        if (archiveTask?.isActive == true) {
            showSnackbar("已有归档任务正在运行")
            return
        }
        archiveTaskCancelled = false
        _archiveTaskState.value = ArchiveTaskState(title)
        archiveTask = viewModelScope.launch(Dispatchers.IO) {
            runCatching { block() }.onFailure { e ->
                if (!archiveTaskCancelled) {
                    showSnackbar("归档任务失败：${e.message}")
                }
            }
            if (!archiveTaskCancelled) {
                _archiveTaskState.value = null
                archiveTaskCancelled = false
            }
        }
    }

    private fun updateArchiveProgress(title: String, progress: Int) {
        _archiveTaskState.value = ArchiveTaskState(title, progress.coerceIn(0, 100))
    }
}