package zhiqiu.app.fileobservers.ui.screen.filelist

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.model.rememberScreenModel
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.apk_decompile_decompiling
import fileobserverskm.shared.generated.resources.apk_decompile_failed
import fileobserverskm.shared.generated.resources.apk_decompile_java_only
import fileobserverskm.shared.generated.resources.apk_loading_info
import fileobserverskm.shared.generated.resources.apk_sign_action
import fileobserverskm.shared.generated.resources.apk_sign_title
import fileobserverskm.shared.generated.resources.apk_signing
import fileobserverskm.shared.generated.resources.apk_unsigned_install_anyway
import fileobserverskm.shared.generated.resources.apk_unsigned_warning
import fileobserverskm.shared.generated.resources.archive_preview
import fileobserverskm.shared.generated.resources.cancel
import fileobserverskm.shared.generated.resources.confirm
import fileobserverskm.shared.generated.resources.decoding_resource
import fileobserverskm.shared.generated.resources.decoding_resource_desc
import fileobserverskm.shared.generated.resources.delete
import fileobserverskm.shared.generated.resources.dex_merge_failed
import fileobserverskm.shared.generated.resources.dex_merge_merging
import fileobserverskm.shared.generated.resources.dex_merge_result
import fileobserverskm.shared.generated.resources.dex_merge_success
import fileobserverskm.shared.generated.resources.signature_mismatch_install_directly
import fileobserverskm.shared.generated.resources.signature_mismatch_message
import fileobserverskm.shared.generated.resources.signature_mismatch_title
import fileobserverskm.shared.generated.resources.signature_mismatch_uninstall_then_install
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
import zhiqiu.app.fileobservers.checkApkSignatureMatch
import zhiqiu.app.fileobservers.core.util.ApkDecompileExporter
import zhiqiu.app.fileobservers.core.util.ApkSigner
import zhiqiu.app.fileobservers.core.util.AppLogger
import zhiqiu.app.fileobservers.core.util.DexParser
import zhiqiu.app.fileobservers.core.util.FileUtils
import zhiqiu.app.fileobservers.core.util.FtpPathUtils
import zhiqiu.app.fileobservers.currentTimeMillis
import zhiqiu.app.fileobservers.data.FtpMountRepository
import zhiqiu.app.fileobservers.data.SettingsRepository
import zhiqiu.app.fileobservers.getPlatform
import zhiqiu.app.fileobservers.ui.util.WindowSizeClass
import zhiqiu.app.fileobservers.ui.util.rememberWindowSizeClass
import zhiqiu.app.fileobservers.installApk
import zhiqiu.app.fileobservers.ui.component.ApkFeaturesDialog
import zhiqiu.app.fileobservers.ui.component.ApkInfoDialog
import zhiqiu.app.fileobservers.ui.component.ApkSignDialog
import zhiqiu.app.fileobservers.ui.component.AppDialog
import zhiqiu.app.fileobservers.ui.component.ArchivePasswordDialog
import zhiqiu.app.fileobservers.ui.component.ArchiveSaveConfirmDialog
import zhiqiu.app.fileobservers.ui.component.ArchiveTaskDialog
import zhiqiu.app.fileobservers.ui.component.AudioPlayerDialog
import zhiqiu.app.fileobservers.ui.component.DialogTextButton
import zhiqiu.app.fileobservers.ui.component.DialogTitle
import zhiqiu.app.fileobservers.ui.component.MessageDialog
import zhiqiu.app.fileobservers.ui.component.ProgressLoadingDialog
import zhiqiu.app.fileobservers.ui.component.ProgressOverlay
import zhiqiu.app.fileobservers.ui.navigation.LocalKeystoreRepository
import zhiqiu.app.fileobservers.ui.navigation.LocalSettingsRepository
import zhiqiu.app.fileobservers.ui.platform.OnAppResume
import zhiqiu.app.fileobservers.ui.platform.PlatformBackHandler
import zhiqiu.app.fileobservers.ui.platform.rememberFinishApp
import zhiqiu.app.fileobservers.ui.screen.AppDrawer
import zhiqiu.app.fileobservers.ui.screen.ai.AiChatScreen
import zhiqiu.app.fileobservers.ui.screen.apkextractor.ApkDecompileViewModel
import zhiqiu.app.fileobservers.ui.screen.apkextractor.ApkExtractorBus
import zhiqiu.app.fileobservers.ui.screen.apkextractor.ApkExtractorScreen
import zhiqiu.app.fileobservers.ui.screen.apkextractor.components.ExtractionResultCard
import zhiqiu.app.fileobservers.ui.screen.arscviewer.ArscViewerScreen
import zhiqiu.app.fileobservers.ui.screen.dexviewer.DexMergeDialog
import zhiqiu.app.fileobservers.ui.screen.dexviewer.DexViewerScreen
import zhiqiu.app.fileobservers.ui.screen.filelist.components.FileListBottomBar
import zhiqiu.app.fileobservers.ui.screen.filelist.components.FileListTopBar
import zhiqiu.app.fileobservers.ui.screen.filelist.components.FilePanel
import zhiqiu.app.fileobservers.ui.screen.filelist.components.FileSearchDialog
import zhiqiu.app.fileobservers.ui.screen.finder.FileListNavCallbacks
import zhiqiu.app.fileobservers.ui.screen.finder.FinderScreenContent
import zhiqiu.app.fileobservers.ui.screen.ftp.AddFtpMountDialog
import zhiqiu.app.fileobservers.ui.screen.ftp.FtpServerScreen
import zhiqiu.app.fileobservers.ui.screen.imagepreview.ImagePreviewScreen
import zhiqiu.app.fileobservers.ui.screen.lan.LanScreen
import zhiqiu.app.fileobservers.ui.screen.qrscanner.QrScannerScreen
import zhiqiu.app.fileobservers.ui.screen.settings.SettingsScreen
import zhiqiu.app.fileobservers.ui.screen.soviewer.SoViewerScreen
import zhiqiu.app.fileobservers.ui.screen.texteditor.TextEditorScreen
import zhiqiu.app.fileobservers.ui.screen.translate.TranslateScreen

// 响应式布局阈值
private val SCREEN_WIDTH_SMALL = 600.dp
private val SCREEN_WIDTH_MEDIUM = 840.dp

// 面板宽度比例
private const val PANEL_RATIO_SMALL = 1.0f // 单面板
private const val PANEL_RATIO_MEDIUM = 0.5f // 中屏：均分
private const val PANEL_RATIO_LARGE_LEFT = 0.45f // 大屏：左侧稍窄
private const val PANEL_RATIO_LARGE_RIGHT = 0.55f // 大屏：右侧稍宽

class FileListScreen : Screen {

    @Composable
    override fun Content() {
        val settingsRepository = LocalSettingsRepository.current
        val navigator = LocalNavigator.currentOrThrow
        val uiStyle by
                settingsRepository.uiStyle.collectAsState(
                        initial = SettingsRepository.VALUE_UI_MOBILE
                )
        // Voyager 最佳实践：ScreenModel 随 Screen 在导航栈上存活，push/pop 子页不会重建
        val viewModel = rememberScreenModel { FileManagerViewModel(settingsRepository = settingsRepository) }
        val ftpMountRepository = viewModel.ftpMountRepository

        LaunchedEffect(Unit) {
            if (viewModel.consumeWelcomeToast()) {
                viewModel.toastState.show("欢迎使用 FileObservers")
            }
        }

        // 从视频等外部页返回时 ON_RESUME 静默刷新；跳过首次进入，避免与初始加载叠加重扫
        var skipFirstResume by remember { mutableStateOf(true) }
        OnAppResume {
            if (skipFirstResume) {
                skipFirstResume = false
            } else {
                viewModel.refreshAllPanelsOnResume()
            }
        }

        val commonNav =
                remember(navigator) {
                    FileListNavCallbacks(
                            onNavigateToSettings = { navigator.push(SettingsScreen()) },
                            onNavigateToTranslate = { navigator.push(TranslateScreen()) },
                            onNavigateToFtpServer = { navigator.push(FtpServerScreen()) },
                            onNavigateToQrScanner = { navigator.push(QrScannerScreen()) },
                            onNavigateToAiChat = { navigator.push(AiChatScreen()) },
                            onNavigateToApkExtractor = { navigator.push(ApkExtractorScreen()) },
                            onNavigateToTextEditor = { navigator.push(TextEditorScreen()) },
                            onNavigateToLan = { navigator.push(LanScreen()) },
                            onNavigateToNativeEditor = { filePath ->
                                navigator.push(TextEditorScreen(filePath = filePath))
                            },
                            onOpenTextFile = { filePath ->
                                navigator.push(TextEditorScreen(filePath = filePath))
                            },
                            onOpenAndroidXml = { filePath, apkPath, entryName ->
                                navigator.push(
                                    TextEditorScreen(
                                        filePath = filePath,
                                        sourceApkPath = apkPath,
                                        sourceEntryName = entryName,
                                    )
                                )
                            },
                            onOpenImageFile = { imagePaths, initialIndex ->
                                navigator.push(
                                        ImagePreviewScreen(
                                                imagePaths = imagePaths,
                                                initialIndex = initialIndex
                                        )
                                )
                            },
                            onOpenDexViewer = { dexFiles, archiveContext ->
                                navigator.push(
                                        DexViewerScreen(
                                                dexFiles = dexFiles,
                                                archiveContext = archiveContext
                                        )
                                )
                            },
                            onOpenSoFile = { soPath ->
                                navigator.push(SoViewerScreen(soPath = soPath))
                            },
                            onOpenArscFile = { arscPath ->
                                navigator.push(ArscViewerScreen(arscPath = arscPath))
                            },
                            onControlFlowObfuscate = { dexFiles, apkPath ->
                                navigator.push(
                                        ControlFlowObfuscateScreen(
                                                dexFiles = dexFiles,
                                                apkPath = apkPath
                                        )
                                )
                            },
                            onOpenVideoFile = { videoPath ->
                                zhiqiu.app.fileobservers.openVideoFile(videoPath)
                            }
                    )
                }

        Box(modifier = Modifier.fillMaxSize()) {
            if (uiStyle == SettingsRepository.VALUE_UI_FINDER) {
                FinderScreenContent(
                        settingsRepository = settingsRepository,
                        navCallbacks = commonNav,
                        ftpMountRepository = ftpMountRepository,
                        fileManagerViewModel = viewModel,
                )
            } else {
                FileListScreenContent(
                        settingsRepository = settingsRepository,
                        navCallbacks = commonNav,
                        ftpMountRepository = ftpMountRepository,
                        viewModel = viewModel
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FileListScreenContent(
        settingsRepository: SettingsRepository,
        navCallbacks: FileListNavCallbacks,
        ftpMountRepository: FtpMountRepository,
        viewModel: FileManagerViewModel,
) {
    // Save and restore panel paths across navigation
    // Use file-based state manager because rememberSaveable doesn't work on Desktop
    var savedPanelState by remember { mutableStateOf(PanelStateManager.loadState()) }
    val panels by viewModel.panels.collectAsState()
    val sortConfig by viewModel.sortConfig.collectAsState()
    val activePanel by viewModel.activePanel.collectAsState()
    val activePanelState = panels.getOrElse(activePanel) { panels.first() }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val focusRequester = remember { FocusRequester() }
    var lastBackPressedAt by remember { mutableStateOf(0L) }
    val finishApp = rememberFinishApp()
    val workDir by settingsRepository.workDir.collectAsState(initial = "")
    val archiveTaskState by viewModel.archiveTaskState.collectAsState()
    val showHiddenFiles by
            settingsRepository.showHiddenFiles.collectAsState(
                    initial = SettingsRepository.VALUE_TRUE
            )
    val apkInfo by viewModel.apkInfoState.collectAsState()
    val isLoadingApkInfo by viewModel.isLoadingApkInfo.collectAsState()
    val showApkFeatures by viewModel.showApkFeatures.collectAsState()
    val showApkSignDialog by viewModel.showApkSignDialog.collectAsState()
    val isSigningApk by viewModel.isSigningApk.collectAsState()
    val showApkUnsignedWarning by viewModel.showApkUnsignedWarning.collectAsState()
    val signatureMismatchInfo by viewModel.signatureMismatchInfo.collectAsState()
    val extractDir by settingsRepository.apkExtractDir.collectAsState(initial = "")
    val decompileVm = remember { ApkDecompileViewModel() }
    val decompileState by decompileVm.state.collectAsState()
    val archiveExitRequest by viewModel.archiveExitRequest.collectAsState()
    val archivePasswordRequest by viewModel.archivePasswordRequest.collectAsState()
    val audioPreviewFile by viewModel.audioPreviewFile.collectAsState()

    // Unified loading state
    val fileLoadingState by viewModel.fileLoadingState.collectAsState()

    // DEX merge state (from ViewModel)
    val dexMergeState by viewModel.dexMergeState.collectAsState()

    // FTP mount state
    val ftpMounts by ftpMountRepository.mounts.collectAsState()
    val ftpDialogState by viewModel.ftpDialogState.collectAsState()

    // Load FTP mounts on startup
    LaunchedEffect(Unit) { ftpMountRepository.load() }

    // Create dispatchers for all panels
    val navigator =
            remember(navCallbacks) {
                object : FileNavigator {
                    override fun openTextFile(path: String) = navCallbacks.onOpenTextFile(path)
                    override fun openImageFile(imagePaths: List<String>, initialIndex: Int) =
                            navCallbacks.onOpenImageFile(imagePaths, initialIndex)
                    override fun openDexViewer(
                            dexFiles: List<String>,
                            archiveContext:
                                    zhiqiu.app.fileobservers.ui.screen.dexviewer.DexArchiveContext?
                    ) = navCallbacks.onOpenDexViewer(dexFiles, archiveContext)
                    override fun openSoFile(path: String) = navCallbacks.onOpenSoFile(path)
                    override fun openArscFile(path: String) = navCallbacks.onOpenArscFile(path)
                    override fun controlFlowObfuscate(dexFiles: List<String>, apkPath: String?) =
                            navCallbacks.onControlFlowObfuscate(dexFiles, apkPath)
                    override fun requestDexMerge(directory: String) {
                        viewModel.showDexMergeDialog(directory)
                    }
                    override fun openVideoFile(path: String) = navCallbacks.onOpenVideoFile(path)
                    override fun openAndroidXml(filePath: String, apkPath: String, entryName: String) =
                            navCallbacks.onOpenAndroidXml(filePath, apkPath, entryName)
                }
            }
    val dispatchers =
            remember(panels.size, navigator) {
                panels.indices.map { panelIndex ->
                    FileActionDispatcher(
                            panelIndex,
                            viewModel,
                            navigator,
                            settingsRepository,
                            viewModel.toastState
                    )
                }
            }

    LaunchedEffect(Unit) {
        viewModel.openTextFileEvent.collect { filePath -> navCallbacks.onOpenTextFile(filePath) }
    }

    LaunchedEffect(Unit) {
        viewModel.openAndroidXmlEvent.collect { event ->
            navCallbacks.onOpenAndroidXml(event.filePath, event.apkPath, event.entryName)
        }
    }

    LaunchedEffect(Unit) {
        ApkExtractorBus.viewApkAsArchive.collect { path ->
            viewModel.previewApkAsArchiveByPath(activePanel, path)
        }
    }

    LaunchedEffect(Unit) {
        ApkExtractorBus.locateFile.collect { path -> viewModel.locateFile(activePanel, path) }
    }

    LaunchedEffect(showHiddenFiles) {
        viewModel.setShowHiddenFiles(showHiddenFiles == SettingsRepository.VALUE_TRUE)
    }

    archiveTaskState?.let { task ->
        ArchiveTaskDialog(
                title = task.title,
                progress = task.progress,
                onCancel = { viewModel.cancelArchiveTask() }
        )
    }

    archivePasswordRequest?.let {
        ArchivePasswordDialog(
                title = stringResource(Res.string.archive_preview),
                onConfirm = { password -> viewModel.submitArchivePassword(password) },
                onDismiss = { viewModel.cancelArchivePasswordRequest() }
        )
    }

    if (fileLoadingState.visible) {
        ProgressLoadingDialog(
                title = fileLoadingState.title,
                message = fileLoadingState.message,
                progress = fileLoadingState.progress,
                speed = fileLoadingState.speed,
                cancelLabel = fileLoadingState.cancelLabel.takeIf { fileLoadingState.cancellable },
                onCancel = fileLoadingState.onCancel.takeIf { fileLoadingState.cancellable }
        )
    }

    val isDecodingResource by viewModel.isDecodingResource.collectAsState()
    if (isDecodingResource) {
        ProgressLoadingDialog(
                title = stringResource(Res.string.decoding_resource),
                message = stringResource(Res.string.decoding_resource_desc)
        )
    }

    // 加载 APK 详情时先显示 loading，加载完成后再弹出详情弹窗
    if (isLoadingApkInfo) {
        ProgressLoadingDialog(title = stringResource(Res.string.apk_loading_info), message = "")
    }

    // DEX merge dialog (shared state)
    val dexMergeSuccessTemplate = stringResource(Res.string.dex_merge_success)
    val dexMergeFailedTemplate = stringResource(Res.string.dex_merge_failed)
    if (dexMergeState.showDialog) {
        DexMergeDialog(
                directoryPath = dexMergeState.directory,
                onDismiss = { viewModel.dismissDexMergeDialog() },
                onMerge = { selectedFiles, replaceSource, outputName ->
                    viewModel.dismissDexMergeDialog()
                    viewModel.startDexMerge()
                    scope.launch {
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
                        viewModel.finishDexMerge(
                                result.fold(
                                        onSuccess = {
                                            dexMergeSuccessTemplate.format(selectedFiles.size, it)
                                        },
                                        onFailure = { dexMergeFailedTemplate.format(it.message) }
                                )
                        )
                    }
                }
        )
    }

    if (dexMergeState.isMerging) {
        ProgressLoadingDialog(title = stringResource(Res.string.dex_merge_merging), message = "")
    }

    dexMergeState.result?.let { result ->
        MessageDialog(
                title = stringResource(Res.string.dex_merge_result),
                message = result,
                confirmLabel = stringResource(Res.string.confirm),
                onConfirm = { viewModel.clearDexMergeResult() }
        )
    }

    // Per-panel dispatcher dialogs
    val keyRepo = LocalKeystoreRepository.current
    panels.forEachIndexed { index, panelState ->
        val dispatcher = dispatchers[index]
        FileActionDialogs(
                dispatcher = dispatcher,
                panelState = panelState,
                onImportKeystore = { info ->
                    scope.launch { viewModel.importKeystore(keyRepo, info) }
                }
        )
    }

    // Restore saved state on first launch
    LaunchedEffect(Unit) {
        AppLogger.logger.i(tag = "FileListScreen") {
            "Restore state: paths=[${panels.map { it.path }}], savedState='${savedPanelState.take(100)}...'"
        }
        val hasSavedState = savedPanelState.isNotBlank()
        val anyPanelBlank = panels.any { it.path.isBlank() }

        if (anyPanelBlank && hasSavedState) {
            AppLogger.logger.i(tag = "FileListScreen") { "Restoring from saved state" }
            val parts = savedPanelState.split("\t")
            val restoredPanels = mutableSetOf<Int>()
            parts.forEach { part ->
                PanelStateManager.parsePanelStateSegment(part)?.let { parsed ->
                    AppLogger.logger.i(tag = "FileListScreen") {
                        "Restore panel ${parsed.index}: path=${parsed.path}, archive=${parsed.archivePath}"
                    }
                    restoredPanels.add(parsed.index)
                    // 若刚从压缩包内打开文件返回，则恢复压缩包浏览状态；否则只进入压缩包所在目录
                    if (FileManagerViewModel.isReturningFromArchiveFile &&
                                    parsed.archivePath != null
                    ) {
                        FileManagerViewModel.isReturningFromArchiveFile = false
                        viewModel.previewArchive(
                                parsed.index,
                                parsed.archivePath,
                                parsed.innerPath,
                                parsed.originPath
                        )
                    } else {
                        viewModel.navigateTo(parsed.index, parsed.path)
                    }
                }
            }
            PanelStateManager.parseActivePanel(savedPanelState)?.let { savedActive ->
                viewModel.setActivePanel(savedActive)
            }
            // For any panel that was NOT restored from saved state, load initial path
            panels.forEachIndexed { index, panel ->
                if (index !in restoredPanels) {
                    val sdcardPath = FileUtils.getExternalStoragePath()
                    viewModel.navigateTo(index, sdcardPath)
                }
            }
        } else if (anyPanelBlank) {
            AppLogger.logger.i(tag = "FileListScreen") {
                "No saved state, loading initial path for all panels"
            }
            viewModel.loadInitialPath()
        } else {
            AppLogger.logger.i(tag = "FileListScreen") {
                "Skip restore: all panels already have paths"
            }
        }
    }

    // Save panel state when it changes (skip FTP paths, they should not be remembered)
    // 仅在 panels 变化时计算一次路径列表，避免每次重组都重新分配 List
    val panelPaths = remember(panels) { panels.map { it.path } }
    // 记忆上一次已写入的状态，状态未变化时跳过写盘，减少 IO
    var lastSavedState by remember { mutableStateOf("") }
    LaunchedEffect(panelPaths, activePanel) {
        val panelSegments =
                panels.mapIndexed { index, panel ->
                    if (FtpPathUtils.isFtpPath(panel.path)) return@mapIndexed ""
                    PanelStateManager.serializePanelState(
                            index,
                            panel.path,
                            panel.archivePreview
                    )
                }
        val state = PanelStateManager.serializeFullState(panelSegments, activePanel)
        if (state.isNotBlank() && state != lastSavedState) {
            AppLogger.logger.i(tag = "FileListScreen") { "Save state: ${state.take(100)}..." }
            lastSavedState = state
            savedPanelState = state
            PanelStateManager.saveState(state)
        }
    }

    // 前台刷新见 FileListScreen.Content 中 OnAppResume（silent，保留滚动）

    apkInfo?.let { info ->
        ApkInfoDialog(
                apkInfo = info,
                onFeatures = { viewModel.showApkFeatures() },
                onView = { viewModel.previewApkAsArchive() },
                onInstall =
                        if (getPlatform().name.startsWith("Android")) {
                            {
                                scope.launch(Dispatchers.IO) {
                                    val isSigned = ApkSigner.isApkSigned(info.filePath)
                                    if (isSigned) {
                                        val mismatch = checkApkSignatureMatch(info.filePath)
                                        withContext(Dispatchers.Main) {
                                            if (mismatch != null) {
                                                viewModel.showSignatureMismatch(
                                                        mismatch,
                                                        info.filePath
                                                )
                                            } else {
                                                val success = installApk(info.filePath)
                                                if (!success) {
                                                    viewModel.toastState.show(
                                                            "Cannot install this APK"
                                                    )
                                                }
                                                viewModel.clearApkInfo()
                                            }
                                        }
                                    } else {
                                        withContext(Dispatchers.Main) {
                                            viewModel.showApkUnsignedWarning()
                                        }
                                    }
                                }
                            }
                        } else null,
                onDismiss = { viewModel.clearApkInfo() }
        )
    }

    signatureMismatchInfo?.let { _ ->
        AppDialog(
                onDismiss = { viewModel.dismissSignatureMismatch() },
                title = { DialogTitle(stringResource(Res.string.signature_mismatch_title)) },
                buttons = {
                    DialogTextButton(
                            label = stringResource(Res.string.signature_mismatch_install_directly),
                            isDestructive = true,
                            onClick = { viewModel.forceInstallDespiteSignatureMismatch() }
                    )
                    DialogTextButton(
                            label = stringResource(Res.string.cancel),
                            onClick = { viewModel.dismissSignatureMismatch() }
                    )
                    DialogTextButton(
                            label =
                                    stringResource(
                                            Res.string.signature_mismatch_uninstall_then_install
                                    ),
                            onClick = { viewModel.uninstallThenInstall() }
                    )
                }
        ) {
            Text(
                    text = stringResource(Res.string.signature_mismatch_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    if (showApkFeatures) {
        ApkFeaturesDialog(
                onDexMerge = {
                    viewModel.clearApkFeatures()
                    viewModel.extractAllDexFromArchive(activePanel) { dir, _ ->
                        viewModel.showDexMergeDialog(dir)
                    }
                },
                onControlFlowObfuscate = {
                    viewModel.clearApkFeatures()
                    val apkPath = apkInfo?.filePath
                    if (apkPath != null) {
                        navCallbacks.onControlFlowObfuscate(emptyList(), apkPath)
                    }
                },
                onSignApk = {
                    viewModel.clearApkFeatures()
                    viewModel.showApkSignDialog()
                },
                onDecompile = {
                    val info = apkInfo ?: return@ApkFeaturesDialog
                    viewModel.clearApkFeatures()
                    // 必须同时关闭 APK 详情弹窗：它用 Popup(独立窗口) 渲染，会盖住主窗口内的
                    // 反编译进度条/结果卡片/失败提示，否则点击后看起来"没反应"。
                    viewModel.clearApkInfo()
                    // 反编译输出：{workDir}/FO/decompile/{apk文件名}/
                    val decompileDir = File(workDir, "FO/decompile").absolutePath
                    val apkFileName = File(info.filePath).nameWithoutExtension.ifBlank { info.appName }
                    val exportOptions = ApkDecompileExporter.ExportOptions(
                        annotateResources = settingsRepository.apkExportAnnotateFirst,
                        xmlAnnotateOptions = settingsRepository.xmlAnnotateOptionsFirst(
                            enabledOverride = settingsRepository.apkExportAnnotateFirst
                        ),
                    )
                    decompileVm.decompile(info.filePath, apkFileName, decompileDir, exportOptions)
                },
                onDismiss = { viewModel.clearApkFeatures() }
        )
    }

    if (showApkSignDialog) {
        val keystoreRepository = LocalKeystoreRepository.current
        val keystores by keystoreRepository.keystores.collectAsState()
        val activeKeystore by keystoreRepository.activeKeystore.collectAsState()

        ApkSignDialog(
                keystores = keystores,
                activeKeystore = activeKeystore,
                onSelectKeystore = { ks ->
                    if (ks != null) {
                        scope.launch { viewModel.selectKeystore(keystoreRepository, ks.id) }
                    } else {
                        scope.launch { viewModel.selectKeystore(keystoreRepository, null) }
                    }
                },
                onImportKeystore = { info ->
                    scope.launch { viewModel.importKeystore(keystoreRepository, info) }
                },
                onCreateKeystore = { info ->
                    scope.launch { viewModel.importKeystore(keystoreRepository, info) }
                },
                onDeleteKeystore = { id ->
                    scope.launch { viewModel.deleteKeystore(keystoreRepository, id) }
                },
                onConfirm = { v1, v2, v3 ->
                    viewModel.signApkWithConfig(v1, v2, v3, keystoreRepository)
                },
                onDismiss = { viewModel.clearApkSignDialog() }
        )
    }

    if (isSigningApk) {
        ProgressLoadingDialog(
                title = stringResource(Res.string.apk_sign_title),
                message = stringResource(Res.string.apk_signing)
        )
    }

    if (showApkUnsignedWarning) {
        AppDialog(
                onDismiss = { viewModel.clearApkUnsignedWarning() },
                title = { DialogTitle(stringResource(Res.string.apk_sign_title)) },
                buttons = {
                    DialogTextButton(
                            label = stringResource(Res.string.apk_unsigned_install_anyway),
                            onClick = {
                                viewModel.clearApkUnsignedWarning()
                                val info = apkInfo
                                if (info != null) {
                                    scope.launch(Dispatchers.IO) {
                                        val success = installApk(info.filePath)
                                        withContext(Dispatchers.Main) {
                                            if (!success) {
                                                viewModel.toastState.show("Cannot install this APK")
                                            }
                                            viewModel.clearApkInfo()
                                        }
                                    }
                                }
                            }
                    )
                    DialogTextButton(
                            label = stringResource(Res.string.cancel),
                            onClick = { viewModel.clearApkUnsignedWarning() }
                    )
                    DialogTextButton(
                            label = stringResource(Res.string.apk_sign_action),
                            onClick = {
                                viewModel.clearApkUnsignedWarning()
                                viewModel.showApkSignDialog()
                            }
                    )
                }
        ) {
            Text(
                    text = stringResource(Res.string.apk_unsigned_warning),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    archiveExitRequest?.let { request ->
        val panelState = panels.getOrElse(request.panelIndex) { null }
        val isApk = panelState?.archivePreview?.archivePath?.lowercase()?.endsWith(".apk") == true
        ArchiveSaveConfirmDialog(
                isApk = isApk,
                hasDeletedEntries = request.hasDeletedEntries,
                modifiedFileNames = request.modifiedFileNames,
                onSave = { createBackup -> viewModel.confirmArchiveExitSave(createBackup) },
                onDiscard = { viewModel.confirmArchiveExitDiscard() },
                onCancel = { viewModel.cancelArchiveExit() }
        )
    }

    audioPreviewFile?.let { file ->
        AudioPlayerDialog(
                fileName = file.name,
                filePath = file.path,
                onDismiss = { viewModel.clearAudioPreview() }
        )
    }

    if (ftpDialogState.show) {
        AddFtpMountDialog(
                initialHost = ftpDialogState.initialHost,
                initialPort = ftpDialogState.initialPort,
                initialUsername = ftpDialogState.initialUsername,
                initialPassword = ftpDialogState.initialPassword,
                initialPath = ftpDialogState.initialPath,
                onConfirm = { entity ->
                    scope.launch {
                        ftpMountRepository.add(entity)
                        viewModel.dismissFtpMountDialog()
                    }
                },
                onDismiss = { viewModel.dismissFtpMountDialog() }
        )
    }

    // Android 系统返回 / 手势返回：优先关抽屉 → 清选择 → 上一级 → 再按一次退出
    PlatformBackHandler {
        when {
            drawerState.isOpen -> {
                scope.launch { drawerState.close() }
            }
            activePanelState.selectedFiles.isNotEmpty() -> {
                viewModel.clearSelection(activePanel)
            }
            activePanelState.archivePreview != null ||
                FileUtils.hasParentPath(activePanelState.path) -> {
                viewModel.navigateUp(activePanel)
            }
            else -> {
                val now = currentTimeMillis()
                if (now - lastBackPressedAt <= 2000L) {
                    finishApp()
                } else {
                    lastBackPressedAt = now
                    viewModel.toastState.show("再按一次返回键退出应用")
                }
            }
        }
    }

    ModalNavigationDrawer(
            drawerState = drawerState,
            gesturesEnabled = rememberWindowSizeClass() != WindowSizeClass.EXPANDED,
            drawerContent = {
                ModalDrawerSheet(modifier = Modifier.fillMaxWidth(0.65f).widthIn(500.dp)) {
                    AppDrawer(
                            settingsRepository = settingsRepository,
                            onWorkDirClick = {
                                scope.launch { drawerState.close() }
                                if (workDir.isNotBlank()) {
                                    viewModel.navigateTo(activePanel, workDir)
                                }
                            },
                            onSettingsClick = {
                                scope.launch { drawerState.close() }
                                navCallbacks.onNavigateToSettings()
                            },
                            onTranslateClick = {
                                scope.launch { drawerState.close() }
                                navCallbacks.onNavigateToTranslate()
                            },
                            onFtpServerClick = {
                                scope.launch { drawerState.close() }
                                navCallbacks.onNavigateToFtpServer()
                            },
                            onAiChatClick = {
                                scope.launch { drawerState.close() }
                                navCallbacks.onNavigateToAiChat()
                            },
                            onApkExtractorClick = {
                                scope.launch { drawerState.close() }
                                navCallbacks.onNavigateToApkExtractor()
                            },
                            onTextEditorClick = {
                                scope.launch { drawerState.close() }
                                navCallbacks.onNavigateToTextEditor()
                            },
                            onLanClick = {
                                scope.launch { drawerState.close() }
                                navCallbacks.onNavigateToLan()
                            },
                            onOpenFileInNativeEditor = { path ->
                                scope.launch { drawerState.close() }
                                navCallbacks.onNavigateToNativeEditor(path)
                            },
                            ftpMounts = ftpMounts,
                            onAddFtpClick = { viewModel.showFtpMountDialog() },
                            onFtpMountClick = { mount ->
                                scope.launch {
                                    drawerState.close()
                                    val result =
                                            withContext(Dispatchers.IO) {
                                                zhiqiu.app.fileobservers.core.ftp.FtpClientManager
                                                        .testConnection(mount)
                                            }
                                    if (result.isSuccess) {
                                        val ftpPath =
                                                "${mount.protocol}://${mount.id}/${mount.rootPath.trimStart('/')}"
                                        viewModel.navigateTo(activePanel, ftpPath)
                                    } else {
                                        viewModel.toastState.show(
                                                "FTP 不可达：${result.exceptionOrNull()?.message ?: "连接失败"}"
                                        )
                                    }
                                }
                            },
                            onFtpMountRemove = { mount ->
                                scope.launch { ftpMountRepository.remove(mount.id) }
                            }
                    )
                }
            }
    ) {
        var showFileSearchDialog by remember { mutableStateOf(false) }
        val fileSearchHistory by viewModel.fileSearchHistory.collectAsState()
        val fileSearchCaseSensitive by viewModel.fileSearchCaseSensitive.collectAsState()

        Scaffold(
                topBar = {
                    FileListTopBar(
                            panelState = activePanelState,
                            onMenuClick = { scope.launch { drawerState.open() } },
                            onSearchClick = { showFileSearchDialog = true },
                            onSort = { viewModel.updateSortConfig(it) },
                            sortConfig = sortConfig,
                    )
                },
                bottomBar = { FileListBottomBar(onSync = { viewModel.syncOtherPanelToActive() }) }
        ) { innerPadding ->
            LaunchedEffect(focusRequester) { focusRequester.requestFocus() }

            // 该容器只需占满剩余空间，未使用 BoxWithConstraints 的约束信息，
            // 用普通 Box 避免额外的一次测量/重组测量流程，降低整棵子树的重组开销
            Box(
                    modifier =
                            Modifier.fillMaxSize()
                                    .padding(innerPadding)
                                    .focusRequester(focusRequester)
                                    .focusable()
                                    .onPreviewKeyEvent { keyEvent ->
                                        AppLogger.logger.d(tag = "FileListScreen") {
                                            "onPreviewKeyEvent: type=${keyEvent.type}, key=${keyEvent.key}, isCtrl=${keyEvent.isCtrlPressed}, isMeta=${keyEvent.isMetaPressed}"
                                        }
                                        if (keyEvent.type != KeyEventType.KeyDown)
                                                return@onPreviewKeyEvent false

                                        when (keyEvent.key) {
                                            Key.Backspace -> {
                                                if (activePanelState.selectedFiles.isNotEmpty()) {
                                                    AppLogger.logger.d(tag = "FileListScreen") {
                                                        "Backspace -> clearSelection"
                                                    }
                                                    viewModel.clearSelection(activePanel)
                                                } else {
                                                    AppLogger.logger.d(tag = "FileListScreen") {
                                                        "Backspace -> navigateUp"
                                                    }
                                                    viewModel.navigateUp(activePanel)
                                                }
                                                true
                                            }
                                            Key.Back -> {
                                                if (activePanelState.selectedFiles.isNotEmpty()) {
                                                    AppLogger.logger.d(tag = "FileListScreen") {
                                                        "Back -> clearSelection"
                                                    }
                                                    viewModel.clearSelection(activePanel)
                                                    true
                                                } else {
                                                    val canNavigateUp =
                                                            activePanelState.archivePreview !=
                                                                    null ||
                                                                    FileUtils.hasParentPath(
                                                                            activePanelState.path
                                                                    )
                                                    if (canNavigateUp) {
                                                        AppLogger.logger.d(tag = "FileListScreen") {
                                                            "Back -> navigateUp"
                                                        }
                                                        viewModel.navigateUp(activePanel)
                                                        true
                                                    } else {
                                                        val now = currentTimeMillis()
                                                        if (now - lastBackPressedAt <= 2000L) {
                                                            AppLogger.logger.d(
                                                                    tag = "FileListScreen"
                                                            ) { "Back -> exit app" }
                                                            false
                                                        } else {
                                                            lastBackPressedAt = now
                                                            viewModel.toastState.show("再按一次返回键退出应用")
                                                            true
                                                        }
                                                    }
                                                }
                                            }
                                            Key.Delete -> {
                                                AppLogger.logger.d(tag = "FileListScreen") {
                                                    "Delete -> onBatchDelete"
                                                }
                                                dispatchers[activePanel].onBatchDelete()
                                                true
                                            }
                                            Key.F5 -> {
                                                AppLogger.logger.d(tag = "FileListScreen") {
                                                    "F5 -> refreshPanel"
                                                }
                                                viewModel.refreshPanel(activePanel)
                                                true
                                            }
                                            Key.Escape -> {
                                                if (activePanelState.selectedFiles.isNotEmpty()) {
                                                    AppLogger.logger.d(tag = "FileListScreen") {
                                                        "Escape -> clearSelection"
                                                    }
                                                    viewModel.clearSelection(activePanel)
                                                } else {
                                                    AppLogger.logger.d(tag = "FileListScreen") {
                                                        "Escape -> navigateUp"
                                                    }
                                                    viewModel.navigateUp(activePanel)
                                                }
                                                true
                                            }
                                            Key.DirectionUp -> {
                                                AppLogger.logger.d(tag = "FileListScreen") {
                                                    "DirectionUp -> moveSelection(-1)"
                                                }
                                                viewModel.moveSelection(activePanel, -1)
                                                true
                                            }
                                            Key.DirectionDown -> {
                                                AppLogger.logger.d(tag = "FileListScreen") {
                                                    "DirectionDown -> moveSelection(+1)"
                                                }
                                                viewModel.moveSelection(activePanel, 1)
                                                true
                                            }
                                            Key.Enter, Key.NumPadEnter -> {
                                                AppLogger.logger.d(tag = "FileListScreen") {
                                                    "Enter -> openSelectedFile"
                                                }
                                                viewModel.openSelectedFile(activePanel) { file ->
                                                    dispatchers[activePanel].onFileClick(file)
                                                }
                                                true
                                            }
                                            else -> {
                                                if (keyEvent.key == Key.A &&
                                                                (keyEvent.isCtrlPressed ||
                                                                        keyEvent.isMetaPressed)
                                                ) {
                                                    AppLogger.logger.d(tag = "FileListScreen") {
                                                        "Ctrl/Cmd+A -> selectAllFiles"
                                                    }
                                                    viewModel.selectAllFiles(activePanel)
                                                    true
                                                } else {
                                                    false
                                                }
                                            }
                                        }
                                    }
            ) {
                val canNavigateUp =
                        activePanelState.archivePreview != null ||
                                FileUtils.hasParentPath(activePanelState.path)

                // 响应式布局：始终显示双面板，严格平分，无间距避免滑动冲突
                Row(modifier = Modifier.fillMaxSize()) {
                    // 始终显示所有面板（双面板模式）
                    panels.indices.forEach { panelIndex ->
                        val panelState = panels[panelIndex]
                        val dispatcher = dispatchers[panelIndex]

                        FilePanel(
                                panelIndex = panelIndex,
                                panelState = panelState,
                                isActive = activePanel == panelIndex,
                                isMultiSelectMode = panelState.isMultiSelectMode,
                                dispatcher = dispatcher,
                                onActivate = { viewModel.setActivePanel(panelIndex) },
                                modifier = Modifier.weight(1f) // 严格平分
                        )
                    }
                }
            }
        }

        if (showFileSearchDialog) {
            val fileSearchUseRegex by viewModel.fileSearchUseRegex.collectAsState()
            val deepSearchResults by viewModel.deepSearchResults.collectAsState()
            val deepSearchState by viewModel.deepSearchState.collectAsState()
            val deepSearchProgress by viewModel.deepSearchProgress.collectAsState()
            val isFtpScope = FtpPathUtils.isFtpPath(activePanelState.path)
            val scopeLabel = run {
                val ap = activePanelState.archivePreview
                if (ap != null) {
                    val name = ap.archivePath.substringAfterLast('/').substringAfterLast('\\')
                    val inner = ap.innerPath.takeIf { it.isNotBlank() } ?: ""
                    "压缩包：$name" + if (inner.isNotBlank()) " › $inner" else ""
                } else {
                    activePanelState.path
                }
            }
            FileSearchDialog(
                    initialQuery = activePanelState.searchQuery,
                    searchHistory = fileSearchHistory,
                    isCaseSensitive = fileSearchCaseSensitive,
                    isUseRegex = fileSearchUseRegex,
                    searchResults = deepSearchResults,
                    searchState = deepSearchState,
                    searchProgress = deepSearchProgress,
                    searchScopeLabel = scopeLabel,
                    isFtpScope = isFtpScope,
                    onDismiss = {
                        viewModel.clearDeepSearch()
                        showFileSearchDialog = false
                    },
                    onStartSearch = { query, caseSensitive, useRegex, content, onlyTextFiles ->
                        if (query.isNotBlank()) {
                            viewModel.addFileSearchHistory(query)
                        }
                        viewModel.startDeepSearch(query, caseSensitive, useRegex, content, onlyTextFiles)
                    },
                    onCancelSearch = { viewModel.cancelDeepSearch() },
                    onResultClick = { file ->
                        viewModel.navigateToSearchResult(file)
                        viewModel.clearDeepSearch()
                        showFileSearchDialog = false
                    },
                    onClear = {
                        viewModel.clearDeepSearch()
                        viewModel.updateSearchQuery(activePanel, "", false, false)
                        showFileSearchDialog = false
                    }
            )
        }
    }

    // 反编译进度用真正的 Dialog（Popup 独立窗口）实现：天然置顶、自带模态遮罩，
    // 不受主界面 Scaffold 或其他弹窗遮挡；反编译前已关闭 APK 详情 Popup。
    if (decompileState.isDecompiling) {
        val progress =
                if (decompileState.totalFiles > 0) {
                    decompileState.processedFiles.toFloat() / decompileState.totalFiles
                } else null

        val title = buildString {
            append(
                    decompileState.currentOperation.ifEmpty {
                        stringResource(Res.string.apk_decompile_decompiling)
                    }
            )
            if (decompileState.totalFiles > 0) {
                append(" (${decompileState.processedFiles}/${decompileState.totalFiles})")
            }
        }

        ProgressOverlay(
                title = title,
                progress = progress,
                showCard = true,
                cancellable = true,
                cancelLabel = stringResource(Res.string.cancel),
                onCancel = { decompileVm.cancel() }
        )
    }

    val decompileFailedMsg = stringResource(Res.string.apk_decompile_failed)
    val decompileJavaOnlyMsg = stringResource(Res.string.apk_decompile_java_only)
    LaunchedEffect(decompileState.result) {
        val r = decompileState.result ?: return@LaunchedEffect
        if (!r.success) {
            viewModel.toastState.show(decompileFailedMsg.format(r.message))
            decompileVm.clearResult()
        } else if (r.message.startsWith("java_decompile_failed")) {
            // Java 反编译失败但资源可能导出成功，提示用户
            val errorDetail = r.message.removePrefix("java_decompile_failed: ")
            viewModel.toastState.show("Java 反编译失败：$errorDetail")
        } else if (r.message == "resources_decode_failed") {
            viewModel.toastState.show(decompileJavaOnlyMsg)
        }
    }

    decompileState.result?.let { r ->
        if (r.success) {
            // 定位时优先跳到 Java 源码目录（src/java），如果 Java 文件为 0 则跳到根目录
            val hasJava = r.javaFiles > 0
            val locateDir = if (hasJava) r.javaDir.ifBlank { r.rootDir } else r.rootDir
            Box(modifier = Modifier.fillMaxSize()) {
                ExtractionResultCard(
                        filePath = locateDir,
                        onLocate = { viewModel.locateFile(activePanel, locateDir) },
                        onClose = { decompileVm.clearResult() },
                        modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp)
                )
            }
        }
    }
}
