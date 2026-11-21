package zhiqiu.app.fileobservers.ui.screen.filelist

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import zhiqiu.app.fileobservers.ui.m3.MaterialTheme
import zhiqiu.app.fileobservers.ui.m3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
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
import fileobserverskm.shared.generated.resources.cancel
import fileobserverskm.shared.generated.resources.confirm
import fileobserverskm.shared.generated.resources.decoding_resource
import fileobserverskm.shared.generated.resources.decoding_resource_desc
import fileobserverskm.shared.generated.resources.dex_merge_failed
import fileobserverskm.shared.generated.resources.dex_merge_merging
import fileobserverskm.shared.generated.resources.dex_merge_result
import fileobserverskm.shared.generated.resources.dex_merge_success
import fileobserverskm.shared.generated.resources.java_decompile_failed_detail
import fileobserverskm.shared.generated.resources.signature_mismatch_install_directly
import fileobserverskm.shared.generated.resources.signature_mismatch_message
import fileobserverskm.shared.generated.resources.signature_mismatch_title
import fileobserverskm.shared.generated.resources.signature_mismatch_uninstall_then_install
import java.io.File
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import zhiqiu.app.fileobservers.core.util.ApkDecompileExporter
import zhiqiu.app.fileobservers.data.FtpMountRepository
import zhiqiu.app.fileobservers.data.SettingsRepository
import zhiqiu.app.fileobservers.getPlatform
import zhiqiu.app.fileobservers.ui.component.ApkFeaturesDialog
import zhiqiu.app.fileobservers.ui.component.ApkInfoDialog
import zhiqiu.app.fileobservers.ui.component.ApkSignDialog
import zhiqiu.app.fileobservers.ui.component.AppDialog
import zhiqiu.app.fileobservers.ui.component.AudioPlayerDialog
import zhiqiu.app.fileobservers.ui.component.DialogTextButton
import zhiqiu.app.fileobservers.ui.component.DialogTitle
import zhiqiu.app.fileobservers.ui.component.MessageDialog
import zhiqiu.app.fileobservers.ui.component.ProgressLoadingDialog
import zhiqiu.app.fileobservers.ui.component.ProgressOverlay
import zhiqiu.app.fileobservers.ui.navigation.LocalKeystoreRepository
import zhiqiu.app.fileobservers.ui.screen.apkextractor.ApkDecompileViewModel
import zhiqiu.app.fileobservers.ui.screen.apkextractor.components.ExtractionResultCard
import zhiqiu.app.fileobservers.ui.screen.dexviewer.DexMergeDialog
import zhiqiu.app.fileobservers.ui.screen.ftp.AddFtpMountDialog

/**
 * 渲染 FileListScreen 的全部对话框与叠加层（APK/签名/DEX 合并/归档/FTP/音频/反编译等）。
 * 从 FileListScreenContent 提取，减少主 composable 的复杂度；业务逻辑保留在 viewModel。
 */
@Composable
fun FileListDialogs(
    viewModel: FileManagerViewModel,
    decompileVm: ApkDecompileViewModel,
    settingsRepository: SettingsRepository,
    ftpMountRepository: FtpMountRepository,
    dispatchers: List<FileActionDispatcher>,
    panels: List<PanelState>,
    activePanel: Int,
) {
    val scope = rememberCoroutineScope()
    val workDir by settingsRepository.workDir.collectAsState(initial = "")
    val apkUi by viewModel.apkUiState.collectAsState()
    val decompileState by decompileVm.state.collectAsState()
    val audioPreviewFile by viewModel.audioPreviewFile.collectAsState()
    val fileLoadingState by viewModel.fileLoadingState.collectAsState()
    val dexMergeState by viewModel.dexMergeState.collectAsState()
    val ftpDialogState by viewModel.ftpDialogState.collectAsState()
    val isDecodingResource by viewModel.isDecodingResource.collectAsState()

    ArchiveDialogs(viewModel = viewModel, panels = panels)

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

    if (isDecodingResource) {
        ProgressLoadingDialog(
            title = stringResource(Res.string.decoding_resource),
            message = stringResource(Res.string.decoding_resource_desc)
        )
    }

    // APK 详情与后续操作共用一个状态机；携带 info 的状态其详情弹窗始终展示，其余为叠加层。
    // 加载 APK 详情时先显示 loading，加载完成后再弹出详情弹窗
    val apkInfo = apkUi.infoOrNull
    if (apkUi is ApkUiState.LoadingInfo) {
        ProgressLoadingDialog(title = stringResource(Res.string.apk_loading_info), message = "")
    }

    apkInfo?.let { info ->
        ApkInfoDialog(
            apkInfo = info,
            onFeatures = { viewModel.showApkFeatures() },
            onView = { viewModel.previewApkAsArchive() },
            onInstall =
                if (getPlatform().name.startsWith("Android")) {
                    { viewModel.installApkWithSignatureCheck(info.filePath) }
                } else null,
            onDismiss = { viewModel.clearApkInfo() }
        )
    }

    when (val state = apkUi) {
        is ApkUiState.SignatureMismatch -> {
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
                        label = stringResource(Res.string.signature_mismatch_uninstall_then_install),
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

        is ApkUiState.Features -> {
            ApkFeaturesDialog(
                onDexMerge = {
                    viewModel.clearApkFeatures()
                    viewModel.extractAllDexFromArchive(activePanel) { dir, _ ->
                        viewModel.showDexMergeDialog(dir)
                    }
                },
                onSignApk = {
                    viewModel.clearApkFeatures()
                    viewModel.showApkSignDialog()
                },
                onDecompile = {
                    viewModel.clearApkFeatures()
                    // 必须同时关闭 APK 详情弹窗：它用 Popup(独立窗口) 渲染，会盖住主窗口内的
                    // 反编译进度条/结果卡片/失败提示，否则点击后看起来"没反应"。
                    viewModel.clearApkInfo()
                    // 反编译输出：{workDir}/FO/decompile/{apk文件名}/
                    val decompileDir = File(workDir, "FO/decompile").absolutePath
                    val apkFileName = File(state.info.filePath).nameWithoutExtension.ifBlank { state.info.appName }
                    val exportOptions = ApkDecompileExporter.ExportOptions(
                        annotateResources = settingsRepository.apkExportAnnotateFirst,
                        xmlAnnotateOptions = settingsRepository.xmlAnnotateOptionsFirst(
                            enabledOverride = settingsRepository.apkExportAnnotateFirst
                        ),
                    )
                    decompileVm.decompile(state.info.filePath, apkFileName, decompileDir, exportOptions)
                },
                onDismiss = { viewModel.clearApkFeatures() }
            )
        }

        is ApkUiState.SignDialog -> {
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

        is ApkUiState.Signing -> {
            ProgressLoadingDialog(
                title = stringResource(Res.string.apk_sign_title),
                message = stringResource(Res.string.apk_signing)
            )
        }

        is ApkUiState.UnsignedWarning -> {
            AppDialog(
                onDismiss = { viewModel.clearApkUnsignedWarning() },
                title = { DialogTitle(stringResource(Res.string.apk_sign_title)) },
                buttons = {
                    DialogTextButton(
                        label = stringResource(Res.string.apk_unsigned_install_anyway),
                        onClick = {
                            viewModel.clearApkUnsignedWarning()
                            viewModel.installApkAndFinish(state.info.filePath)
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

        else -> Unit
    }


    // DEX merge dialog (shared state)
    val dexMergeSuccessTemplate = stringResource(Res.string.dex_merge_success)
    val dexMergeFailedTemplate = stringResource(Res.string.dex_merge_failed)
    if (dexMergeState.showDialog) {
        DexMergeDialog(
            directoryPath = dexMergeState.directory,
            onDismiss = { viewModel.dismissDexMergeDialog() },
            onMerge = { selectedFiles, replaceSource, outputName ->
                viewModel.performDexMerge(
                    selectedFiles,
                    replaceSource,
                    outputName,
                    dexMergeSuccessTemplate,
                    dexMergeFailedTemplate,
                )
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
    val javaDecompileFailedDetail = stringResource(Res.string.java_decompile_failed_detail)
    LaunchedEffect(decompileState.result) {
        val r = decompileState.result ?: return@LaunchedEffect
        if (!r.success) {
            viewModel.toastState.show(decompileFailedMsg.format(r.message))
            decompileVm.clearResult()
        } else if (r.message.startsWith("java_decompile_failed")) {
            // Java 反编译失败但资源可能导出成功，提示用户
            val errorDetail = r.message.removePrefix("java_decompile_failed: ")
            viewModel.toastState.show(javaDecompileFailedDetail.format(errorDetail))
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
