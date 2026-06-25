package zhiqiu.app.fileobservers.ui.screen.filelist

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.MergeType
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.TextSnippet
import androidx.compose.material.icons.filled.Transform
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.cfg_obfuscate_dex
import fileobserverskm.shared.generated.resources.confirm
import fileobserverskm.shared.generated.resources.dex_action_convert_jar
import fileobserverskm.shared.generated.resources.dex_action_merge
import fileobserverskm.shared.generated.resources.dex_action_viewer
import fileobserverskm.shared.generated.resources.dex_convert_failed
import fileobserverskm.shared.generated.resources.dex_convert_success
import fileobserverskm.shared.generated.resources.dex_converting
import fileobserverskm.shared.generated.resources.open_as_text
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
import zhiqiu.app.fileobservers.core.archive.ArchiveCreateOptions
import zhiqiu.app.fileobservers.core.util.DexParser
import zhiqiu.app.fileobservers.core.util.isAudioFile
import zhiqiu.app.fileobservers.core.util.isEditableTextFile
import zhiqiu.app.fileobservers.core.util.isImageFile
import zhiqiu.app.fileobservers.core.util.isSoFile
import zhiqiu.app.fileobservers.domain.model.FileInfo
import zhiqiu.app.fileobservers.ui.component.ActionGridDialog
import zhiqiu.app.fileobservers.ui.component.ActionItem
import zhiqiu.app.fileobservers.ui.component.JksImportDialog
import zhiqiu.app.fileobservers.ui.component.Pk8PemImportDialog
import zhiqiu.app.fileobservers.ui.screen.dexviewer.DexFileSelectionDialog
import java.io.File

class FileActionDispatcher(
    private val panelIndex: Int,
    private val viewModel: FileManagerViewModel,
    private val onOpenTextFile: (String) -> Unit,
    private val onOpenImageFile: (directoryPath: String, initialIndex: Int) -> Unit,
    private val onOpenDexViewer: (List<String>) -> Unit = {},
    private val onOpenSoFile: (String) -> Unit = {},
    private val onOpenArscFile: (String) -> Unit = {},
    private val onControlFlowObfuscate: (dexFiles: List<String>, apkPath: String?) -> Unit = { _, _ -> },
    private val onRequestDexMerge: (directory: String) -> Unit = {},
) {
    val isSplitZipSelection: Boolean
        get() = viewModel.isSplitZipSelection(panelIndex)

    fun isArchiveFile(path: String): Boolean = viewModel.isPreviewableArchive(path)

    // --- DEX file-level state ---
    var dexActionFile by mutableStateOf<File?>(null)
    var dexFromArchive by mutableStateOf(false)
    var dexDirectoryPath by mutableStateOf("")
    var dexFileSizeMap by mutableStateOf<Map<String, Long>>(emptyMap())
    var showDexSelectionDialog by mutableStateOf(false)
    var isConvertingDex by mutableStateOf(false)
    var dexConvertFile by mutableStateOf<File?>(null)
    var dexConvertResult by mutableStateOf<String?>(null)

    // --- JKS/PK8 state ---
    var jksImportPath by mutableStateOf<String?>(null)
    var pk8ImportPath by mutableStateOf<String?>(null)

    // --- Regular file state ---
    var regularFile by mutableStateOf<FileInfo?>(null)

    fun onFileClick(file: FileInfo) {
        val preview = viewModel.panels.value[panelIndex].archivePreview
        when {
            preview != null && file.isDirectory -> viewModel.openArchiveDirectory(panelIndex, file.path)
            preview != null && !file.isDirectory -> viewModel.openArchiveFile(panelIndex, file) { resolvedFile ->
                openResolvedFile(resolvedFile, archiveEntry = file)
            }
            preview == null && viewModel.isPreviewableArchive(file.path) -> viewModel.previewArchive(panelIndex, file.path)
            file.isDirectory -> viewModel.navigateTo(panelIndex, file.path)
            !file.isDirectory -> openResolvedFile(file)
        }
    }

    private fun openResolvedFile(file: FileInfo, archiveEntry: FileInfo? = null) {
        when {
            viewModel.isPreviewableArchive(file.path) -> viewModel.previewArchive(panelIndex, file.path)
            file.mimeType == "application/vnd.android.package-archive" -> viewModel.loadApkInfo(panelIndex, file.path)
            isJksFile(file) -> onOpenJksFile(file)
            isPk8File(file) -> onOpenPk8File(file)
            isAudioFile(file.mimeType, file.name) -> viewModel.showAudioPreview(file)
            isImageFile(file.mimeType, file.name) -> openImageFile(file, archiveEntry)
            isArscFile(file) -> onOpenArscFile(file.path)
            isXmlFile(file) -> viewModel.openAndroidResourceFile(file)
            isDexFile(file) -> onOpenDexFile(file)
            isSoFile(file.name) -> onOpenSoFile(file.path)
            isEditableTextFile(file.mimeType, file.name) -> onOpenTextFile(file.path)
            archiveEntry != null -> viewModel.showSnackbar("不支持预览此类型文件")
            else -> regularFile = file
        }
    }

    private fun openImageFile(file: FileInfo, archiveEntry: FileInfo?) {
        if (archiveEntry != null) {
            viewModel.prepareArchiveImagePreview(panelIndex, archiveEntry, file) { directoryPath, initialIndex ->
                onOpenImageFile(directoryPath, initialIndex)
            }
            return
        }
        val directoryPath = file.path.substringBeforeLast('/')
        val imageFiles = viewModel.getImageFilesInDirectory(panelIndex, directoryPath)
        val initialIndex = imageFiles.indexOfFirst { it.path == file.path }.coerceAtLeast(0)
        onOpenImageFile(directoryPath, initialIndex)
    }

    private fun onOpenDexFile(file: FileInfo) {
        dexActionFile = File(file.path)
        dexFromArchive = viewModel.panels.value[panelIndex].archivePreview != null
    }

    private fun onOpenJksFile(file: FileInfo) {
        jksImportPath = file.path
    }

    private fun onOpenPk8File(file: FileInfo) {
        pk8ImportPath = file.path
    }

    private fun isXmlFile(file: FileInfo): Boolean = file.name.lowercase().endsWith(".xml")
    private fun isArscFile(file: FileInfo): Boolean = file.name.lowercase().endsWith(".arsc")
    private fun isDexFile(file: FileInfo): Boolean = file.name.lowercase().endsWith(".dex")
    private fun isJksFile(file: FileInfo): Boolean {
        val name = file.name.lowercase()
        return name.endsWith(".jks") || name.endsWith(".keystore") || name.endsWith(".bks")
    }
    private fun isPk8File(file: FileInfo): Boolean = file.name.lowercase().endsWith(".pk8")

    fun onSelectionToggle(path: String) = viewModel.toggleFileSelection(panelIndex, path)
    fun onNavigateUp() = viewModel.navigateUp(panelIndex)
    fun onSwipeSelect(path: String) = viewModel.toggleFileSelectionBySwipe(panelIndex, path)
    fun onDeleteFile(path: String) = viewModel.deleteFile(panelIndex, path)
    fun onRenameFile(path: String, newName: String) = viewModel.renameFile(panelIndex, path, newName)
    fun onCopyFile(path: String) = viewModel.copyFileToOtherPanel(panelIndex, path)
    fun onMoveFile(path: String) = viewModel.moveFileToOtherPanel(panelIndex, path)
    fun onBatchDelete() = viewModel.requestBatchDelete(panelIndex)
    fun onBatchRename(template: String) = viewModel.batchRenameFiles(panelIndex, template)
    fun onBatchCopy() = viewModel.copySelectionToOtherPanel(panelIndex)
    fun onBatchMove() = viewModel.moveSelectionToOtherPanel(panelIndex)
    fun onRefresh() = viewModel.refreshPanel(panelIndex)
    fun onPreviewArchive(path: String) = viewModel.previewArchive(panelIndex, path)
    fun onCompressFile(path: String, options: ArchiveCreateOptions) = viewModel.compressFile(panelIndex, path, options)
    fun onCompressSelection(options: ArchiveCreateOptions) = viewModel.compressSelection(panelIndex, options)
    fun onExtractArchive(path: String, password: String?) = viewModel.extractArchive(panelIndex, path, password)
    fun onExtractSelectedArchive(password: String?) = viewModel.extractSelectedArchive(panelIndex, password)
    fun onDeleteArchiveEntry(path: String) = viewModel.deleteArchiveEntry(panelIndex, path)
    fun onDeleteSelectedArchiveEntries() = viewModel.deleteSelectedArchiveEntries(panelIndex)
    fun onPanelClick() = viewModel.setActivePanel(panelIndex)

    fun onCreateNewFolder() = viewModel.createNewFolder(panelIndex)

    fun onRenameSelected() {
    }

    fun onPropertiesSelected() {
    }

    // --- DEX action dialog ---
    @Composable
    fun DexActionDialog() {
        dexActionFile?.let { file ->
            ActionGridDialog(
                title = file.name,
                columns = 1,
                actions = listOf(
                    ActionItem(
                        icon = Icons.Default.Code,
                        label = stringResource(Res.string.dex_action_viewer),
                        onClick = {
                            if (dexFromArchive) {
                                dexActionFile = null
                                viewModel.extractAllDexFromArchive(panelIndex) { dir, sizeMap ->
                                    dexDirectoryPath = dir
                                    dexFileSizeMap = sizeMap
                                    showDexSelectionDialog = true
                                }
                            } else {
                                dexDirectoryPath = file.parent ?: file.absolutePath
                                dexActionFile = null
                                showDexSelectionDialog = true
                            }
                        }
                    ),
                    ActionItem(
                        icon = Icons.Default.Transform,
                        label = stringResource(Res.string.dex_action_convert_jar),
                        onClick = {
                            dexConvertFile = file
                            dexActionFile = null
                            isConvertingDex = true
                        }
                    ),
                    ActionItem(
                        icon = Icons.Default.MergeType,
                        label = stringResource(Res.string.dex_action_merge),
                        onClick = {
                            dexActionFile = null
                            onRequestDexMerge(file.parent ?: file.absolutePath)
                        }
                    ),
                    ActionItem(
                        icon = Icons.Default.Shield,
                        label = stringResource(Res.string.cfg_obfuscate_dex),
                        onClick = {
                            dexActionFile = null
                            onControlFlowObfuscate(listOf(file.absolutePath), null)
                        }
                    )
                ),
                onDismiss = { dexActionFile = null }
            )
        }

        if (showDexSelectionDialog) {
            DexFileSelectionDialog(
                directoryPath = dexDirectoryPath,
                fileSizeMap = dexFileSizeMap,
                onDismiss = { showDexSelectionDialog = false },
                onConfirm = { files ->
                    showDexSelectionDialog = false
                    onOpenDexViewer(files)
                }
            )
        }

        if (isConvertingDex) {
            val file = dexConvertFile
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
                            dexConvertResult = successTemplate.format(it)
                        }.onFailure {
                            dexConvertResult = failedTemplate.format(it.message)
                        }
                    }
                    isConvertingDex = false
                }
            }
            AlertDialog(
                onDismissRequest = {},
                confirmButton = {},
                text = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator()
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(stringResource(Res.string.dex_converting))
                    }
                }
            )
        }

        dexConvertResult?.let { result ->
            AlertDialog(
                onDismissRequest = { dexConvertResult = null },
                confirmButton = {
                    TextButton(onClick = { dexConvertResult = null }) {
                        Text(stringResource(Res.string.confirm))
                    }
                },
                text = { Text(result) }
            )
        }
    }

    // --- Regular file action dialog ---
    @Composable
    fun RegularFileActionDialog() {
        regularFile?.let { file ->
            ActionGridDialog(
                title = file.name,
                columns = 2,
                actions = listOf(
                    ActionItem(
                        icon = Icons.Default.TextSnippet,
                        label = stringResource(Res.string.open_as_text),
                        onClick = {
                            regularFile = null
                            onOpenTextFile(file.path)
                        }
                    )
                ),
                onDismiss = { regularFile = null }
            )
        }
    }

    // --- JKS/PK8 dialogs ---
    @Composable
    fun JksPk8Dialogs(
        onImportKeystore: (zhiqiu.app.fileobservers.data.KeystoreInfo) -> Unit
    ) {
        jksImportPath?.let { path ->
            JksImportDialog(
                sourcePath = path,
                onConfirm = { info ->
                    jksImportPath = null
                    onImportKeystore(info)
                },
                onDismiss = { jksImportPath = null }
            )
        }

        pk8ImportPath?.let { path ->
            Pk8PemImportDialog(
                pk8Path = path,
                onConfirm = { info ->
                    pk8ImportPath = null
                    onImportKeystore(info)
                },
                onDismiss = { pk8ImportPath = null }
            )
        }
    }
}