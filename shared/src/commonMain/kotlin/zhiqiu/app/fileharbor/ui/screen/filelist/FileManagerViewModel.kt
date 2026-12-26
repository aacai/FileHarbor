package zhiqiu.app.fileharbor.ui.screen.filelist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import fileharbor.shared.generated.resources.Res
import fileharbor.shared.generated.resources.apk_info_failed_icon
import fileharbor.shared.generated.resources.archive_apk_sign_failed
import fileharbor.shared.generated.resources.error_file_not_found
import fileharbor.shared.generated.resources.error_remote_connection_failed
import fileharbor.shared.generated.resources.error_ftp_invalid_path
import fileharbor.shared.generated.resources.error_ftp_mount_not_found
import fileharbor.shared.generated.resources.error_invalid_path
import fileharbor.shared.generated.resources.error_no_permission
import fileharbor.shared.generated.resources.error_no_permission_root_only
import fileharbor.shared.generated.resources.error_no_permission_android
import fileharbor.shared.generated.resources.error_no_permission_desktop_cmd
import fileharbor.shared.generated.resources.error_no_permission_tcc
import fileharbor.shared.generated.resources.error_permission_title
import fileharbor.shared.generated.resources.error_read_failed
import fileharbor.shared.generated.resources.error_unknown
import fileharbor.shared.generated.resources.storage_access_android_data_cancelled
import fileharbor.shared.generated.resources.storage_access_android_data_failed
import fileharbor.shared.generated.resources.toast_apk_info_failed_detail
import fileharbor.shared.generated.resources.toast_install_failed
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.serialization.json.Json
import kotlinx.serialization.encodeToString
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.getString
import zhiqiu.app.fileharbor.SignatureMismatchInfo
import zhiqiu.app.fileharbor.core.archive.ArchiveCreateOptions
import zhiqiu.app.fileharbor.core.saf.buildSafInitialUriForPath
import zhiqiu.app.fileharbor.core.saf.getSafParentPath
import zhiqiu.app.fileharbor.core.saf.isRestrictedAndroidStoragePath
import zhiqiu.app.fileharbor.core.saf.isSafPath
import zhiqiu.app.fileharbor.core.saf.needsSafAuthorization
import zhiqiu.app.fileharbor.core.saf.persistSafTreeForFilePath
import zhiqiu.app.fileharbor.core.saf.resolveSafUriForFilePath
import zhiqiu.app.fileharbor.core.remote.RemoteFileManager
import zhiqiu.app.fileharbor.ui.component.SafFolderRequest
import zhiqiu.app.fileharbor.core.ftp.FtpFileResolver
import zhiqiu.app.fileharbor.core.util.AndroidResourceDecoder
import zhiqiu.app.fileharbor.core.util.ApkInfo
import zhiqiu.app.fileharbor.core.util.ApkSigner
import zhiqiu.app.fileharbor.core.util.HapSigner
import zhiqiu.app.fileharbor.core.util.AppLogger
import zhiqiu.app.fileharbor.core.util.DeepSearchHighlight
import zhiqiu.app.fileharbor.core.util.DeepSearchProgress
import zhiqiu.app.fileharbor.core.util.DexParser
import zhiqiu.app.fileharbor.core.util.FileSearchEngine
import zhiqiu.app.fileharbor.core.util.SearchRequest
import zhiqiu.app.fileharbor.core.util.SearchScope
import zhiqiu.app.fileharbor.core.util.SearchCriteria
import zhiqiu.app.fileharbor.core.util.SavedSearch
import zhiqiu.app.fileharbor.core.util.FileTypeUtils
import zhiqiu.app.fileharbor.core.util.FileUtils
import zhiqiu.app.fileharbor.core.util.FtpPathUtils
import zhiqiu.app.fileharbor.core.util.ResourceIdResolver
import zhiqiu.app.fileharbor.core.util.VirtualRootPaths
import zhiqiu.app.fileharbor.core.util.listFileSystemRoots
import zhiqiu.app.fileharbor.core.util.rootLaunchCommand
import zhiqiu.app.fileharbor.core.util.SortConfig
import zhiqiu.app.fileharbor.core.util.XmlResourceAnnotator
import zhiqiu.app.fileharbor.core.util.isImageFile
import zhiqiu.app.fileharbor.currentTimeMillis
import zhiqiu.app.fileharbor.checkApkSignatureMatch
import zhiqiu.app.fileharbor.data.FtpMountRepository
import zhiqiu.app.fileharbor.data.KeystoreInfo
import zhiqiu.app.fileharbor.data.KeystoreRepository
import zhiqiu.app.fileharbor.data.SettingsRepository
import zhiqiu.app.fileharbor.data.SettingsPersistence
import zhiqiu.app.fileharbor.domain.model.FileInfo
import zhiqiu.app.fileharbor.domain.model.FileListState
import zhiqiu.app.fileharbor.getTempDir
import zhiqiu.app.fileharbor.installApk
import zhiqiu.app.fileharbor.ui.component.AppToast
import zhiqiu.app.fileharbor.ui.component.CustomToastState
import zhiqiu.app.fileharbor.uninstallApp
import java.io.File
import java.io.IOException
import java.util.concurrent.atomic.AtomicBoolean
import zhiqiu.app.fileharbor.core.batch.BatchSummary
import zhiqiu.app.fileharbor.core.batch.ConflictStrategy
import zhiqiu.app.fileharbor.core.batch.CopyProcessor
import zhiqiu.app.fileharbor.core.batch.MoveProcessor
import zhiqiu.app.fileharbor.core.batch.OutputMode
import zhiqiu.app.fileharbor.core.batch.planBatch
import zhiqiu.app.fileharbor.core.batch.resolveOutputDirectory
import zhiqiu.app.fileharbor.core.batch.runBatch

data class PanelState(
    val path: String = "",
    val fileListState: FileListState = FileListState.Loading,
    val selectedFiles: Set<String> = emptySet(),
    val searchQuery: String = "",
    val swipeAnchorPath: String? = null,
    val isMultiSelectMode: Boolean = false,
    val archivePreview: ArchivePreviewState? = null,
    /** 仅用于返回子页面后高亮文件名（不改背景/不进多选），其余文件操作或刷新时清掉 */
    val lastOpenedPath: String? = null,
    /** 从压缩包内打开文件后置位，随面板持久化，重建时恢复压缩包浏览状态 */
    val isReturningFromArchiveFile: Boolean = false,
    /**
     * 列表加载完成（成功/失败/空）时递增。
     * silent 刷新内容不变时 FileListState 可能 equals，用它驱动下拉刷新结束。
     */
    val listEpoch: Long = 0,
    internal val archiveLoadToken: Any? = null,
)

data class DexMergeState(
    val showDialog: Boolean = false,
    val directory: String = "",
    val isMerging: Boolean = false,
    val result: String? = null
)

data class BatchProcessUiState(
    val running: Boolean = false,
    val total: Int = 0,
    val processed: Int = 0,
    val done: Boolean = false,
    val summary: BatchSummary? = null,
)

enum class DeepSearchState { IDLE, SEARCHING, DONE, CANCELLED }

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

/** APK 详情及后续操作的对话框状态机。携带 info 的状态其 ApkInfoDialog 始终展示，其余为叠加层。 */
sealed class ApkUiState {
    data object Idle : ApkUiState()
    data class LoadingInfo(val panelIndex: Int) : ApkUiState()
    data class Info(val info: ApkInfo, val panelIndex: Int) : ApkUiState()
    data class Features(val info: ApkInfo, val panelIndex: Int) : ApkUiState()
    data class SignDialog(val info: ApkInfo, val panelIndex: Int) : ApkUiState()
    data class Signing(val info: ApkInfo, val panelIndex: Int) : ApkUiState()
    data class UnsignedWarning(val info: ApkInfo, val panelIndex: Int) : ApkUiState()
    data class SignatureMismatch(
        val info: ApkInfo,
        val panelIndex: Int,
        val mismatch: SignatureMismatchInfo,
        val pendingInstallApk: String,
    ) : ApkUiState()

    val infoOrNull: ApkInfo?
        get() = when (this) {
            is Info -> info
            is Features -> info
            is SignDialog -> info
            is Signing -> info
            is UnsignedWarning -> info
            is SignatureMismatch -> info
            else -> null
        }

    val panelIndexOrNull: Int
        get() = when (this) {
            is LoadingInfo -> panelIndex
            is Info -> panelIndex
            is Features -> panelIndex
            is SignDialog -> panelIndex
            is Signing -> panelIndex
            is UnsignedWarning -> panelIndex
            is SignatureMismatch -> panelIndex
            else -> -1
        }
}

@OptIn(FlowPreview::class)
class FileManagerViewModel(
    val ftpMountRepository: FtpMountRepository = FtpMountRepository(),
    private val settingsRepository: SettingsRepository? = null,
    keystoreRepository: KeystoreRepository? = null,
) : ViewModel(), PanelContextProvider {

    companion object {
        const val PANEL_LEFT = 0
        const val PANEL_RIGHT = 1
        private const val SEARCH_HISTORY_KEY = "file_search_history_v2"
        private const val SAVED_SEARCHES_KEY = "file_saved_searches_v1"
        private const val PANEL_SEARCH_KEY = "file_panel_search_criteria_v1"
        private val FTP_PATH_PATTERN = Regex("^(ftp|sftp|webdav|webdavs)://(\\d+)/(.*)$")
    }

    /** 供 Dispatcher 等外部挂起任务使用，与 Screen 同生命周期 */
    val scope: CoroutineScope get() = viewModelScope

    private var welcomeShown = false

    /** 每个 ViewModel 实例仅消费一次欢迎 toast */
    fun consumeWelcomeToast(): Boolean {
        if (welcomeShown) return false
        welcomeShown = true
        return true
    }

    fun isFtpPath(path: String): Boolean = FtpPathUtils.isFtpPath(path)

    private val _panels = MutableStateFlow(List(2) { PanelState() })
    val panels: StateFlow<List<PanelState>> = _panels.asStateFlow()

    private val _sortConfig = MutableStateFlow(SortConfig())
    val sortConfig: StateFlow<SortConfig> = _sortConfig.asStateFlow()

    private val _activePanel = MutableStateFlow(PANEL_LEFT)
    val activePanel: StateFlow<Int> = _activePanel.asStateFlow()

    private val _isDecodingResource = MutableStateFlow(false)

    private val _batchProcessState = MutableStateFlow<BatchProcessUiState?>(null)
    val batchProcessState: StateFlow<BatchProcessUiState?> = _batchProcessState.asStateFlow()
    private val _batchCancel = AtomicBoolean(false)
    val isDecodingResource: StateFlow<Boolean> = _isDecodingResource.asStateFlow()

    private val _showHiddenFiles = MutableStateFlow(true)
    val showHiddenFiles: StateFlow<Boolean> = _showHiddenFiles.asStateFlow()

    private val _hideOsJunkFiles = MutableStateFlow(true)
    val hideOsJunkFiles: StateFlow<Boolean> = _hideOsJunkFiles.asStateFlow()

    private val _apkUiState = MutableStateFlow<ApkUiState>(ApkUiState.Idle)
    val apkUiState: StateFlow<ApkUiState> = _apkUiState.asStateFlow()

    private val _audioPreviewFile = MutableStateFlow<FileInfo?>(null)
    val audioPreviewFile: StateFlow<FileInfo?> = _audioPreviewFile.asStateFlow()

    /** 进入 Android/data、obb 等受限目录前的 SAF 授权提示。 */
    private val _safAccessPrompt = MutableStateFlow<SafFolderRequest?>(null)
    val safAccessPrompt: StateFlow<SafFolderRequest?> = _safAccessPrompt.asStateFlow()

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

    private val _searchQueries = MutableSharedFlow<Pair<Int, String>>(extraBufferCapacity = 1)

    private val _fileSearchHistory = MutableStateFlow<List<String>>(emptyList())
    val fileSearchHistory: StateFlow<List<String>> = _fileSearchHistory.asStateFlow()

    private val _fileSearchCaseSensitive = MutableStateFlow(false)
    val fileSearchCaseSensitive: StateFlow<Boolean> = _fileSearchCaseSensitive.asStateFlow()

    private val _fileSearchUseRegex = MutableStateFlow(false)
    val fileSearchUseRegex: StateFlow<Boolean> = _fileSearchUseRegex.asStateFlow()

    private val _panelSearchCriteria = MutableStateFlow<Map<Int, SearchCriteria>>(emptyMap())
    val panelSearchCriteria: StateFlow<Map<Int, SearchCriteria>> = _panelSearchCriteria.asStateFlow()
    private val _savedSearches = MutableStateFlow<List<SavedSearch>>(emptyList())
    val savedSearches: StateFlow<List<SavedSearch>> = _savedSearches.asStateFlow()
    private val searchJson = Json { ignoreUnknownKeys = true }
    private val searchPersistenceMutex = Mutex()
    private var searchPreferencesLoaded = false

    // Deep search state
    private val _deepSearchResults = MutableStateFlow<List<FileInfo>>(emptyList())
    val deepSearchResults: StateFlow<List<FileInfo>> = _deepSearchResults.asStateFlow()

    private val _deepSearchState = MutableStateFlow(DeepSearchState.IDLE)
    val deepSearchState: StateFlow<DeepSearchState> = _deepSearchState.asStateFlow()

    private val _deepSearchProgress = MutableStateFlow(DeepSearchProgress())
    val deepSearchProgress: StateFlow<DeepSearchProgress> = _deepSearchProgress.asStateFlow()

    // 本次搜索的关键词（供点击结果打开文档后自动高亮并定位）
    private val _deepSearchHighlight = MutableStateFlow<DeepSearchHighlight?>(null)
    val deepSearchHighlight: StateFlow<DeepSearchHighlight?> = _deepSearchHighlight.asStateFlow()

    private var _deepSearchJob: Job? = null
    private var _deepSearchOwnerPanel = PANEL_LEFT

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

    internal val archiveManager = ArchiveTaskManager(viewModelScope, this, settingsRepository, keystoreRepository).also { manager ->
        ArchiveInPlaceDirtyBridge.onMarked = manager::markInPlaceModified
        ArchiveInPlaceDirtyBridge.onCommitted = manager::invalidateCommittedEntry
    }
    internal val fileOpManager = FileOperationManager(viewModelScope, this)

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
    override fun panelCount(): Int = _panels.value.size

    /** 标记该面板刚从压缩包内打开文件（随面板持久化，供重建时恢复压缩包浏览状态） */
    fun markReturningFromArchive(panelIndex: Int) {
        updatePanel(panelIndex) { it.copy(isReturningFromArchiveFile = true) }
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
    override fun hideOsJunkFiles(): Boolean = _hideOsJunkFiles.value
    override fun sortConfig(): SortConfig = _sortConfig.value
    override fun cache(): MutableMap<String, List<FileInfo>> = fileOpManager.cache

    private fun List<FileInfo>.filterVisible(): List<FileInfo> = filter { file ->
        val hiddenOk = _showHiddenFiles.value || !file.isHidden
        val macJunkOk = !_hideOsJunkFiles.value || !FileUtils.isOsJunkName(file.name)
        hiddenOk && macJunkOk
    }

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
        _apkUiState.value = ApkUiState.LoadingInfo(panelIndex)
        viewModelScope.launch(Dispatchers.IO) {
            val info = ApkInfo.loadFromFile(file.path)
            if (info != null) {
                _apkUiState.value = ApkUiState.Info(info, panelIndex)
            } else {
                _apkUiState.value = ApkUiState.Idle
                toastState.show(
                    getString(
                        Res.string.toast_apk_info_failed_detail,
                        getString(Res.string.apk_info_failed_icon)
                    )
                )
            }
        }
    }

    /** 加载 HAP/HSP 详情后弹出与 APK 一致的详情/签名管理弹窗。 */
    fun loadHapInfoWithQuickPreview(panelIndex: Int, file: FileInfo) {
        _apkUiState.value = ApkUiState.LoadingInfo(panelIndex)
        viewModelScope.launch(Dispatchers.IO) {
            val info = ApkInfo.loadHapFromFile(file.path)
            if (info != null) {
                _apkUiState.value = ApkUiState.Info(info, panelIndex)
            } else {
                _apkUiState.value = ApkUiState.Idle
                toastState.show(getString(Res.string.toast_apk_info_failed_detail, getString(Res.string.apk_info_failed_icon)))
            }
        }
    }

    fun clearApkInfo() {
        _apkUiState.value = ApkUiState.Idle
    }

    fun previewApkAsArchive() {
        archiveManager.previewApkAsArchive(
            apkInfoState = { _apkUiState.value.infoOrNull },
            apkInfoPanelIndex = { _apkUiState.value.panelIndexOrNull },
            clearApkInfo = { clearApkInfo() }
        )
    }

    fun previewApkAsArchiveByPath(panelIndex: Int, apkPath: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val info = ApkInfo.loadFromFile(apkPath)
            if (info != null) {
                _apkUiState.value = ApkUiState.Info(info, panelIndex)
                withContext(Dispatchers.Main) {
                    previewApkAsArchive()
                }
            } else {
                toastState.show(
                    getString(
                        Res.string.toast_apk_info_failed_detail,
                        getString(Res.string.apk_info_failed_icon)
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

    private fun currentApkInfo(): Pair<ApkInfo, Int>? {
        val state = _apkUiState.value
        val info = state.infoOrNull ?: return null
        val panelIndex = state.panelIndexOrNull
        if (panelIndex < 0) return null
        return info to panelIndex
    }

    fun showApkFeatures() {
        val (info, panelIndex) = currentApkInfo() ?: return
        _apkUiState.value = ApkUiState.Features(info, panelIndex)
    }

    fun clearApkFeatures() {
        val (info, panelIndex) = currentApkInfo() ?: return
        _apkUiState.value = ApkUiState.Info(info, panelIndex)
    }

    fun showApkSignDialog() {
        val (info, panelIndex) = currentApkInfo() ?: return
        _apkUiState.value = ApkUiState.SignDialog(info, panelIndex)
    }

    fun clearApkSignDialog() {
        val (info, panelIndex) = currentApkInfo() ?: return
        _apkUiState.value = ApkUiState.Info(info, panelIndex)
    }

    fun showApkUnsignedWarning() {
        val (info, panelIndex) = currentApkInfo() ?: return
        _apkUiState.value = ApkUiState.UnsignedWarning(info, panelIndex)
    }

    fun clearApkUnsignedWarning() {
        val (info, panelIndex) = currentApkInfo() ?: return
        _apkUiState.value = ApkUiState.Info(info, panelIndex)
    }

    fun showSignatureMismatch(mismatch: SignatureMismatchInfo, apkPath: String) {
        val (info, panelIndex) = currentApkInfo() ?: return
        _apkUiState.value = ApkUiState.SignatureMismatch(info, panelIndex, mismatch, apkPath)
    }

    fun dismissSignatureMismatch() {
        val (info, panelIndex) = currentApkInfo() ?: return
        _apkUiState.value = ApkUiState.Info(info, panelIndex)
    }

    /** 安装 APK 并统一处理失败 Toast 与关闭详情弹窗（签名校验后的最终安装路径） */
    fun installApkAndFinish(apkPath: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val success = installApk(apkPath)
            withContext(Dispatchers.Main) {
                if (!success) toastState.show(getString(Res.string.toast_install_failed))
                clearApkInfo()
            }
        }
    }

    /** APK 安装入口：检查签名 → 已签名且签名不匹配弹三种选择 / 未签名弹警告 / 否则直接安装 */
    fun installApkWithSignatureCheck(apkPath: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val isSigned = ApkSigner.isApkSigned(apkPath)
            if (isSigned) {
                val mismatch = checkApkSignatureMatch(apkPath)
                withContext(Dispatchers.Main) {
                    if (mismatch != null) {
                        showSignatureMismatch(mismatch, apkPath)
                    } else {
                        installApkAndFinish(apkPath)
                    }
                }
            } else {
                withContext(Dispatchers.Main) {
                    showApkUnsignedWarning()
                }
            }
        }
    }

    fun forceInstallDespiteSignatureMismatch() {
        val state = _apkUiState.value as? ApkUiState.SignatureMismatch ?: return
        val apkPath = state.pendingInstallApk
        dismissSignatureMismatch()
        viewModelScope.launch(Dispatchers.IO) {
            val success = installApk(apkPath)
            withContext(Dispatchers.Main) {
                if (!success) toastState.show(getString(Res.string.toast_install_failed))
                clearApkInfo()
            }
        }
    }

    fun uninstallThenInstall() {
        val state = _apkUiState.value as? ApkUiState.SignatureMismatch ?: return
        val packageName = state.mismatch.packageName
        val apkPath = state.pendingInstallApk
        dismissSignatureMismatch()
        viewModelScope.launch(Dispatchers.IO) {
            uninstallApp(packageName)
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
        val info = _apkUiState.value.infoOrNull ?: return
        val inputApk = File(info.filePath)
        _apkUiState.value = ApkUiState.Info(info, _apkUiState.value.panelIndexOrNull)

        val keystoreInfo = keystoreRepository?.activeKeystore?.value

        viewModelScope.launch(Dispatchers.IO) {
            if (!inputApk.exists()) {
                toastState.show(getString(Res.string.error_file_not_found))
                return@launch
            }
            _apkUiState.value = ApkUiState.Signing(info, _apkUiState.value.panelIndexOrNull)
            val signResult = runCatching {
                val outputName = "${inputApk.nameWithoutExtension}_sign.${inputApk.extension}"
                val outputApk = File(inputApk.parentFile, outputName)
                if (info.isHap) {
                    HapSigner.signHap(
                        inputHap = inputApk.absolutePath,
                        outputHap = outputApk.absolutePath,
                        keystoreInfo = keystoreInfo,
                    )
                } else {
                    ApkSigner.signApk(
                        inputApk = inputApk.absolutePath,
                        outputApk = outputApk.absolutePath,
                        keystoreInfo = keystoreInfo,
                        v1SigningEnabled = v1Enabled,
                        v2SigningEnabled = v2Enabled,
                        v3SigningEnabled = v3Enabled
                    )
                }
                outputApk.absolutePath
            }
            val failure = signResult.exceptionOrNull()
            withContext(Dispatchers.Main) {
                if (failure != null) {
                    toastState.show(getString(Res.string.archive_apk_sign_failed, failure.message ?: ""))
                    _apkUiState.value = ApkUiState.Info(info, _apkUiState.value.panelIndexOrNull)
                } else {
                    clearApkInfo()
                    fileOpManager.refreshActivePanel { _activePanel.value }
                }
            }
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
        if (_showHiddenFiles.value == show) return
        _showHiddenFiles.value = show
        reloadPanelsForVisibility()
    }

    fun setHideOsJunkFiles(hide: Boolean) {
        if (_hideOsJunkFiles.value == hide) return
        _hideOsJunkFiles.value = hide
        reloadPanelsForVisibility()
    }

    private fun reloadPanelsForVisibility() {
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

    /** 执行 DEX 合并（含可选替换源文件），完成后以格式化模板填充结果 */
    fun performDexMerge(
        selectedFiles: List<File>,
        replaceSource: Boolean,
        outputName: String,
        successTemplate: String,
        failedTemplate: String,
    ) {
        dismissDexMergeDialog()
        startDexMerge()
        viewModelScope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    val outputDir = selectedFiles.first().parent
                    val outputFile = File(outputDir, outputName)
                    DexParser.mergeDexFiles(selectedFiles, outputFile)
                    if (replaceSource) {
                        selectedFiles.forEach {
                            if (it.absolutePath != outputFile.absolutePath) it.delete()
                        }
                    }
                    outputFile.absolutePath
                }
            }
            finishDexMerge(
                result.fold(
                    onSuccess = { successTemplate.format(selectedFiles.size, it) },
                    onFailure = { failedTemplate.format(it.message) }
                )
            )
        }
    }

    fun finishDexMerge(result: String) {
        _dexMergeState.value = DexMergeState(result = result)
    }

    fun clearDexMergeResult() {
        _dexMergeState.value = DexMergeState()
    }

    // --- Navigation ---
    fun loadInitialPath() {
        val sdcardPath = FileUtils.getExternalStoragePath()
        _panels.value.indices.forEach { panelIndex ->
            navigateTo(panelIndex, sdcardPath)
        }
    }

    /** 点击文件夹条目进入：沿单一子目录链自动深入。返回、面包屑、路径输入等只到目标路径。 */
    fun navigateToFolder(panelIndex: Int, path: String) {
        navigateTo(panelIndex, path, allowAutoDescend = true)
    }

    fun navigateTo(panelIndex: Int, path: String, allowAutoDescend: Boolean = false) {
        val preview = getPanel(panelIndex).archivePreview
        if (preview != null) {
            val target = preview.navigationTarget(path)
            if (target != null) {
                if (target == preview.innerPath.trim('/').substringBeforeLast('/', "") &&
                    preview.innerPath.isNotBlank()
                ) navigateUp(panelIndex)
                else openArchiveDirectory(panelIndex, target)
                return
            }
            if (preview.innerPath.isBlank() && path == preview.originPath) {
                navigateUp(panelIndex)
                return
            }
        }
        AppLogger.logger.i(tag = "navigateTo") { "panelIndex=$panelIndex, path=$path, allowAutoDescend=$allowAutoDescend" }
        // 「此电脑」是虚拟根，不进入 SAF / 文件校验逻辑
        if (VirtualRootPaths.isComputer(path)) {
            updatePanel(panelIndex) {
                it.copy(
                    path = path,
                    selectedFiles = emptySet(),
                    searchQuery = "",
                    swipeAnchorPath = null,
                    isMultiSelectMode = false,
                    archivePreview = null,
                    archiveLoadToken = null,
                    lastOpenedPath = null,
                    fileListState = FileListState.Loading,
                )
            }
            doLoadFiles(panelIndex, path, allowAutoDescend = allowAutoDescend)
            return
        }
        // Android/data、obb：已有 SAF 树则转 content://；否则弹授权，不硬闯 File API
        if (!isSafPath(path) && !isFtpPath(path) && isRestrictedAndroidStoragePath(path)) {
            resolveSafUriForFilePath(path)?.let { safUri ->
                AppLogger.logger.i(tag = "navigateTo") { "restricted → SAF $safUri" }
                navigateTo(panelIndex, safUri, allowAutoDescend)
                return
            }
            if (needsSafAuthorization(path)) {
                _safAccessPrompt.value =
                    SafFolderRequest(
                        panelIndex = panelIndex,
                        targetFilePath = path,
                        initialUri = buildSafInitialUriForPath(path),
                    )
                return
            }
        }
        // 有缓存则先秒开列表，避免先闪 Loading；无缓存再进 Loading
        val cached = fileOpManager.cache[path]
        val instantSorted = cached?.let { files ->
            val filtered = files.filterVisible()
            val config = _sortConfig.value
            FileUtils.sortFiles(filtered, config.field, config.order)
        }
        updatePanel(panelIndex) {
            val instant = instantSorted?.let { sorted ->
                if (sorted.isEmpty()) FileListState.Empty else FileListState.Success(sorted)
            }
            it.copy(
                path = path,
                selectedFiles = emptySet(),
                searchQuery = "",
                swipeAnchorPath = null,
                isMultiSelectMode = false,
                archivePreview = null,
                archiveLoadToken = null,
                lastOpenedPath = null,
                fileListState = instant ?: FileListState.Loading,
                listEpoch = if (instant != null) it.listEpoch + 1 else it.listEpoch,
            )
        }
        // 有缓存时后台静默复核；无缓存时正常加载（图标仅在扫描完成后 request，避免双协程重复解包）
        doLoadFiles(panelIndex, path, silent = cached != null, allowAutoDescend = allowAutoDescend)
    }

    fun dismissSafAccessPrompt() {
        _safAccessPrompt.value = null
    }

    /** 系统选目录返回后：持久化树并进入对应 content://。 */
    fun onSafTreePicked(request: SafFolderRequest, treeUri: String?) {
        _safAccessPrompt.value = null
        viewModelScope.launch {
            if (treeUri.isNullOrBlank()) {
                toastState.show(getString(Res.string.storage_access_android_data_cancelled))
                return@launch
            }
            val navPath =
                withContext(Dispatchers.IO) {
                    persistSafTreeForFilePath(
                        filePath = request.targetFilePath,
                        treeUri = treeUri,
                        asDefaultRoot = false,
                    )
                }
            if (navPath.isNullOrBlank()) {
                toastState.show(getString(Res.string.storage_access_android_data_failed))
                return@launch
            }
            navigateTo(request.panelIndex, navPath)
        }
    }

    fun navigateUp(panelIndex: Int) {
        val panel = _panels.value[panelIndex]
        if (panel.archivePreview != null) {
            archiveManager.navigateUpInArchive(panelIndex)
            return
        }
        val path = panel.path
        // 此电脑无上级；盘符根返回此电脑；其余走原有逻辑
        if (VirtualRootPaths.isComputer(path)) return
        if (VirtualRootPaths.isWindowsDriveRoot(path)) {
            navigateTo(panelIndex, VirtualRootPaths.COMPUTER)
            return
        }
        if (isFtpPath(path)) {
            val parent = getFtpParentPath(path)
            if (parent != null) {
                navigateTo(panelIndex, parent)
            }
            return
        }
        if (isSafPath(path)) {
            val parent = getSafParentPath(path)
            if (parent != null) navigateTo(panelIndex, parent)
            return
        }
        val parent = File(path).parent
        if (parent != null) navigateTo(panelIndex, parent)
    }

    fun setActivePanel(panelIndex: Int) {
        if (_activePanel.value == panelIndex) return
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
        persistSearchPreferences()
    }

    fun saveSearch(name: String, criteria: SearchCriteria) {
        val trimmed = name.trim()
        if (trimmed.isBlank() || (criteria.nameQuery.isBlank() && criteria.contentQuery.isBlank())) return
        _savedSearches.update { current ->
            (listOf(SavedSearch(trimmed, criteria, currentTimeMillis())) +
                current.filterNot { it.name.equals(trimmed, ignoreCase = true) }).take(30)
        }
        persistSearchPreferences()
    }

    fun deleteSavedSearch(name: String) {
        _savedSearches.update { it.filterNot { saved -> saved.name == name } }
        persistSearchPreferences()
    }

    fun searchCriteriaForPanel(panelIndex: Int): SearchCriteria =
        _panelSearchCriteria.value[panelIndex] ?: SearchCriteria()

    private fun persistSearchPreferences() {
        viewModelScope.launch {
            if (!searchPreferencesLoaded) return@launch
            searchPersistenceMutex.withLock {
                runCatching {
                    SettingsPersistence.save(SEARCH_HISTORY_KEY, searchJson.encodeToString(_fileSearchHistory.value))
                    SettingsPersistence.save(SAVED_SEARCHES_KEY, searchJson.encodeToString(_savedSearches.value))
                    SettingsPersistence.save(PANEL_SEARCH_KEY, searchJson.encodeToString(_panelSearchCriteria.value))
                }
            }
        }
    }

    private suspend fun restoreSearchPreferences() {
        runCatching {
            val store = SettingsPersistence.load()
            store[SEARCH_HISTORY_KEY]?.let { _fileSearchHistory.value = searchJson.decodeFromString<List<String>>(it).take(20) }
            store[SAVED_SEARCHES_KEY]?.let { _savedSearches.value = searchJson.decodeFromString<List<SavedSearch>>(it).take(30) }
            store[PANEL_SEARCH_KEY]?.let { _panelSearchCriteria.value = searchJson.decodeFromString<Map<Int, SearchCriteria>>(it) }
        }
        searchPreferencesLoaded = true
    }

    fun startDeepSearch(
        query: String,
        caseSensitive: Boolean,
        useRegex: Boolean,
        contentQuery: String? = null,
        onlyTextFiles: Boolean = true,
        scopeRoot: String? = null,
        panelIndex: Int = _activePanel.value
    ) {
        cancelDeepSearch()
        val highlightQuery = contentQuery?.takeIf { it.isNotBlank() } ?: query
        _deepSearchHighlight.value = highlightQuery.takeIf { it.isNotBlank() }?.let {
            DeepSearchHighlight(
                query = it,
                caseSensitive = caseSensitive,
                // 内容搜索是纯子串匹配，只有文件名关键词才按正则高亮
                useRegex = useRegex && contentQuery.isNullOrBlank(),
            )
        }
        _deepSearchResults.value = emptyList()
        _deepSearchProgress.value = DeepSearchProgress()
        _deepSearchState.value = DeepSearchState.SEARCHING

        val panel = _panels.value[panelIndex]
        val criteria = SearchCriteria(query, caseSensitive, useRegex, contentQuery.orEmpty(), onlyTextFiles, scopeRoot)
        _panelSearchCriteria.update { it + (panelIndex to criteria) }
        persistSearchPreferences()
        _deepSearchOwnerPanel = panelIndex
        val request = buildSearchRequest(panel, query, caseSensitive, useRegex, contentQuery, onlyTextFiles, scopeRoot)

        _deepSearchJob = viewModelScope.launch(Dispatchers.IO) {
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
        onlyTextFiles: Boolean,
        scopeRoot: String?
    ): SearchRequest {
        // 用户在搜索对话框中显式选择的文件夹优先作为搜索根；否则由当前活动窗口决定。
        val scope = scopeRoot?.let { SearchScope.Local(it) }
            ?: when {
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
        _deepSearchHighlight.value = null
        _deepSearchResults.value = emptyList()
        _deepSearchProgress.value = DeepSearchProgress()
        _deepSearchState.value = DeepSearchState.IDLE
    }

    fun navigateToSearchResult(file: FileInfo) {
        val panelIndex = _deepSearchOwnerPanel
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
        updatePanel(panelIndex) { toggleSelection(it, path) }
    }

    fun toggleFileSelectionBySwipe(panelIndex: Int, path: String) {
        updatePanel(panelIndex) { toggleSelectionBySwipe(it, path) }
    }

    fun selectRangeFiles(panelIndex: Int, fromPath: String, toPath: String) {
        updatePanel(panelIndex) { selectRange(it, fromPath, toPath) }
    }

    fun selectAllFiles(panelIndex: Int) {
        updatePanel(panelIndex) { selectAll(it) }
    }

    fun clearSelection(panelIndex: Int) {
        updatePanel(panelIndex) { clearSelection(it) }
    }

    /** 单文件视觉高亮（isMultiSelectMode=false），不影响点击行为，用于从子页面返回时标记刚才打开的文件 */
        fun selectFile(panelIndex: Int, path: String) {
        updatePanel(panelIndex) { it.copy(lastOpenedPath = path) }
    }

    /** 桌面端单击聚焦：替换原有多选，仅当前项保持选中背景，空格/回车作用于它。 */
    fun focusFile(panelIndex: Int, path: String) {
        updatePanel(panelIndex) { focusEntry(it, path) }
    }

    fun moveSelection(panelIndex: Int, delta: Int) {
        val panel = _panels.value.getOrElse(panelIndex) { return }
        updatePanel(panelIndex) { moveSelection(it, delta) }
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
        viewModelScope.launch(Dispatchers.IO) {
            val srcFile = File(file.path)
            // 压缩包预览带 archivePath；否则向上查找邻近 .apk，以便用 arsc 解成 @type/name
            val resolvedApk = apkPath?.takeIf { it.isNotBlank() }
                ?: ResourceIdResolver.findApkForDex(file.path)
            val decodedFile = decodeAndroidResourceIfNeeded(srcFile, resolvedApk)
            if (!apkPath.isNullOrBlank() && apkPath.endsWith(".apk", ignoreCase = true) &&
                !entryName.isNullOrBlank() && AndroidResourceDecoder.isBinaryXml(srcFile)
            ) {
                _openAndroidXmlEvent.tryEmit(
                    OpenAndroidXmlEvent(
                        filePath = decodedFile.absolutePath,
                        apkPath = apkPath,
                        entryName = entryName,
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
    fun extractArchiveEntriesToDirectory(panelIndex: Int, entryPaths: List<String>, targetDirectory: String, onDone: (() -> Unit)? = null) =
        archiveManager.extractEntriesToDirectory(panelIndex, entryPaths, targetDirectory, onDone)
    fun confirmArchiveExitSave(createBackup: Boolean = false, resign: Boolean = true) =
        archiveManager.confirmArchiveExitSave(createBackup = createBackup, resign = resign)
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

    // --- 通用批量处理（基于 core.batch 框架，不含任何解密/DRM 逻辑）---
    fun startBatchProcess(
        panelIndex: Int,
        mode: OutputMode,
        conflict: ConflictStrategy,
        useMove: Boolean,
        customDir: String?,
    ) {
        val panel = _panels.value[panelIndex]
        val otherIndex = 1 - panelIndex
        val otherDir = _panels.value[otherIndex].path
        val sources = panel.selectedFiles.map { File(it) }
        if (sources.isEmpty()) { _batchProcessState.value = null; return }
        val outDir = resolveOutputDirectory(mode, panel.path, otherDir, customDir)
        val plan = planBatch(sources, outDir, conflict)
        _batchCancel.set(false)
        _batchProcessState.value = BatchProcessUiState(running = true, total = plan.items.size, processed = 0)
        viewModelScope.launch(Dispatchers.IO) {
            val summary = runBatch(
                plan,
                if (useMove) MoveProcessor else CopyProcessor,
                onItem = { _batchProcessState.update { it?.copy(processed = it.processed + 1) } },
                shouldCancel = { _batchCancel.get() },
            )
            _batchProcessState.update { it?.copy(running = false, done = true, summary = summary) }
            clearSelection(panelIndex)
            refreshPanel(panelIndex)
            if (otherDir.isNotBlank()) refreshPanel(otherIndex)
        }
    }

    fun cancelBatchProcess() {
        _batchCancel.set(true)
    }

    fun clearBatchProcessState() {
        _batchProcessState.value = null
    }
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
        // 必须在持久化监听之前同步恢复，避免 UI 层 LaunchedEffect 重复入口、也避免空白态抢跑
        restorePanelStateIfNeeded()
        viewModelScope.launch { restoreSearchPreferences() }

        _sortConfig
            .onEach { config ->
                _panels.value.forEachIndexed { index, panel ->
                    if (panel.fileListState is FileListState.Success) {
                        val files = panel.fileListState.files
                        val filtered = files.filterVisible()
                        val sorted = FileUtils.sortFiles(filtered, config.field, config.order)
                        updatePanel(index) { it.copy(fileListState = FileListState.Success(sorted), listEpoch = it.listEpoch + 1) }
                    }
                }
            }
            .launchIn(viewModelScope)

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
            .launchIn(viewModelScope)

        setupPanelStatePersistence()
    }

    /** 最近一次写入的持久化状态（内容未变化时跳过写盘） */
    private var lastPersistedState = ""

    private var panelStateRestored = false

    /**
     * 每个 ViewModel 实例只恢复一次：有存档则还原路径，否则落到默认根。
     * 若退出前停在压缩包/APK 虚拟视图，只打开该包文件所在目录，不再进虚拟列表。
     * 从设置/编辑器等子页返回时若实例仍在，不会再次初始化。
     */
    private fun restorePanelStateIfNeeded() {
        if (panelStateRestored) return
        panelStateRestored = true
        if (_panels.value.any { it.path.isNotBlank() }) return

        val saved = PanelStateManager.loadState()
        if (saved.isBlank()) {
            AppLogger.logger.i(tag = "FileManagerViewModel") { "No saved panel state, loadInitialPath" }
            loadInitialPath()
            return
        }

        AppLogger.logger.i(tag = "FileManagerViewModel") { "Restoring panels: ${saved.take(100)}..." }
        lastPersistedState = saved
        val restored = mutableSetOf<Int>()
        saved.split("\t").forEach { part ->
            PanelStateManager.parsePanelStateSegment(part)?.let { parsed ->
                restored.add(parsed.index)
                // 旧存档可能仍带 archive 段：一律落到包所在目录，不 previewArchive
                val restorePath =
                    if (parsed.archivePath != null) {
                        File(parsed.archivePath).parent?.takeIf { it.isNotBlank() }
                            ?: parsed.originPath.ifBlank { parsed.path }
                    } else {
                        parsed.path
                    }
                navigateTo(parsed.index, restorePath)
            }
        }
        PanelStateManager.parseActivePanel(saved)?.let { setActivePanel(it) }
        _panels.value.indices.forEach { index ->
            if (index !in restored) {
                navigateTo(index, FileUtils.getExternalStoragePath())
            }
        }
    }

    /**
     * 面板状态持久化（保存侧，下移自 UI 层）：
     * 监听 panels 与 activePanel，序列化后在 IO 线程异步写盘；
     * 跳过 FTP 路径；内容未变化时不重复写盘。
     */
    private fun setupPanelStatePersistence() {
        combine(_panels, _activePanel) { panels, activePanelIndex ->
            panels.mapIndexed { index, panel ->
                if (FtpPathUtils.isFtpPath(panel.path) || VirtualRootPaths.isComputer(panel.path)) return@mapIndexed ""
                PanelStateManager.serializePanelState(
                    index,
                    panel.path,
                    panel.archivePreview,
                    panel.isReturningFromArchiveFile,
                )
            }.let { segments -> PanelStateManager.serializeFullState(segments, activePanelIndex) }
        }
            .onEach { state ->
                if (state.isNotBlank() && state != lastPersistedState) {
                    AppLogger.logger.i(tag = "FileListScreen") { "Save state: ${state.take(100)}..." }
                    lastPersistedState = state
                    withContext(Dispatchers.IO) {
                        PanelStateManager.saveState(state)
                    }
                }
            }
            .launchIn(viewModelScope)
    }

    private fun doLoadFiles(
        panelIndex: Int,
        path: String,
        silent: Boolean = false,
        allowAutoDescend: Boolean = false,
    ) {
        AppLogger.logger.i(tag = "loadFiles") { "panelIndex=$panelIndex, path=$path, silent=$silent, allowAutoDescend=$allowAutoDescend" }
        // 列表刷新会清掉「返回高亮」，避免视觉残留（已是 null 则不触发多余 emit）
        updatePanel(panelIndex) {
            if (it.lastOpenedPath == null) it else it.copy(lastOpenedPath = null)
        }
        viewModelScope.launch(Dispatchers.IO) {
            if (!silent) {
                // 若 navigateTo 已用缓存秒开，则不会走到这里
                updatePanel(panelIndex) { panel ->
                    if (panel.fileListState is FileListState.Success ||
                        panel.fileListState is FileListState.Empty
                    ) {
                        panel
                    } else {
                        panel.copy(fileListState = FileListState.Loading)
                    }
                }
            }

            if (isFtpPath(path)) {
                loadFtpFiles(panelIndex, path)
                return@launch
            }

            if (VirtualRootPaths.isComputer(path)) {
                val config = _sortConfig.value
                val drives = listFileSystemRoots()
                val sorted = FileUtils.sortFiles(drives, config.field, config.order)
                val state = if (sorted.isEmpty()) FileListState.Empty else FileListState.Success(sorted)
                updatePanel(panelIndex) { it.copy(fileListState = state, listEpoch = it.listEpoch + 1) }
                return@launch
            }

            val invalidPathMsg = getString(Res.string.error_invalid_path)
            val result = runCatching {
                if (isSafPath(path)) {
                    FileUtils.scanDirectoryPath(path).also { fileOpManager.cache[path] = it }
                } else {
                    val dir = File(path)
                    require(dir.exists() && dir.isDirectory) { invalidPathMsg }
                    FileUtils.scanDirectory(dir).also { fileOpManager.cache[path] = it }
                }
            }
            val files = result.getOrNull()
            if (files != null) {
                AppLogger.logger.i(tag = "loadFiles") { "success: panelIndex=$panelIndex, path=$path, fileCount=${files.size}" }
                val config = _sortConfig.value
                var finalPath = path
                var finalSorted = FileUtils.sortFiles(files.filterVisible(), config.field, config.order)
                if (allowAutoDescend && AutoDescendLogic.isSupported(path)) {
                    val deepest = AutoDescendLogic.resolve(path) { dirPath ->
                        val scanned =
                            if (dirPath == path) {
                                files
                            } else {
                                runCatching { FileUtils.scanDirectory(File(dirPath)) }.getOrNull()
                            }
                        (scanned ?: emptyList()).filterVisible()
                    }
                    if (deepest != path) {
                        finalPath = deepest
                        val deepFiles = runCatching { FileUtils.scanDirectory(File(deepest)) }.getOrNull()
                        if (deepFiles != null) fileOpManager.cache[deepest] = deepFiles
                        finalSorted = FileUtils.sortFiles(
                            (deepFiles ?: emptyList()).filterVisible(),
                            config.field,
                            config.order
                        )
                        AppLogger.logger.i(tag = "loadFiles") { "autoDescend: $path -> $deepest" }
                    }
                }
                // 导航已切换时放弃本次结果，避免异步加载覆盖新目录
                if (_panels.value[panelIndex].path != path) return@launch
                val state = if (finalSorted.isEmpty()) FileListState.Empty else FileListState.Success(finalSorted)
                // 先出列表，APK 图标后台补；不再阻塞等 preload
                updatePanel(panelIndex) {
                    if (it.path != path || it.archivePreview != null) return@updatePanel it
                    it.copy(
                        path = finalPath,
                        fileListState = state,
                        listEpoch = it.listEpoch + 1,
                    )
                }
                requestAppIcons(finalSorted)
            } else {
                val e = result.exceptionOrNull()!!
                AppLogger.logger.e(tag = "loadFiles") { "failed: panelIndex=$panelIndex, path=$path, error=${e.message}" }
                val readFailedMsg = getString(Res.string.error_read_failed, e.message ?: "")
                val unknownMsg = getString(Res.string.error_unknown)
                var command: String? = null
                val msg = when (e) {
                    is SecurityException -> {
                        val diagnostic = e.message
                            ?.substringAfter("diagnostic=", "")
                            ?.substringBefore(";")
                            .orEmpty()
                        when (diagnostic) {
                            "ROOT_ONLY", "DESKTOP" -> {
                                command = rootLaunchCommand()
                                if (command.isNullOrBlank()) {
                                    getString(Res.string.error_no_permission_root_only)
                                } else {
                                    getString(Res.string.error_no_permission_desktop_cmd)
                                }
                            }
                            "TCC" -> getString(Res.string.error_no_permission_tcc)
                            "ANDROID" -> getString(Res.string.error_no_permission_android)
                            else -> getString(Res.string.error_no_permission)
                        }
                    }
                    is IOException -> readFailedMsg
                    else -> e.message ?: unknownMsg
                }
                updatePanel(panelIndex) {
                    if (it.path != path || it.archivePreview != null) return@updatePanel it
                    it.copy(
                        fileListState = FileListState.Error(msg, command),
                        listEpoch = it.listEpoch + 1,
                    )
                }
            }
        }
    }

    private fun requestAppIcons(files: List<FileInfo>) {
        // APK 文件作为缩略图；macOS .app 包 / Android/data/<包名> 目录作为角标。
        // 两类路径互斥，统一交给 AppIconRepository 一次提取。
        val paths = files
            .asSequence()
            .filter { file ->
                if (file.isDirectory) {
                    zhiqiu.app.fileharbor.core.util.isAppBundleName(file.name) ||
                        zhiqiu.app.fileharbor.core.util.packageNameFromAndroidDataPath(file.path) != null
                } else {
                    FileTypeUtils.isApkFile(file.name) || FileTypeUtils.isHapFile(file.name)
                }
            }
            .map { it.path }
            .toList()
        if (paths.isNotEmpty()) {
            AppIconRepository.requestLoad(paths, viewModelScope)
        }
    }

    private suspend fun loadFtpFiles(panelIndex: Int, path: String) {
        val ftpInvalidPath = getString(Res.string.error_ftp_invalid_path)
        val ftpMountNotFound = getString(Res.string.error_ftp_mount_not_found)
        val ftpConnectionFailed = getString(Res.string.error_remote_connection_failed)

        val match = FTP_PATH_PATTERN.find(path)
        if (match == null) {
            updatePanel(panelIndex) { it.copy(fileListState = FileListState.Error(ftpInvalidPath), listEpoch = it.listEpoch + 1) }
            return
        }

        val mountId = match.groupValues[2].toLongOrNull()
        if (mountId == null) {
            updatePanel(panelIndex) { it.copy(fileListState = FileListState.Error(ftpMountNotFound), listEpoch = it.listEpoch + 1) }
            return
        }

        val mount = ftpMountRepository.getById(mountId)
        if (mount == null) {
            updatePanel(panelIndex) { it.copy(fileListState = FileListState.Error(ftpMountNotFound), listEpoch = it.listEpoch + 1) }
            return
        }

        val remotePath = "/${match.groupValues[3]}".ifBlank { "/" }
        val result = RemoteFileManager.listFiles(mount, remotePath)

        result.fold(
            onSuccess = { files ->
                AppLogger.logger.i(tag = "loadFiles") { "ftp success: panelIndex=$panelIndex, path=$path, fileCount=${files.size}" }
                fileOpManager.cache[path] = files
                val filtered = files.filterVisible()
                val config = _sortConfig.value
                val sorted = FileUtils.sortFiles(filtered, config.field, config.order)
                val state = if (sorted.isEmpty()) FileListState.Empty else FileListState.Success(sorted)
                updatePanel(panelIndex) { it.copy(fileListState = state, listEpoch = it.listEpoch + 1) }
            },
            onFailure = { e ->
                AppLogger.logger.e(tag = "loadFiles") { "ftp failed: panelIndex=$panelIndex, path=$path, error=${e.message}" }
                updatePanel(panelIndex) { it.copy(fileListState = FileListState.Error(e.message ?: ftpConnectionFailed), listEpoch = it.listEpoch + 1) }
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
        viewModelScope.launch(Dispatchers.IO) {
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
                .filterVisible()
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
            updatePanel(panelIndex) { it.copy(fileListState = state, listEpoch = it.listEpoch + 1) }
        }
    }
}
