package zhiqiu.app.fileobservers.ui.screen.desktopfilelist

import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.apk_signing
import fileobserverskm.shared.generated.resources.apk_sign_action
import fileobserverskm.shared.generated.resources.apk_sign_title
import fileobserverskm.shared.generated.resources.apk_unsigned_install_anyway
import fileobserverskm.shared.generated.resources.apk_unsigned_warning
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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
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
import zhiqiu.app.fileobservers.core.util.formatFileSize
import zhiqiu.app.fileobservers.data.KeystoreRepository
import zhiqiu.app.fileobservers.data.SettingsRepository
import zhiqiu.app.fileobservers.getPlatform
import zhiqiu.app.fileobservers.installApk
import zhiqiu.app.fileobservers.checkApkSignatureMatch
import zhiqiu.app.fileobservers.ui.component.ApkInfoDialog
import zhiqiu.app.fileobservers.ui.component.ApkFeaturesDialog
import zhiqiu.app.fileobservers.ui.component.ApkSignDialog
import zhiqiu.app.fileobservers.ui.component.ArchiveSaveConfirmDialog
import zhiqiu.app.fileobservers.ui.component.ArchiveTaskDialog
import zhiqiu.app.fileobservers.ui.component.AudioPlayerDialog
import zhiqiu.app.fileobservers.ui.component.ConfirmDialog
import zhiqiu.app.fileobservers.ui.navigation.LocalKeystoreRepository
import zhiqiu.app.fileobservers.ui.navigation.LocalSettingsRepository
import zhiqiu.app.fileobservers.ui.screen.dexviewer.DexMergeDialog
import zhiqiu.app.fileobservers.ui.screen.imagepreview.ImagePreviewScreen
import zhiqiu.app.fileobservers.ui.screen.settings.SettingsScreen
import zhiqiu.app.fileobservers.ui.screen.texteditor.TextEditorScreen
import zhiqiu.app.fileobservers.ui.screen.translate.TranslateScreen
import zhiqiu.app.fileobservers.ui.screen.dexviewer.DexViewerScreen
import zhiqiu.app.fileobservers.ui.screen.soviewer.SoViewerScreen
import zhiqiu.app.fileobservers.ui.screen.arscviewer.ArscViewerScreen
import zhiqiu.app.fileobservers.ui.screen.filelist.ControlFlowObfuscateScreen
import zhiqiu.app.fileobservers.ui.screen.filelist.FileActionDispatcher
import zhiqiu.app.fileobservers.ui.screen.filelist.FileManagerViewModel
import zhiqiu.app.fileobservers.ui.screen.filelist.PanelState
import zhiqiu.app.fileobservers.ui.screen.desktopfilelist.components.DesktopToolbar
import zhiqiu.app.fileobservers.ui.screen.desktopfilelist.components.DesktopStatusBar
import zhiqiu.app.fileobservers.ui.screen.desktopfilelist.components.DesktopFilePanel
import zhiqiu.app.fileobservers.ui.screen.desktopfilelist.components.DesktopSidebar
import zhiqiu.app.fileobservers.ui.screen.desktopfilelist.components.DesktopAddressBar

class DesktopFileListScreen : Screen {

    @Composable
    override fun Content() {
        val settingsRepository = LocalSettingsRepository.current
        val navigator = LocalNavigator.currentOrThrow
        DesktopFileListScreenContent(
            settingsRepository = settingsRepository,
            onNavigateToSettings = { navigator.push(SettingsScreen()) },
            onNavigateToTranslate = { navigator.push(TranslateScreen()) },
            onOpenTextFile = { filePath -> navigator.push(TextEditorScreen(filePath = filePath)) },
            onOpenImageFile = { directoryPath, initialIndex -> navigator.push(ImagePreviewScreen(directoryPath = directoryPath, initialIndex = initialIndex)) },
            onOpenDexViewer = { dexFiles -> navigator.push(DexViewerScreen(dexFiles = dexFiles)) },
            onOpenSoFile = { soPath -> navigator.push(SoViewerScreen(soPath = soPath)) },
            onOpenArscFile = { arscPath -> navigator.push(ArscViewerScreen(arscPath = arscPath)) },
            onControlFlowObfuscate = { dexFiles, apkPath -> navigator.push(ControlFlowObfuscateScreen(dexFiles = dexFiles, apkPath = apkPath)) }
        )
    }
}

@Composable
fun DesktopFileListScreenContent(
    settingsRepository: SettingsRepository,
    onNavigateToSettings: () -> Unit = {},
    onNavigateToTranslate: () -> Unit = {},
    onOpenTextFile: (String) -> Unit = {},
    onOpenImageFile: (directoryPath: String, initialIndex: Int) -> Unit = { _, _ -> },
    onOpenDexViewer: (List<String>) -> Unit = {},
    onOpenSoFile: (String) -> Unit = {},
    onOpenArscFile: (String) -> Unit = {},
    onControlFlowObfuscate: (dexFiles: List<String>, apkPath: String?) -> Unit = { _, _ -> },
    viewModel: FileManagerViewModel = remember { FileManagerViewModel() }
) {
    val panels by viewModel.panels.collectAsState()
    val sortConfig by viewModel.sortConfig.collectAsState()
    val activePanel by viewModel.activePanel.collectAsState()
    val activePanelState = panels.getOrElse(activePanel) { panels.first() }
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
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
    val audioPreviewFile by viewModel.audioPreviewFile.collectAsState()

    var showDexMergeDialog by remember { mutableStateOf(false) }
    var dexMergeDirectory by remember { mutableStateOf("") }
    var isMergingDex by remember { mutableStateOf(false) }
    var dexMergeResult by remember { mutableStateOf<String?>(null) }

    val dispatchers = remember(panels.size, onOpenTextFile, onOpenImageFile) {
        panels.indices.map { panelIndex ->
            FileActionDispatcher(
                panelIndex, viewModel, onOpenTextFile, onOpenImageFile,
                onOpenDexViewer = onOpenDexViewer,
                onOpenSoFile = onOpenSoFile,
                onOpenArscFile = onOpenArscFile,
                onControlFlowObfuscate = onControlFlowObfuscate,
                onRequestDexMerge = { dir ->
                    dexMergeDirectory = dir
                    showDexMergeDialog = true
                }
            )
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
            snackbarHostState.showSnackbar(it, duration = SnackbarDuration.Short)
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

    val dexMergeSuccessTemplate = stringResource(Res.string.dex_merge_success)
    val dexMergeFailedTemplate = stringResource(Res.string.dex_merge_failed)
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
                        dexMergeResult = dexMergeSuccessTemplate.format(selectedFiles.size, it)
                    }.onFailure {
                        dexMergeResult = dexMergeFailedTemplate.format(it.message)
                    }
                }
            }
        )
    }

    if (isMergingDex) {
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

    dexMergeResult?.let { result ->
        AlertDialog(
            onDismissRequest = { dexMergeResult = null },
            confirmButton = {
                TextButton(onClick = { dexMergeResult = null }) {
                    Text(stringResource(Res.string.confirm))
                }
            },
            text = { Text(result) }
        )
    }

    dispatchers.forEach { it.DexActionDialog() }
    val keyRepo = LocalKeystoreRepository.current
    dispatchers.forEach { it.JksPk8Dialogs { info -> scope.launch { viewModel.importKeystore(keyRepo, info) } } }

    LaunchedEffect(Unit) {
        if (panels.first().path.isBlank()) {
            viewModel.loadInitialPath()
        }
    }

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
                    dexMergeDirectory = dir
                    showDexMergeDialog = true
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

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Column {
                DesktopToolbar(
                    panels = panels,
                    activePanel = activePanel,
                    dispatchers = dispatchers,
                    onNavigateUp = { viewModel.navigateUp(activePanel) },
                    onRefresh = { viewModel.refreshPanel(activePanel) },
                    onCopySelected = { dispatchers[activePanel].onBatchCopy() },
                    onMoveSelected = { dispatchers[activePanel].onBatchMove() },
                    onDeleteSelected = { dispatchers[activePanel].onBatchDelete() },
                    onSelectAll = { viewModel.selectAllFiles(activePanel) },
                    onInvertSelection = { viewModel.invertSelection(activePanel) }
                )
                HorizontalDivider()
            }
        },
        bottomBar = {
            Column {
                HorizontalDivider()
                DesktopStatusBar(
                    panels = panels,
                    activePanel = activePanel
                )
            }
        }
    ) { innerPadding ->
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            DesktopSidebar(
                viewModel = viewModel,
                activePanel = activePanel,
                onNavigate = { path -> viewModel.navigateTo(activePanel, path) }
            )
            VerticalDivider(
                modifier = Modifier.fillMaxHeight(),
                color = MaterialTheme.colorScheme.outlineVariant
            )
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .onPreviewKeyEvent { keyEvent ->
                        if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false

                        when (keyEvent.key) {
                            Key.Backspace -> {
                                viewModel.navigateUp(activePanel)
                                true
                            }
                            Key.Delete -> {
                                dispatchers[activePanel].onBatchDelete()
                                true
                            }
                            Key.F5 -> {
                                viewModel.refreshPanel(activePanel)
                                true
                            }
                            Key.Escape -> {
                                viewModel.clearSelection(activePanel)
                                true
                            }
                            else -> {
                                if (keyEvent.key == Key.A && (keyEvent.isCtrlPressed || keyEvent.isMetaPressed)) {
                                    viewModel.selectAllFiles(activePanel)
                                    true
                                } else {
                                    false
                                }
                            }
                        }
                    }
            ) {
                val panelWidth = maxWidth / 2
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        panels.forEachIndexed { panelIndex, panelState ->
                            DesktopAddressBar(
                                path = panelState.path,
                                onNavigate = { path -> viewModel.navigateTo(panelIndex, path) },
                                onCopyPath = { /* TODO */ },
                                onAddToFavorites = { /* TODO */ },
                                modifier = Modifier.weight(1f)
                            )
                            if (panelIndex != panels.lastIndex) {
                                VerticalDivider(
                                    modifier = Modifier.fillMaxHeight(),
                                    color = MaterialTheme.colorScheme.outlineVariant
                                )
                            }
                        }
                    }
                    HorizontalDivider()

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        panels.forEachIndexed { panelIndex, panelState ->
                            val dispatcher = dispatchers[panelIndex]
                            DesktopFilePanel(
                                panelState = panelState,
                                isActive = activePanel == panelIndex,
                                dispatcher = dispatcher,
                                modifier = Modifier.width(panelWidth).fillMaxHeight()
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
        }
    }
}