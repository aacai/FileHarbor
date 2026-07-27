package zhiqiu.app.fileobservers.ui.screen.filelist

import cafe.adriel.voyager.core.model.ScreenModel
import cafe.adriel.voyager.core.model.screenModelScope
import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.archive_apk_sign_failed
import fileobserverskm.shared.generated.resources.error_file_not_found
import fileobserverskm.shared.generated.resources.error_ftp_connection_failed
import fileobserverskm.shared.generated.resources.error_ftp_invalid_path
import fileobserverskm.shared.generated.resources.error_ftp_mount_not_found
import fileobserverskm.shared.generated.resources.error_invalid_path
import fileobserverskm.shared.generated.resources.error_no_permission
import fileobserverskm.shared.generated.resources.error_read_failed
import fileobserverskm.shared.generated.resources.error_unknown
import fileobserverskm.shared.generated.resources.toast_apk_info_failed_detail
import fileobserverskm.shared.generated.resources.toast_install_failed
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.getString
import zhiqiu.app.fileobservers.SignatureMismatchInfo
import zhiqiu.app.fileobservers.core.archive.ArchiveCreateOptions
import zhiqiu.app.fileobservers.core.ftp.FtpClientManager
import zhiqiu.app.fileobservers.core.ftp.FtpFileResolver
import zhiqiu.app.fileobservers.core.util.AndroidResourceDecoder
import zhiqiu.app.fileobservers.core.util.ApkInfo
import zhiqiu.app.fileobservers.core.util.ApkSigner
import zhiqiu.app.fileobservers.core.util.AppLogger
import zhiqiu.app.fileobservers.core.util.DeepSearchProgress
import zhiqiu.app.fileobservers.core.util.FileSearchEngine
import zhiqiu.app.fileobservers.core.util.SearchRequest
import zhiqiu.app.fileobservers.core.util.SearchScope
import zhiqiu.app.fileobservers.core.util.FileTypeUtils
import zhiqiu.app.fileobservers.core.util.FileUtils
import zhiqiu.app.fileobservers.core.util.FtpPathUtils
import zhiqiu.app.fileobservers.core.util.ResourceIdResolver
import zhiqiu.app.fileobservers.core.util.SortConfig
import zhiqiu.app.fileobservers.core.util.XmlResourceAnnotator
import zhiqiu.app.fileobservers.core.util.isImageFile
import zhiqiu.app.fileobservers.currentTimeMillis
import zhiqiu.app.fileobservers.data.FtpMountRepository
import zhiqiu.app.fileobservers.data.KeystoreInfo
import zhiqiu.app.fileobservers.data.KeystoreRepository
import zhiqiu.app.fileobservers.data.SettingsRepository
import zhiqiu.app.fileobservers.domain.model.FileInfo
import zhiqiu.app.fileobservers.domain.model.FileListState
import zhiqiu.app.fileobservers.getTempDir
import zhiqiu.app.fileobservers.installApk
import zhiqiu.app.fileobservers.ui.component.AppToast
import zhiqiu.app.fileobservers.ui.component.CustomToastState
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

data class DexMergeState(
    val showDialog: Boolean = false,
    val directory: String = "",
    val isMerging: Boolean = false,
    val result: String? = null
)

enum class DeepSearchState { IDLE, SEARCHING, DONE, CANCELLED }

data class FtpMountDialogState(
    val show: Boolean = false,
    val initialHost: String = "",
    val initialPort: Int = 21,
    val initialUsername: String = "",
    val initialPassword: String = "",
    val initialPath: String = ""
)

data class FileLoadingState(
    val visible: Boolean = false,
    val title: String = "",
    val message: String = "",
    val progress: Int = -1,
    val speed: String = "",
    val cancellable: Boolean = false,
    val cancelLabel: String = "",
    val onCancel: () -> Unit = {}
)

@OptIn(FlowPreview::class)
class FileManagerViewModel(
    val ftpMountRepository: FtpMountRepository = FtpMountRepository(),
    private val settingsRepository: SettingsRepository? = null,
) : ScreenModel, PanelContextProvider {

    companion object {
        const val PANEL_LEFT = 0
        const val PANEL_RIGHT = 1
        private val FTP_PATH_PATTERN = Regex("^(ftp|sftp)://(\\d+)/(.*)$")
        private const val EAGER_APK_ICON_PRELOAD = 40

        // 标记是否刚从压缩包内打开文件并返回，用于恢复压缩包浏览状态
        var isReturningFromArchiveFile: Boolean = false
    }

    /** 供 Dispatcher 等外部挂起任务使用，与 Screen 同生命周期 */
    val scope: CoroutineScope get() = screenModelScope

    private var welcomeShown = false

    /** 每个 ScreenModel 实例仅消费一次欢迎 toast */
    fun consumeWelcomeToast(): Boolean {
        if (welcomeShown) return false
        welcomeShown = true
        return true
    }

    fun isFtpPath(path: String): Boolean = path.startsWith("ftp://") || path.startsWith("sftp://")

    private val _panels = MutableStateFlow(List(2) { PanelState() })
    val panels: StateFlow<List<PanelState>> = _panels.asStateFlow()

    private val _sortConfig = MutableStateFlow(SortConfig())
    val sortConfig: StateFlow<SortConfig> = _sortConfig.asStateFlow()

    private val _activePanel = MutableStateFlow(PANEL_LEFT)
    val activePanel: StateFlow<Int> = _activePanel.asStateFlow()

    private val _isDecodingResource = MutableStateFlow(false)
    val isDecodingResource: StateFlow<Boolean> = _isDecodingResource.asStateFlow()

    private val _showHiddenFiles = MutableStateFlow(true)
    val showHiddenFiles: StateFlow<Boolean> = _showHiddenFiles.asStateFlow()

    private val _apkInfoState = MutableStateFlow<ApkInfo?>(null)
    val apkInfoState: StateFlow<ApkInfo?> = _apkInfoState.asStateFlow()

    private val _isLoadingApkInfo = MutableStateFlow(false)
    val isLoadingApkInfo: StateFlow<Boolean> = _isLoadingApkInfo.asStateFlow()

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

    private val _audioPreviewFile = MutableStateFlow<FileInfo?>(null)
    val audioPreviewFile: StateFlow<FileInfo?> = _audioPreviewFile.asStateFlow()

    private val _openTextFileEvent = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val openTextFileEvent: SharedFlow<String> = _openTextFileEvent.asSharedFlow()

    /** 从 APK 内打开的 XML：携带解码后的临时文件路径、来源 APK 路径与 entry 名，用于回编译写回。 */
    data class OpenAndroidXmlEvent(
        val filePath: String,
        val apkPath: String,
        val entryName: String,
    )

    private val _openAndroidXmlEvent =
        MutableSharedFlow<OpenAndroidXmlEvent>(extraBufferCapacity = 1)
    val openAndroidXmlEvent: SharedFlow<OpenAndroidXmlEvent> =
        _openAndroidXmlEvent.asSharedFlow()

    private val _dexMergeState = MutableStateFlow(DexMergeState())
    val dexMergeState: StateFlow<DexMergeState> = _dexMergeState.asStateFlow()

    private val _ftpDialogState = MutableStateFlow(FtpMountDialogState())
    val ftpDialogState: StateFlow<FtpMountDialogState> = _ftpDialogState.asStateFlow()

    private val _searchQueries = MutableSharedFlow<Pair<Int, String>>(extraBufferCapacity = 1)

    private val _fileSearchHistory = MutableStateFlow<List<String>>(emptyList())
    val fileSearchHistory: StateFlow<List<String>> = _fileSearchHistory.asStateFlow()

    private val _fileSearchCaseSensitive = MutableStateFlow(false)
    val fileSearchCaseSensitive: StateFlow<Boolean> = _fileSearchCaseSensitive.asStateFlow()

    private val _fileSearchUseRegex = MutableStateFlow(false)
    val fileSearchUseRegex: StateFlow<Boolean> = _fileSearchUseRegex.asStateFlow()

    // Deep search state
    private val _deepSearchResults = MutableStateFlow<List<FileInfo>>(emptyList())
    val deepSearchResults: StateFlow<List<FileInfo>> = _deepSearchResults.asStateFlow()

    private val _deepSearchState = MutableStateFlow(DeepSearchState.IDLE)
    val deepSearchState: StateFlow<DeepSearchState> = _deepSearchState.asStateFlow()

    private val _deepSearchProgress = MutableStateFlow(DeepSearchProgress())
    val deepSearchProgress: StateFlow<DeepSearchProgress> = _deepSearchProgress.asStateFlow()

    private var _deepSearchJob: Job? = null

    private val _fileLoadingState = MutableStateFlow(FileLoadingState())
    val fileLoadingState: StateFlow<FileLoadingState> = _fileLoadingState.asStateFlow()

    override fun showFileLoading(
        title: String,
        message: String,
        progress: Int,
        speed: String,
        cancellable: Boolean,
        cancelLabel: String,
        onCancel: () -> Unit
    ) {
        _fileLoadingState.value = FileLoadingState(
            visible = true,
            title = title,
            message = message,
            progress = progress,
            speed = speed,
            cancellable = cancellable,
            cancelLabel = cancelLabel,
            onCancel = onCancel
        )
    }

    override fun updateFileLoading(progress: Int, speed: String) {
        _fileLoadingState.update { it.copy(progress = progress, speed = speed) }
    }

    override fun hideFileLoading() {
        _fileLoadingState.value = FileLoadingState()
    }

    internal val archiveManager = ArchiveTaskManager(screenModelScope, this)
    internal val fileOpManager = FileOperationManager(screenModelScope, this)

    val archiveTaskState: StateFlow<ArchiveTaskState?> = archiveManager.archiveTaskState
    val archiveExitRequest: StateFlow<ArchiveExitRequest?> = archiveManager.archiveExitRequest
    val archivePasswordRequest: StateFlow<ArchivePasswordRequest?> = archiveManager.archivePasswordRequest

    // --- PanelContextProvider implementation ---
    override fun getPanel(index: Int): PanelState = _panels.value[index]
    override fun updatePanel(index: Int, transform: (PanelState) -> PanelState) {
        _panels.update { list ->
            if (index !in list.indices) return@update list
            list.toMutableList().apply { this[index] = transform(this[index]) }
        }
    }
    override fun loadFiles(index: Int, path: String, silent: Boolean) {
        doLoadFiles(index, path, silent)
    }
    override fun reloadFiles(index: Int, path: String) {
        fileOpManager.cache.remove(path)
        doLoadFiles(index, path)
    }
    override val toastState: CustomToastState = AppToast.state
    override fun showHiddenFiles(): Boolean = _showHiddenFiles.value
    override fun sortConfig(): SortConfig = _sortConfig.value
    override fun cache(): MutableMap<String, List<FileInfo>> = fileOpManager.cache

    // --- Audio preview ---
    fun showAudioPreview(file: FileInfo) { _audioPreviewFile.value = file }
    fun clearAudioPreview() { _audioPreviewFile.value = null }

    fun getImageFilesInDirectory(panelIndex: Int, directoryPath: String): List<FileInfo> {
        val panel = _panels.value.getOrElse(panelIndex) { return emptyList() }
        val files = when (panel.fileListState) {
            is FileListState.Success -> panel.fileListState.files
            else -> return emptyList()
        }
        return files.filter { !it.isDirectory && isImageFile(it.mimeType, it.name) }
    }

    // --- APK Info ---
    // 先加载完整信息再弹出详情弹窗，避免先显示空内容再刷新的别扭体验。
    fun loadApkInfoWithQuickPreview(panelIndex: Int, file: FileInfo) {
        screenModelScope.launch(Dispatchers.IO) {
            _isLoadingApkInfo.value = true
            val info = ApkInfo.loadFromFile(file.path)
            _isLoadingApkInfo.value = false
            if (info != null) {
                _apkInfoPanelIndex.value = panelIndex
                _apkInfoState.value = info
            } else {
                toastState.show(
                    getString(
                        Res.string.toast_apk_info_failed_detail,
                        "读不到 APK 图标"
                    )
                )
            }
        }
    }

    fun clearApkInfo() {
        _apkInfoState.value = null
        _apkInfoPanelIndex.value = -1
        _isLoadingApkInfo.value = false
    }

    fun previewApkAsArchive() {
        archiveManager.previewApkAsArchive(
            apkInfoState = { _apkInfoState.value },
            apkInfoPanelIndex = { _apkInfoPanelIndex.value },
            clearApkInfo = { clearApkInfo() }
        )
    }

    fun previewApkAsArchiveByPath(panelIndex: Int, apkPath: String) {
        screenModelScope.launch(Dispatchers.IO) {
            val info = ApkInfo.loadFromFile(apkPath)
            if (info != null) {
                _apkInfoPanelIndex.value = panelIndex
                _apkInfoState.value = info
                withContext(Dispatchers.Main) {
                    previewApkAsArchive()
                }
            } else {
                toastState.show(
                    getString(
                        Res.string.toast_apk_info_failed_detail,
                        "读不到 APK 图标"
                    )
                )
            }
        }
    }

    fun locateFile(panelIndex: Int, filePath: String) {
        val file = File(filePath)
        val parent = file.parentFile ?: return
        navigateTo(panelIndex, parent.absolutePath)
        updatePanel(panelIndex) {
            it.copy(selectedFiles = setOf(filePath), isMultiSelectMode = false)
        }
    }

    fun showApkFeatures() { _showApkFeatures.value = true }
    fun clearApkFeatures() { _showApkFeatures.value = false }
    fun showApkSignDialog() { _showApkSignDialog.value = true }
    fun clearApkSignDialog() { _showApkSignDialog.value = false }
    fun showApkUnsignedWarning() { _showApkUnsignedWarning.value = true }
    fun clearApkUnsignedWarning() { _showApkUnsignedWarning.value = false }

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
        screenModelScope.launch(Dispatchers.IO) {
            val success = installApk(apkPath)
            withContext(Dispatchers.Main) {
                if (!success) toastState.show(getString(Res.string.toast_install_failed))
                clearApkInfo()
            }
        }
    }

    fun uninstallThenInstall() {
        val info = _signatureMismatchInfo.value ?: return
        val apkPath = _pendingInstallApk ?: return
        _signatureMismatchInfo.value = null
        _pendingInstallApk = null
        screenModelScope.launch(Dispatchers.IO) {
            uninstallApp(info.packageName)
            kotlinx.coroutines.delay(1000)
            val success = installApk(apkPath)
            withContext(Dispatchers.Main) {
                if (!success) toastState.show(getString(Res.string.toast_install_failed))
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
        _showApkSignDialog.value = false

        val keystoreInfo = keystoreRepository?.activeKeystore?.value

        screenModelScope.launch(Dispatchers.IO) {
            if (!inputApk.exists()) {
                toastState.show(getString(Res.string.error_file_not_found))
                return@launch
            }
            _isSigningApk.value = true
            val signResult = runCatching {
                val outputName = "${inputApk.nameWithoutExtension}_sign.${inputApk.extension}"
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
            }
            val failure = signResult.exceptionOrNull()
            if (failure != null) {
                toastState.show(getString(Res.string.archive_apk_sign_failed, failure.message ?: ""))
            } else {
                _apkInfoState.value = null
                fileOpManager.refreshActivePanel { _activePanel.value }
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

    // --- Hidden files ---
    fun setShowHiddenFiles(show: Boolean) {
        _showHiddenFiles.value = show
        _panels.value.forEachIndexed { index, panel ->
            if (panel.path.isBlank()) return@forEachIndexed
            if (panel.archivePreview != null) {
                val preview = panel.archivePreview
                archiveManager.previewArchive(index, preview.archivePath, preview.innerPath, preview.originPath, preview.password)
            } else {
                doLoadFiles(index, panel.path, silent = true)
            }
        }
    }

    // --- DEX merge ---
    fun showDexMergeDialog(directory: String) {
        _dexMergeState.value = DexMergeState(showDialog = true, directory = directory)
    }

    fun dismissDexMergeDialog() {
        _dexMergeState.value = _dexMergeState.value.copy(showDialog = false)
    }

    fun startDexMerge() {
        _dexMergeState.value = _dexMergeState.value.copy(isMerging = true)
    }

    fun finishDexMerge(result: String) {
        _dexMergeState.value = DexMergeState(result = result)
    }

    fun clearDexMergeResult() {
        _dexMergeState.value = DexMergeState()
    }

    // --- FTP mount dialog ---
    fun showFtpMountDialog(
        host: String = "",
        port: Int = 21,
        username: String = "",
        password: String = "",
        path: String = ""
    ) {
        _ftpDialogState.value = FtpMountDialogState(
            show = true,
            initialHost = host,
            initialPort = port,
            initialUsername = username,
            initialPassword = password,
            initialPath = path
        )
    }

    fun dismissFtpMountDialog() {
        _ftpDialogState.value = FtpMountDialogState()
    }

    // --- Navigation ---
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
        doLoadFiles(panelIndex, path)
    }

    fun navigateUp(panelIndex: Int) {
        val panel = _panels.value[panelIndex]
        if (panel.archivePreview != null) {
            archiveManager.navigateUpInArchive(panelIndex)
            return
        }
        val path = panel.path
        if (isFtpPath(path)) {
            val parent = getFtpParentPath(path)
            if (parent != null) {
                navigateTo(panelIndex, parent)
            }
            return
        }
        val parent = File(path).parent
        if (parent != null) navigateTo(panelIndex, parent)
    }

    fun setActivePanel(panelIndex: Int) {
        _activePanel.value = panelIndex
    }

    /**
     * 同步另一侧面板到当前 active 面板的目录
     * 如果 active 面板在压缩包/APK 预览中，则同步到压缩包路径
     */
    fun syncOtherPanelToActive() {
        val activeIdx = _activePanel.value
        val otherIdx = if (activeIdx == PANEL_LEFT) PANEL_RIGHT else PANEL_LEFT
        val activePanel = _panels.value[activeIdx]

        val targetPath = if (activePanel.archivePreview != null) {
            File(activePanel.archivePreview.archivePath).parent ?: activePanel.path
        } else {
            activePanel.path
        }

        if (targetPath.isNotBlank()) {
            navigateTo(otherIdx, targetPath)
        }
    }

    fun updateSearchQuery(panelIndex: Int, query: String, caseSensitive: Boolean = _fileSearchCaseSensitive.value, useRegex: Boolean = _fileSearchUseRegex.value) {
        _fileSearchCaseSensitive.value = caseSensitive
        _fileSearchUseRegex.value = useRegex
        updatePanel(panelIndex) { it.copy(searchQuery = query) }
        if (_panels.value[panelIndex].archivePreview != null) return
        _searchQueries.tryEmit(Pair(panelIndex, query))
    }

    fun addFileSearchHistory(query: String) {
        if (query.isBlank()) return
        _fileSearchHistory.update { history ->
            (listOf(query) + history.filter { it != query }).take(20)
        }
    }

    fun startDeepSearch(
        query: String,
        caseSensitive: Boolean,
        useRegex: Boolean,
        contentQuery: String? = null,
        onlyTextFiles: Boolean = true
    ) {
        cancelDeepSearch()
        _deepSearchResults.value = emptyList()
        _deepSearchProgress.value = DeepSearchProgress()
        _deepSearchState.value = DeepSearchState.SEARCHING

        val panel = _panels.value[_activePanel.value]
        val maxResults = 500
        val request = buildSearchRequest(panel, query, caseSensitive, useRegex, contentQuery, onlyTextFiles)

        _deepSearchJob = screenModelScope.launch(Dispatchers.IO) {
            val batch = mutableListOf<FileInfo>()
            var lastFlush = 0L
            var lastProgressEmit = 0L
            var contentUnsupportedSticky = false
            var foundCount = 0

            FileSearchEngine.search(request) { p ->
                contentUnsupportedSticky = contentUnsupportedSticky || p.contentUnsupported
                val now = currentTimeMillis()
                if (now - lastProgressEmit > 100) {
                    _deepSearchProgress.value = p.copy(found = foundCount, contentUnsupported = contentUnsupportedSticky)
                    lastProgressEmit = now
                }
            }.collect { file ->
                if (foundCount >= maxResults) {
                    _deepSearchJob?.cancel()
                    return@collect
                }
                batch.add(file)
                foundCount++
                val now = currentTimeMillis()
                if (batch.size >= 64 || now - lastFlush > 100) {
                    _deepSearchResults.value = _deepSearchResults.value + batch
                    batch.clear()
                    lastFlush = now
                }
            }

            if (batch.isNotEmpty()) {
                _deepSearchResults.value = _deepSearchResults.value + batch
            }
            if (_deepSearchState.value == DeepSearchState.SEARCHING) {
                _deepSearchState.value = DeepSearchState.DONE
            }
        }
    }

    private fun buildSearchRequest(
        panel: PanelState,
        name: String,
        caseSensitive: Boolean,
        useRegex: Boolean,
        contentQuery: String?,
        onlyTextFiles: Boolean
    ): SearchRequest {
        val scope = when {
            panel.archivePreview != null ->
                SearchScope.Archive(panel.archivePreview.archivePath, panel.archivePreview.password)
            FtpPathUtils.isFtpPath(panel.path) ->
                SearchScope.FtpCached(fileOpManager.cache[panel.path] ?: emptyList())
            else ->
                SearchScope.Local(panel.path)
        }
        return SearchRequest(
            scope = scope,
            nameQuery = name,
            caseSensitive = caseSensitive,
            useRegex = useRegex,
            contentQuery = contentQuery?.takeIf { it.isNotBlank() },
            onlyTextFiles = onlyTextFiles
        )
    }

    fun cancelDeepSearch() {
        _deepSearchJob?.cancel()
        _deepSearchJob = null
        if (_deepSearchState.value == DeepSearchState.SEARCHING) {
            _deepSearchState.value = DeepSearchState.CANCELLED
        }
    }

    fun clearDeepSearch() {
        cancelDeepSearch()
        _deepSearchResults.value = emptyList()
        _deepSearchProgress.value = DeepSearchProgress()
        _deepSearchState.value = DeepSearchState.IDLE
    }

    fun navigateToSearchResult(file: FileInfo) {
        val panelIndex = _activePanel.value
        val panel = _panels.value[panelIndex]

        if (panel.archivePreview != null) {
            val parentPath = file.path.substringBeforeLast('/', "")
            archiveManager.openArchiveDirectory(panelIndex, parentPath)
        } else {
            val parentDir = File(file.path).parent ?: return
            navigateTo(panelIndex, parentDir)
        }
    }

    fun updateSortConfig(config: SortConfig) {
        _sortConfig.value = config
    }

    // --- Selection ---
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
                is FileListState.Success -> panel.fileListState.files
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

    fun selectRangeFiles(panelIndex: Int, fromPath: String, toPath: String) {
        updatePanel(panelIndex) { panel ->
            val files = when (panel.fileListState) {
                is FileListState.Success -> panel.fileListState.files
                else -> return@updatePanel panel
            }
            val from = files.indexOfFirst { it.path == fromPath }
            val to = files.indexOfFirst { it.path == toPath }
            if (from == -1 || to == -1) return@updatePanel panel
            val range = if (from <= to) from..to else to..from
            panel.copy(
                selectedFiles = files.slice(range).map { it.path }.toSet(),
                isMultiSelectMode = true,
            )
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

    fun moveSelection(panelIndex: Int, delta: Int) {
        val panel = _panels.value.getOrElse(panelIndex) { return }
        val files = when (panel.fileListState) {
            is FileListState.Success -> panel.fileListState.files
            else -> return
        }
        if (files.isEmpty()) return

        val currentIndex = panel.selectedFiles.firstOrNull()
            ?.let { selected -> files.indexOfFirst { it.path == selected } }
            ?.takeIf { it != -1 }
        val nextIndex = when {
            currentIndex == null -> if (delta > 0) 0 else files.lastIndex
            else -> (currentIndex + delta).coerceIn(0, files.lastIndex)
        }
        updatePanel(panelIndex) {
            it.copy(
                selectedFiles = setOf(files[nextIndex].path),
                isMultiSelectMode = false,
                swipeAnchorPath = null
            )
        }
    }

    fun openSelectedFile(panelIndex: Int, onOpen: (FileInfo) -> Unit) {
        val panel = _panels.value.getOrElse(panelIndex) { return }
        val files = when (panel.fileListState) {
            is FileListState.Success -> panel.fileListState.files
            else -> return
        }
        val selected = panel.selectedFiles.singleOrNull() ?: return
        files.firstOrNull { it.path == selected }?.let(onOpen)
    }

    // --- Android resource decoding ---
    fun openAndroidResourceFile(
        file: FileInfo,
        apkPath: String? = null,
        entryName: String? = null,
    ) {
        _isDecodingResource.value = true
        screenModelScope.launch(Dispatchers.IO) {
            val srcFile = File(file.path)
            // 压缩包预览带 archivePath；否则向上查找邻近 .apk，以便用 arsc 解成 @type/name
            val resolvedApk = apkPath?.takeIf { it.isNotBlank() }
                ?: ResourceIdResolver.findApkForDex(file.path)
            val decodedFile = decodeAndroidResourceIfNeeded(srcFile, resolvedApk)
            if (resolvedApk != null) {
                _openAndroidXmlEvent.tryEmit(
                    OpenAndroidXmlEvent(
                        filePath = decodedFile.absolutePath,
                        apkPath = resolvedApk,
                        entryName = entryName ?: file.path,
                    ),
                )
            } else {
                _openTextFileEvent.tryEmit(decodedFile.absolutePath)
            }
            _isDecodingResource.value = false
        }
    }

    private fun decodeAndroidResourceIfNeeded(file: File, apkPath: String? = null): File {
        if (AndroidResourceDecoder.isBinaryXml(file)) {
            val resourceTable = apkPath?.let { ResourceIdResolver.getResourceTable(it) }
            var decoded = AndroidResourceDecoder.decodeBinaryXml(file, resourceTable)
            val annotateOpts = settingsRepository?.xmlAnnotateOptionsFirst()
                ?: XmlResourceAnnotator.Options.DEFAULT
            if (annotateOpts.enabled && !apkPath.isNullOrBlank()) {
                val resMap = ResourceIdResolver.resolveFromApk(apkPath)
                if (resMap.isNotEmpty()) {
                    decoded = runCatching {
                        XmlResourceAnnotator.annotate(
                            xml = decoded,
                            resourceMap = resMap,
                            apkPath = apkPath,
                            options = annotateOpts,
                            resourceTable = resourceTable,
                        )
                    }.getOrDefault(decoded)
                }
            }
            val tempDir = File(getTempDir(), "decoded_res_${currentTimeMillis()}")
            tempDir.mkdirs()
            val tempFile = File(tempDir, file.name)
            tempFile.writeText(decoded)
            return tempFile
        }
        if (AndroidResourceDecoder.isArscFile(file)) {
            val decoded = AndroidResourceDecoder.decodeArsc(file)
            val tempDir = File(getTempDir(), "decoded_res_${currentTimeMillis()}")
            tempDir.mkdirs()
            val tempFile = File(tempDir, file.name)
            tempFile.writeText(decoded)
            return tempFile
        }
        return file
    }

    // --- Delegated to archiveManager ---
    fun previewArchive(panelIndex: Int, archivePath: String, password: String? = null) =
        archiveManager.previewArchive(panelIndex, archivePath, password)
    fun previewArchive(panelIndex: Int, archivePath: String, innerPath: String, originPath: String, password: String? = null) =
        archiveManager.previewArchive(panelIndex, archivePath, innerPath, originPath, password)
    fun openArchiveDirectory(panelIndex: Int, innerPath: String) =
        archiveManager.openArchiveDirectory(panelIndex, innerPath)
    fun openArchiveFile(panelIndex: Int, file: FileInfo, onResolved: (FileInfo) -> Unit) =
        archiveManager.openArchiveFile(panelIndex, file, onResolved)
    fun prepareArchiveImagePreview(panelIndex: Int, selectedEntry: FileInfo, resolvedFile: FileInfo, onReady: (List<String>, Int) -> Unit) =
        archiveManager.prepareArchiveImagePreview(panelIndex, selectedEntry, resolvedFile, onReady)
    fun extractAllDexFromArchive(panelIndex: Int, onResult: (String, Map<String, Long>) -> Unit) =
        archiveManager.extractAllDexFromArchive(panelIndex, onResult)
    fun confirmArchiveExitSave(createBackup: Boolean = false) =
        archiveManager.confirmArchiveExitSave(createBackup)
    fun confirmArchiveExitDiscard() = archiveManager.confirmArchiveExitDiscard()
    fun cancelArchiveExit() = archiveManager.cancelArchiveExit()
    fun deleteArchiveEntry(panelIndex: Int, entryPath: String) =
        archiveManager.deleteArchiveEntry(panelIndex, entryPath)
    fun deleteSelectedArchiveEntries(panelIndex: Int) =
        archiveManager.deleteSelectedArchiveEntries(panelIndex)
    fun compressFile(panelIndex: Int, path: String, options: ArchiveCreateOptions) =
        archiveManager.compressFile(panelIndex, path, options)
    fun compressSelection(panelIndex: Int, options: ArchiveCreateOptions) =
        archiveManager.compressSelection(panelIndex, options)
    fun extractArchive(panelIndex: Int, archivePath: String, password: String? = null) =
        archiveManager.extractArchive(panelIndex, archivePath, password)
    fun extractSelectedArchive(panelIndex: Int, password: String? = null) =
        archiveManager.extractSelectedArchive(panelIndex, password)
    fun cancelArchiveTask() = archiveManager.cancelArchiveTask()
    fun submitArchivePassword(password: String?) = archiveManager.submitArchivePassword(password)
    fun cancelArchivePasswordRequest() = archiveManager.cancelArchivePasswordRequest()

    // --- Delegated to fileOpManager ---
    fun refreshPanel(panelIndex: Int) {
        val preview = _panels.value[panelIndex].archivePreview
        if (preview != null) {
            archiveManager.previewArchive(panelIndex, preview.archivePath, preview.innerPath, preview.originPath, preview.password)
        } else {
            fileOpManager.refreshPanel(panelIndex)
        }
    }

    fun refreshActivePanel() = refreshPanel(_activePanel.value)

    /** 回到前台时刷新所有已打开面板；silent 加载不先清空列表，滚动位置可保留 */
    fun refreshAllPanelsOnResume() {
        _panels.value.forEachIndexed { index, panel ->
            if (panel.path.isNotBlank() || panel.archivePreview != null) {
                refreshPanel(index)
            }
        }
    }
    fun createNewFolder(panelIndex: Int) = fileOpManager.createNewFolder(panelIndex)
    fun isPreviewableArchive(path: String): Boolean = fileOpManager.isPreviewableArchive(path)
    fun isSplitZipSelection(panelIndex: Int): Boolean = fileOpManager.isSplitZipSelection(panelIndex)
    fun requestBatchDelete(panelIndex: Int): Pair<Int, Long>? = fileOpManager.requestBatchDelete(panelIndex)
    fun confirmBatchDelete(panelIndex: Int) = fileOpManager.confirmBatchDelete(panelIndex)
    fun cancelBatchDelete() = fileOpManager.cancelBatchDelete()
    fun deleteFile(panelIndex: Int, path: String) = fileOpManager.deleteFile(panelIndex, path)
    fun batchRenameFiles(panelIndex: Int, template: String) = fileOpManager.batchRenameFiles(panelIndex, template)
    fun renameFile(panelIndex: Int, path: String, newName: String) = fileOpManager.renameFile(panelIndex, path, newName)
    fun copyFileToOtherPanel(panelIndex: Int, path: String) = fileOpManager.copyFileToOtherPanel(panelIndex, path)
    fun moveFileToOtherPanel(panelIndex: Int, path: String) = fileOpManager.moveFileToOtherPanel(panelIndex, path)
    fun copySelectionToOtherPanel(panelIndex: Int) = fileOpManager.copySelectionToOtherPanel(panelIndex)
    fun moveSelectionToOtherPanel(panelIndex: Int) = fileOpManager.moveSelectionToOtherPanel(panelIndex)
    fun copyFileToPath(panelIndex: Int, path: String, targetDirectoryPath: String) =
        fileOpManager.copyFileToPath(panelIndex, path, targetDirectoryPath)
    fun moveFileToPath(panelIndex: Int, path: String, targetDirectoryPath: String) =
        fileOpManager.moveFileToPath(panelIndex, path, targetDirectoryPath)
    fun copySelectionToPath(panelIndex: Int, targetDirectoryPath: String) =
        fileOpManager.copySelectionToPath(panelIndex, targetDirectoryPath)
    fun moveSelectionToPath(panelIndex: Int, targetDirectoryPath: String) =
        fileOpManager.moveSelectionToPath(panelIndex, targetDirectoryPath)
    fun dropFilesOntoPanel(
        targetPanelIndex: Int,
        paths: List<String>,
        isCopy: Boolean,
        sourcePanelIndex: Int?,
    ) = fileOpManager.dropFilesOntoPanel(targetPanelIndex, paths, isCopy, sourcePanelIndex)
    fun dropFilesToPath(
        targetPanelIndex: Int,
        targetDirectoryPath: String,
        paths: List<String>,
        isCopy: Boolean,
        sourcePanelIndex: Int?,
    ) = fileOpManager.dropFilesToPath(targetPanelIndex, targetDirectoryPath, paths, isCopy, sourcePanelIndex)
    fun refreshPanelAfterExternalMove(panelIndex: Int, movedPaths: List<String>) =
        fileOpManager.refreshPanelAfterExternalMove(panelIndex, movedPaths)
    fun dropFilesOntoArchive(targetPanelIndex: Int, archivePath: String, paths: List<String>) =
        fileOpManager.dropFilesOntoArchive(targetPanelIndex, archivePath, paths)

    // --- Init ---
    init {
        FtpFileResolver.repository = ftpMountRepository

        _sortConfig
            .onEach { config ->
                _panels.value.forEachIndexed { index, panel ->
                    if (panel.fileListState is FileListState.Success) {
                        val files = panel.fileListState.files
                        val filtered = if (_showHiddenFiles.value) files else files.filterNot { it.name.startsWith(".") }
                        val sorted = FileUtils.sortFiles(filtered, config.field, config.order)
                        updatePanel(index) { it.copy(fileListState = FileListState.Success(sorted)) }
                    }
                }
            }
            .launchIn(screenModelScope)

        _searchQueries
            .debounce(300)
            .onEach { (panelIndex, query) ->
                val panel = _panels.value[panelIndex]
                if (query.isBlank()) {
                    doLoadFiles(panelIndex, panel.path)
                } else {
                    searchFiles(panelIndex, query)
                }
            }
            .launchIn(screenModelScope)
    }

    private fun doLoadFiles(panelIndex: Int, path: String, silent: Boolean = false) {
        AppLogger.logger.i(tag = "loadFiles") { "panelIndex=$panelIndex, path=$path, silent=$silent" }
        screenModelScope.launch(Dispatchers.IO) {
            if (!silent) {
                updatePanel(panelIndex) { it.copy(fileListState = FileListState.Loading) }
            }

            if (isFtpPath(path)) {
                loadFtpFiles(panelIndex, path)
                return@launch
            }

            val invalidPathMsg = getString(Res.string.error_invalid_path)
            val result = runCatching {
                val dir = File(path)
                require(dir.exists() && dir.isDirectory) { invalidPathMsg }
                FileUtils.scanDirectory(dir).also { fileOpManager.cache[path] = it }
            }
            val files = result.getOrNull()
            if (files != null) {
                AppLogger.logger.i(tag = "loadFiles") { "success: panelIndex=$panelIndex, path=$path, fileCount=${files.size}" }
                val filtered = if (_showHiddenFiles.value) files else files.filterNot { it.name.startsWith(".") }
                val config = _sortConfig.value
                val sorted = FileUtils.sortFiles(filtered, config.field, config.order)
                // 先串行预取 APK 图标再展示，避免首帧只有兜底、后续并发写丢刷新
                val apkPaths = sorted
                    .asSequence()
                    .filter { !it.isDirectory && FileTypeUtils.isApkFile(it.name) }
                    .map { it.path }
                    .toList()
                if (apkPaths.isNotEmpty()) {
                    val eager = apkPaths.take(EAGER_APK_ICON_PRELOAD)
                    ApkIconRepository.preload(eager)
                    if (apkPaths.size > eager.size) {
                        ApkIconRepository.requestLoad(apkPaths.drop(eager.size), screenModelScope)
                    }
                }
                val state = if (sorted.isEmpty()) FileListState.Empty else FileListState.Success(sorted)
                updatePanel(panelIndex) { it.copy(fileListState = state) }
            } else {
                val e = result.exceptionOrNull()!!
                AppLogger.logger.e(tag = "loadFiles") { "failed: panelIndex=$panelIndex, path=$path, error=${e.message}" }
                val readFailedMsg = getString(Res.string.error_read_failed, e.message ?: "")
                val unknownMsg = getString(Res.string.error_unknown)
                val msg = when (e) {
                    is SecurityException -> getString(Res.string.error_no_permission)
                    is IOException -> readFailedMsg
                    else -> e.message ?: unknownMsg
                }
                updatePanel(panelIndex) { it.copy(fileListState = FileListState.Error(msg)) }
            }
        }
    }

    private fun requestApkIcons(files: List<FileInfo>) {
        val apkPaths = files
            .asSequence()
            .filter { !it.isDirectory && FileTypeUtils.isApkFile(it.name) }
            .map { it.path }
            .toList()
        if (apkPaths.isNotEmpty()) {
            ApkIconRepository.requestLoad(apkPaths, screenModelScope)
        }
    }

    private suspend fun loadFtpFiles(panelIndex: Int, path: String) {
        val ftpInvalidPath = getString(Res.string.error_ftp_invalid_path)
        val ftpMountNotFound = getString(Res.string.error_ftp_mount_not_found)
        val ftpConnectionFailed = getString(Res.string.error_ftp_connection_failed)

        val match = FTP_PATH_PATTERN.find(path)
        if (match == null) {
            updatePanel(panelIndex) { it.copy(fileListState = FileListState.Error(ftpInvalidPath)) }
            return
        }

        val mountId = match.groupValues[2].toLongOrNull()
        if (mountId == null) {
            updatePanel(panelIndex) { it.copy(fileListState = FileListState.Error(ftpMountNotFound)) }
            return
        }

        val mount = ftpMountRepository.getById(mountId)
        if (mount == null) {
            updatePanel(panelIndex) { it.copy(fileListState = FileListState.Error(ftpMountNotFound)) }
            return
        }

        val remotePath = "/${match.groupValues[3]}".ifBlank { "/" }
        val result = FtpClientManager.listFiles(mount, remotePath)

        result.fold(
            onSuccess = { files ->
                AppLogger.logger.i(tag = "loadFiles") { "ftp success: panelIndex=$panelIndex, path=$path, fileCount=${files.size}" }
                fileOpManager.cache[path] = files
                val filtered = if (_showHiddenFiles.value) files else files.filterNot { it.name.startsWith(".") }
                val config = _sortConfig.value
                val sorted = FileUtils.sortFiles(filtered, config.field, config.order)
                val state = if (sorted.isEmpty()) FileListState.Empty else FileListState.Success(sorted)
                updatePanel(panelIndex) { it.copy(fileListState = state) }
            },
            onFailure = { e ->
                AppLogger.logger.e(tag = "loadFiles") { "ftp failed: panelIndex=$panelIndex, path=$path, error=${e.message}" }
                updatePanel(panelIndex) { it.copy(fileListState = FileListState.Error(e.message ?: ftpConnectionFailed)) }
            }
        )
    }

    private fun getFtpParentPath(path: String): String? {
        val match = FTP_PATH_PATTERN.find(path) ?: return null
        val protocol = match.groupValues[1]
        val mountId = match.groupValues[2]
        val remotePath = match.groupValues[3]

        if (remotePath.isBlank()) return null

        val parentPath = remotePath.substringBeforeLast('/', "")
        return "$protocol://$mountId/$parentPath"
    }

    private fun searchFiles(panelIndex: Int, query: String) {
        screenModelScope.launch(Dispatchers.IO) {
            val panel = _panels.value[panelIndex]
            val allFiles = fileOpManager.cache[panel.path]
                ?: when (panel.fileListState) {
                    is FileListState.Success -> panel.fileListState.files
                    else -> return@launch
                }
            val caseSensitive = _fileSearchCaseSensitive.value
            val useRegex = _fileSearchUseRegex.value
            val regexOptions = if (caseSensitive) emptySet() else setOf(RegexOption.IGNORE_CASE)
            val regex = if (useRegex) {
                try { Regex(query, regexOptions) } catch (_: Exception) { return@launch }
            } else null

            val filtered = allFiles
                .let { if (_showHiddenFiles.value) it else it.filterNot { f -> f.name.startsWith(".") } }
                .filter { file ->
                    if (regex != null) {
                        regex.containsMatchIn(file.name)
                    } else {
                        file.name.contains(query, ignoreCase = !caseSensitive)
                    }
                }
            val config = _sortConfig.value
            val sorted = FileUtils.sortFiles(filtered, config.field, config.order)
            val state = if (sorted.isEmpty()) FileListState.Empty else FileListState.Success(sorted)
            updatePanel(panelIndex) { it.copy(fileListState = state) }
        }
    }
}
