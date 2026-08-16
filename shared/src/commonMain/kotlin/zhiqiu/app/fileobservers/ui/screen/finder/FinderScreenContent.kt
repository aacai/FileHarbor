package zhiqiu.app.fileobservers.ui.screen.finder

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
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
import zhiqiu.app.fileobservers.data.FtpMountRepository
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import zhiqiu.app.fileobservers.core.util.AppLogger
import zhiqiu.app.fileobservers.core.util.DexParser
import zhiqiu.app.fileobservers.core.util.FileUtils
import zhiqiu.app.fileobservers.core.util.FileTypeUtils
import zhiqiu.app.fileobservers.core.util.FtpPathUtils
import zhiqiu.app.fileobservers.data.SettingsRepository
import zhiqiu.app.fileobservers.openTerminal
import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.copied_path_to_clipboard
import fileobserverskm.shared.generated.resources.open_terminal_failed
import org.jetbrains.compose.resources.stringResource
import zhiqiu.app.fileobservers.domain.model.FileInfo
import zhiqiu.app.fileobservers.domain.model.FileListState
import zhiqiu.app.fileobservers.ui.component.ConfirmDialog
import zhiqiu.app.fileobservers.ui.component.ProgressLoadingDialog
import zhiqiu.app.fileobservers.ui.component.rememberCustomToastState
import zhiqiu.app.fileobservers.ui.screen.dexviewer.DexMergeDialog
import zhiqiu.app.fileobservers.ui.screen.textdiff.TextDiffScreen
import zhiqiu.app.fileobservers.ui.screen.filelist.ArchiveDialogs
import zhiqiu.app.fileobservers.ui.screen.filelist.DexActionDialog
import zhiqiu.app.fileobservers.ui.screen.filelist.FileActionDialog
import zhiqiu.app.fileobservers.ui.screen.filelist.FileActionDispatcher
import zhiqiu.app.fileobservers.ui.screen.filelist.JksPk8Dialogs
import zhiqiu.app.fileobservers.ui.screen.filelist.RegularFileActionDialog
import zhiqiu.app.fileobservers.ui.screen.filelist.FileNavigator
import zhiqiu.app.fileobservers.ui.screen.filelist.FileManagerViewModel
import zhiqiu.app.fileobservers.ui.screen.filelist.PanelStateManager
import zhiqiu.app.fileobservers.ui.screen.finder.components.ColumnData
import zhiqiu.app.fileobservers.ui.screen.finder.components.ColumnViewContent
import zhiqiu.app.fileobservers.ui.screen.finder.components.FinderSidebar
import zhiqiu.app.fileobservers.ui.screen.finder.components.FinderStatusBar
import zhiqiu.app.fileobservers.ui.screen.finder.components.FinderToolbar
import zhiqiu.app.fileobservers.ui.screen.finder.components.ListViewContent
import zhiqiu.app.fileobservers.ui.screen.apkextractor.ApkExtractorBus
import java.io.File

private const val PANEL_INDEX = 0
private const val SIDEBAR_WIDTH = 180
private const val TOOLBAR_HEIGHT = 44
private const val STATUS_BAR_HEIGHT = 24

/**
 * 访达模式主布局
 * 复用 [FileManagerViewModel] 的文件操作逻辑（使用 panel 0）
 * 由 [FinderViewModel] 管理视图模式、前进/后退
 */
@Composable
internal fun FinderScreenContent(
    settingsRepository: SettingsRepository,
    navCallbacks: FileListNavCallbacks,
    ftpMountRepository: FtpMountRepository,
    fileManagerViewModel: FileManagerViewModel,
    finderViewModel: FinderViewModel = remember { FinderViewModel() }
) {
    val panels by fileManagerViewModel.panels.collectAsState()
    val panelState = panels.getOrElse(PANEL_INDEX) { panels.first() }
    val showHiddenFiles by settingsRepository.showHiddenFiles.collectAsState(initial = SettingsRepository.VALUE_TRUE)
    val homePath = remember { FileUtils.getExternalStoragePath() }

    val recentPaths = remember { mutableStateListOf<String>() }
    var selectedPath by remember { mutableStateOf<String?>(null) }
    var columnPaths by remember { mutableStateOf(listOf(panelState.path)) }
    val columnStates = remember { mutableStateMapOf<String, FileListState>() }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var isSearchFieldFocused by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()
    val focusRequester = remember { FocusRequester() }

    // DEX merge 状态（与移动模式一致）
    var showDexMergeDialog by remember { mutableStateOf(false) }
    var dexMergeDirectory by remember { mutableStateOf("") }
    var isMergingDex by remember { mutableStateOf(false) }
    var dexMergeResult by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) { ftpMountRepository.load() }

    LaunchedEffect(Unit) {
        fileManagerViewModel.openAndroidXmlEvent.collect { event ->
            navCallbacks.onOpenAndroidXml(event.filePath, event.apkPath, event.entryName)
        }
    }

    // 复用已验证的 FileActionDispatcher（与移动模式完全一致）
    val navigator = remember(navCallbacks) {
        object : FileNavigator {
            override fun openTextFile(path: String) = navCallbacks.onOpenTextFile(path)
            override fun openDiff(leftPath: String, rightPath: String) =
                navCallbacks.onOpenDiff(leftPath, rightPath)
            override fun openAndroidXml(filePath: String, apkPath: String, entryName: String) =
                navCallbacks.onOpenAndroidXml(filePath, apkPath, entryName)
            override fun openImageFile(imagePaths: List<String>, initialIndex: Int) = navCallbacks.onOpenImageFile(imagePaths, initialIndex)
            override fun openDexViewer(
                dexFiles: List<String>,
                archiveContext: zhiqiu.app.fileobservers.ui.screen.dexviewer.DexArchiveContext?
            ) = navCallbacks.onOpenDexViewer(dexFiles, archiveContext)
            override fun openSoFile(path: String) = navCallbacks.onOpenSoFile(path)
            override fun openArscFile(path: String) = navCallbacks.onOpenArscFile(path)
            override fun requestDexMerge(directory: String) {
                dexMergeDirectory = directory
                showDexMergeDialog = true
            }
            override fun openVideoFile(path: String) = navCallbacks.onOpenVideoFile(path)
        }
    }
    val toastState = rememberCustomToastState()
    val clipboard = LocalClipboardManager.current
    val copiedPathMsg = stringResource(Res.string.copied_path_to_clipboard)
    val openTerminalFailedMsg = stringResource(Res.string.open_terminal_failed)
    val dispatcher = remember(navigator) {
        FileActionDispatcher(
            panelIndex = PANEL_INDEX,
            viewModel = fileManagerViewModel,
            navigator = navigator,
            settingsRepository = settingsRepository,
            toastState = toastState
        )
    }

    // 主动获取焦点，确保键盘事件能被监听（完全照搬原双面板模式）
    LaunchedEffect(focusRequester) {
        focusRequester.requestFocus()
    }

    // 恢复持久化的面板路径，避免 ScreenModel 重建后回到主目录
    LaunchedEffect(Unit) {
        if (panelState.path.isBlank()) {
            val saved = PanelStateManager.loadState()
            if (saved.isNotBlank()) {
                val parsed = saved.split("\t")
                    .mapNotNull { PanelStateManager.parsePanelStateSegment(it) }
                    .firstOrNull { it.index == PANEL_INDEX }
                if (parsed != null) {
                    if (parsed.isReturningFromArchiveFile && parsed.archivePath != null) {
                        fileManagerViewModel.previewArchive(PANEL_INDEX, parsed.archivePath, parsed.innerPath, parsed.originPath)
                    } else {
                        fileManagerViewModel.navigateTo(PANEL_INDEX, parsed.path)
                    }
                    return@LaunchedEffect
                }
            }
            fileManagerViewModel.navigateTo(PANEL_INDEX, homePath)
        }
    }

    // 路径持久化（保存侧）已下移至 FileManagerViewModel：combine(panels, activePanel) 异步写盘。

    // 跟踪最近使用（当路径变化且非空时记录）
    LaunchedEffect(panelState.path) {
        val path = panelState.path
        if (path.isNotBlank() && path != "/" && path !in recentPaths) {
            recentPaths.add(0, path)
            if (recentPaths.size > 8) recentPaths.removeAt(recentPaths.lastIndex)
        }
    }

    // 接收来自 APK 提取页面的"查看 APK"事件
    LaunchedEffect(Unit) {
        ApkExtractorBus.viewApkAsArchive.collect { path ->
            fileManagerViewModel.previewApkAsArchiveByPath(PANEL_INDEX, path)
        }
    }

    // 接收来自 APK 提取页面的"定位文件"事件
    LaunchedEffect(Unit) {
        ApkExtractorBus.locateFile.collect { path ->
            fileManagerViewModel.locateFile(PANEL_INDEX, path)
        }
    }

    // 压缩包预览时强制列表视图，并重置分栏列；退出预览时也重置
    LaunchedEffect(panelState.archivePreview) {
        if (panelState.archivePreview != null) {
            finderViewModel.viewMode = FinderViewModel.ViewMode.LIST
            columnPaths = listOf(panelState.path)
        } else if (columnPaths.isNotEmpty() && columnPaths.first() != panelState.path) {
            // 退出压缩包预览后，重置分栏列为当前实际路径
            columnPaths = listOf(panelState.path)
        }
    }

    val currentPath = panelState.path.ifBlank { homePath }
    val currentListState = panelState.fileListState
    val selectedFile = remember(selectedPath, currentListState) {
        val state = currentListState
        if (selectedPath != null && state is FileListState.Success) {
            state.files.firstOrNull { it.path == selectedPath }
        } else null
    }
    val isMultiSelectMode = panelState.isMultiSelectMode
    val dragDropEnabled = panelState.archivePreview == null &&
        !FtpPathUtils.isFtpPath(currentPath)

    val refreshColumnPath: (String) -> Unit = { path ->
        loadColumnState(path, showHiddenFiles == SettingsRepository.VALUE_TRUE, columnStates, scope)
    }
    val onDropFilesToPath: (String, List<String>, Boolean, Int?) -> Unit = { dirPath, paths, isCopy, sourcePanel ->
        dispatcher.onDropFilesToPath(dirPath, paths, isCopy, sourcePanel)
        refreshColumnPath(dirPath)
        paths.mapNotNull { File(it).parent }.distinct().forEach(refreshColumnPath)
    }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
    // 焦点根：完全照搬原双面板模式，focusable 容器不被 Surface 包裹
    Box(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { keyEvent ->
                AppLogger.logger.d(tag = "FinderScreen") {
                    "onPreviewKeyEvent: type=${keyEvent.type}, key=${keyEvent.key}, isCtrl=${keyEvent.isCtrlPressed}, isMeta=${keyEvent.isMetaPressed}"
                }
                handleFinderKeyEvent(
                    keyEvent = keyEvent,
                    selectedFile = selectedFile,
                    currentPath = currentPath,
                    fileManagerViewModel = fileManagerViewModel,
                    finderViewModel = finderViewModel,
                    isSearchFieldFocused = isSearchFieldFocused,
                    onNavigateUp = {
                        dispatcher.onNavigateUp()
                        selectedPath = null
                    },
                    onFileOpen = { file ->
                        finderViewModel.recordNavigation(currentPath)
                        val wasArchive = fileManagerViewModel.panels.value[PANEL_INDEX].archivePreview
                        dispatcher.onFileClick(file)
                        if (file.isDirectory && wasArchive == null && !FileTypeUtils.opensArchiveDirectoryOnClick(file.path)) {
                            columnPaths = listOf(file.path)
                        }
                    },
                    onNavigateTo = { path ->
                        selectedPath = null
                        columnPaths = listOf(path)
                        fileManagerViewModel.navigateTo(PANEL_INDEX, path)
                    },
                    onSelectAll = {
                        fileManagerViewModel.selectAllFiles(PANEL_INDEX)
                    },
                    onDeleteSelected = { showDeleteConfirm = true }
                )
            }
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                // 侧边栏
                Box(modifier = Modifier.width(SIDEBAR_WIDTH.dp).fillMaxHeight()) {
                    FinderSidebar(
                        currentPath = currentPath,
                        recentPaths = recentPaths.toList(),
                        onNavigate = { path ->
                            finderViewModel.recordNavigation(currentPath)
                            selectedPath = null
                            columnPaths = listOf(path)
                            fileManagerViewModel.navigateTo(PANEL_INDEX, path)
                        }
                    )
                }

                // 主内容区
                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    // 工具栏
                    FinderToolbar(
                        currentPath = currentPath,
                        searchQuery = panelState.searchQuery,
                        finderViewModel = finderViewModel,
                        onBack = {
                            finderViewModel.goBack(currentPath)?.let { target ->
                                selectedPath = null
                                columnPaths = listOf(target)
                                fileManagerViewModel.navigateTo(PANEL_INDEX, target)
                            }
                        },
                        onForward = {
                            finderViewModel.goForward(currentPath)?.let { target ->
                                selectedPath = null
                                columnPaths = listOf(target)
                                fileManagerViewModel.navigateTo(PANEL_INDEX, target)
                            }
                        },
                        onBreadcrumbClick = { segmentPath ->
                            val preview = panelState.archivePreview
                            if (preview != null && segmentPath.startsWith(preview.archivePath)) {
                                val inner = segmentPath.removePrefix(preview.archivePath).trimStart('/')
                                selectedPath = null
                                fileManagerViewModel.openArchiveDirectory(PANEL_INDEX, inner)
                            } else if (segmentPath != currentPath) {
                                finderViewModel.recordNavigation(currentPath)
                                selectedPath = null
                                columnPaths = listOf(segmentPath)
                                fileManagerViewModel.navigateTo(PANEL_INDEX, segmentPath)
                            }
                        },
                        onBreadcrumbLongPress = { segmentPath ->
                            clipboard.setText(AnnotatedString(segmentPath))
                            toastState.show(copiedPathMsg)
                        },
                        onOpenTerminal = {
                            val ok = openTerminal(currentPath, settingsRepository.terminalTypeFirst)
                            if (!ok) toastState.show(openTerminalFailedMsg)
                        },
                        onCopyAbsolutePath = {
                            clipboard.setText(AnnotatedString(currentPath))
                            toastState.show(copiedPathMsg)
                        },
                        onSearchChange = { query ->
                            fileManagerViewModel.updateSearchQuery(PANEL_INDEX, query)
                        },
                        onSearchFocusChange = { isSearchFieldFocused = it },
                        onViewModeChange = { mode ->
                            if (panelState.archivePreview == null) {
                                finderViewModel.viewMode = mode
                                if (mode == FinderViewModel.ViewMode.COLUMN) {
                                    columnPaths = listOf(currentPath)
                                    loadColumnState(currentPath, showHiddenFiles == SettingsRepository.VALUE_TRUE, columnStates, scope)
                                }
                            }
                        },
                        onSettingsClick = { navCallbacks.onNavigateToSettings() },
                        modifier = Modifier.height(TOOLBAR_HEIGHT.dp)
                    )

                    // 内容区
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        val effectiveMode = if (panelState.archivePreview != null) {
                            FinderViewModel.ViewMode.LIST
                        } else {
                            finderViewModel.viewMode
                        }

                        when (effectiveMode) {
                            FinderViewModel.ViewMode.LIST -> {
                                ListViewContent(
                                    state = currentListState,
                                    onFileClick = { file ->
                                        selectedPath = file.path
                                        finderViewModel.recordNavigation(currentPath)
                                        val wasArchive = fileManagerViewModel.panels.value[PANEL_INDEX].archivePreview
                                        dispatcher.onFileClick(file)
                                        // 文件夹导航后更新分栏列
                                        if (file.isDirectory && wasArchive == null && !FileTypeUtils.opensArchiveDirectoryOnClick(file.path)) {
                                            columnPaths = listOf(file.path)
                                        }
                                    },
                                    onFileDoubleClick = { file ->
                                        selectedPath = file.path
                                        finderViewModel.recordNavigation(currentPath)
                                        dispatcher.onFileClick(file)
                                    },
                                    onFileLongClick = { file ->
                                        dispatcher.actionFile = file
                                    },
                                    selectedPath = selectedPath,
                                    selectedFiles = panelState.selectedFiles,
                                    isMultiSelectMode = isMultiSelectMode,
                                    onSelectionChange = { selectedPath = it },
                                    onFileSwipeSelect = { path ->
                                        dispatcher.onSwipeSelect(path)
                                    },
                                    dragDropEnabled = dragDropEnabled,
                                    panelIndex = PANEL_INDEX,
                                    selectedFilesForDrag = panelState.selectedFiles,
                                    onDropFiles = dispatcher::onDropFiles,
                                    onDropFilesToPath = onDropFilesToPath,
                                    onDropFilesOntoArchive = dispatcher::onDropFilesOntoArchive,
                                    onExternalMoveCompleted = dispatcher::onExternalMoveCompleted,
                                )
                            }
                            FinderViewModel.ViewMode.COLUMN -> {
                                ColumnViewContent(
                                    columns = columnPaths.map { path ->
                                        ColumnData(path = path, state = columnStates[path] ?: FileListState.Loading)
                                    },
                                    onColumnFolderClick = { columnIndex, folderPath ->
                                        // 截断到当前列，添加新列
                                        columnPaths = columnPaths.subList(0, columnIndex + 1) + folderPath
                                        selectedPath = null
                                        loadColumnState(folderPath, showHiddenFiles == SettingsRepository.VALUE_TRUE, columnStates, scope)
                                    },
                                    onFileOpen = { file ->
                                        selectedPath = file.path
                                        finderViewModel.recordNavigation(currentPath)
                                        dispatcher.onFileClick(file)
                                    },
                                    onFileLongClick = { file ->
                                        dispatcher.actionFile = file
                                    },
                                    onSelectionChange = { selectedPath = it },
                                    selectedPath = selectedPath,
                                    selectedFiles = panelState.selectedFiles,
                                    isMultiSelectMode = isMultiSelectMode,
                                    onFileSwipeSelect = { path ->
                                        dispatcher.onSwipeSelect(path)
                                    },
                                    dragDropEnabled = dragDropEnabled,
                                    panelIndex = PANEL_INDEX,
                                    selectedFilesForDrag = panelState.selectedFiles,
                                    onDropFilesToPath = onDropFilesToPath,
                                    onDropFilesOntoArchive = dispatcher::onDropFilesOntoArchive,
                                    onExternalMoveCompleted = dispatcher::onExternalMoveCompleted,
                                )
                            }
                        }
                    }

                    // 状态栏
                    FinderStatusBar(
                        state = currentListState,
                        selectedFile = selectedFile,
                        modifier = Modifier.height(STATUS_BAR_HEIGHT.dp)
                    )
                }
            }
        }
    }
    } // end focus Box

    // 删除确认对话框（由 Delete 快捷键触发，放在 Surface 外作为独立弹窗）
    if (showDeleteConfirm && selectedFile != null) {
        val name = selectedFile.name
        ConfirmDialog(
            title = "删除",
            message = if (selectedFile.isDirectory) "确认删除文件夹 “$name” 及其所有内容？" else "确认删除 “$name”？",
            confirmLabel = "删除",
            isDestructive = true,
            onConfirm = {
                fileManagerViewModel.deleteFile(PANEL_INDEX, selectedFile.path)
                selectedPath = null
                showDeleteConfirm = false
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }

    // 复用移动模式的 dispatcher 对话框（文件操作、DEX、普通文件、JKS/PK8）
    val keyRepo = zhiqiu.app.fileobservers.ui.navigation.LocalKeystoreRepository.current
    FileActionDialog(dispatcher = dispatcher, panelState = panelState)
    ArchiveDialogs(viewModel = fileManagerViewModel, panels = panels)
    DexActionDialog(dispatcher = dispatcher)
    RegularFileActionDialog(dispatcher = dispatcher)
    JksPk8Dialogs(dispatcher = dispatcher) { info -> scope.launch { fileManagerViewModel.importKeystore(keyRepo, info) } }

    val fileLoadingState by fileManagerViewModel.fileLoadingState.collectAsState()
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

    // DEX merge 对话框（与移动模式一致）
    if (showDexMergeDialog) {
        DexMergeDialog(
            directoryPath = dexMergeDirectory,
            onDismiss = { showDexMergeDialog = false },
            onMerge = { selectedFiles, replaceSource, outputName ->
                showDexMergeDialog = false
                isMergingDex = true
                scope.launch {
                    val result = runCatching {
                        withContext(Dispatchers.IO) {
                            val outputDir = selectedFiles.first().parent
                            val outputFile = File(outputDir, outputName)
                            DexParser.mergeDexFiles(selectedFiles, outputFile)
                            if (replaceSource) {
                                selectedFiles.forEach { if (it.absolutePath != outputFile.absolutePath) it.delete() }
                            }
                            outputFile.absolutePath
                        }
                    }
                    isMergingDex = false
                    result.onSuccess {
                        dexMergeResult = "合并成功：${selectedFiles.size} 个文件 → $it"
                    }.onFailure {
                        dexMergeResult = "合并失败：${it.message}"
                    }
                }
            }
        )
    }
}

/**
 * 异步加载分栏视图中某一列的文件列表
 */
private fun loadColumnState(
    path: String,
    showHidden: Boolean,
    cache: kotlin.collections.MutableMap<String, FileListState>,
    scope: kotlinx.coroutines.CoroutineScope
) {
    cache[path] = FileListState.Loading
    scope.launch(Dispatchers.IO) {
        val dir = File(path)
        // 路径不存在或不是目录时返回 Empty，避免压缩包文件路径等无效路径报错
        if (!dir.exists() || !dir.isDirectory) {
            withContext(Dispatchers.Main) { cache[path] = FileListState.Empty }
            return@launch
        }
        val result = runCatching { FileUtils.scanDirectory(dir) }
        val state = result.fold(
            onSuccess = { files ->
                val filtered = if (showHidden) files else files.filterNot { it.name.startsWith(".") }
                // 文件夹优先，再按名称排序
                val sorted = filtered.sortedWith(
                    compareBy<FileInfo> { !it.isDirectory }.thenBy { it.name.lowercase() }
                )
                if (sorted.isEmpty()) FileListState.Empty else FileListState.Success(sorted)
            },
            onFailure = { FileListState.Error(it.message ?: "未知错误") }
        )
        withContext(Dispatchers.Main) {
            cache[path] = state
        }
    }
}

/**
 * 访达模式键盘快捷键
 * - Cmd/Ctrl+↑：返回上级
 * - Cmd/Ctrl+↓：打开选中项
 * - Cmd/Ctrl+[ 或 Cmd/Ctrl+←：后退
 * - Cmd/Ctrl+] 或 Cmd/Ctrl+→：前进
 * - Backspace：返回上级
 * - Delete：删除选中项（弹出确认对话框）
 * - F5：刷新当前目录
 * - Escape：返回上级
 * - Cmd/Ctrl+A：全选（仅列表视图）
 */
private fun handleFinderKeyEvent(
    keyEvent: androidx.compose.ui.input.key.KeyEvent,
    selectedFile: FileInfo?,
    currentPath: String,
    fileManagerViewModel: FileManagerViewModel,
    finderViewModel: FinderViewModel,
    isSearchFieldFocused: Boolean,
    onNavigateUp: () -> Unit,
    onFileOpen: (FileInfo) -> Unit,
    onNavigateTo: (String) -> Unit,
    onSelectAll: () -> Unit,
    onDeleteSelected: () -> Unit
): Boolean {
    if (keyEvent.type != KeyEventType.KeyDown) return false
    val isMeta = keyEvent.isMetaPressed || keyEvent.isCtrlPressed
    return when {
        // Cmd/Ctrl+↑ 返回上级
        isMeta && keyEvent.key == Key.DirectionUp -> {
            AppLogger.logger.d(tag = "FinderScreen") { "快捷键命中: Cmd+↑ 返回上级" }
            onNavigateUp()
            true
        }
        // Cmd/Ctrl+↓ 打开选中项
        isMeta && keyEvent.key == Key.DirectionDown -> {
            AppLogger.logger.d(tag = "FinderScreen") { "快捷键命中: Cmd+↓ 打开选中项, selected=${selectedFile?.name}" }
            selectedFile?.let { onFileOpen(it) }
            true
        }
        // Cmd/Ctrl+[ 或 Cmd/Ctrl+← 后退
        isMeta && (keyEvent.key == Key.DirectionLeft || keyEvent.key == Key.LeftBracket) -> {
            finderViewModel.goBack(currentPath)?.let { target ->
                fileManagerViewModel.navigateTo(PANEL_INDEX, target)
            }
            true
        }
        // Cmd/Ctrl+] 或 Cmd/Ctrl+→ 前进
        isMeta && (keyEvent.key == Key.DirectionRight || keyEvent.key == Key.RightBracket) -> {
            finderViewModel.goForward(currentPath)?.let { target ->
                fileManagerViewModel.navigateTo(PANEL_INDEX, target)
            }
            true
        }
        // Cmd/Ctrl+A 全选
        isMeta && keyEvent.key == Key.A -> {
            onSelectAll()
            true
        }
        // Backspace 返回上级（搜索框聚焦时放行，避免干扰文本输入）
        keyEvent.key == Key.Backspace && !isSearchFieldFocused -> {
            AppLogger.logger.d(tag = "FinderScreen") { "快捷键命中: Backspace 返回上级" }
            onNavigateUp()
            true
        }
        // Delete 删除选中项（搜索框聚焦时放行）
        keyEvent.key == Key.Delete && !isSearchFieldFocused -> {
            AppLogger.logger.d(tag = "FinderScreen") { "快捷键命中: Delete 删除, selected=${selectedFile?.name}" }
            if (selectedFile != null) {
                onDeleteSelected()
                true
            } else false
        }
        // F5 刷新
        keyEvent.key == Key.F5 -> {
            AppLogger.logger.d(tag = "FinderScreen") { "快捷键命中: F5 刷新" }
            fileManagerViewModel.refreshPanel(PANEL_INDEX)
            true
        }
        // Escape 返回上级（与访达行为一致）
        keyEvent.key == Key.Escape -> {
            AppLogger.logger.d(tag = "FinderScreen") { "快捷键命中: Escape 返回上级" }
            onNavigateUp()
            true
        }
        else -> false
    }
}
