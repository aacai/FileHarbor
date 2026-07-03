package zhiqiu.app.fileobservers.ui.screen.filelist

import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.apk_signing
import fileobserverskm.shared.generated.resources.apk_sign_action
import fileobserverskm.shared.generated.resources.apk_sign_title
import fileobserverskm.shared.generated.resources.apk_unsigned_install_anyway
import fileobserverskm.shared.generated.resources.apk_unsigned_warning
import fileobserverskm.shared.generated.resources.archive_preview
import fileobserverskm.shared.generated.resources.cancel
import fileobserverskm.shared.generated.resources.confirm
import fileobserverskm.shared.generated.resources.decoding_resource
import fileobserverskm.shared.generated.resources.decoding_resource_desc
import fileobserverskm.shared.generated.resources.delete
import fileobserverskm.shared.generated.resources.delete_selected_confirm
import fileobserverskm.shared.generated.resources.delete_selected_size
import fileobserverskm.shared.generated.resources.dex_merge_failed
import fileobserverskm.shared.generated.resources.dex_merge_merging
import fileobserverskm.shared.generated.resources.dex_merge_success
import org.jetbrains.compose.resources.stringResource

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold

import androidx.compose.material3.VerticalDivider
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
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import zhiqiu.app.fileobservers.core.util.DexParser
import zhiqiu.app.fileobservers.core.util.ApkSigner
import zhiqiu.app.fileobservers.core.util.AppLogger
import zhiqiu.app.fileobservers.core.util.FtpPathUtils
import zhiqiu.app.fileobservers.core.util.FileUtils
import zhiqiu.app.fileobservers.core.util.formatFileSize
import zhiqiu.app.fileobservers.data.KeystoreRepository
import zhiqiu.app.fileobservers.data.SettingsRepository
import zhiqiu.app.fileobservers.data.FtpMountRepository
import zhiqiu.app.fileobservers.data.room.FtpMountEntity
import zhiqiu.app.fileobservers.getPlatform
import zhiqiu.app.fileobservers.installApk
import zhiqiu.app.fileobservers.checkApkSignatureMatch
import zhiqiu.app.fileobservers.ui.component.CustomToastHost
import zhiqiu.app.fileobservers.ui.component.CustomToastState
import zhiqiu.app.fileobservers.ui.component.ToastPosition
import zhiqiu.app.fileobservers.ui.component.rememberCustomToastState
import zhiqiu.app.fileobservers.ui.component.ApkInfoDialog
import zhiqiu.app.fileobservers.ui.component.ApkFeaturesDialog
import zhiqiu.app.fileobservers.ui.component.ApkSignDialog
import zhiqiu.app.fileobservers.ui.component.ArchivePasswordDialog
import zhiqiu.app.fileobservers.ui.component.ArchiveSaveConfirmDialog
import zhiqiu.app.fileobservers.ui.component.ArchiveTaskDialog
import zhiqiu.app.fileobservers.ui.component.AudioPlayerDialog
import zhiqiu.app.fileobservers.ui.component.ConfirmDialog
import zhiqiu.app.fileobservers.ui.navigation.LocalKeystoreRepository
import zhiqiu.app.fileobservers.ui.navigation.LocalSettingsRepository
import zhiqiu.app.fileobservers.ui.screen.filelist.components.FilePanel
import zhiqiu.app.fileobservers.ui.screen.AppDrawer
import zhiqiu.app.fileobservers.ui.screen.imagepreview.ImagePreviewScreen
import zhiqiu.app.fileobservers.ui.screen.settings.SettingsScreen
import zhiqiu.app.fileobservers.ui.screen.translate.TranslateScreen
import zhiqiu.app.fileobservers.ui.screen.ftp.FtpServerScreen
import zhiqiu.app.fileobservers.ui.screen.ftp.AddFtpMountDialog
import zhiqiu.app.fileobservers.ui.screen.qrscanner.QrScannerScreen
import zhiqiu.app.fileobservers.ui.screen.arscviewer.ArscViewerScreen
import zhiqiu.app.fileobservers.ui.screen.dexviewer.DexMergeDialog
import zhiqiu.app.fileobservers.ui.screen.dexviewer.DexViewerScreen
import zhiqiu.app.fileobservers.ui.screen.soviewer.SoViewerScreen
import zhiqiu.app.fileobservers.ui.screen.texteditor.TextEditorScreen
import zhiqiu.app.fileobservers.ui.screen.filelist.ControlFlowObfuscateScreen
import zhiqiu.app.fileobservers.ui.screen.finder.FinderScreenContent
import zhiqiu.app.fileobservers.ui.screen.finder.FileListNavCallbacks
import zhiqiu.app.fileobservers.ui.screen.ai.AiChatScreen

class FileListScreen : Screen {

    @Composable
    override fun Content() {
        val settingsRepository = LocalSettingsRepository.current
        val navigator = LocalNavigator.currentOrThrow
        val uiStyle by settingsRepository.uiStyle.collectAsState(initial = SettingsRepository.VALUE_UI_MOBILE)
        val ftpMountRepository = remember { FtpMountRepository() }
        val toastState = rememberCustomToastState()

        LaunchedEffect(Unit) {
            toastState.show("欢迎使用 FileObservers")
        }

        val commonNav = remember(navigator) {
            FileListNavCallbacks(
                onNavigateToSettings = { navigator.push(SettingsScreen()) },
                onNavigateToTranslate = { navigator.push(TranslateScreen()) },
                onNavigateToFtpServer = { navigator.push(FtpServerScreen()) },
                onNavigateToQrScanner = { navigator.push(QrScannerScreen()) },
                onNavigateToAiChat = { navigator.push(AiChatScreen()) },
                onOpenTextFile = { filePath -> navigator.push(TextEditorScreen(filePath = filePath)) },
                onOpenImageFile = { directoryPath, initialIndex -> navigator.push(ImagePreviewScreen(directoryPath = directoryPath, initialIndex = initialIndex)) },
                onOpenDexViewer = { dexFiles, archiveContext ->
                    navigator.push(DexViewerScreen(dexFiles = dexFiles, archiveContext = archiveContext))
                },
                onOpenSoFile = { soPath -> navigator.push(SoViewerScreen(soPath = soPath)) },
                onOpenArscFile = { arscPath -> navigator.push(ArscViewerScreen(arscPath = arscPath)) },
                onControlFlowObfuscate = { dexFiles, apkPath -> navigator.push(ControlFlowObfuscateScreen(dexFiles = dexFiles, apkPath = apkPath)) },
                onOpenVideoFile = { videoPath -> zhiqiu.app.fileobservers.openVideoFile(videoPath) }
            )
        }

        Box(modifier = Modifier.fillMaxSize()) {
            if (uiStyle == SettingsRepository.VALUE_UI_FINDER) {
                FinderScreenContent(
                    settingsRepository = settingsRepository,
                    navCallbacks = commonNav,
                    ftpMountRepository = ftpMountRepository
                )
            } else {
                FileListScreenContent(
                    settingsRepository = settingsRepository,
                    onNavigateToSettings = commonNav.onNavigateToSettings,
                    onNavigateToTranslate = commonNav.onNavigateToTranslate,
                    onNavigateToFtpServer = commonNav.onNavigateToFtpServer,
                    onNavigateToQrScanner = commonNav.onNavigateToQrScanner,
                    onNavigateToAiChat = commonNav.onNavigateToAiChat,
                    onOpenTextFile = commonNav.onOpenTextFile,
                    onOpenImageFile = commonNav.onOpenImageFile,
                    onOpenDexViewer = commonNav.onOpenDexViewer,
                    onOpenSoFile = commonNav.onOpenSoFile,
                    onOpenArscFile = commonNav.onOpenArscFile,
                    onControlFlowObfuscate = commonNav.onControlFlowObfuscate,
                    onOpenVideoFile = commonNav.onOpenVideoFile,
                    ftpMountRepository = ftpMountRepository,
                    toastState = toastState
                )
            }

            CustomToastHost(toastState = toastState)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FileListScreenContent(
    settingsRepository: SettingsRepository,
    onNavigateToSettings: () -> Unit = {},
    onNavigateToTranslate: () -> Unit = {},
    onNavigateToFtpServer: () -> Unit = {},
    onNavigateToQrScanner: () -> Unit = {},
    onNavigateToAiChat: () -> Unit = {},
    onOpenTextFile: (String) -> Unit = {},
    onOpenImageFile: (directoryPath: String, initialIndex: Int) -> Unit = { _, _ -> },
    onOpenDexViewer: (List<String>, zhiqiu.app.fileobservers.ui.screen.dexviewer.DexArchiveContext?) -> Unit = { _, _ -> },
    onOpenSoFile: (String) -> Unit = {},
    onOpenArscFile: (String) -> Unit = {},
    onControlFlowObfuscate: (dexFiles: List<String>, apkPath: String?) -> Unit = { _, _ -> },
    onOpenVideoFile: (String) -> Unit = {},
    ftpMountRepository: FtpMountRepository = remember { FtpMountRepository() },
    viewModel: FileManagerViewModel = remember { FileManagerViewModel(ftpMountRepository) },
    toastState: CustomToastState = rememberCustomToastState()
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
    val darkMode by settingsRepository.darkMode.collectAsState(initial = SettingsRepository.VALUE_FOLLOW_SYSTEM)
    val workDir by settingsRepository.workDir.collectAsState(initial = "")
    val snackbarMessage by viewModel.snackbarMessage.collectAsState()
    val batchDeleteRequest by viewModel.batchDeleteRequest.collectAsState()
    val archiveTaskState by viewModel.archiveTaskState.collectAsState()
    val showHiddenFiles by settingsRepository.showHiddenFiles.collectAsState(initial = SettingsRepository.VALUE_TRUE)
    val apkInfo by viewModel.apkInfoState.collectAsState()
    val showApkFeatures by viewModel.showApkFeatures.collectAsState()
    val showApkSignDialog by viewModel.showApkSignDialog.collectAsState()
    val isSigningApk by viewModel.isSigningApk.collectAsState()
    val showApkUnsignedWarning by viewModel.showApkUnsignedWarning.collectAsState()
    val signatureMismatchInfo by viewModel.signatureMismatchInfo.collectAsState()
    val archiveExitRequest by viewModel.archiveExitRequest.collectAsState()
    val archivePasswordRequest by viewModel.archivePasswordRequest.collectAsState()
    val audioPreviewFile by viewModel.audioPreviewFile.collectAsState()

    // DEX merge state (from ViewModel)
    val dexMergeState by viewModel.dexMergeState.collectAsState()

    // FTP mount state
    val ftpMounts by ftpMountRepository.mounts.collectAsState()
    val ftpDialogState by viewModel.ftpDialogState.collectAsState()

    // Load FTP mounts on startup
    LaunchedEffect(Unit) {
        ftpMountRepository.load()
    }

    // Create dispatchers for all panels
    val navigator = remember(onOpenTextFile, onOpenImageFile, onOpenDexViewer, onOpenSoFile, onOpenArscFile, onControlFlowObfuscate, onOpenVideoFile) {
        object : FileNavigator {
            override fun openTextFile(path: String) = onOpenTextFile(path)
            override fun openImageFile(directoryPath: String, initialIndex: Int) = onOpenImageFile(directoryPath, initialIndex)
            override fun openDexViewer(
                dexFiles: List<String>,
                archiveContext: zhiqiu.app.fileobservers.ui.screen.dexviewer.DexArchiveContext?
            ) = onOpenDexViewer(dexFiles, archiveContext)
            override fun openSoFile(path: String) = onOpenSoFile(path)
            override fun openArscFile(path: String) = onOpenArscFile(path)
            override fun controlFlowObfuscate(dexFiles: List<String>, apkPath: String?) = onControlFlowObfuscate(dexFiles, apkPath)
            override fun requestDexMerge(directory: String) {
                viewModel.showDexMergeDialog(directory)
            }
            override fun openVideoFile(path: String) = onOpenVideoFile(path)
        }
    }
    val dispatchers = remember(panels.size, navigator) {
        panels.indices.map { panelIndex ->
            FileActionDispatcher(panelIndex, viewModel, navigator, settingsRepository)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.openTextFileEvent.collect { filePath -> onOpenTextFile(filePath) }
    }

    LaunchedEffect(showHiddenFiles) {
        viewModel.setShowHiddenFiles(showHiddenFiles == SettingsRepository.VALUE_TRUE)
    }

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let {
            toastState.show(it)
            viewModel.clearSnackbar()
        }
    }

    batchDeleteRequest?.let { (panelIndex, info) ->
        val (count, totalSize) = info
        ConfirmDialog(
            title = stringResource(Res.string.delete),
            message = buildString {
                appendLine(stringResource(Res.string.delete_selected_confirm, count))
                append(stringResource(Res.string.delete_selected_size, totalSize.formatFileSize()))
            },
            confirmLabel = stringResource(Res.string.delete),
            isDestructive = true,
            onConfirm = { viewModel.confirmBatchDelete() },
            onDismiss = { viewModel.cancelBatchDelete() }
        )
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

    val isDecodingResource by viewModel.isDecodingResource.collectAsState()
    if (isDecodingResource) {
        AlertDialog(
            onDismissRequest = {},
            confirmButton = {},
            title = { Text(stringResource(Res.string.decoding_resource)) },
            text = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator()
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(stringResource(Res.string.decoding_resource_desc))
                }
            }
        )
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
                                selectedFiles.forEach { if (it.absolutePath != outputFile.absolutePath) it.delete() }
                            }
                            outputFile.absolutePath
                        }
                    }
                    viewModel.finishDexMerge(
                        result.fold(
                            onSuccess = { dexMergeSuccessTemplate.format(selectedFiles.size, it) },
                            onFailure = { dexMergeFailedTemplate.format(it.message) }
                        )
                    )
                }
            }
        )
    }

    if (dexMergeState.isMerging) {
        AlertDialog(
            onDismissRequest = {},
            confirmButton = {},
            text = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator()
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(stringResource(Res.string.dex_merge_merging))
                }
            }
        )
    }

    dexMergeState.result?.let { result ->
        AlertDialog(
            onDismissRequest = { viewModel.clearDexMergeResult() },
            confirmButton = {
                TextButton(onClick = { viewModel.clearDexMergeResult() }) {
                    Text(stringResource(Res.string.confirm))
                }
            },
            text = { Text(result) }
        )
    }

    // Per-panel dispatcher dialogs
    val keyRepo = LocalKeystoreRepository.current
    panels.forEachIndexed { index, panelState ->
        FileActionDialogs(
            dispatcher = dispatchers[index],
            panelState = panelState,
            onImportKeystore = { info -> scope.launch { viewModel.importKeystore(keyRepo, info) } }
        )
    }

    // Restore saved state on first launch
    LaunchedEffect(Unit) {
        AppLogger.logger.i(tag = "FileListScreen") { "Restore state: paths=[${panels.map { it.path }}], savedState='${savedPanelState.take(100)}...'" }
        val hasSavedState = savedPanelState.isNotBlank()
        val anyPanelBlank = panels.any { it.path.isBlank() }

        if (anyPanelBlank && hasSavedState) {
            AppLogger.logger.i(tag = "FileListScreen") { "Restoring from saved state" }
            val parts = savedPanelState.split("\t")
            val restoredPanels = mutableSetOf<Int>()
            parts.forEach { part ->
                PanelStateManager.parsePanelStateSegment(part)?.let { parsed ->
                    AppLogger.logger.i(tag = "FileListScreen") { "Restore panel ${parsed.index}: path=${parsed.path}, archive=${parsed.archivePath}" }
                    restoredPanels.add(parsed.index)
                    if (parsed.archivePath != null) {
                        viewModel.previewArchive(parsed.index, parsed.archivePath, parsed.innerPath, parsed.originPath)
                    } else {
                        viewModel.navigateTo(parsed.index, parsed.path)
                    }
                }
            }
            // For any panel that was NOT restored from saved state, load initial path
            panels.forEachIndexed { index, panel ->
                if (index !in restoredPanels) {
                    val sdcardPath = FileUtils.getExternalStoragePath()
                    viewModel.navigateTo(index, sdcardPath)
                }
            }
        } else if (anyPanelBlank) {
            AppLogger.logger.i(tag = "FileListScreen") { "No saved state, loading initial path for all panels" }
            viewModel.loadInitialPath()
        } else {
            AppLogger.logger.i(tag = "FileListScreen") { "Skip restore: all panels already have paths" }
        }
    }

    // Save panel state when it changes (skip FTP paths, they should not be remembered)
    LaunchedEffect(panels.map { it.path }) {
        val state = panels.mapIndexed { index, panel ->
            // Skip FTP paths - they should not persist across restarts
            if (FtpPathUtils.isFtpPath(panel.path)) return@mapIndexed ""
            PanelStateManager.serializePanelState(index, panel.path, panel.archivePreview)
        }.filter { it.isNotBlank() }.joinToString("\t")
        AppLogger.logger.i(tag = "FileListScreen") { "Save state: ${state.take(100)}..." }
        // Only save non-empty state to avoid overwriting valid saved state
        // when the screen is recreated and panels are still initializing
        if (state.isNotBlank()) {
            savedPanelState = state
            PanelStateManager.saveState(state)
        }
    }

    // Lifecycle refresh handled by platform-specific code

    apkInfo?.let { info ->
        ApkInfoDialog(
            apkInfo = info,
            onFeatures = {
                viewModel.showApkFeatures()
            },
            onView = {
                viewModel.previewApkAsArchive()
            },
            onInstall = if (getPlatform().name.startsWith("Android")) {
                {
                    scope.launch(Dispatchers.IO) {
                        val isSigned = ApkSigner.isApkSigned(info.filePath)
                        if (isSigned) {
                            val mismatch = checkApkSignatureMatch(info.filePath)
                            withContext(Dispatchers.Main) {
                                if (mismatch != null) {
                                    viewModel.showSignatureMismatch(mismatch, info.filePath)
                                } else {
                                    val success = installApk(info.filePath)
                                    if (!success) {
                                        viewModel.showSnackbar("Cannot install this APK")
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

    signatureMismatchInfo?.let { mismatch ->
        AlertDialog(
            onDismissRequest = { viewModel.dismissSignatureMismatch() },
            title = { Text("签名不一致") },
            text = {
                Text("将要安装的 APK 与已安装的软件签名不一致，是否先卸载旧版本？")
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = {
                        viewModel.forceInstallDespiteSignatureMismatch()
                    }) {
                        Text("直接安装", color = MaterialTheme.colorScheme.error)
                    }
                    TextButton(onClick = { viewModel.dismissSignatureMismatch() }) {
                        Text("取消")
                    }
                    TextButton(onClick = { viewModel.uninstallThenInstall() }) {
                        Text("确定", fontWeight = FontWeight.Bold)
                    }
                }
            }
        )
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
                    onControlFlowObfuscate(emptyList(), apkPath)
                }
            },
            onSignApk = {
                viewModel.clearApkFeatures()
                viewModel.showApkSignDialog()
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
        AlertDialog(
            onDismissRequest = {},
            confirmButton = {},
            text = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator()
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(stringResource(Res.string.apk_signing))
                }
            }
        )
    }

    if (showApkUnsignedWarning) {
        AlertDialog(
            onDismissRequest = { viewModel.clearApkUnsignedWarning() },
            title = { Text(stringResource(Res.string.apk_sign_title)) },
            text = { Text(stringResource(Res.string.apk_unsigned_warning)) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.clearApkUnsignedWarning()
                    viewModel.showApkSignDialog()
                }) {
                    Text(stringResource(Res.string.apk_sign_action))
                }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        viewModel.clearApkUnsignedWarning()
                        val info = apkInfo
                        if (info != null) {
                            scope.launch(Dispatchers.IO) {
                                val success = installApk(info.filePath)
                                withContext(Dispatchers.Main) {
                                    if (!success) {
                                        viewModel.showSnackbar("Cannot install this APK")
                                    }
                                    viewModel.clearApkInfo()
                                }
                            }
                        }
                    }) {
                        Text(stringResource(Res.string.apk_unsigned_install_anyway))
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(onClick = { viewModel.clearApkUnsignedWarning() }) {
                        Text(stringResource(Res.string.cancel))
                    }
                }
            }
        )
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

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(modifier = Modifier.fillMaxWidth(0.8f).widthIn(500.dp)) {
                AppDrawer(
                    settingsRepository = settingsRepository,
                    onToggleDarkMode = {
                        val newMode = when (darkMode) {
                            SettingsRepository.VALUE_DARK -> SettingsRepository.VALUE_LIGHT
                            else -> SettingsRepository.VALUE_DARK
                        }
                        scope.launch { settingsRepository.setDarkMode(newMode) }
                    },
                    onWorkDirClick = {
                        scope.launch { drawerState.close() }
                        if (workDir.isNotBlank()) {
                            viewModel.navigateTo(activePanel, workDir)
                        }
                    },
                    onSettingsClick = {
                        scope.launch { drawerState.close() }
                        onNavigateToSettings()
                    },
                    onTranslateClick = {
                        scope.launch { drawerState.close() }
                        onNavigateToTranslate()
                    },
                    onFtpServerClick = {
                        scope.launch { drawerState.close() }
                        onNavigateToFtpServer()
                    },
                    onAiChatClick = {
                        scope.launch { drawerState.close() }
                        onNavigateToAiChat()
                    },
                    ftpMounts = ftpMounts,
                    onAddFtpClick = {
                        viewModel.showFtpMountDialog()
                    },
                    onFtpMountClick = { mount ->
                        scope.launch {
                            drawerState.close()
                            val result = withContext(Dispatchers.IO) {
                                zhiqiu.app.fileobservers.core.ftp.FtpClientManager.testConnection(mount)
                            }
                            if (result.isSuccess) {
                                val ftpPath = "${mount.protocol}://${mount.id}/${mount.rootPath.trimStart('/')}"
                                viewModel.navigateTo(activePanel, ftpPath)
                            } else {
                                toastState.show("FTP 不可达：${result.exceptionOrNull()?.message ?: "连接失败"}")
                            }
                        }
                    },
                    onFtpMountRemove = { mount ->
                        scope.launch {
                            ftpMountRepository.remove(mount.id)
                        }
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
                    onNavigateUp = { viewModel.navigateUp(activePanel) },
                    onSearchClick = { showFileSearchDialog = true },
                    onSort = { viewModel.updateSortConfig(it) },
                    sortConfig = sortConfig,
                    onScanQrClick = onNavigateToQrScanner
                )
            },
            bottomBar = {
                val selectedCount = activePanelState.selectedFiles.size
                FileListBottomBar(
                    selectedCount = selectedCount,
                    onSync = { viewModel.syncOtherPanelToActive() },
                    onCopy = { dispatchers[activePanel].onBatchCopy() },
                    onMove = { dispatchers[activePanel].onBatchMove() },
                    onRename = { /* TODO: Show rename dialog */ },
                    onDelete = { dispatchers[activePanel].onBatchDelete() }
                )
            }
        ) { innerPadding ->
            LaunchedEffect(focusRequester) {
                focusRequester.requestFocus()
            }

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .focusRequester(focusRequester)
                    .focusable()
                    .onPreviewKeyEvent { keyEvent ->
                        AppLogger.logger.d(tag = "FileListScreen") {
                            "onPreviewKeyEvent: type=${keyEvent.type}, key=${keyEvent.key}, isCtrl=${keyEvent.isCtrlPressed}, isMeta=${keyEvent.isMetaPressed}"
                        }
                        if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false

                        when (keyEvent.key) {
                            Key.Backspace -> {
                                if (activePanelState.selectedFiles.isNotEmpty()) {
                                    AppLogger.logger.d(tag = "FileListScreen") { "Backspace -> clearSelection" }
                                    viewModel.clearSelection(activePanel)
                                } else {
                                    AppLogger.logger.d(tag = "FileListScreen") { "Backspace -> navigateUp" }
                                    viewModel.navigateUp(activePanel)
                                }
                                true
                            }
                            Key.Delete -> {
                                AppLogger.logger.d(tag = "FileListScreen") { "Delete -> onBatchDelete" }
                                dispatchers[activePanel].onBatchDelete()
                                true
                            }
                            Key.F5 -> {
                                AppLogger.logger.d(tag = "FileListScreen") { "F5 -> refreshPanel" }
                                viewModel.refreshPanel(activePanel)
                                true
                            }
                            Key.Escape -> {
                                if (activePanelState.selectedFiles.isNotEmpty()) {
                                    AppLogger.logger.d(tag = "FileListScreen") { "Escape -> clearSelection" }
                                    viewModel.clearSelection(activePanel)
                                } else {
                                    AppLogger.logger.d(tag = "FileListScreen") { "Escape -> navigateUp" }
                                    viewModel.navigateUp(activePanel)
                                }
                                true
                            }
                            else -> {
                                if (keyEvent.key == Key.A && (keyEvent.isCtrlPressed || keyEvent.isMetaPressed)) {
                                    AppLogger.logger.d(tag = "FileListScreen") { "Ctrl/Cmd+A -> selectAllFiles" }
                                    viewModel.selectAllFiles(activePanel)
                                    true
                                } else {
                                    false
                                }
                            }
                        }
                    }
            ) {
                val activePanelState = panels[activePanel]
                val canNavigateUp = activePanelState.archivePreview != null
                        || hasParentPath(activePanelState.path)
                val panelWidth = maxWidth / 2
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .horizontalScroll(rememberScrollState())
                ) {
                    panels.forEachIndexed { panelIndex, panelState ->
                        val dispatcher = dispatchers[panelIndex]
                        FilePanel(
                            panelIndex = panelIndex,
                            panelState = panelState,
                            isActive = activePanel == panelIndex,
                            isMultiSelectMode = panelState.isMultiSelectMode,
                            dispatcher = dispatcher,
                            onActivate = { viewModel.setActivePanel(panelIndex) },
                            modifier = Modifier.width(panelWidth)
                        )

                        if (panelIndex != panels.lastIndex) {
                            VerticalDivider(
                                modifier = Modifier.fillMaxHeight(),
                                color = MaterialTheme.colorScheme.outlineVariant
                            )
                        }
                    }
                }
            }
        }

        if (showFileSearchDialog) {
            val fileSearchUseRegex by viewModel.fileSearchUseRegex.collectAsState()
            val deepSearchResults by viewModel.deepSearchResults.collectAsState()
            val deepSearchState by viewModel.deepSearchState.collectAsState()
            FileSearchDialog(
                initialQuery = activePanelState.searchQuery,
                searchHistory = fileSearchHistory,
                isCaseSensitive = fileSearchCaseSensitive,
                isUseRegex = fileSearchUseRegex,
                searchResults = deepSearchResults,
                searchState = deepSearchState,
                onDismiss = {
                    viewModel.clearDeepSearch()
                    showFileSearchDialog = false
                },
                onStartSearch = { query, caseSensitive, useRegex ->
                    if (query.isNotBlank()) {
                        viewModel.addFileSearchHistory(query)
                    }
                    viewModel.startDeepSearch(query, caseSensitive, useRegex)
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
}

private fun hasParentPath(path: String): Boolean {
    if (FtpPathUtils.isFtpPath(path)) {
        return FtpPathUtils.getParentPath(path) != null
    }
    return File(path).parent != null
}