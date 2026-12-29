package zhiqiu.app.fileharbor.ui.screen.filelist

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MergeType
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.TextSnippet
import androidx.compose.material.icons.filled.Transform
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import zhiqiu.app.fileharbor.getPlatform
import zhiqiu.app.fileharbor.setImageWallpaper
import zhiqiu.app.fileharbor.supportsImageWallpaper
import zhiqiu.app.fileharbor.core.util.FtpPathUtils
import zhiqiu.app.fileharbor.openTerminal
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import fileharbor.shared.generated.resources.Res
import fileharbor.shared.generated.resources.editor_java_decompile
import fileharbor.shared.generated.resources.transfer_conflict_replace
import fileharbor.shared.generated.resources.image_set_wallpaper
import fileharbor.shared.generated.resources.image_wallpaper_unavailable
import fileharbor.shared.generated.resources.apk_install
import fileharbor.shared.generated.resources.system_open
import fileharbor.shared.generated.resources.archive_compress
import fileharbor.shared.generated.resources.archive_extract
import fileharbor.shared.generated.resources.archive_preview
import fileharbor.shared.generated.resources.batch_rename
import fileharbor.shared.generated.resources.confirm
import fileharbor.shared.generated.resources.copy
import fileharbor.shared.generated.resources.copy_current_path
import fileharbor.shared.generated.resources.copied_path_to_clipboard
import fileharbor.shared.generated.resources.open_in_terminal
import fileharbor.shared.generated.resources.open_terminal_failed
import fileharbor.shared.generated.resources.delete
import fileharbor.shared.generated.resources.delete_confirm
import fileharbor.shared.generated.resources.delete_selected_confirm
import fileharbor.shared.generated.resources.delete_selected_size
import fileharbor.shared.generated.resources.details
import fileharbor.shared.generated.resources.dex_action_convert_jar
import fileharbor.shared.generated.resources.dex_action_merge
import fileharbor.shared.generated.resources.dex_action_viewer
import fileharbor.shared.generated.resources.dex_convert_failed
import fileharbor.shared.generated.resources.dex_convert_success
import fileharbor.shared.generated.resources.dex_converting
import fileharbor.shared.generated.resources.dex_parsing
import fileharbor.shared.generated.resources.diff_compare
import fileharbor.shared.generated.resources.input_name_invalid
import fileharbor.shared.generated.resources.move
import fileharbor.shared.generated.resources.open_as_audio
import fileharbor.shared.generated.resources.open_as_hex
import fileharbor.shared.generated.resources.open_as_text
import fileharbor.shared.generated.resources.rename
import fileharbor.shared.generated.resources.rename_title
import fileharbor.shared.generated.resources.selected_count
import fileharbor.shared.generated.resources.type_folder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
import zhiqiu.app.fileharbor.core.util.DexParser
import zhiqiu.app.fileharbor.crash.CrashReport
import zhiqiu.app.fileharbor.core.util.FileTypeUtils
import zhiqiu.app.fileharbor.core.util.formatFileSize
import zhiqiu.app.fileharbor.data.KeystoreInfo
import zhiqiu.app.fileharbor.data.SettingsRepository
import zhiqiu.app.fileharbor.ui.component.ActionGridDialog
import zhiqiu.app.fileharbor.ui.component.ActionItem
import zhiqiu.app.fileharbor.ui.component.ArchiveOptionsDialog
import zhiqiu.app.fileharbor.ui.component.ArchivePasswordDialog
import zhiqiu.app.fileharbor.ui.component.BatchRenameDialog
import zhiqiu.app.fileharbor.ui.component.ConfirmDialog
import zhiqiu.app.fileharbor.ui.component.DirectoryPickerDialog
import zhiqiu.app.fileharbor.ui.component.FileDetailDialog
import zhiqiu.app.fileharbor.ui.component.InputDialog
import zhiqiu.app.fileharbor.ui.component.JksImportDialog
import zhiqiu.app.fileharbor.ui.component.MessageDialog
import zhiqiu.app.fileharbor.ui.component.Pk8PemImportDialog
import zhiqiu.app.fileharbor.ui.component.ProgressLoadingDialog
import zhiqiu.app.fileharbor.ui.component.filenameValidator
import zhiqiu.app.fileharbor.ui.screen.dexviewer.DexFileSelectionDialog
import zhiqiu.app.fileharbor.ui.screen.filelist.FileActionDispatcher.FileDialog
import zhiqiu.app.fileharbor.ui.component.ActionMenuDialog
import zhiqiu.app.fileharbor.ui.util.FileTypeIcons
import java.io.File

private fun File.totalSize(): Long =
    if (isFile) length() else walkTopDown().filter { it.isFile }.sumOf { it.length() }

/**
 * 渲染 FileActionDispatcher 管理的所有对话框。
 * FileActionDispatcher 只保留状态与操作逻辑，UI 渲染集中在文件列表入口处，
 * 便于与 FileListScreen（FileListDialogs）复用。
 */
@Composable
fun FileActionDialogs(
    dispatcher: FileActionDispatcher,
    panelState: PanelState,
    onImportKeystore: (KeystoreInfo) -> Unit
) {
    FileActionDialog(dispatcher = dispatcher, panelState = panelState)
    DexActionDialog(dispatcher = dispatcher)
    InstallerActionDialog(dispatcher = dispatcher)
    RegularFileActionDialog(dispatcher = dispatcher)
    JksPk8Dialogs(dispatcher = dispatcher, onImportKeystore = onImportKeystore)
}

@Composable
fun FileActionDialog(
    dispatcher: FileActionDispatcher,
    panelState: PanelState,
) {
    val wallpaperScope = rememberCoroutineScope()
    dispatcher.actionFile?.let { file ->
        val strDelete = stringResource(Res.string.delete)
        val strRename = stringResource(Res.string.rename)
        val strBatchRename = stringResource(Res.string.batch_rename)
        val strDetails = stringResource(Res.string.details)
        val strCompress = stringResource(Res.string.archive_compress)
        val strPreview = stringResource(Res.string.archive_preview)
        val strExtract = stringResource(Res.string.archive_extract)
        val otherIndex = if (dispatcher.panelIndex == 0) 1 else 0
        val panelsForTransfer by dispatcher.viewModel.panels.collectAsState()
        val otherPanelPath = panelsForTransfer.getOrNull(otherIndex)?.path.orEmpty()
        // 对侧已打开时：本地↔FTP 文案换成上传/下载；对侧空白仍走本地目录选择，保持复制/移动
        val transferDir =
            if (otherPanelPath.isNotBlank()) {
                transferDirection(panelState.path, otherPanelPath)
            } else {
                TransferDirection.Local
            }
        val strCopy = stringResource(transferCopyActionLabel(transferDir))
        val strMove = stringResource(transferMoveActionLabel(transferDir))
        val strCopyCurrentPath = stringResource(Res.string.copy_current_path)
        val strOpenInTerminal = stringResource(Res.string.open_in_terminal)
        val strCopiedPath = stringResource(Res.string.copied_path_to_clipboard)
        val strOpenTerminalFailed = stringResource(Res.string.open_terminal_failed)
        val strSystemOpen = stringResource(Res.string.system_open)
        val strSelectedCount = stringResource(Res.string.selected_count, panelState.selectedFiles.size)
        val isSelectionMode = panelState.isMultiSelectMode || panelState.selectedFiles.isNotEmpty()
        val isArchivePreview = panelState.archivePreview != null
        val canExtractSelection = panelState.selectedFiles
            .map { File(it) }
            .let { selectedFiles ->
                selectedFiles.size == 1 && selectedFiles.firstOrNull()?.let { dispatcher.isArchiveFile(it.absolutePath) } == true ||
                    dispatcher.isSplitZipSelection
            }

        val archiveFile = dispatcher.isArchiveFile(file.path)
        val previewableArchive = dispatcher.isPreviewableArchive(file.path)
        val installerKind = FileTypeUtils.getInstallerKind(file.name)

        val isAndroid = getPlatform().name.startsWith("Android")
        val clipboard = LocalClipboardManager.current
        val terminalTargetPath = if (file.isDirectory) file.path else (File(file.path).parent ?: file.path)

        val compareAction = decideTextCompareAction(
            file = file,
            panel = panelState,
            otherPanel = panelsForTransfer.getOrNull(otherIndex),
            fromRightPanel = dispatcher.panelIndex == 1,
        )
        val wallpaperLabel = stringResource(Res.string.image_set_wallpaper)
        val wallpaperUnavailable = stringResource(Res.string.image_wallpaper_unavailable)
        val singleImage = !isSelectionMode || panelState.selectedFiles.singleOrNull() == file.path
        val offersWallpaper = singleImage && !file.isDirectory && !isArchivePreview &&
            !FtpPathUtils.isFtpPath(file.path) && FileTypeUtils.isImageFile(file.mimeType, file.name) &&
            supportsImageWallpaper()
        val actions = buildList {
            if (!isSelectionMode && !file.isDirectory && file.name.endsWith(".smali", true) && !isArchivePreview && File(file.path).isFile) {
                add(ActionItem(Icons.Default.Code, stringResource(Res.string.editor_java_decompile)) {
                    dispatcher.actionFile = null
                    dispatcher.openSmaliJava(file)
                })
            }
            val archive = panelState.archivePreview?.archivePath
            val other = panelsForTransfer.getOrNull(otherIndex)
            val replacement = other?.selectedFiles?.singleOrNull()
            if (!isSelectionMode && !file.isDirectory && archive != null &&
                FileTypeUtils.isHapFile(archive) && other?.archivePreview == null && replacement != null && File(replacement).isFile) {
                add(ActionItem(Icons.Default.Archive, stringResource(Res.string.transfer_conflict_replace) + " · " + File(replacement).name) {
                    dispatcher.actionFile = null
                    dispatcher.replaceHap(archive, file, replacement)
                })
            }
            compareAction?.let { action ->
                add(ActionItem(Icons.Default.SwapHoriz, stringResource(Res.string.diff_compare), testTag = action.tag) {
                    dispatcher.actionFile = null
                    dispatcher.navigator.openDiff(action.left, action.right)
                })
            }
            if (offersWallpaper) {
                add(ActionItem(Icons.Default.Wallpaper, wallpaperLabel) {
                    dispatcher.actionFile = null
                    wallpaperScope.launch {
                        if (!setImageWallpaper(file.path)) dispatcher.toastState.show(wallpaperUnavailable)
                    }
                })
            }
            add(ActionItem(Icons.Default.Archive, strCompress, enabled = !isArchivePreview) {
                dispatcher.fileDialog = if (isSelectionMode) FileDialog.Compress(dispatcher.panelIndex, null, true)
                else FileDialog.Compress(dispatcher.panelIndex, file, false)
                dispatcher.actionFile = null
            })
            if (isSelectionMode && canExtractSelection) {
                add(ActionItem(Icons.Default.Unarchive, strExtract) {
                    dispatcher.fileDialog = FileDialog.Extract(dispatcher.panelIndex, null, true)
                    dispatcher.actionFile = null
                })
            }
            if (!isSelectionMode && previewableArchive) {
                add(ActionItem(Icons.Default.Visibility, strPreview) {
                    dispatcher.onPreviewArchiveFile(file)
                    dispatcher.actionFile = null
                })
            }
            if (!isSelectionMode && archiveFile) {
                add(ActionItem(Icons.Default.Unarchive, strExtract) {
                    dispatcher.fileDialog = FileDialog.Extract(dispatcher.panelIndex, file, false)
                    dispatcher.actionFile = null
                })
            }
            if (isArchivePreview && !canExtractSelection) {
                add(ActionItem(Icons.Default.Unarchive, strExtract, enabled = false) {})
            }
            if (isArchivePreview) {
                add(ActionItem(Icons.Default.Visibility, strPreview, enabled = false) {})
            }

            if (!isSelectionMode && isAndroid && FileTypeUtils.isInstallableApk(file.name)) {
                add(ActionItem(Icons.Default.SystemUpdate, stringResource(Res.string.apk_install)) {
                    dispatcher.viewModel.installApkWithSignatureCheck(file.path)
                    dispatcher.actionFile = null
                })
            } else if (!isSelectionMode && installerKind != null) {
                // 非 Android APK 家族的安装包：安装交给系统，不在应用内自行提权。
                add(ActionItem(Icons.Default.OpenInNew, strSystemOpen) {
                    dispatcher.openInstallerWithSystem(file)
                    dispatcher.actionFile = null
                })
            }
            add(ActionItem(Icons.Default.Delete, strDelete, destructive = true) {
                if (isSelectionMode) {
                    if (isArchivePreview) dispatcher.onDeleteSelectedArchiveEntries() else dispatcher.onBatchDelete()
                } else {
                    dispatcher.fileDialog = FileDialog.Delete(dispatcher.panelIndex, file)
                }
                dispatcher.actionFile = null
            })
            add(ActionItem(Icons.Default.Edit, if (isSelectionMode) strBatchRename else strRename, enabled = !isArchivePreview) {
                if (isSelectionMode) dispatcher.fileDialog = FileDialog.BatchRename(dispatcher.panelIndex, panelState.selectedFiles.map { File(it).name })
                else dispatcher.fileDialog = FileDialog.Rename(dispatcher.panelIndex, file)
                dispatcher.actionFile = null
            })
            add(ActionItem(Icons.Default.ContentCopy, strCopy) {
                if (isArchivePreview) {
                    val entries = if (isSelectionMode) panelState.selectedFiles.toList() else listOf(file.path)
                    dispatcher.onCopyArchiveEntriesToOtherPanel(entries)
                } else if (isSelectionMode) {
                    dispatcher.onBatchCopy()
                } else {
                    dispatcher.onCopyFile(file.path)
                }
                dispatcher.actionFile = null
            })
            add(ActionItem(Icons.Default.DriveFileMove, strMove, enabled = !isArchivePreview) {
                if (isSelectionMode) dispatcher.onBatchMove() else dispatcher.onMoveFile(file.path)
                dispatcher.actionFile = null
            })
            add(ActionItem(Icons.Default.Info, strDetails, enabled = !isArchivePreview) {
                dispatcher.fileDialog = FileDialog.Detail(file)
                dispatcher.actionFile = null
            })
            // 复制路径 / 在终端中打开：仅在单选（非多选）时展示，多选无单一“当前路径”可言。
            if (!isSelectionMode) {
                add(ActionItem(Icons.Default.ContentCopy, strCopyCurrentPath, enabled = !isArchivePreview) {
                    clipboard.setText(AnnotatedString(file.path))
                    dispatcher.toastState.show(strCopiedPath)
                    dispatcher.actionFile = null
                })
                if (!isAndroid) {
                    add(ActionItem(Icons.Default.Terminal, strOpenInTerminal, enabled = !isArchivePreview) {
                        val ok = openTerminal(terminalTargetPath, dispatcher.settingsRepository.terminalTypeFirst)
                        if (!ok) dispatcher.toastState.show(strOpenTerminalFailed)
                        dispatcher.actionFile = null
                    })
                }
            }
        }

        ActionMenuDialog(
            title = if (isSelectionMode) strSelectedCount else file.name,
            summary = when {
                isSelectionMode -> null
                file.isDirectory -> stringResource(Res.string.type_folder)
                else -> file.size.formatFileSize()
            },
            icon = if (isSelectionMode) Icons.Default.Checklist else FileTypeIcons.iconFor(file),
            actions = actions,
            featuredTag = compareAction?.tag,
            onDismiss = { dispatcher.actionFile = null }
        )
    }

    when (val dialog = dispatcher.fileDialog) {
        is FileDialog.None -> {}

        is FileDialog.Delete -> {
            val isArchivePreview = panelState.archivePreview != null
            ConfirmDialog(
                title = stringResource(Res.string.delete),
                message = stringResource(Res.string.delete_confirm, dialog.file.name),
                confirmLabel = stringResource(Res.string.delete),
                isDestructive = true,
                onConfirm = {
                    if (isArchivePreview) dispatcher.onDeleteArchiveEntry(dialog.file.path)
                    else dispatcher.onDeleteFile(dialog.file.path)
                    dispatcher.fileDialog = FileDialog.None
                },
                onDismiss = { dispatcher.fileDialog = FileDialog.None }
            )
        }

        is FileDialog.Rename -> {
            InputDialog(
                title = stringResource(Res.string.rename_title),
                initialValue = dialog.file.name,
                positiveLabel = stringResource(Res.string.confirm),
                validate = { if (filenameValidator(it)) null else stringResource(Res.string.input_name_invalid) },
                onConfirm = { newName ->
                    dispatcher.onRenameFile(dialog.file.path, newName)
                    dispatcher.fileDialog = FileDialog.None
                },
                onDismiss = { dispatcher.fileDialog = FileDialog.None }
            )
        }

        is FileDialog.BatchRename -> {
            BatchRenameDialog(
                fileNames = dialog.names,
                onConfirm = { template ->
                    dispatcher.onBatchRename(template)
                    dispatcher.fileDialog = FileDialog.None
                },
                onDismiss = { dispatcher.fileDialog = FileDialog.None }
            )
        }

        is FileDialog.BatchProcess -> {
            BatchProcessDialog(
                viewModel = dispatcher.viewModel,
                panelIndex = dialog.panelIndex,
                onDismiss = { dispatcher.fileDialog = FileDialog.None }
            )
        }

        is FileDialog.Compress -> {
            val compressSources = remember(dialog) {
                if (dialog.isSelection) panelState.selectedFiles.map { File(it) }
                else listOf(File(dialog.file!!.path))
            }
            var sourceTotalBytes by remember { mutableStateOf<Long?>(null) }
            LaunchedEffect(dialog) {
                sourceTotalBytes = withContext(Dispatchers.IO) {
                    compressSources.sumOf { it.totalSize() }
                }
            }
            ArchiveOptionsDialog(
                title = stringResource(Res.string.archive_compress),
                defaultName = if (dialog.isSelection) "archive.zip" else "${dialog.file!!.name}.zip",
                sourceTotalBytes = sourceTotalBytes,
                onConfirm = { options ->
                    if (dialog.isSelection) dispatcher.onCompressSelection(options)
                    else dispatcher.onCompressFile(dialog.file!!.path, options)
                    dispatcher.fileDialog = FileDialog.None
                },
                onDismiss = { dispatcher.fileDialog = FileDialog.None }
            )
        }

        is FileDialog.Extract -> {
            ArchivePasswordDialog(
                title = stringResource(Res.string.archive_extract),
                onConfirm = { password ->
                    if (dialog.isSelection) dispatcher.onExtractSelectedArchive(password)
                    else dispatcher.onExtractArchive(dialog.file!!.path, password)
                    dispatcher.fileDialog = FileDialog.None
                },
                onDismiss = { dispatcher.fileDialog = FileDialog.None }
            )
        }

        is FileDialog.PickDirectory -> {
            DirectoryPickerDialog(
                initialPath = dialog.initialPath,
                onDismiss = { dispatcher.fileDialog = FileDialog.None },
                onConfirm = { targetPath -> dispatcher.confirmDirectoryPicker(targetPath) }
            )
        }

        is FileDialog.Detail -> {
            val file = dialog.file
            if (file.mimeType == "application/vnd.android.package-archive" || FileTypeUtils.isApkFile(file.name)) {
                // APK 复用统一的 ApkInfoDialog（含包名/版本/签名/安装），避免重复的通用文本详情。
                dispatcher.viewModel.loadApkInfoWithQuickPreview(dispatcher.panelIndex, file)
                dispatcher.fileDialog = FileDialog.None
            } else if (FileTypeUtils.isHapFile(file.name)) {
                dispatcher.viewModel.loadHapInfoWithQuickPreview(dispatcher.panelIndex, file)
                dispatcher.fileDialog = FileDialog.None
            } else {
                FileDetailDialog(
                    fileInfo = file,
                    onDismiss = { dispatcher.fileDialog = FileDialog.None }
                )
            }
        }

        is FileDialog.ArchiveBatchDelete -> {
            ConfirmDialog(
                title = stringResource(Res.string.delete),
                message = stringResource(Res.string.delete_selected_confirm, dialog.entries.size),
                confirmLabel = stringResource(Res.string.delete),
                isDestructive = true,
                onConfirm = { dispatcher.confirmDeleteSelectedArchiveEntries(dialog) },
                onDismiss = { dispatcher.fileDialog = FileDialog.None },
            )
        }

        is FileDialog.BatchDelete -> {
            ConfirmDialog(
                title = stringResource(Res.string.delete),
                message = buildString {
                    appendLine(stringResource(Res.string.delete_selected_confirm, dialog.count))
                    append(stringResource(Res.string.delete_selected_size, dialog.totalSize.formatFileSize()))
                },
                confirmLabel = stringResource(Res.string.delete),
                isDestructive = true,
                onConfirm = {
                    dispatcher.viewModel.confirmBatchDelete(dialog.panelIndex)
                    dispatcher.fileDialog = FileDialog.None
                },
                onDismiss = {
                    dispatcher.viewModel.cancelBatchDelete()
                    dispatcher.fileDialog = FileDialog.None
                }
            )
        }
    }
}

@Composable
fun DexActionDialog(dispatcher: FileActionDispatcher) {
    val autoLoadAllDex by dispatcher.settingsRepository.autoLoadAllDex.collectAsState(initial = SettingsRepository.VALUE_TRUE)
    var autoLoadProgress by remember { mutableStateOf(-1) }
    val scope = rememberCoroutineScope()

    dispatcher.dexActionFile?.let { file ->
        fun autoLoadAndOpenDex(dir: String, alreadyLocked: Boolean = false) {
            if (!alreadyLocked && dispatcher.isAutoLoadingDex) return
            CrashReport.setContext("自动加载 DEX：$dir")
            scope.launch {
                dispatcher.isAutoLoadingDex = true
                try {
                    autoLoadProgress = 0
                    val result = withContext(Dispatchers.IO) {
                        val files = DexParser.findDexFilesInDirectory(dir)
                        DexParser.validateDexFiles(files) { done, total ->
                            autoLoadProgress = if (total > 0) done * 100 / total else 100
                        }
                    }
                    if (result.validFiles.isNotEmpty()) {
                        dispatcher.openDexViewerFiles(result.validFiles.map { it.absolutePath }, dir)
                    } else if (result.failedFiles.isNotEmpty()) {
                        dispatcher.dexDirectoryPath = dir
                        dispatcher.showDexSelectionDialog = true
                    }
                } finally {
                    dispatcher.isAutoLoadingDex = false
                    autoLoadProgress = -1
                }
            }
        }

        ActionGridDialog(
            title = file.name,
            columns = 2,
            actions = listOf(
                ActionItem(
                    icon = Icons.Default.Code,
                    label = stringResource(Res.string.dex_action_viewer),
                    onClick = {
                        if (dispatcher.isAutoLoadingDex) return@ActionItem
                        if (autoLoadAllDex == SettingsRepository.VALUE_TRUE) {
                            dispatcher.dexActionFile = null
                            if (dispatcher.dexFromArchive) {
                                CrashReport.setContext("从压缩包自动加载 DEX：${file.name}")
                                dispatcher.isAutoLoadingDex = true
                                autoLoadProgress = 0
                                dispatcher.viewModel.extractAllDexFromArchive(dispatcher.panelIndex) { dir, _ ->
                                    if (dir.isBlank()) {
                                        dispatcher.isAutoLoadingDex = false
                                        autoLoadProgress = -1
                                    } else {
                                        autoLoadAndOpenDex(dir, alreadyLocked = true)
                                    }
                                }
                            } else {
                                autoLoadAndOpenDex(file.parent ?: file.absolutePath)
                            }
                        } else {
                            if (dispatcher.dexFromArchive) {
                                dispatcher.dexActionFile = null
                                dispatcher.viewModel.extractAllDexFromArchive(dispatcher.panelIndex) { dir, sizeMap ->
                                    dispatcher.dexDirectoryPath = dir
                                    dispatcher.dexFileSizeMap = sizeMap
                                    dispatcher.showDexSelectionDialog = true
                                }
                            } else {
                                dispatcher.dexDirectoryPath = file.parent ?: file.absolutePath
                                dispatcher.dexActionFile = null
                                dispatcher.showDexSelectionDialog = true
                            }
                        }
                    }
                ),
                ActionItem(
                    icon = Icons.Default.Transform,
                    label = stringResource(Res.string.dex_action_convert_jar),
                    onClick = {
                        dispatcher.dexConvertFile = file
                        dispatcher.dexActionFile = null
                        dispatcher.isConvertingDex = true
                    }
                ),
                ActionItem(
                    icon = Icons.Default.MergeType,
                    label = stringResource(Res.string.dex_action_merge),
                    onClick = {
                        dispatcher.dexActionFile = null
                        dispatcher.navigator.requestDexMerge(file.parent ?: file.absolutePath)
                    }
                ),
            ),
            onDismiss = { dispatcher.dexActionFile = null }
        )
    }

    if (dispatcher.showDexSelectionDialog) {
        DexFileSelectionDialog(
            directoryPath = dispatcher.dexDirectoryPath,
            fileSizeMap = dispatcher.dexFileSizeMap,
            onDismiss = { dispatcher.showDexSelectionDialog = false },
            onConfirm = { files ->
                dispatcher.showDexSelectionDialog = false
                dispatcher.openDexViewerFiles(files, dispatcher.dexDirectoryPath)
            }
        )
    }

    if (dispatcher.isAutoLoadingDex) {
        ProgressLoadingDialog(
            title = "",
            message = stringResource(Res.string.dex_parsing),
            progress = autoLoadProgress,
        )
    }

    if (dispatcher.isConvertingDex) {
        val file = dispatcher.dexConvertFile
        val successTemplate = stringResource(Res.string.dex_convert_success)
        val failedTemplate = stringResource(Res.string.dex_convert_failed)
        if (file != null) {
            LaunchedEffect(file) {
                withContext(Dispatchers.IO) {
                    runCatching {
                        val outputName = file.nameWithoutExtension + "-dex2jar.jar"
                        val outputFile = File(file.parent, outputName)
                        DexParser.convertToJar(file, outputFile)
                        outputFile.absolutePath
                    }.onSuccess {
                        dispatcher.dexConvertResult = successTemplate.format(it)
                    }.onFailure {
                        dispatcher.dexConvertResult = failedTemplate.format(it.message)
                    }
                }
                dispatcher.isConvertingDex = false
            }
        }
        ProgressLoadingDialog(
            title = "",
            message = stringResource(Res.string.dex_converting)
        )
    }

    dispatcher.dexConvertResult?.let { result ->
        MessageDialog(
            message = result,
            confirmLabel = stringResource(Res.string.confirm),
            onConfirm = { dispatcher.dexConvertResult = null }
        )
    }
}

/** 非 APK 安装包：单击后的动作入口。安装交给系统，应用不自行提权。 */
@Composable
fun InstallerActionDialog(dispatcher: FileActionDispatcher) {
    dispatcher.installerFile?.let { file ->
        ActionGridDialog(
            title = file.name,
            columns = 2,
            actions = listOf(
                ActionItem(Icons.Default.OpenInNew, stringResource(Res.string.system_open)) {
                    dispatcher.openInstallerWithSystem(file)
                },
                ActionItem(Icons.Default.Info, stringResource(Res.string.details)) {
                    dispatcher.installerFile = null
                    dispatcher.fileDialog = FileDialog.Detail(file)
                },
            ),
            onDismiss = { dispatcher.installerFile = null }
        )
    }
}

@Composable
fun RegularFileActionDialog(dispatcher: FileActionDispatcher) {
    dispatcher.regularFile?.let { file ->
        ActionGridDialog(
            title = file.name,
            columns = 2,
            actions = listOf(
                ActionItem(
                    icon = Icons.Default.TextSnippet,
                    label = stringResource(Res.string.open_as_text),
                    onClick = {
                        dispatcher.regularFile = null
                        dispatcher.navigator.openTextFile(file.path)
                    }
                ),
                ActionItem(
                    icon = Icons.Default.Code,
                    label = stringResource(Res.string.open_as_hex),
                    onClick = {
                        dispatcher.regularFile = null
                        dispatcher.navigator.openSoFile(file.path)
                    }
                ),
                ActionItem(
                    icon = Icons.Default.MusicNote,
                    label = stringResource(Res.string.open_as_audio),
                    onClick = {
                        dispatcher.regularFile = null
                        dispatcher.viewModel.showAudioPreview(file)
                    }
                )
            ),
            onDismiss = { dispatcher.regularFile = null }
        )
    }
}

@Composable
fun JksPk8Dialogs(
    dispatcher: FileActionDispatcher,
    onImportKeystore: (KeystoreInfo) -> Unit
) {
    dispatcher.jksImportPath?.let { path ->
        JksImportDialog(
            sourcePath = path,
            onConfirm = { info ->
                dispatcher.jksImportPath = null
                onImportKeystore(info)
            },
            onDismiss = { dispatcher.jksImportPath = null }
        )
    }

    dispatcher.pk8ImportPath?.let { path ->
        Pk8PemImportDialog(
            pk8Path = path,
            onConfirm = { info ->
                dispatcher.pk8ImportPath = null
                onImportKeystore(info)
            },
            onDismiss = { dispatcher.pk8ImportPath = null }
        )
    }
}
