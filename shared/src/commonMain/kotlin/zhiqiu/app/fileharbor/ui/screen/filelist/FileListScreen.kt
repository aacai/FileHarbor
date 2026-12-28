package zhiqiu.app.fileharbor.ui.screen.filelist

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import fileharbor.shared.generated.resources.Res
import fileharbor.shared.generated.resources.copied_path_to_clipboard
import fileharbor.shared.generated.resources.ftp_connection_failed
import fileharbor.shared.generated.resources.ftp_unreachable
import fileharbor.shared.generated.resources.open_terminal_failed
import fileharbor.shared.generated.resources.press_back_again_to_exit
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import zhiqiu.app.fileharbor.core.util.FileUtils
import zhiqiu.app.fileharbor.currentTimeMillis
import zhiqiu.app.fileharbor.data.FtpMountRepository
import zhiqiu.app.fileharbor.data.SettingsRepository
import zhiqiu.app.fileharbor.getPlatform
import zhiqiu.app.fileharbor.openTerminal
import zhiqiu.app.fileharbor.ui.component.rememberStorageAccess
import zhiqiu.app.fileharbor.ui.m3.DrawerValue
import zhiqiu.app.fileharbor.ui.m3.ExperimentalMaterial3Api
import zhiqiu.app.fileharbor.ui.m3.ModalDrawerSheet
import zhiqiu.app.fileharbor.ui.m3.ModalNavigationDrawer
import zhiqiu.app.fileharbor.ui.m3.Scaffold
import zhiqiu.app.fileharbor.ui.m3.rememberDrawerState
import zhiqiu.app.fileharbor.ui.navigation.RemoteMountNavigationBus
import zhiqiu.app.fileharbor.ui.platform.OnAppResume
import zhiqiu.app.fileharbor.ui.platform.PlatformBackHandler
import zhiqiu.app.fileharbor.ui.platform.rememberFinishApp
import zhiqiu.app.fileharbor.ui.screen.AppDrawer
import zhiqiu.app.fileharbor.ui.screen.apkextractor.ApkDecompileViewModel
import zhiqiu.app.fileharbor.ui.screen.apkextractor.ApkExtractorBus
import zhiqiu.app.fileharbor.ui.screen.filelist.components.FileListBottomBar
import zhiqiu.app.fileharbor.ui.screen.filelist.components.FileListTopBar
import zhiqiu.app.fileharbor.ui.screen.filelist.components.FilePanel
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme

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
    val keys = remember { FileListKeyState() }
    LaunchedEffect(activePanel) { keys.isPathEditing = false }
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
                    override fun openAbcFile(path: String) = navCallbacks.onOpenAbcFile(path)
                    override fun openSqliteFile(path: String) = navCallbacks.onOpenSqliteFile(path)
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
        ApkExtractorBus.viewInstallDir.collect { apkPath ->
            viewModel.locateFile(viewModel.activePanel.value, apkPath)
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
            lastBackPressedAt = keys.lastBackPressedAt,
            now = now,
        )) {
            BackDecision.CloseDrawer -> {
                scope.launch { drawerState.close() }
                keys.lastBackPressedAt = 0
            }
            BackDecision.ClearSelection -> {
                viewModel.clearSelection(activePanel)
                keys.lastBackPressedAt = 0
            }
            BackDecision.NavigateUp -> {
                viewModel.navigateUp(activePanel)
                keys.lastBackPressedAt = 0
            }
            BackDecision.FinishApp -> finishApp()
            BackDecision.ShowExitToast -> {
                keys.lastBackPressedAt = now
                viewModel.toastState.show(pressBackAgainMsg)
            }
            BackDecision.Ignore -> Unit
        }
    }

    ModalNavigationDrawer(
            drawerState = drawerState,
            gesturesEnabled = true,
            drawerShape = RectangleShape,
            drawerContent = {
                ModalDrawerSheet(
                    modifier = Modifier.widthIn(max = 288.dp).fillMaxWidth(),
                    drawerShape = RectangleShape,
                    drawerContainerColor = OinkTheme.colors.card,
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
                            onComputerClick = {
                                scope.launch { drawerState.close() }
                                viewModel.navigateTo(activePanel, zhiqiu.app.fileharbor.core.util.VirtualRootPaths.COMPUTER)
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
                            onDbManagerClick = {
                                scope.launch { drawerState.close() }
                                navCallbacks.onNavigateToDbManager()
                            },
                            onDownloadClick = {
                                scope.launch { drawerState.close() }
                                navCallbacks.onNavigateToDownload()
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

        Scaffold(
                topBar = {
                    FileListTopBar(
                            panelState = activePanelState,
                            onMenuClick = { scope.launch { drawerState.open() } },
                            onSearchClick = { showFileSearchDialog = true },
                            onOpenDbManager = { navCallbacks.onNavigateToDbManager() },
                            onSort = { viewModel.updateSortConfig(it) },
                            sortConfig = sortConfig,
                            onNavigatePath = { path -> viewModel.navigateTo(activePanel, path) },
                            onCopyPath = { path ->
                                clipboard.setText(AnnotatedString(path))
                                viewModel.toastState.show(copiedPathMsg)
                            },
                            isPathEditing = keys.isPathEditing,
                            onPathEditingChange = { keys.isPathEditing = it },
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

            // 无存储权限时弹出不可取消的授权对话框进行拦截
            rememberStorageAccess()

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
                                        keys.handle(
                                            keyEvent, activePanel, activePanelState, viewModel,
                                            dispatchers, isDesktop, pressBackAgainMsg,
                                        )
                                    }
            ) {
                // 中间只保留细分隔线，两个面板平分内容区。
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
                                isCtrlOrMetaPressed = keys.isCtrlOrMetaPressed,
                                isShiftPressed = keys.isShiftPressed,
                                onActivate = { viewModel.setActivePanel(panelIndex) },
                                modifier = Modifier.weight(1f),
                            )
                            if (panelIndex == 0) {
                                Box(
                                    Modifier.fillMaxHeight().width(1.dp).background(OinkTheme.colors.line)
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

        FileListSearchHost(
            visible = showFileSearchDialog,
            activePanel = activePanel,
            activePanelState = activePanelState,
            viewModel = viewModel,
            navCallbacks = navCallbacks,
            onDismiss = { showFileSearchDialog = false },
        )
    }
}
