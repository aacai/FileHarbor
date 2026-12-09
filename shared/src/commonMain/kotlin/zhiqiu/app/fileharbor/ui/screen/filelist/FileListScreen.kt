package zhiqiu.app.fileharbor.ui.screen.filelist

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.SwapHoriz
import zhiqiu.app.fileharbor.ui.m3.DrawerValue
import zhiqiu.app.fileharbor.ui.m3.ExperimentalMaterial3Api
import zhiqiu.app.fileharbor.ui.m3.Icon
import zhiqiu.app.fileharbor.ui.m3.MaterialTheme
import zhiqiu.app.fileharbor.ui.m3.ModalDrawerSheet
import zhiqiu.app.fileharbor.ui.m3.ModalNavigationDrawer
import zhiqiu.app.fileharbor.ui.m3.Scaffold
import zhiqiu.app.fileharbor.ui.m3.rememberDrawerState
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
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import fileharbor.shared.generated.resources.Res
import fileharbor.shared.generated.resources.copied_path_to_clipboard
import fileharbor.shared.generated.resources.ftp_connection_failed
import fileharbor.shared.generated.resources.ftp_unreachable
import fileharbor.shared.generated.resources.open_terminal_failed
import fileharbor.shared.generated.resources.press_back_again_to_exit
import fileharbor.shared.generated.resources.search_scope_archive
import fileharbor.shared.generated.resources.search_scope_archive_inner
import fileharbor.shared.generated.resources.welcome_toast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
import zhiqiu.app.fileharbor.core.util.AppLogger
import zhiqiu.app.fileharbor.core.util.FileUtils
import zhiqiu.app.fileharbor.core.util.FtpPathUtils
import zhiqiu.app.fileharbor.core.util.requestPrivilegedAccess
import zhiqiu.app.fileharbor.currentTimeMillis
import zhiqiu.app.fileharbor.getPlatform
import zhiqiu.app.fileharbor.openTerminal
import zhiqiu.app.fileharbor.data.FtpMountRepository
import zhiqiu.app.fileharbor.data.SettingsRepository
import zhiqiu.app.fileharbor.ui.navigation.AboutRoute
import zhiqiu.app.fileharbor.ui.navigation.AiChatRoute
import zhiqiu.app.fileharbor.ui.navigation.ApkExtractorRoute
import zhiqiu.app.fileharbor.ui.navigation.ArscViewerRoute
import zhiqiu.app.fileharbor.ui.navigation.DexViewerRoute
import zhiqiu.app.fileharbor.ui.navigation.FtpServerRoute
import zhiqiu.app.fileharbor.ui.navigation.ImagePreviewRoute
import zhiqiu.app.fileharbor.ui.navigation.LanRoute
import zhiqiu.app.fileharbor.ui.navigation.LocalFtpMountRepository
import zhiqiu.app.fileharbor.ui.navigation.LocalSettingsRepository
import zhiqiu.app.fileharbor.ui.navigation.RemoteMountNavigationBus
import zhiqiu.app.fileharbor.ui.navigation.QrScannerRoute
import zhiqiu.app.fileharbor.ui.navigation.SettingsRoute
import zhiqiu.app.fileharbor.ui.navigation.SoViewerRoute
import zhiqiu.app.fileharbor.ui.navigation.TextDiffRoute
import zhiqiu.app.fileharbor.ui.navigation.TextEditorRoute
import zhiqiu.app.fileharbor.ui.navigation.TranslateRoute
import zhiqiu.app.fileharbor.ui.platform.OnAppResume
import zhiqiu.app.fileharbor.ui.platform.PlatformBackHandler
import zhiqiu.app.fileharbor.ui.platform.rememberFinishApp
import zhiqiu.app.fileharbor.ui.screen.AppDrawer
import zhiqiu.app.fileharbor.ui.screen.apkextractor.ApkDecompileViewModel
import zhiqiu.app.fileharbor.ui.screen.apkextractor.ApkExtractorBus
import zhiqiu.app.fileharbor.ui.screen.filelist.components.FileListBottomBar
import zhiqiu.app.fileharbor.ui.screen.filelist.components.FileListTopBar
import zhiqiu.app.fileharbor.ui.screen.filelist.components.FilePanel
import zhiqiu.app.fileharbor.ui.screen.filelist.components.FileSearchDialog
/** 文件列表根路由：ViewModel 挂在本 NavBackStackEntry 上，push 子页返回后仍保留。 */
@Composable
fun FileListRoute(navController: NavHostController) {
    val settingsRepository = LocalSettingsRepository.current
    val ftpMountRepository = LocalFtpMountRepository.current
    val viewModel: FileManagerViewModel =
        viewModel {
            FileManagerViewModel(
                ftpMountRepository = ftpMountRepository,
                settingsRepository = settingsRepository,
            )
        }

    val welcomeToast = stringResource(Res.string.welcome_toast)
    LaunchedEffect(Unit) {
        if (viewModel.consumeWelcomeToast()) {
            viewModel.toastState.show(welcomeToast)
        }
    }

    // 进入文件页时尝试申请 Shizuku 授权（仅 Android，其余平台为空实现）
    LaunchedEffect(Unit) {
        if (getPlatform().name.startsWith("Android")) {
            requestPrivilegedAccess()
        }
    }

    var skipFirstResume by remember { mutableStateOf(true) }
    OnAppResume {
        if (skipFirstResume) {
            skipFirstResume = false
        } else {
            viewModel.refreshAllPanelsOnResume()
        }
    }

    val commonNav =
        remember(navController) {
            FileListNavCallbacks(
                onNavigateToSettings = { navController.navigate(SettingsRoute) },
                onNavigateToAbout = { navController.navigate(AboutRoute) },
                onNavigateToTranslate = { navController.navigate(TranslateRoute) },
                onNavigateToFtpServer = { navController.navigate(FtpServerRoute) },
                onNavigateToQrScanner = { navController.navigate(QrScannerRoute) },
                onNavigateToAiChat = { navController.navigate(AiChatRoute) },
                onNavigateToApkExtractor = { navController.navigate(ApkExtractorRoute) },
                onNavigateToTextEditor = { navController.navigate(TextEditorRoute()) },
                onNavigateToLan = { navController.navigate(LanRoute) },
                onNavigateToNativeEditor = { filePath ->
                    navController.navigate(TextEditorRoute(filePath = filePath))
                },
                onOpenTextFile = { filePath ->
                    navController.navigate(TextEditorRoute(filePath = filePath))
                },
                onOpenAndroidXml = { filePath, apkPath, entryName ->
                    navController.navigate(
                        TextEditorRoute(
                            filePath = filePath,
                            sourceApkPath = apkPath,
                            sourceEntryName = entryName,
                        ),
                    )
                },
                onOpenImageFile = { imagePaths, initialIndex ->
                    navController.navigate(ImagePreviewRoute.of(imagePaths, initialIndex))
                },
                onOpenDexViewer = { dexFiles, archiveContext ->
                    navController.navigate(DexViewerRoute.of(dexFiles, archiveContext))
                },
                onOpenSoFile = { soPath ->
                    navController.navigate(SoViewerRoute(soPath))
                },
                onOpenArscFile = { arscPath ->
                    navController.navigate(ArscViewerRoute(arscPath))
                },
                onOpenDiff = { leftPath, rightPath ->
                    navController.navigate(TextDiffRoute(leftPath, rightPath))
                },
            )
        }

    Box(modifier = Modifier.fillMaxSize()) {
        FileListScreenContent(
            settingsRepository = settingsRepository,
            navCallbacks = commonNav,
            ftpMountRepository = ftpMountRepository,
            viewModel = viewModel,
        )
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
    // 面板路径由 FileManagerViewModel 一次性 restore / 持久化，此处不再 LaunchedEffect 重复入口
    val panels by viewModel.panels.collectAsState()
    val sortConfig by viewModel.sortConfig.collectAsState()
    val activePanel by viewModel.activePanel.collectAsState()
    val activePanelState = panels.getOrElse(activePanel) { panels.first() }
    val isDesktop = getPlatform().name.startsWith("Java")
    val clipboard = LocalClipboardManager.current
    val copiedPathMsg = stringResource(Res.string.copied_path_to_clipboard)
    val openTerminalFailedMsg = stringResource(Res.string.open_terminal_failed)
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val focusRequester = remember { FocusRequester() }
    // 顶栏仅在编辑活跃窗口的路径（Ctrl+L / 图标按钮进入）
    var isPathEditing by remember { mutableStateOf(false) }
    LaunchedEffect(activePanel) { isPathEditing = false }
    var isCtrlOrMetaPressed by remember { mutableStateOf(false) }
    var isShiftPressed by remember { mutableStateOf(false) }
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
    val hideOsJunkFiles by
            settingsRepository.hideOsJunkFiles.collectAsState(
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
                                    zhiqiu.app.fileharbor.ui.screen.dexviewer.DexArchiveContext?
                    ) = navCallbacks.onOpenDexViewer(dexFiles, archiveContext)
                    override fun openSoFile(path: String) = navCallbacks.onOpenSoFile(path)
                    override fun openArscFile(path: String) = navCallbacks.onOpenArscFile(path)
                    override fun requestDexMerge(directory: String) {
                        viewModel.showDexMergeDialog(directory)
                    }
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

    LaunchedEffect(hideOsJunkFiles) {
        viewModel.setHideOsJunkFiles(hideOsJunkFiles == SettingsRepository.VALUE_TRUE)
    }

    LaunchedEffect(Unit) {
        RemoteMountNavigationBus.openPath.collect { path ->
            if (path.isNullOrBlank()) return@collect
            viewModel.navigateTo(viewModel.activePanel.value, path)
            RemoteMountNavigationBus.consume()
        }
    }

    FileListDialogs(
        viewModel = viewModel,
        decompileVm = decompileVm,
        settingsRepository = settingsRepository,
        dispatchers = dispatchers,
        panels = panels,
        activePanel = activePanel,
    )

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
            drawerShape = RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp),
            drawerContent = {
                ModalDrawerSheet(
                    modifier = Modifier.fillMaxWidth(0.7f).widthIn(max = 400.dp),
                    drawerShape = RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp),
                    drawerContainerColor = MaterialTheme.colorScheme.surfaceContainer,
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
                            onFtpMountClick = { mount ->
                                scope.launch {
                                    drawerState.close()
                                    runCatching {
                                        val result =
                                                zhiqiu.app.fileharbor.core.remote.RemoteFileManager
                                                        .testConnection(mount)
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
                                    }.onFailure { e ->
                                        viewModel.toastState.show(
                                                ftpUnreachableMsg.format(e.message ?: ftpConnectionFailedMsg)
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
                            onNavigatePath = { path -> viewModel.navigateTo(activePanel, path) },
                            onCopyPath = { path ->
                                clipboard.setText(AnnotatedString(path))
                                viewModel.toastState.show(copiedPathMsg)
                            },
                            isPathEditing = isPathEditing,
                            onPathEditingChange = { isPathEditing = it },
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
        ) { innerPadding ->
            LaunchedEffect(focusRequester) { focusRequester.requestFocus() }

            val otherPanel = 1 - activePanel
            val otherPath = panels.getOrNull(otherPanel)?.path.orEmpty()
            val transferDir =
                if (otherPath.isNotBlank()) {
                    transferDirection(activePanelState.path, otherPath)
                } else {
                    TransferDirection.Local
                }
            val selectedCount = activePanelState.selectedFiles.size

            // 该容器只需占满剩余空间，未使用 BoxWithConstraints 的约束信息，
            // 用普通 Box 避免额外的一次测量/重组测量流程，降低整棵子树的重组开销
            Box(
                    modifier =
                            Modifier.fillMaxSize()
                                    .padding(innerPadding)
                                    .focusRequester(focusRequester)
                                    .focusable()
                                    .onPreviewKeyEvent { keyEvent ->
                                        isCtrlOrMetaPressed = keyEvent.isCtrlPressed || keyEvent.isMetaPressed
                                        isShiftPressed = keyEvent.isShiftPressed
                                        AppLogger.logger.d(tag = "FileListScreen") {
                                            "onPreviewKeyEvent: type=${keyEvent.type}, key=${keyEvent.key}, isCtrl=${keyEvent.isCtrlPressed}, isMeta=${keyEvent.isMetaPressed}, isShift=${keyEvent.isShiftPressed}"
                                        }
                                        if (keyEvent.type != KeyEventType.KeyDown)
                                                return@onPreviewKeyEvent false

                                        // 路径输入态：Esc 交给输入框取消，方向键/回车等交给输入框，
                                        // 不触发文件列表的全局快捷键（避免误删/误导航）
                                        if (isPathEditing &&
                                                keyEvent.key in
                                                setOf(
                                                    Key.Escape,
                                                    Key.Backspace,
                                                    Key.Delete,
                                                    Key.DirectionUp,
                                                    Key.DirectionDown,
                                                    Key.Enter,
                                                    Key.NumPadEnter,
                                                    Key.Spacebar,
                                                )
                                        ) {
                                            return@onPreviewKeyEvent false
                                        }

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
                                            Key.Spacebar -> {
                                                if (isDesktop) {
                                                    AppLogger.logger.d(tag = "FileListScreen") {
                                                        "Space -> openFocusedFile"
                                                    }
                                                    dispatchers[activePanel].onOpenFocusedWithSpace()
                                                    true
                                                } else {
                                                    false
                                                }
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
                                                } else if (keyEvent.key == Key.L &&
                                                        (keyEvent.isCtrlPressed ||
                                                                keyEvent.isMetaPressed)
                                                ) {
                                                    // Ctrl/Cmd+L：文件管理器惯例，聚焦顶栏中的活跃窗口路径输入框
                                                    AppLogger.logger.d(tag = "FileListScreen") {
                                                        "Ctrl/Cmd+L -> editPath"
                                                    }
                                                    isPathEditing = true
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

                // 双面板 + 中缝；底栏用 Column 占位，避免叠在列表上抢手势、滚到底反复微调
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        panels.indices.forEach { panelIndex ->
                            val panelState = panels[panelIndex]
                            val dispatcher = dispatchers[panelIndex]

                            FilePanel(
                                panelIndex = panelIndex,
                                panelState = panelState,
                                isActive = activePanel == panelIndex,
                                isMultiSelectMode = panelState.isMultiSelectMode,
                                dispatcher = dispatcher,
                                isCtrlOrMetaPressed = isCtrlOrMetaPressed,
                                isShiftPressed = isShiftPressed,
                                onActivate = { viewModel.setActivePanel(panelIndex) },
                                modifier = Modifier.weight(1f),
                            )
                            if (panelIndex == 0) {
                                DualPaneTransferGutter(
                                    visible = selectedCount > 0 &&
                                        activePanelState.path.isNotBlank() &&
                                        otherPath.isNotBlank(),
                                    direction = transferDir,
                                    activeIsLeft = activePanel == 0,
                                )
                            }
                        }
                    }
                    FileListBottomBar(
                        selectedCount = selectedCount,
                        onSync = { viewModel.syncOtherPanelToActive() },
                        onCancelSelection = { viewModel.clearSelection(activePanel) },
                    )
                }
            }
        }

        SafAccessPromptHost(viewModel)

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

/** 双窗中缝：有选中时可转移时显示方向暗示（本机复制 / 上传 / 下载）。 */
@Composable
private fun DualPaneTransferGutter(
    visible: Boolean,
    direction: TransferDirection,
    activeIsLeft: Boolean,
) {
    Column(
        modifier = Modifier
            .fillMaxHeight()
            .width(28.dp)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.35f)),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (visible) {
            val icon = when (direction) {
                TransferDirection.Upload -> Icons.Default.CloudUpload
                TransferDirection.Download -> Icons.Default.CloudDownload
                TransferDirection.Local, TransferDirection.Remote ->
                    if (activeIsLeft) Icons.AutoMirrored.Filled.ArrowForward
                    else Icons.Default.SwapHoriz
            }
            val tint = when (direction) {
                TransferDirection.Upload, TransferDirection.Download ->
                    MaterialTheme.colorScheme.tertiary
                else -> MaterialTheme.colorScheme.primary
            }
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .background(tint.copy(alpha = 0.16f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}
