package zhiqiu.app.fileobservers.ui.screen.filelist

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.model.rememberScreenModel
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.copied_path_to_clipboard
import fileobserverskm.shared.generated.resources.ftp_connection_failed
import fileobserverskm.shared.generated.resources.ftp_unreachable
import fileobserverskm.shared.generated.resources.open_terminal_failed
import fileobserverskm.shared.generated.resources.press_back_again_to_exit
import fileobserverskm.shared.generated.resources.search_scope_archive
import fileobserverskm.shared.generated.resources.search_scope_archive_inner
import fileobserverskm.shared.generated.resources.welcome_toast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
import zhiqiu.app.fileobservers.core.util.AppLogger
import zhiqiu.app.fileobservers.core.util.FileUtils
import zhiqiu.app.fileobservers.core.util.FtpPathUtils
import zhiqiu.app.fileobservers.currentTimeMillis
import zhiqiu.app.fileobservers.openTerminal
import zhiqiu.app.fileobservers.data.FtpMountRepository
import zhiqiu.app.fileobservers.data.SettingsRepository
import zhiqiu.app.fileobservers.ui.navigation.LocalSettingsRepository
import zhiqiu.app.fileobservers.ui.platform.OnAppResume
import zhiqiu.app.fileobservers.ui.platform.PlatformBackHandler
import zhiqiu.app.fileobservers.ui.platform.rememberFinishApp
import zhiqiu.app.fileobservers.ui.screen.AppDrawer
import zhiqiu.app.fileobservers.ui.screen.about.AboutScreen
import zhiqiu.app.fileobservers.ui.screen.ai.AiChatScreen
import zhiqiu.app.fileobservers.ui.screen.apkextractor.ApkDecompileViewModel
import zhiqiu.app.fileobservers.ui.screen.apkextractor.ApkExtractorBus
import zhiqiu.app.fileobservers.ui.screen.apkextractor.ApkExtractorScreen
import zhiqiu.app.fileobservers.ui.screen.arscviewer.ArscViewerScreen
import zhiqiu.app.fileobservers.ui.screen.dexviewer.DexViewerScreen
import zhiqiu.app.fileobservers.ui.screen.filelist.components.FileListBottomBar
import zhiqiu.app.fileobservers.ui.screen.filelist.components.FileListTopBar
import zhiqiu.app.fileobservers.ui.screen.filelist.components.FilePanel
import zhiqiu.app.fileobservers.ui.screen.filelist.components.FileSearchDialog
import zhiqiu.app.fileobservers.ui.screen.finder.FileListNavCallbacks
import zhiqiu.app.fileobservers.ui.screen.finder.FinderScreenContent
import zhiqiu.app.fileobservers.ui.screen.ftp.FtpServerScreen
import zhiqiu.app.fileobservers.ui.screen.imagepreview.ImagePreviewScreen
import zhiqiu.app.fileobservers.ui.screen.lan.LanScreen
import zhiqiu.app.fileobservers.ui.screen.qrscanner.QrScannerScreen
import zhiqiu.app.fileobservers.ui.screen.settings.SettingsScreen
import zhiqiu.app.fileobservers.ui.screen.soviewer.SoViewerScreen
import zhiqiu.app.fileobservers.ui.screen.texteditor.TextEditorScreen
import zhiqiu.app.fileobservers.ui.screen.textdiff.TextDiffScreen
import zhiqiu.app.fileobservers.ui.screen.translate.TranslateScreen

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

        val welcomeToast = stringResource(Res.string.welcome_toast)
        LaunchedEffect(Unit) {
            if (viewModel.consumeWelcomeToast()) {
                viewModel.toastState.show(welcomeToast)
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
                            onNavigateToAbout = { navigator.push(AboutScreen()) },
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
                            onOpenVideoFile = { videoPath ->
                                zhiqiu.app.fileobservers.openVideoFile(videoPath)
                            },
                            onOpenDiff = { leftPath, rightPath ->
                                navigator.push(TextDiffScreen(leftPath = leftPath, rightPath = rightPath))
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
    // 仅作为「恢复来源」的初始值，恢复 effect 跑完后不再被写回（保存去重由 lastSavedState 负责）
    val initialSavedState = remember { PanelStateManager.loadState() }
    val panels by viewModel.panels.collectAsState()
    val sortConfig by viewModel.sortConfig.collectAsState()
    val activePanel by viewModel.activePanel.collectAsState()
    val activePanelState = panels.getOrElse(activePanel) { panels.first() }
    val clipboard = LocalClipboardManager.current
    val copiedPathMsg = stringResource(Res.string.copied_path_to_clipboard)
    val openTerminalFailedMsg = stringResource(Res.string.open_terminal_failed)
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val focusRequester = remember { FocusRequester() }
    var lastBackPressedAt by remember { mutableStateOf(0L) }
    val finishApp = rememberFinishApp()
    val workDir by settingsRepository.workDir.collectAsState(initial = "")
    val pressBackAgainMsg = stringResource(Res.string.press_back_again_to_exit)
    val ftpConnectionFailedMsg = stringResource(Res.string.ftp_connection_failed)
    val ftpUnreachableMsg = stringResource(Res.string.ftp_unreachable)
    val showHiddenFiles by
            settingsRepository.showHiddenFiles.collectAsState(
                    initial = SettingsRepository.VALUE_TRUE
            )
    val decompileVm = remember { ApkDecompileViewModel() }

    // FTP mount state
    val ftpMounts by ftpMountRepository.mounts.collectAsState()

    // Load FTP mounts on startup
    LaunchedEffect(Unit) { ftpMountRepository.load() }

    // Create dispatchers for all panels.
    // 面板数量恒为 2（panels.size 不变），故 dispatchers 不会因面板路径变化而重建，
    // 从而保留各面板 FileActionDispatcher 内的对话框/选择等会话状态。
    val navigator =
            remember(navCallbacks) {
                object : FileNavigator {
                    override fun openTextFile(path: String) = navCallbacks.onOpenTextFile(path)
                    override fun openDiff(leftPath: String, rightPath: String) =
                            navCallbacks.onOpenDiff(leftPath, rightPath)
                    override fun openImageFile(imagePaths: List<String>, initialIndex: Int) =
                            navCallbacks.onOpenImageFile(imagePaths, initialIndex)
                    override fun openDexViewer(
                            dexFiles: List<String>,
                            archiveContext:
                                    zhiqiu.app.fileobservers.ui.screen.dexviewer.DexArchiveContext?
                    ) = navCallbacks.onOpenDexViewer(dexFiles, archiveContext)
                    override fun openSoFile(path: String) = navCallbacks.onOpenSoFile(path)
                    override fun openArscFile(path: String) = navCallbacks.onOpenArscFile(path)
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
        // 回调内读取最新活动面板，避免首次组合时捕获的旧 activePanel 导致定位到错误面板
        ApkExtractorBus.viewApkAsArchive.collect { path ->
            viewModel.previewApkAsArchiveByPath(viewModel.activePanel.value, path)
        }
    }

    LaunchedEffect(Unit) {
        ApkExtractorBus.locateFile.collect { path ->
            viewModel.locateFile(viewModel.activePanel.value, path)
        }
    }

    LaunchedEffect(showHiddenFiles) {
        viewModel.setShowHiddenFiles(showHiddenFiles == SettingsRepository.VALUE_TRUE)
    }

    FileListDialogs(
        viewModel = viewModel,
        decompileVm = decompileVm,
        settingsRepository = settingsRepository,
        ftpMountRepository = ftpMountRepository,
        dispatchers = dispatchers,
        panels = panels,
        activePanel = activePanel,
    )

    // Restore saved state on first launch
    LaunchedEffect(Unit) {
        AppLogger.logger.i(tag = "FileListScreen") {
            "Restore state: paths=[${panels.map { it.path }}], savedState='${initialSavedState.take(100)}...'"
        }
        val hasSavedState = initialSavedState.isNotBlank()
        val anyPanelBlank = panels.any { it.path.isBlank() }

        if (anyPanelBlank && hasSavedState) {
            AppLogger.logger.i(tag = "FileListScreen") { "Restoring from saved state" }
            val parts = initialSavedState.split("\t")
            val restoredPanels = mutableSetOf<Int>()
            parts.forEach { part ->
                PanelStateManager.parsePanelStateSegment(part)?.let { parsed ->
                    AppLogger.logger.i(tag = "FileListScreen") {
                        "Restore panel ${parsed.index}: path=${parsed.path}, archive=${parsed.archivePath}"
                    }
                    restoredPanels.add(parsed.index)
                    // 若刚从压缩包内打开文件返回，则恢复压缩包浏览状态；否则只进入压缩包所在目录
                    if (parsed.isReturningFromArchiveFile &&
                                    parsed.archivePath != null
                    ) {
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
            PanelStateManager.parseActivePanel(initialSavedState)?.let { savedActive ->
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

    // 面板状态持久化（保存侧）已下移至 FileManagerViewModel：combine(panels, activePanel) 异步写盘，
    // 跳过 FTP 路径、内容未变化时不写。此处仅保留加载侧 initialSavedState。

    // 前台刷新见 FileListScreen.Content 中 OnAppResume（silent，保留滚动）

    // Android 系统返回 / 手势返回：优先关抽屉 → 清选择 → 上一级 → 再按一次退出
    // 决策逻辑抽为纯函数 decideBackAction（见 BackKeyLogic.kt），此处仅执行副作用
    PlatformBackHandler {
        val now = currentTimeMillis()
        when (decideBackAction(
            drawerOpen = drawerState.isOpen,
            hasSelection = activePanelState.selectedFiles.isNotEmpty(),
            canNavigateUp = activePanelState.archivePreview != null ||
                FileUtils.hasParentPath(activePanelState.path),
            lastBackPressedAt = lastBackPressedAt,
            now = now,
        )) {
            BackDecision.CloseDrawer -> {
                scope.launch { drawerState.close() }
                lastBackPressedAt = 0
            }
            BackDecision.ClearSelection -> {
                viewModel.clearSelection(activePanel)
                lastBackPressedAt = 0
            }
            BackDecision.NavigateUp -> {
                viewModel.navigateUp(activePanel)
                lastBackPressedAt = 0
            }
            BackDecision.FinishApp -> finishApp()
            BackDecision.ShowExitToast -> {
                lastBackPressedAt = now
                viewModel.toastState.show(pressBackAgainMsg)
            }
            BackDecision.Ignore -> Unit
        }
    }

    ModalNavigationDrawer(
            drawerState = drawerState,
            gesturesEnabled = true,
            drawerContent = {
                ModalDrawerSheet(
                    modifier = Modifier.fillMaxWidth(0.7f).widthIn(max = 400.dp),
                    drawerShape = RoundedCornerShape(topEnd = 20.dp, bottomEnd = 20.dp),
                    drawerContainerColor = MaterialTheme.colorScheme.surface,
                    drawerTonalElevation = 0.dp,
                ) {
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
                            onAboutClick = {
                                scope.launch { drawerState.close() }
                                navCallbacks.onNavigateToAbout()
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
                                        val reason =
                                                result.exceptionOrNull()?.message
                                                        ?: ftpConnectionFailedMsg
                                        viewModel.toastState.show(
                                                ftpUnreachableMsg.format(reason)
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
                            onBreadcrumbClick = { path -> viewModel.navigateTo(activePanel, path) },
                            onBreadcrumbLongPress = { path ->
                                clipboard.setText(AnnotatedString(path))
                                viewModel.toastState.show(
                                    copiedPathMsg
                                )
                            },
                            onOpenTerminal = {
                                val ok = openTerminal(
                                    activePanelState.path,
                                    settingsRepository.terminalTypeFirst
                                )
                                if (!ok) {
                                    viewModel.toastState.show(
                                        openTerminalFailedMsg
                                    )
                                }
                            },
                            onCopyAbsolutePath = {
                                clipboard.setText(AnnotatedString(activePanelState.path))
                                viewModel.toastState.show(copiedPathMsg)
                            },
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
                                                // Backspace 仅处理清选择/上一级，不参与退出，避免误退
                                                when (decideBackAction(
                                                    drawerOpen = false,
                                                    hasSelection = activePanelState.selectedFiles.isNotEmpty(),
                                                    canNavigateUp = true,
                                                    lastBackPressedAt = 0L,
                                                    now = 0L,
                                                    handleDrawer = false,
                                                    handleExit = false,
                                                )) {
                                                    BackDecision.ClearSelection -> {
                                                        AppLogger.logger.d(tag = "FileListScreen") {
                                                            "Backspace -> clearSelection"
                                                        }
                                                        viewModel.clearSelection(activePanel)
                                                    }
                                                    BackDecision.NavigateUp -> {
                                                        AppLogger.logger.d(tag = "FileListScreen") {
                                                            "Backspace -> navigateUp"
                                                        }
                                                        viewModel.navigateUp(activePanel)
                                                    }
                                                    else -> Unit
                                                }
                                                lastBackPressedAt = 0
                                                true
                                            }
                                            Key.Back -> {
                                                val now = currentTimeMillis()
                                                when (decideBackAction(
                                                    drawerOpen = false,
                                                    hasSelection = activePanelState.selectedFiles.isNotEmpty(),
                                                    canNavigateUp = activePanelState.archivePreview !=
                                                        null ||
                                                        FileUtils.hasParentPath(
                                                            activePanelState.path
                                                        ),
                                                    lastBackPressedAt = lastBackPressedAt,
                                                    now = now,
                                                    handleDrawer = false,
                                                )) {
                                                    BackDecision.ClearSelection -> {
                                                        AppLogger.logger.d(tag = "FileListScreen") {
                                                            "Back -> clearSelection"
                                                        }
                                                        viewModel.clearSelection(activePanel)
                                                        lastBackPressedAt = 0
                                                        true
                                                    }
                                                    BackDecision.NavigateUp -> {
                                                        AppLogger.logger.d(tag = "FileListScreen") {
                                                            "Back -> navigateUp"
                                                        }
                                                        viewModel.navigateUp(activePanel)
                                                        lastBackPressedAt = 0
                                                        true
                                                    }
                                                    BackDecision.FinishApp -> {
                                                        AppLogger.logger.d(
                                                                tag = "FileListScreen"
                                                        ) { "Back -> exit app" }
                                                        false
                                                    }
                                                    BackDecision.ShowExitToast -> {
                                                        lastBackPressedAt = now
                                                        viewModel.toastState.show(pressBackAgainMsg)
                                                        true
                                                    }
                                                    else -> false
                                                }
                                            }
                                            Key.Delete -> {
                                                // 直接删除当前选中的文件；无选中时不响应，避免误触删除
                                                if (activePanelState.selectedFiles.isNotEmpty()) {
                                                    AppLogger.logger.d(tag = "FileListScreen") {
                                                        "Delete -> onBatchDelete"
                                                    }
                                                    dispatchers[activePanel].onBatchDelete()
                                                    true
                                                } else {
                                                    false
                                                }
                                            }
                                            Key.F5 -> {
                                                AppLogger.logger.d(tag = "FileListScreen") {
                                                    "F5 -> refreshPanel"
                                                }
                                                viewModel.refreshPanel(activePanel)
                                                true
                                            }
                                            Key.Escape -> {
                                                // Escape 仅处理清选择/上一级，不参与退出，避免误退
                                                when (decideBackAction(
                                                    drawerOpen = false,
                                                    hasSelection = activePanelState.selectedFiles.isNotEmpty(),
                                                    canNavigateUp = true,
                                                    lastBackPressedAt = 0L,
                                                    now = 0L,
                                                    handleDrawer = false,
                                                    handleExit = false,
                                                )) {
                                                    BackDecision.ClearSelection -> {
                                                        AppLogger.logger.d(tag = "FileListScreen") {
                                                            "Escape -> clearSelection"
                                                        }
                                                        viewModel.clearSelection(activePanel)
                                                    }
                                                    BackDecision.NavigateUp -> {
                                                        AppLogger.logger.d(tag = "FileListScreen") {
                                                            "Escape -> navigateUp"
                                                        }
                                                        viewModel.navigateUp(activePanel)
                                                    }
                                                    else -> Unit
                                                }
                                                lastBackPressedAt = 0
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
            val deepSearchScope by viewModel.deepSearchScope.collectAsState()
            val isFtpScope = FtpPathUtils.isFtpPath(activePanelState.path)
            val scopeLabel = run {
                val ap = activePanelState.archivePreview
                if (ap != null) {
                    val name = ap.archivePath.substringAfterLast('/').substringAfterLast('\\')
                    val inner = ap.innerPath.takeIf { it.isNotBlank() } ?: ""
                    if (inner.isNotBlank()) {
                        stringResource(Res.string.search_scope_archive_inner, name, inner)
                    } else {
                        stringResource(Res.string.search_scope_archive, name)
                    }
                } else {
                    activePanelState.path
                }
            }
            val scopePickerInitialPath = when {
                FtpPathUtils.isFtpPath(activePanelState.path) -> FileUtils.getExternalStoragePath()
                activePanelState.archivePreview != null -> {
                    val archivePath = activePanelState.archivePreview.archivePath
                    val archiveDir = archivePath.substringBeforeLast('/').substringBeforeLast('\\')
                    archiveDir.takeIf { it.isNotBlank() && it != archivePath }
                        ?: FileUtils.getExternalStoragePath()
                }
                else -> activePanelState.path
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
                    initialScopePath = scopePickerInitialPath,
                    initialScopeRoot = deepSearchScope,
                    onDismiss = {
                        showFileSearchDialog = false
                    },
                    onStartSearch = { query, caseSensitive, useRegex, content, onlyTextFiles, scopeRoot ->
                        if (query.isNotBlank()) {
                            viewModel.addFileSearchHistory(query)
                        }
                        viewModel.startDeepSearch(query, caseSensitive, useRegex, content, onlyTextFiles, scopeRoot)
                    },
                    onCancelSearch = { viewModel.cancelDeepSearch() },
                    onResultClick = { file ->
                        viewModel.navigateToSearchResult(file)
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
}
