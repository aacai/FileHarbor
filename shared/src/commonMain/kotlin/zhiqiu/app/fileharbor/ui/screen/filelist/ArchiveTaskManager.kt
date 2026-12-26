package zhiqiu.app.fileharbor.ui.screen.filelist

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import zhiqiu.app.fileharbor.currentTimeMillis
import zhiqiu.app.fileharbor.core.archive.ArchiveCreateOptions
import zhiqiu.app.fileharbor.core.archive.ArchiveManager
import zhiqiu.app.fileharbor.core.util.FtpPathUtils
import zhiqiu.app.fileharbor.core.util.AppLogger
import zhiqiu.app.fileharbor.core.util.HashUtil
import zhiqiu.app.fileharbor.core.util.isImageFile
import zhiqiu.app.fileharbor.data.SettingsRepository
import zhiqiu.app.fileharbor.domain.model.FileInfo
import zhiqiu.app.fileharbor.domain.model.FileListState
import zhiqiu.app.fileharbor.getTempDir
import fileharbor.shared.generated.resources.Res
import fileharbor.shared.generated.resources.archive_apk_auto_resigned
import fileharbor.shared.generated.resources.archive_apk_saved_signed
import fileharbor.shared.generated.resources.archive_apk_saved_unsigned
import fileharbor.shared.generated.resources.archive_compress_done
import fileharbor.shared.generated.resources.archive_compressing
import fileharbor.shared.generated.resources.archive_deleted
import fileharbor.shared.generated.resources.archive_extract_done
import fileharbor.shared.generated.resources.archive_extract_file_failed
import fileharbor.shared.generated.resources.archive_extracting
import fileharbor.shared.generated.resources.archive_password_required
import fileharbor.shared.generated.resources.archive_password_wrong
import fileharbor.shared.generated.resources.archive_preview_failed
import fileharbor.shared.generated.resources.archive_removing_deleted
import fileharbor.shared.generated.resources.archive_saved
import fileharbor.shared.generated.resources.archive_save_signing
import fileharbor.shared.generated.resources.archive_signing_apk
import fileharbor.shared.generated.resources.archive_saving
import fileharbor.shared.generated.resources.archive_task_cancelled
import fileharbor.shared.generated.resources.archive_task_failed
import fileharbor.shared.generated.resources.archive_task_running
import fileharbor.shared.generated.resources.archive_updating_modified
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import java.io.File

data class ArchivePreviewState(
    val archivePath: String,
    val innerPath: String = "",
    val originPath: String,
    val password: String? = null,
    val deletedEntries: Set<String> = emptySet(),
    val extractedEntries: Map<String, ExtractedEntry> = emptyMap(),
    val tempExtractDir: String = "",
    /** XML/DEX 等已原地写回压缩包，退出时需提示（重）签名 */
    val inPlaceModified: Boolean = false,
    val inPlaceModifiedNames: Set<String> = emptySet(),
) {
    val hasChanges: Boolean
        get() = inPlaceModified ||
            deletedEntries.isNotEmpty() ||
            extractedEntries.values.any { it.hasChanged }
}

/** 面包屑在 Windows 上会把包内分隔符也转成反斜杠。空串代表包根，null 代表包外。 */
internal fun ArchivePreviewState.navigationTarget(path: String): String? {
    val root = archivePath.replace('\\', '/')
    val target = path.replace('\\', '/').trimEnd('/')
    return when {
        target == root -> ""
        target.startsWith("$root/") -> target.removePrefix("$root/")
        else -> null
    }
}

/** 编辑器 / DEX 写回 APK 后登记脏状态，由当前 ArchiveTaskManager 消费 */
object ArchiveInPlaceDirtyBridge {
    @Volatile
    var onMarked: ((apkPath: String, entryHint: String) -> Unit)? = null

    @Volatile
    var onCommitted: ((apkPath: String, entryPath: String) -> Unit)? = null

    fun committed(apkPath: String, entryPath: String) {
        onCommitted?.invoke(apkPath, entryPath)
    }

    fun mark(apkPath: String, entryHint: String = "") {
        onMarked?.invoke(apkPath, entryHint)
    }
}

data class ArchivePasswordRequest(
    val panelIndex: Int,
    val archivePath: String,
    val innerPath: String = "",
    val originPath: String,
    val wrongPassword: Boolean = false
)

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

private fun computeHash(file: File): String = HashUtil.md5File(file.absolutePath)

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

internal class ArchiveTaskManager(
    private val scope: CoroutineScope,
    private val provider: PanelContextProvider,
    private val settingsRepository: SettingsRepository? = null,
    private val keystoreRepository: zhiqiu.app.fileharbor.data.KeystoreRepository? = null,
) {
    private val _archiveTaskState = MutableStateFlow<ArchiveTaskState?>(null)
    val archiveTaskState: StateFlow<ArchiveTaskState?> = _archiveTaskState.asStateFlow()

    private val _archiveExitRequest = MutableStateFlow<ArchiveExitRequest?>(null)
    val archiveExitRequest: StateFlow<ArchiveExitRequest?> = _archiveExitRequest.asStateFlow()

    private val _archivePasswordRequest = MutableStateFlow<ArchivePasswordRequest?>(null)
    val archivePasswordRequest: StateFlow<ArchivePasswordRequest?> = _archivePasswordRequest.asStateFlow()

    private var archiveTask: Job? = null
    @Volatile
    private var archiveTaskCancelled = false

    fun previewArchive(panelIndex: Int, archivePath: String, password: String? = null) {
        val panel = provider.getPanel(panelIndex)
        loadArchivePreview(panelIndex, archivePath, "", panel.path, password)
    }

    fun previewArchive(panelIndex: Int, archivePath: String, innerPath: String, originPath: String, password: String? = null) {
        loadArchivePreview(panelIndex, archivePath, innerPath, originPath, password)
    }

    fun openArchiveDirectory(panelIndex: Int, innerPath: String) {
        val preview = provider.getPanel(panelIndex).archivePreview ?: return
        loadArchivePreview(panelIndex, preview.archivePath, innerPath, preview.originPath, preview.password)
    }

    fun openArchiveFile(panelIndex: Int, file: FileInfo, onResolved: (FileInfo) -> Unit) {
        val preview = provider.getPanel(panelIndex).archivePreview ?: return
        AppLogger.logger.i(tag = "ArchiveManager") { "openArchiveFile: panel=$panelIndex, file=${file.name}, tempDir=${preview.tempExtractDir}" }

        val existingEntry = preview.extractedEntries[file.path]
        if (existingEntry != null && File(existingEntry.tempPath).exists()) {
            AppLogger.logger.i(tag = "ArchiveManager") { "Reusing extracted temp file: ${existingEntry.tempPath}" }
            val tempFile = File(existingEntry.tempPath)
            val resolvedFile = file.copy(
                path = tempFile.absolutePath,
                size = tempFile.length(),
                lastModified = tempFile.lastModified()
            )
            onResolved(resolvedFile)
            return
        }

        scope.launch(Dispatchers.IO) {
            val tempDir = preview.tempExtractDir.takeIf { it.isNotBlank() }
                ?.let { File(it) }
                ?: File(getTempDir(), "archive_preview_${currentTimeMillis()}")
            tempDir.mkdirs()
            AppLogger.logger.i(tag = "ArchiveManager") { "Extracting to: ${tempDir.absolutePath}" }
            val result = runCatching {
                extractArchiveEntry(preview, file, File(tempDir, file.name))
            }
            result.fold(
                onSuccess = { tempFile ->
                    val hash = computeHash(tempFile)
                    AppLogger.logger.i(tag = "ArchiveManager") { "Extracted: ${tempFile.absolutePath}, size=${tempFile.length()}, hash=$hash" }
                    val extractedEntry = ExtractedEntry(
                        entryPath = file.path,
                        tempPath = tempFile.absolutePath,
                        originalHash = hash,
                        originalSize = tempFile.length()
                    )
                    provider.updatePanel(panelIndex) { panel ->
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
                    AppLogger.logger.e(tag = "ArchiveManager") { "Extract failed: ${it.message}" }
                    provider.toastState.show(getString(Res.string.archive_extract_file_failed, it.message ?: ""))
                }
            )
        }
    }

    fun prepareArchiveImagePreview(
        panelIndex: Int,
        selectedEntry: FileInfo,
        resolvedFile: FileInfo,
        onReady: (imagePaths: List<String>, initialIndex: Int) -> Unit
    ) {
        val fallback = listOf(resolvedFile.path)
        val preview = provider.getPanel(panelIndex).archivePreview
        if (preview == null) {
            onReady(fallback, 0)
            return
        }
        scope.launch(Dispatchers.IO) {
            val tempDir = File(resolvedFile.path).parentFile
            if (tempDir == null) {
                withContext(Dispatchers.Main) { onReady(fallback, 0) }
                return@launch
            }
            val panel = provider.getPanel(panelIndex)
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
            val imagePaths = imageFiles
                .map { File(tempDir, it.name).absolutePath }
                .filter { path -> File(path).let { it.exists() && it.length() > 0L } }
                .ifEmpty { fallback }
                .let { paths ->
                    if (resolvedFile.path in paths) paths else fallback + paths
                }
            val imageIndex = imagePaths.indexOf(resolvedFile.path).takeIf { it >= 0 }
                ?: imageFiles.indexOfFirst { it.path == selectedEntry.path }.coerceAtLeast(0)
                    .coerceIn(0, (imagePaths.size - 1).coerceAtLeast(0))
            withContext(Dispatchers.Main) {
                onReady(imagePaths, imageIndex)
            }
        }
    }

    fun extractAllDexFromArchive(panelIndex: Int, onResult: (String, Map<String, Long>) -> Unit) {
        val preview = provider.getPanel(panelIndex).archivePreview ?: return
        val panel = provider.getPanel(panelIndex)
        val files = when (panel.fileListState) {
            is FileListState.Success -> panel.fileListState.files
            else -> emptyList()
        }
        val dexEntries = files.filter { !it.isDirectory && it.name.lowercase().endsWith(".dex") }
        if (dexEntries.isEmpty()) return

        scope.launch(Dispatchers.IO) {
            val tempDir = File(getTempDir(), "dex_preview_${currentTimeMillis()}")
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

    fun navigateUpInArchive(panelIndex: Int): Boolean {
        val panel = provider.getPanel(panelIndex)
        val preview = panel.archivePreview ?: return false
        AppLogger.logger.i(tag = "ArchiveManager") { "navigateUpInArchive: panel=$panelIndex, innerPath=${preview.innerPath}" }
        if (preview.innerPath.isBlank()) {
            AppLogger.logger.i(tag = "ArchiveManager") {
                "Check changes: deleted=${preview.deletedEntries.size}, extracted=${preview.extractedEntries.size}, inPlace=${preview.inPlaceModified}"
            }
            if (preview.hasChanges) {
                val isApk = preview.archivePath.lowercase().endsWith(".apk")
                val autoResign = settingsRepository?.apkAutoResignFirst == true
                // 自动重签名：不弹窗，提示并保存+签名后退出
                if (isApk && autoResign) {
                    confirmArchiveExitSave(
                        createBackup = false,
                        resign = true,
                        autoResigned = true,
                        panelIndexOverride = panelIndex,
                    )
                    return true
                }
                val modifiedFiles = (
                    preview.extractedEntries.values
                        .filter { it.hasChanged }
                        .map { it.entryPath.substringAfterLast('/') } +
                        preview.inPlaceModifiedNames
                    ).distinct()
                AppLogger.logger.i(tag = "ArchiveManager") { "Has changes, modifiedFiles=$modifiedFiles" }
                _archiveExitRequest.value = ArchiveExitRequest(
                    panelIndex = panelIndex,
                    hasDeletedEntries = preview.deletedEntries.isNotEmpty(),
                    modifiedFileNames = modifiedFiles
                )
                return true
            }
            AppLogger.logger.i(tag = "ArchiveManager") { "No changes, exit archive preview" }
            exitArchivePreview(panelIndex)
            return true
        } else {
            val parent = preview.innerPath.trim('/').substringBeforeLast('/', "")
            loadArchivePreview(panelIndex, preview.archivePath, parent, preview.originPath, preview.password)
            return true
        }
    }

    fun markInPlaceModified(apkPath: String, entryHint: String = "") {
        val target = runCatching { File(apkPath).canonicalPath }.getOrElse { File(apkPath).absolutePath }
        for (index in 0 until provider.panelCount()) {
            val preview = provider.getPanel(index).archivePreview ?: continue
            val previewPath = runCatching { File(preview.archivePath).canonicalPath }
                .getOrElse { File(preview.archivePath).absolutePath }
            if (previewPath != target) continue
            val name = entryHint.substringAfterLast('/').takeIf { it.isNotBlank() }
            provider.updatePanel(index) { panel ->
                val current = panel.archivePreview ?: return@updatePanel panel
                panel.copy(
                    archivePreview = current.copy(
                        inPlaceModified = true,
                        inPlaceModifiedNames = if (name == null) {
                            current.inPlaceModifiedNames
                        } else {
                            current.inPlaceModifiedNames + name
                        },
                    ),
                )
            }
        }
    }

    fun invalidateCommittedEntry(apkPath: String, entryPath: String) {
        val target = File(apkPath).absoluteFile
        for (index in 0 until provider.panelCount()) {
            val preview = provider.getPanel(index).archivePreview ?: continue
            if (File(preview.archivePath).absoluteFile != target) continue
            provider.updatePanel(index) { panel ->
                val current = panel.archivePreview ?: return@updatePanel panel
                val entries = current.extractedEntries - entryPath
                saveExtractedEntriesMetadata(current.tempExtractDir, entries)
                panel.copy(archivePreview = current.copy(extractedEntries = entries))
            }
        }
    }

    private fun exitArchivePreview(panelIndex: Int) {
        val panel = provider.getPanel(panelIndex)
        val preview = panel.archivePreview ?: return
        if (preview.tempExtractDir.isNotBlank()) {
            getEntriesMetadataFile(preview.tempExtractDir).delete()
        }
        provider.updatePanel(panelIndex) {
            it.copy(archivePreview = null, archiveLoadToken = null, path = preview.originPath, isReturningFromArchiveFile = false)
        }
        provider.loadFiles(panelIndex, preview.originPath)
    }

    fun confirmArchiveExitSave(
        createBackup: Boolean = false,
        resign: Boolean = true,
        autoResigned: Boolean = false,
        panelIndexOverride: Int? = null,
    ) {
        val request = _archiveExitRequest.value
        val panelIndex = panelIndexOverride ?: request?.panelIndex ?: return
        val preview = provider.getPanel(panelIndex).archivePreview ?: return
        _archiveExitRequest.value = null

        val isApk = preview.archivePath.lowercase().endsWith(".apk")
        val shouldResign = isApk && resign
        val archiveFile = File(preview.archivePath)

        AppLogger.logger.i(tag = "ArchiveManager") {
            "confirmArchiveExitSave: panel=$panelIndex, archive=${preview.archivePath}, extracted=${preview.extractedEntries.size}, resign=$shouldResign"
        }

        val taskTitle = when {
            shouldResign -> Res.string.archive_save_signing
            else -> Res.string.archive_saving
        }
        startArchiveTask(taskTitle) {
            if (shouldResign) {
                check(keystoreRepository?.activeKeystore?.value?.locked != true) { "所选签名密钥已锁定，请先解锁" }
                check(settingsRepository?.apkSignSchemeFirst()?.hasAnyEnabled != false) { "至少选择一种签名方案" }
            }
            val updatingTitle = getString(Res.string.archive_updating_modified)
            val removingTitle = getString(Res.string.archive_removing_deleted)
            val signingTitle = getString(Res.string.archive_signing_apk)
            val savedMsg = getString(
                when {
                    autoResigned && shouldResign -> Res.string.archive_apk_auto_resigned
                    shouldResign -> Res.string.archive_apk_saved_signed
                    isApk -> Res.string.archive_apk_saved_unsigned
                    else -> Res.string.archive_saved
                }
            )
            if (createBackup) {
                val backupFile = File(archiveFile.parentFile, "${archiveFile.name}.bak")
                archiveFile.copyTo(backupFile, overwrite = true)
            }

            val modifiedEntries = preview.extractedEntries.values.filter { it.hasChanged }
            AppLogger.logger.i(tag = "ArchiveManager") { "Modified entries: ${modifiedEntries.size}" }
            val replacements = modifiedEntries.associate { entry ->
                entry.entryPath to File(entry.tempPath)
            }

            if (replacements.isNotEmpty()) {
                ArchiveManager.updateZipEntries(
                    archiveFile = archiveFile,
                    replacements = replacements,
                    onProgress = { progress ->
                        updateArchiveProgress(updatingTitle, progress)
                    },
                    shouldCancel = { archiveTaskCancelled }
                )
            }

            if (preview.deletedEntries.isNotEmpty()) {
                ArchiveManager.rebuildZipWithoutEntries(
                    archiveFile = archiveFile,
                    deletedEntries = preview.deletedEntries,
                    onProgress = { progress ->
                        updateArchiveProgress(removingTitle, progress)
                    },
                    shouldCancel = { archiveTaskCancelled }
                )
            }

            if (shouldResign) {
                updateArchiveProgress(signingTitle, -1)
                signApkFile(archiveFile)
            }

            exitArchivePreview(panelIndex)
            provider.toastState.show(savedMsg)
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
        val panel = provider.getPanel(panelIndex)
        val preview = panel.archivePreview ?: return
        val normalizedPath = entryPath.trim('/')
        provider.updatePanel(panelIndex) {
            it.copy(
                archivePreview = preview.copy(
                    deletedEntries = preview.deletedEntries + normalizedPath
                )
            )
        }
        loadArchivePreview(panelIndex, preview.archivePath, preview.innerPath, preview.originPath, preview.password)
        scope.launch { provider.toastState.show(getString(Res.string.archive_deleted)) }
    }

    fun deleteSelectedArchiveEntries(panelIndex: Int) {
        val panel = provider.getPanel(panelIndex)
        val preview = panel.archivePreview ?: return
        val newDeleted = preview.deletedEntries + panel.selectedFiles.map { it.trim('/') }
        provider.updatePanel(panelIndex) {
            it.copy(
                archivePreview = preview.copy(deletedEntries = newDeleted),
                selectedFiles = emptySet(),
                swipeAnchorPath = null,
                isMultiSelectMode = false
            )
        }
        loadArchivePreview(panelIndex, preview.archivePath, preview.innerPath, preview.originPath, preview.password)
        scope.launch { provider.toastState.show(getString(Res.string.archive_deleted)) }
    }

    fun refreshArchivePanel(panelIndex: Int): Boolean {
        val preview = provider.getPanel(panelIndex).archivePreview ?: return false
        loadArchivePreview(panelIndex, preview.archivePath, preview.innerPath, preview.originPath, preview.password)
        return true
    }

    fun submitArchivePassword(password: String?) {
        val request = _archivePasswordRequest.value ?: return
        _archivePasswordRequest.value = null
        loadArchivePreview(
            request.panelIndex,
            request.archivePath,
            request.innerPath,
            request.originPath,
            password
        )
    }

    fun cancelArchivePasswordRequest() {
        _archivePasswordRequest.value = null
    }

    fun compressFile(panelIndex: Int, path: String, options: ArchiveCreateOptions) {
        startArchiveTask(Res.string.archive_compressing) {
            val title = getString(Res.string.archive_compressing)
            val doneMsg = getString(Res.string.archive_compress_done)
            val file = File(path)
            ArchiveManager.createArchive(
                sources = listOf(file),
                outputDirectory = file.parentFile ?: File(provider.getPanel(panelIndex).path),
                options = options,
                onProgress = { progress -> updateArchiveProgress(title, progress) },
                shouldCancel = { archiveTaskCancelled }
            )
            provider.reloadFiles(panelIndex, provider.getPanel(panelIndex).path)
            provider.toastState.show(doneMsg)
        }
    }

    fun compressSelection(panelIndex: Int, options: ArchiveCreateOptions) {
        val panel = provider.getPanel(panelIndex)
        val files = panel.selectedFiles.map { File(it) }
        if (files.isEmpty()) return

        startArchiveTask(Res.string.archive_compressing) {
            val title = getString(Res.string.archive_compressing)
            val doneMsg = getString(Res.string.archive_compress_done)
            ArchiveManager.createArchive(
                sources = files,
                outputDirectory = File(panel.path),
                options = options,
                onProgress = { progress -> updateArchiveProgress(title, progress) },
                shouldCancel = { archiveTaskCancelled }
            )
            provider.updatePanel(panelIndex) {
                it.copy(selectedFiles = emptySet(), swipeAnchorPath = null, isMultiSelectMode = false)
            }
            provider.reloadFiles(panelIndex, panel.path)
            provider.toastState.show(doneMsg)
        }
    }

    fun extractArchive(panelIndex: Int, archivePath: String, password: String? = null) {
        val archiveFile = File(archivePath)
        val outputDir = File(archiveFile.parentFile, archiveFile.nameWithoutExtension)

        startArchiveTask(Res.string.archive_extracting) {
            val title = getString(Res.string.archive_extracting)
            val doneMsg = getString(Res.string.archive_extract_done)
            ArchiveManager.extractZip(
                archiveFile = archiveFile,
                outputDirectory = outputDir,
                password = password,
                onProgress = { progress -> updateArchiveProgress(title, progress) },
                shouldCancel = { archiveTaskCancelled }
            )
            provider.reloadFiles(panelIndex, provider.getPanel(panelIndex).path)
            provider.toastState.show(doneMsg)
        }
    }

    fun extractSelectedArchive(panelIndex: Int, password: String? = null) {
        val archive = provider.getPanel(panelIndex).selectedFiles
            .map { File(it) }
            .firstOrNull { ArchiveManager.isArchiveFile(it) } ?: return
        extractArchive(panelIndex, archive.absolutePath, password)
    }

    fun cancelArchiveTask() {
        archiveTaskCancelled = true
        archiveTask?.cancel()
        _archiveTaskState.value = null
        scope.launch { provider.toastState.show(getString(Res.string.archive_task_cancelled)) }
    }

    fun previewApkAsArchive(apkInfoState: () -> zhiqiu.app.fileharbor.core.util.ApkInfo?, apkInfoPanelIndex: () -> Int, clearApkInfo: () -> Unit) {
        val info = apkInfoState() ?: return
        val panelIndex = apkInfoPanelIndex()
        if (panelIndex < 0) return
        clearApkInfo()
        previewArchive(panelIndex, info.filePath)
    }

    fun hasArchivePreview(panelIndex: Int): Boolean =
        provider.getPanel(panelIndex).archivePreview != null

    private fun signApkFile(apkFile: File) {
        val scheme = settingsRepository?.apkSignSchemeFirst()
        val signed = java.nio.file.Files.createTempFile(apkFile.absoluteFile.parentFile.toPath(), ".signed-", ".apk")
        try {
            zhiqiu.app.fileharbor.core.util.ApkSigner.signApk(
                inputApk = apkFile.absolutePath,
                outputApk = signed.toString(),
                keystoreInfo = keystoreRepository?.activeKeystore?.value,
                v1SigningEnabled = scheme?.v1Enabled ?: true,
                v2SigningEnabled = scheme?.v2Enabled ?: true,
                v3SigningEnabled = scheme?.v3Enabled ?: true,
            )
            zhiqiu.app.fileharbor.core.util.AndroidRecompileGuard.replaceFile(signed, apkFile.toPath())
        } finally {
            java.nio.file.Files.deleteIfExists(signed)
        }
    }

    private fun loadArchivePreview(
        panelIndex: Int,
        archivePath: String,
        innerPath: String,
        originPath: String,
        password: String? = null
    ) {
        val resolvedPath = ArchiveManager.resolvePreviewArchiveFile(File(archivePath)).absolutePath
        // 在调度 IO 前确定请求顺序，返回上层或退出后旧列表不能覆盖新目录。
        val token = Any()
        provider.updatePanel(panelIndex) {
            it.copy(fileListState = FileListState.Loading, archiveLoadToken = token)
        }
        scope.launch(Dispatchers.IO) {
            if (provider.getPanel(panelIndex).archiveLoadToken !== token) return@launch
            val result = runCatching {
                ArchiveManager.listZipEntries(File(resolvedPath), innerPath, password)
            }
            val failure = result.exceptionOrNull()
            val wrongMsg = getString(Res.string.archive_password_wrong)
            val reqMsg = getString(Res.string.archive_password_required)
            val failedMsg = getString(Res.string.archive_preview_failed)
            if (provider.getPanel(panelIndex).archiveLoadToken !== token) return@launch
            if (failure != null) {
                if (ArchiveManager.isPasswordRequiredError(failure)) {
                    _archivePasswordRequest.value = ArchivePasswordRequest(
                        panelIndex = panelIndex,
                        archivePath = resolvedPath,
                        innerPath = innerPath,
                        originPath = originPath,
                        wrongPassword = password != null
                    )
                    provider.updatePanel(panelIndex) {
                        if (it.archiveLoadToken !== token) return@updatePanel it
                        it.copy(
                            fileListState = FileListState.Error(
                                if (password != null) wrongMsg else reqMsg
                            ),
                            listEpoch = it.listEpoch + 1,
                        )
                    }
                } else {
                    provider.toastState.show(failedMsg)
                    val panel = provider.getPanel(panelIndex)
                    provider.updatePanel(panelIndex) {
                        if (it.archiveLoadToken !== token) return@updatePanel it
                        val cachedFiles = provider.cache()[panel.path]
                        it.copy(
                            fileListState = cachedFiles?.let { files ->
                                val hiddenFiltered = files.filter { f ->
                                    (provider.showHiddenFiles() || !f.isHidden) &&
                                        (!provider.hideOsJunkFiles() ||
                                            !zhiqiu.app.fileharbor.core.util.FileUtils.isOsJunkName(f.name))
                                }
                                val sorted = zhiqiu.app.fileharbor.core.util.FileUtils.sortFiles(hiddenFiltered, provider.sortConfig().field, provider.sortConfig().order)
                                if (sorted.isEmpty()) FileListState.Empty else FileListState.Success(sorted)
                            } ?: FileListState.Error(failedMsg),
                            listEpoch = it.listEpoch + 1,
                        )
                    }
                }
            } else {
                val files = result.getOrNull()!!
                val currentPreview = provider.getPanel(panelIndex).archivePreview
                val preservedDeleted = currentPreview?.deletedEntries ?: emptySet()
                val preservedInPlace = currentPreview?.inPlaceModified == true
                val preservedInPlaceNames = currentPreview?.inPlaceModifiedNames ?: emptySet()
                val tempDir = currentPreview?.tempExtractDir?.takeIf { it.isNotBlank() }
                    ?: File(getTempDir(), "archive_extract_${resolvedPath.hashCode()}").absolutePath
                File(tempDir).mkdirs()
                val preservedEntries = currentPreview?.extractedEntries
                    ?: loadExtractedEntriesMetadata(tempDir)
                val filteredFiles = files.filterNot { file ->
                    val entryPath = if (innerPath.isBlank()) file.name else "$innerPath/${file.name}"
                    val normalized = entryPath.trim('/')
                    preservedDeleted.any { deleted ->
                        normalized == deleted || normalized.startsWith("$deleted/")
                    }
                }
                val sortedFiles = zhiqiu.app.fileharbor.core.util.FileUtils.sortFiles(filteredFiles, provider.sortConfig().field, provider.sortConfig().order)
                provider.updatePanel(panelIndex) {
                    if (it.archiveLoadToken !== token) return@updatePanel it
                    it.copy(
                        path = ArchiveManager.archiveDisplayPath(resolvedPath, innerPath),
                        fileListState = if (sortedFiles.isEmpty()) FileListState.Empty else FileListState.Success(sortedFiles),
                        listEpoch = it.listEpoch + 1,
                        selectedFiles = emptySet(),
                        swipeAnchorPath = null,
                        isMultiSelectMode = false,
                        archivePreview = ArchivePreviewState(
                            archivePath = resolvedPath,
                            innerPath = innerPath,
                            originPath = originPath,
                            password = password,
                            deletedEntries = preservedDeleted,
                            extractedEntries = preservedEntries,
                            tempExtractDir = tempDir,
                            inPlaceModified = preservedInPlace,
                            inPlaceModifiedNames = preservedInPlaceNames,
                        )
                    )
                }
            }
        }
    }

    private fun extractArchiveEntry(preview: ArchivePreviewState, file: FileInfo, outputFile: File): File =
        extractEntryPath(preview, file.path, outputFile)

    private fun extractEntryPath(preview: ArchivePreviewState, entryPath: String, outputFile: File): File {
        ArchiveManager.extractSingleEntry(
            archiveFile = File(preview.archivePath),
            entryPath = entryPath,
            outputFile = outputFile,
            password = preview.password
        )
        return outputFile
    }

    /** 把包内条目提取到指定本地目录（用于「复制到另一面板」）。 */
    fun extractEntriesToDirectory(
        panelIndex: Int,
        entryPaths: List<String>,
        targetDirectory: String,
        onDone: (() -> Unit)? = null,
    ) {
        val preview = provider.getPanel(panelIndex).archivePreview ?: return
        if (FtpPathUtils.isFtpPath(targetDirectory)) {
            scope.launch { provider.toastState.show("暂不支持直接提取到 FTP 目录") }
            return
        }
        val allFiles = (provider.getPanel(panelIndex).fileListState as? FileListState.Success)?.files.orEmpty()
        val entries = entryPaths.mapNotNull { path -> allFiles.firstOrNull { it.path == path } }
        val target = File(targetDirectory)
        if (!target.exists()) target.mkdirs()
        startArchiveTask(Res.string.archive_extracting) {
            val total = entries.count { !it.isDirectory }
            var done = 0
            entries.forEach { entry ->
                if (entry.isDirectory) return@forEach
                extractEntryPath(preview, entry.path, File(target, File(entry.path).name))
                done++
                updateArchiveProgress("提取 $done/$total", if (total > 0) done * 100 / total else 100)
            }
            withContext(Dispatchers.Main) {
                provider.toastState.show("已提取 $done 个文件到 ${target.name}")
                onDone?.invoke()
            }
        }
    }

    private fun startArchiveTask(titleRes: StringResource, block: suspend () -> Unit) {
        if (archiveTask?.isActive == true) {
            scope.launch { provider.toastState.show(getString(Res.string.archive_task_running)) }
            return
        }
        archiveTaskCancelled = false
        archiveTask = scope.launch(Dispatchers.IO) {
            _archiveTaskState.value = ArchiveTaskState(getString(titleRes))
            runCatching { block() }.onFailure { e ->
                if (!archiveTaskCancelled) {
                    provider.toastState.show(getString(Res.string.archive_task_failed, e.message ?: ""))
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

    private companion object {
        private const val ENTRIES_METADATA_FILENAME = ".fileharbor_entries"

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
                AppLogger.logger.e(tag = "ArchiveManager") { "Failed to save entries metadata: ${e.message}" }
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
                AppLogger.logger.e(tag = "ArchiveManager") { "Failed to load entries metadata: ${e.message}" }
                emptyMap()
            }
        }
    }
}
