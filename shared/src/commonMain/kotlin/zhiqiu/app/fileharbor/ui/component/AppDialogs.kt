package zhiqiu.app.fileharbor.ui.component
import zhiqiu.applewidgets.kmp.theme.LocalContentColor

import fileharbor.shared.generated.resources.Res
import fileharbor.shared.generated.resources.archive_password_optional
import fileharbor.shared.generated.resources.archive_split_size_mb
import fileharbor.shared.generated.resources.batch_rename_hint
import fileharbor.shared.generated.resources.batch_rename_preview
import fileharbor.shared.generated.resources.apk_data_path
import fileharbor.shared.generated.resources.apk_details_title
import fileharbor.shared.generated.resources.apk_extractor_extract
import fileharbor.shared.generated.resources.apk_features
import fileharbor.shared.generated.resources.apk_decompile
import fileharbor.shared.generated.resources.apk_decompile_desc
import fileharbor.shared.generated.resources.apk_install
import fileharbor.shared.generated.resources.apk_install_path
import fileharbor.shared.generated.resources.apk_min_sdk
import fileharbor.shared.generated.resources.apk_package
import fileharbor.shared.generated.resources.apk_sign_action
import fileharbor.shared.generated.resources.apk_signature_details_title
import fileharbor.shared.generated.resources.apk_signature_scheme
import fileharbor.shared.generated.resources.apk_signature_scheme_none
import fileharbor.shared.generated.resources.apk_signature_cert_index
import fileharbor.shared.generated.resources.apk_signature_cert_issuer
import fileharbor.shared.generated.resources.apk_signature_cert_sha256
import fileharbor.shared.generated.resources.apk_signature_cert_subject
import fileharbor.shared.generated.resources.apk_signature_cert_valid_from
import fileharbor.shared.generated.resources.apk_signature_cert_valid_until
import fileharbor.shared.generated.resources.apk_signature_signed
import fileharbor.shared.generated.resources.apk_signature_status
import fileharbor.shared.generated.resources.apk_signature_unsigned
import fileharbor.shared.generated.resources.apk_sign_title
import fileharbor.shared.generated.resources.apk_sign_v1
import fileharbor.shared.generated.resources.apk_sign_v2
import fileharbor.shared.generated.resources.apk_sign_v3
import fileharbor.shared.generated.resources.apk_sign_version_hint
import fileharbor.shared.generated.resources.apk_size
import fileharbor.shared.generated.resources.apk_target_sdk
import fileharbor.shared.generated.resources.apk_version
import fileharbor.shared.generated.resources.apk_view
import fileharbor.shared.generated.resources.archive_compress
import fileharbor.shared.generated.resources.archive_apk_changed_message
import fileharbor.shared.generated.resources.archive_apk_changed_title
import fileharbor.shared.generated.resources.archive_create_backup
import fileharbor.shared.generated.resources.archive_discard_exit
import fileharbor.shared.generated.resources.archive_resign_exit
import fileharbor.shared.generated.resources.archive_save_only_exit
import fileharbor.shared.generated.resources.archive_format
import fileharbor.shared.generated.resources.archive_method
import fileharbor.shared.generated.resources.archive_output_name
import fileharbor.shared.generated.resources.archive_password
import fileharbor.shared.generated.resources.archive_progress
import fileharbor.shared.generated.resources.archive_save_exit
import fileharbor.shared.generated.resources.archive_split
import fileharbor.shared.generated.resources.archive_split_by_size
import fileharbor.shared.generated.resources.archive_split_by_count
import fileharbor.shared.generated.resources.archive_split_size
import fileharbor.shared.generated.resources.archive_split_count
import fileharbor.shared.generated.resources.archive_split_mode
import fileharbor.shared.generated.resources.archive_split_preview
import fileharbor.shared.generated.resources.archive_split_calculating
import fileharbor.shared.generated.resources.archive_split_error_min_size
import fileharbor.shared.generated.resources.archive_split_error_max_count
import fileharbor.shared.generated.resources.archive_unsaved_message
import fileharbor.shared.generated.resources.archive_unsaved_title
import fileharbor.shared.generated.resources.archive_use_password
import fileharbor.shared.generated.resources.archive_format_7z
import fileharbor.shared.generated.resources.archive_format_tar
import fileharbor.shared.generated.resources.archive_format_tar_bz2
import fileharbor.shared.generated.resources.archive_format_tar_gz
import fileharbor.shared.generated.resources.archive_format_tar_xz
import fileharbor.shared.generated.resources.archive_format_tar_zst
import fileharbor.shared.generated.resources.archive_format_zip
import fileharbor.shared.generated.resources.archive_7z_bzip2
import fileharbor.shared.generated.resources.archive_7z_deflate
import fileharbor.shared.generated.resources.archive_7z_lzma
import fileharbor.shared.generated.resources.archive_7z_lzma2
import fileharbor.shared.generated.resources.archive_7z_store
import fileharbor.shared.generated.resources.archive_zip_deflate
import fileharbor.shared.generated.resources.archive_zip_store
import fileharbor.shared.generated.resources.archive_zip_zstd
import fileharbor.shared.generated.resources.archive_level_fast
import fileharbor.shared.generated.resources.archive_level_fastest
import fileharbor.shared.generated.resources.archive_level_maximum
import fileharbor.shared.generated.resources.archive_level_normal
import fileharbor.shared.generated.resources.archive_level_ultra
import fileharbor.shared.generated.resources.batch_rename
import fileharbor.shared.generated.resources.batch_rename_more
import fileharbor.shared.generated.resources.cancel
import fileharbor.shared.generated.resources.close
import fileharbor.shared.generated.resources.confirm
import fileharbor.shared.generated.resources.delete
import fileharbor.shared.generated.resources.dex_merge_apk
import fileharbor.shared.generated.resources.dex_merge_desc
import fileharbor.shared.generated.resources.copied_to_clipboard
import fileharbor.shared.generated.resources.file_detail_modified
import fileharbor.shared.generated.resources.file_detail_mount
import fileharbor.shared.generated.resources.file_detail_path
import fileharbor.shared.generated.resources.file_detail_remote_path
import fileharbor.shared.generated.resources.file_detail_permission
import fileharbor.shared.generated.resources.file_detail_permission_apply
import fileharbor.shared.generated.resources.file_detail_permission_edit
import fileharbor.shared.generated.resources.file_detail_permission_execute
import fileharbor.shared.generated.resources.file_detail_permission_failed
import fileharbor.shared.generated.resources.file_detail_permission_group
import fileharbor.shared.generated.resources.file_detail_permission_others
import fileharbor.shared.generated.resources.file_detail_permission_owner
import fileharbor.shared.generated.resources.file_detail_permission_read
import fileharbor.shared.generated.resources.file_detail_permission_saved
import fileharbor.shared.generated.resources.file_detail_permission_write
import fileharbor.shared.generated.resources.file_detail_size
import fileharbor.shared.generated.resources.file_detail_type
import fileharbor.shared.generated.resources.keystore_alias
import fileharbor.shared.generated.resources.keystore_create
import fileharbor.shared.generated.resources.keystore_debug_default
import fileharbor.shared.generated.resources.keystore_delete
import fileharbor.shared.generated.resources.keystore_delete_confirm
import fileharbor.shared.generated.resources.keystore_import
import fileharbor.shared.generated.resources.keystore_import_failed
import fileharbor.shared.generated.resources.keystore_key_password
import fileharbor.shared.generated.resources.keystore_label
import fileharbor.shared.generated.resources.keystore_name
import fileharbor.shared.generated.resources.keystore_none_hint
import fileharbor.shared.generated.resources.keystore_pem_file
import fileharbor.shared.generated.resources.keystore_pk8_file
import fileharbor.shared.generated.resources.keystore_pk8_pem_hint
import fileharbor.shared.generated.resources.keystore_pk8_pem_import
import fileharbor.shared.generated.resources.keystore_pk8_pem_invalid
import fileharbor.shared.generated.resources.keystore_select
import fileharbor.shared.generated.resources.keystore_select_hint
import fileharbor.shared.generated.resources.keystore_status_locked
import fileharbor.shared.generated.resources.hap_details_title
import fileharbor.shared.generated.resources.hap_sign_hint
import fileharbor.shared.generated.resources.keystore_store_password
import fileharbor.shared.generated.resources.file_detail_checksum
import fileharbor.shared.generated.resources.file_detail_checksum_actual
import fileharbor.shared.generated.resources.file_detail_checksum_clear
import fileharbor.shared.generated.resources.file_detail_checksum_compare
import fileharbor.shared.generated.resources.file_detail_checksum_compare_hint
import fileharbor.shared.generated.resources.file_detail_checksum_compare_title
import fileharbor.shared.generated.resources.file_detail_checksum_compute
import fileharbor.shared.generated.resources.file_detail_checksum_expected
import fileharbor.shared.generated.resources.file_detail_checksum_hint
import fileharbor.shared.generated.resources.file_detail_checksum_match
import fileharbor.shared.generated.resources.file_detail_checksum_mismatch
import fileharbor.shared.generated.resources.file_detail_checksum_waiting
import fileharbor.shared.generated.resources.file_detail_computing
import fileharbor.shared.generated.resources.file_detail_copy
import fileharbor.shared.generated.resources.file_detail_click_to_copy
import fileharbor.shared.generated.resources.file_detail_md5
import fileharbor.shared.generated.resources.file_detail_sha256
import fileharbor.shared.generated.resources.file_detail_sha1
import fileharbor.shared.generated.resources.type_folder
import fileharbor.shared.generated.resources.type_unknown
import org.jetbrains.compose.resources.stringResource

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.MergeType
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Replay
import zhiqiu.app.fileharbor.ui.m3.AppIcon
import zhiqiu.app.fileharbor.ui.m3.Checkbox
import zhiqiu.app.fileharbor.ui.m3.FilledIconButton
import zhiqiu.app.fileharbor.ui.m3.FilterChip
import zhiqiu.app.fileharbor.ui.m3.HorizontalDivider
import zhiqiu.app.fileharbor.ui.m3.Icon
import zhiqiu.app.fileharbor.ui.m3.IconButton
import zhiqiu.app.fileharbor.ui.m3.IconButtonDefaults
import zhiqiu.app.fileharbor.ui.m3.LinearProgressIndicator
import zhiqiu.app.fileharbor.ui.m3.MaterialTheme
import zhiqiu.app.fileharbor.ui.m3.OutlinedButton
import zhiqiu.app.fileharbor.ui.m3.Slider
import zhiqiu.app.fileharbor.ui.m3.SliderDefaults
import zhiqiu.app.fileharbor.ui.basic.Surface
import zhiqiu.app.fileharbor.ui.m3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.file.Files
import java.nio.file.attribute.PosixFilePermission
import java.util.UUID
import zhiqiu.app.fileharbor.getHomeDir
import zhiqiu.app.fileharbor.getPlatform
import zhiqiu.app.fileharbor.core.util.formatDateTimeWithSeconds
import zhiqiu.app.fileharbor.core.util.FtpPathUtils
import zhiqiu.app.fileharbor.core.util.HashUtil
import zhiqiu.app.fileharbor.core.archive.ArchiveCreateOptions
import zhiqiu.app.fileharbor.core.util.ApkSignatureDetails
import zhiqiu.app.fileharbor.core.util.ApkSigner
import zhiqiu.app.fileharbor.core.util.formatFileSize
import zhiqiu.app.fileharbor.data.KeystoreInfo
import zhiqiu.app.fileharbor.data.KeystoreType
import zhiqiu.app.fileharbor.ui.screen.lan.components.rememberFilePickerLauncher
import zhiqiu.app.fileharbor.core.archive.ArchiveFormat
import zhiqiu.app.fileharbor.core.archive.CompressionLevel
import zhiqiu.app.fileharbor.core.archive.SevenZCompressionMethod
import zhiqiu.app.fileharbor.core.archive.ArchiveManager
import zhiqiu.app.fileharbor.core.archive.SplitMode
import zhiqiu.app.fileharbor.core.archive.ZipCompressionMethod
import zhiqiu.app.fileharbor.core.media.createAudioPlayer
import zhiqiu.app.fileharbor.domain.model.FileInfo
import zhiqiu.applewidgets.kmp.oink.basic.OinkCheckbox
import zhiqiu.applewidgets.kmp.oink.basic.OinkText
import zhiqiu.applewidgets.kmp.oink.theme.OinkShape
import zhiqiu.applewidgets.kmp.oink.theme.OinkRadii
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import zhiqiu.applewidgets.kmp.oink.theme.OinkMetrics
import zhiqiu.app.fileharbor.ui.component.liquidglass.LiquidGlassDropdownMenu
import zhiqiu.app.fileharbor.ui.component.liquidglass.LiquidGlassDropdownMenuItem
import zhiqiu.applewidgets.kmp.overlay.DialogActions

@Composable
fun ActionGridDialog(
    title: String,
    actions: List<ActionItem>,
    columns: Int = 2,
    onDismiss: () -> Unit
) {
    ActionMenuDialog(
        title = title,
        actions = actions,
        maxColumns = columns,
        onDismiss = onDismiss,
    )
}

data class ActionItem(
    val icon: ImageVector,
    val label: String,
    val testTag: String? = null,
    val destructive: Boolean = false,
    val enabled: Boolean = true,
    val onClick: () -> Unit
)

@Composable
private fun ActionRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        color = Color.Transparent,
        shape = MaterialTheme.shapes.small
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppIcon(
                imageVector = icon,
                contentDescription = label,
                tint = OinkTheme.colors.text2,
                size = 22.dp
            )
            Spacer(modifier = Modifier.width(14.dp))
            BasicText(
                text = label,
                style = OinkTheme.textStyles.bodyLarge.copy(color = OinkTheme.colors.text)
            )
        }
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    isDestructive: Boolean = false
) {
    AppDialog(
        onDismiss = onDismiss,
        scrollContent = true,
        title = { DialogTitle(title) },
        buttons = {
            DialogTextButton(label = stringResource(Res.string.cancel), onClick = onDismiss)
            if (isDestructive) {
                DialogTextButton(label = confirmLabel, onClick = onConfirm, isDestructive = true)
            } else {
                DialogPrimaryButton(label = confirmLabel, onClick = onConfirm)
            }
        }
    ) {
        BasicText(
            text = message,
            style = OinkTheme.textStyles.body.copy(color = OinkTheme.colors.text2)
        )
    }
}

@Composable
fun BatchRenameDialog(
    fileNames: List<String>,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var template by remember { mutableStateOf("{S}_{Index}.{P}") }

    val preview = remember(template, fileNames) {
        fileNames.take(5).mapIndexed { index, name ->
            val dotIndex = name.lastIndexOf('.')
            val stem = if (dotIndex > 0) name.substring(0, dotIndex) else name
            val ext = if (dotIndex > 0) name.substring(dotIndex + 1) else ""
            val newName = template
                .replace("{S}", stem)
                .replace("{Index}", (index + 1).toString())
                .replace("{P}", ext)
            "$name → $newName"
        }
    }

    AppDialog(
        onDismiss = onDismiss,
        title = { DialogTitle(stringResource(Res.string.batch_rename)) },
        contextLine = "${fileNames.size} 个文件",
        buttons = {
            DialogTextButton(label = stringResource(Res.string.cancel), onClick = onDismiss)
            Spacer(modifier = Modifier.width(8.dp))
            DialogTextButton(label = stringResource(Res.string.confirm), onClick = { onConfirm(template) }, enabled = template.isNotBlank())
        }
    ) {
        BasicText(
            text = stringResource(Res.string.batch_rename_hint),
            style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text2)
        )
        Spacer(modifier = Modifier.height(12.dp))
        DialogInputField(value = template, onValueChange = { template = it }, label = "")
        Spacer(modifier = Modifier.height(12.dp))
        BasicText(
            text = stringResource(Res.string.batch_rename_preview),
            style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text2)
        )
        preview.forEach { p ->
            BasicText(
                text = p,
                style = OinkTheme.textStyles.caption.copy(color = LocalContentColor.current),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (fileNames.size > 5) {
            BasicText(
                text = stringResource(Res.string.batch_rename_more, fileNames.size - 5),
                style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text2)
            )
        }
    }
}

// ---------- 压缩选项的本地化显示名 ----------

@Composable
private fun ArchiveFormat.formatLabel(): String = stringResource(
    when (this) {
        ArchiveFormat.ZIP -> Res.string.archive_format_zip
        ArchiveFormat.SEVEN_Z -> Res.string.archive_format_7z
        ArchiveFormat.TAR -> Res.string.archive_format_tar
        ArchiveFormat.TAR_GZ -> Res.string.archive_format_tar_gz
        ArchiveFormat.TAR_BZ2 -> Res.string.archive_format_tar_bz2
        ArchiveFormat.TAR_XZ -> Res.string.archive_format_tar_xz
        ArchiveFormat.TAR_ZST -> Res.string.archive_format_tar_zst
    }
)

@Composable
private fun ZipCompressionMethod.methodLabel(): String = stringResource(
    when (this) {
        ZipCompressionMethod.ZSTD -> Res.string.archive_zip_zstd
        ZipCompressionMethod.DEFLATE -> Res.string.archive_zip_deflate
        ZipCompressionMethod.STORE -> Res.string.archive_zip_store
    }
)

@Composable
private fun SevenZCompressionMethod.methodLabel(): String = stringResource(
    when (this) {
        SevenZCompressionMethod.LZMA2 -> Res.string.archive_7z_lzma2
        SevenZCompressionMethod.LZMA -> Res.string.archive_7z_lzma
        SevenZCompressionMethod.DEFLATE -> Res.string.archive_7z_deflate
        SevenZCompressionMethod.BZIP2 -> Res.string.archive_7z_bzip2
        SevenZCompressionMethod.STORE -> Res.string.archive_7z_store
    }
)

@Composable
private fun CompressionLevel.levelLabel(): String = stringResource(
    when (this) {
        CompressionLevel.FASTEST -> Res.string.archive_level_fastest
        CompressionLevel.FAST -> Res.string.archive_level_fast
        CompressionLevel.NORMAL -> Res.string.archive_level_normal
        CompressionLevel.MAXIMUM -> Res.string.archive_level_maximum
        CompressionLevel.ULTRA -> Res.string.archive_level_ultra
    }
)

@Composable
internal fun ArchiveOptionsDialog(
    title: String,
    defaultName: String,
    onConfirm: (ArchiveCreateOptions) -> Unit,
    onDismiss: () -> Unit,
    sourceTotalBytes: Long? = null
) {
    var outputName by remember(defaultName) { mutableStateOf(defaultName) }
    var format by remember { mutableStateOf(ArchiveFormat.ZIP) }
    var zipMethod by remember { mutableStateOf(ZipCompressionMethod.ZSTD) }
    var sevenZMethod by remember { mutableStateOf(SevenZCompressionMethod.LZMA2) }
    var compressionLevel by remember { mutableStateOf(CompressionLevel.NORMAL) }
    var usePassword by remember { mutableStateOf(false) }
    var password by remember { mutableStateOf("") }
    var splitArchive by remember { mutableStateOf(false) }
    var splitMode by remember { mutableStateOf(SplitMode.BY_SIZE) }
    var splitInGb by remember { mutableStateOf(false) }
    var splitSizeInput by remember { mutableStateOf("100") }
    var splitCountStr by remember { mutableStateOf("2") }

    val MB = 1024L * 1024L
    val GB = 1024L * MB
    val splitValueNum = splitSizeInput.toLongOrNull() ?: 0L
    val splitSizeBytes =
        ((if (splitInGb) splitValueNum * GB else splitValueNum * MB)).coerceAtLeast(ArchiveManager.MIN_SPLIT_SIZE_BYTES)
    val splitCountNum = splitCountStr.toIntOrNull() ?: 0

    val splitBySizeLabel = stringResource(Res.string.archive_split_by_size)
    val splitByCountLabel = stringResource(Res.string.archive_split_by_count)
    val splitModeLabels = mapOf(SplitMode.BY_SIZE to splitBySizeLabel, SplitMode.BY_COUNT to splitByCountLabel)

    val splitValid = !splitArchive || run {
        when (splitMode) {
            SplitMode.BY_SIZE -> splitSizeBytes >= ArchiveManager.MIN_SPLIT_SIZE_BYTES
            SplitMode.BY_COUNT -> {
                val perVolume = if (splitCountNum > 0) sourceTotalBytes?.let { it / splitCountNum } else null
                splitCountNum in 2..ArchiveManager.MAX_SPLIT_COUNT &&
                    (perVolume?.let { it >= ArchiveManager.MIN_SPLIT_SIZE_BYTES } ?: true)
            }
            else -> true
        }
    }

    val splitError = if (splitArchive) {
        when (splitMode) {
            SplitMode.BY_SIZE -> if (splitSizeBytes < ArchiveManager.MIN_SPLIT_SIZE_BYTES) {
                stringResource(Res.string.archive_split_error_min_size)
            } else null
            SplitMode.BY_COUNT -> when {
                splitCountNum > ArchiveManager.MAX_SPLIT_COUNT -> stringResource(Res.string.archive_split_error_max_count)
                splitCountNum < 2 -> stringResource(Res.string.archive_split_error_max_count)
                sourceTotalBytes != null && splitCountNum > 0 &&
                    (sourceTotalBytes / splitCountNum) < ArchiveManager.MIN_SPLIT_SIZE_BYTES ->
                    stringResource(Res.string.archive_split_error_min_size)
                else -> null
            }
            else -> null
        }
    } else null

    LaunchedEffect(format) {
        val current = outputName.trim()
        if (current.isNotEmpty()) {
            val withoutExt = ArchiveFormat.entries
                .sortedByDescending { it.ext.length }
                .fold(current) { name, f -> if (name.endsWith(".${f.ext}", ignoreCase = true)) name.dropLast(".${f.ext}".length) else name }
            outputName = "$withoutExt.${format.ext}"
        }
    }

    AppDialog(
        onDismiss = onDismiss,
        title = { DialogTitle(title) },
        buttons = {
            DialogTextButton(label = stringResource(Res.string.cancel), onClick = onDismiss)
            Spacer(modifier = Modifier.width(8.dp))
            DialogPrimaryButton(
                label = stringResource(Res.string.confirm),
                onClick = {
                    onConfirm(
                        ArchiveCreateOptions(
                            outputName = outputName.trim(),
                            format = format,
                            zipMethod = zipMethod,
                            sevenZMethod = sevenZMethod,
                            compressionLevel = compressionLevel,
                            password = password.takeIf { usePassword },
                            splitArchive = splitArchive,
                            splitSizeBytes = splitSizeBytes,
                            splitMode = if (splitArchive) splitMode else SplitMode.NONE,
                            splitCount = splitCountStr.toIntOrNull() ?: 0
                        )
                    )
                },
                enabled = outputName.isNotBlank() && (!usePassword || password.isNotBlank()) && splitValid
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            DialogInputField(
                value = outputName,
                onValueChange = { outputName = it },
                label = stringResource(Res.string.archive_output_name)
            )

            DialogSegmentedField(
                value = format,
                values = ArchiveFormat.entries,
                label = stringResource(Res.string.archive_format),
                displayName = { it.formatLabel() },
                onSelect = { format = it }
            )

            if (format == ArchiveFormat.ZIP || format == ArchiveFormat.SEVEN_Z) {
                when (format) {
                    ArchiveFormat.ZIP -> DialogSegmentedField(
                        value = zipMethod,
                        values = ZipCompressionMethod.entries,
                        label = stringResource(Res.string.archive_method),
                        displayName = { it.methodLabel() },
                        onSelect = { zipMethod = it }
                    )
                    ArchiveFormat.SEVEN_Z -> DialogSegmentedField(
                        value = sevenZMethod,
                        values = SevenZCompressionMethod.entries,
                        label = stringResource(Res.string.archive_method),
                        displayName = { it.methodLabel() },
                        onSelect = { sevenZMethod = it }
                    )
                    else -> {}
                }
            }

            if (format != ArchiveFormat.TAR || zipMethod != ZipCompressionMethod.STORE) {
                DialogSegmentedField(
                    value = compressionLevel,
                    values = CompressionLevel.entries,
                    label = stringResource(Res.string.archive_compress),
                    displayName = { it.levelLabel() },
                    onSelect = { compressionLevel = it }
                )
            }

            HorizontalDivider(modifier = Modifier.padding(top = 4.dp))

            DialogCheckboxRow(
                checked = usePassword,
                onCheckedChange = { usePassword = it },
                label = stringResource(Res.string.archive_use_password)
            )
            AnimatedVisibility(visible = usePassword) {
                DialogInputField(
                    value = password,
                    onValueChange = { password = it },
                    label = stringResource(Res.string.archive_password)
                )
            }

            if (format == ArchiveFormat.ZIP || format == ArchiveFormat.SEVEN_Z) {
                DialogCheckboxRow(
                    checked = splitArchive,
                    onCheckedChange = { splitArchive = it },
                    label = stringResource(Res.string.archive_split)
                )
                AnimatedVisibility(visible = splitArchive) {
                    Column(
                        modifier = Modifier.padding(start = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        DialogSegmentedField(
                            value = splitMode,
                            values = listOf(SplitMode.BY_SIZE, SplitMode.BY_COUNT),
                            label = stringResource(Res.string.archive_split_mode),
                            displayName = { splitModeLabels[it] ?: it.name },
                            onSelect = { splitMode = it }
                        )

                        when (splitMode) {
                            SplitMode.BY_SIZE -> {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    DialogInputField(
                                        value = splitSizeInput,
                                        onValueChange = { splitSizeInput = it.filter(Char::isDigit) },
                                        label = stringResource(Res.string.archive_split_size)
                                    )
                                    DialogSegmentedField(
                                        value = if (splitInGb) "GB" else "MB",
                                        values = listOf("MB", "GB"),
                                        label = "",
                                        displayName = { it },
                                        onSelect = { splitInGb = it == "GB" }
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(
                                        selected = splitSizeInput == "100" && !splitInGb,
                                        onClick = { splitSizeInput = "100"; splitInGb = false },
                                        label = { BasicText(
                                            text = "100 MB",
                                            style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                                        ) }
                                    )
                                    FilterChip(
                                        selected = splitSizeInput == "1" && splitInGb,
                                        onClick = { splitSizeInput = "1"; splitInGb = true },
                                        label = { BasicText(
                                            text = "1 GB",
                                            style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                                        ) }
                                    )
                                    FilterChip(
                                        selected = splitSizeInput == "4" && splitInGb,
                                        onClick = { splitSizeInput = "4"; splitInGb = true },
                                        label = { BasicText(
                                            text = "4 GB (FAT32)",
                                            style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                                        ) }
                                    )
                                }
                            }
                            SplitMode.BY_COUNT -> {
                                DialogInputField(
                                    value = splitCountStr,
                                    onValueChange = { splitCountStr = it.filter(Char::isDigit) },
                                    label = stringResource(Res.string.archive_split_count)
                                )
                            }
                            else -> {}
                        }

                        splitError?.let {
                            BasicText(
                                text = it,
                                style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.danger)
                            )
                        }

                        val preview = if (sourceTotalBytes != null) {
                            if (splitMode == SplitMode.BY_SIZE) {
                                val n = ((sourceTotalBytes + splitSizeBytes - 1) / splitSizeBytes).toInt()
                                stringResource(Res.string.archive_split_preview, n, splitSizeBytes.formatFileSize())
                            } else {
                                val c = splitCountNum.coerceAtLeast(2)
                                stringResource(Res.string.archive_split_preview, c, (sourceTotalBytes / c).formatFileSize())
                            }
                        } else {
                            stringResource(Res.string.archive_split_calculating)
                        }
                        BasicText(
                            text = preview,
                            style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text2)
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun ArchivePasswordDialog(
    title: String,
    onConfirm: (String?) -> Unit,
    onDismiss: () -> Unit
) {
    var password by remember { mutableStateOf("") }

    AppDialog(
        onDismiss = onDismiss,
        title = { DialogTitle(title) },
        buttons = {
            DialogTextButton(label = stringResource(Res.string.cancel), onClick = onDismiss)
            Spacer(modifier = Modifier.width(8.dp))
            DialogPrimaryButton(label = stringResource(Res.string.confirm), onClick = { onConfirm(password.ifBlank { null }) })
        }
    ) {
        DialogInputField(
            value = password,
            onValueChange = { password = it },
            label = stringResource(Res.string.archive_password_optional)
        )
    }
}

@Composable
internal fun ArchiveTaskDialog(
    title: String,
    progress: Int,
    onCancel: () -> Unit
) {
    AppDialog(
        onDismiss = {},
        title = { DialogTitle(title) },
        buttons = {
            DialogTextButton(label = stringResource(Res.string.cancel), onClick = onCancel)
        }
    ) {
        LinearProgressIndicator(
            progress = { progress / 100f },
            modifier = Modifier.fillMaxWidth()
        )
        BasicText(
            text = stringResource(Res.string.archive_progress, progress),
            modifier = Modifier.padding(top = 8.dp),
            style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
        )
    }
}

@Composable
internal fun FileDetailDialog(
    fileInfo: FileInfo,
    onDismiss: () -> Unit
) {
    val file = remember(fileInfo.path) { File(fileInfo.path) }
    val clipboardManager = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val isFtp = FtpPathUtils.isFtpPath(fileInfo.path)
    val toastState = AppToast.state

    val strPathLabel = stringResource(Res.string.file_detail_path)
    val strTypeLabel = stringResource(Res.string.file_detail_type)
    val strSizeLabel = stringResource(Res.string.file_detail_size)
    val strModifiedLabel = stringResource(Res.string.file_detail_modified)
    val strPermissionLabel = stringResource(Res.string.file_detail_permission)
    val strPermissionEditHint = stringResource(Res.string.file_detail_permission_edit)
    val strPermissionSaved = stringResource(Res.string.file_detail_permission_saved)
    val strPermissionFailed = stringResource(Res.string.file_detail_permission_failed)
    val strMd5Label = stringResource(Res.string.file_detail_md5)
    val strSha256Label = stringResource(Res.string.file_detail_sha256)
    val strSha1Label = stringResource(Res.string.file_detail_sha1)
    val strComputing = stringResource(Res.string.file_detail_computing)
    val strChecksumLabel = stringResource(Res.string.file_detail_checksum)
    val strChecksumCompute = stringResource(Res.string.file_detail_checksum_compute)
    val strChecksumHint = stringResource(Res.string.file_detail_checksum_hint)
    val strClickToCopy = stringResource(Res.string.file_detail_click_to_copy)
    val strCopy = stringResource(Res.string.file_detail_copy)
    val strCompare = stringResource(Res.string.file_detail_checksum_compare)
    val strMatch = stringResource(Res.string.file_detail_checksum_match)
    val strMismatch = stringResource(Res.string.file_detail_checksum_mismatch)
    val strWaiting = stringResource(Res.string.file_detail_checksum_waiting)
    val strCopied = stringResource(Res.string.copied_to_clipboard)
    val strClose = stringResource(Res.string.close)

    // 目录总大小：异步计算。LaunchedEffect 在对话框销毁时自动取消，不会泄漏；
    // key 用 path，文件切换时旧结果不会残留（无脏数据）。
    var folderSize by remember(fileInfo.path) { mutableStateOf<Long?>(null) }
    LaunchedEffect(fileInfo.path) {
        if (fileInfo.isDirectory && !isFtp && file.exists()) {
            folderSize = withContext(Dispatchers.IO) {
                runCatching {
                    file.walkTopDown().filter { it.isFile }.sumOf { it.length() }
                }.getOrNull()
            }
        }
    }

    // 三种摘要（普通文件）：点击后各自独立计算，哪项先算完就先显示哪项；每项可单独输入期望值对比。
    var md5Hash by remember(fileInfo.path) { mutableStateOf<String?>(null) }
    var sha256Hash by remember(fileInfo.path) { mutableStateOf<String?>(null) }
    var sha1Hash by remember(fileInfo.path) { mutableStateOf<String?>(null) }
    var computingAlgorithms by remember(fileInfo.path) { mutableStateOf(emptySet<HashAlgorithm>()) }
    var hashesStarted by remember(fileInfo.path) { mutableStateOf(false) }
    var compareAlgorithm by remember(fileInfo.path) { mutableStateOf<HashAlgorithm?>(null) }
    var expectedByAlgorithm by remember(fileInfo.path) {
        mutableStateOf(emptyMap<HashAlgorithm, String>())
    }

    var permissionBits by remember(fileInfo.path) { mutableStateOf(loadPermissionBits(file)) }
    var editingPermissions by remember(fileInfo.path) { mutableStateOf(false) }
    var applyingPermissions by remember(fileInfo.path) { mutableStateOf(false) }

    fun copyToClipboard(text: String) {
        clipboardManager.setText(AnnotatedString(text))
        toastState.show(strCopied)
    }

    fun hashValue(algorithm: HashAlgorithm): String? =
            when (algorithm) {
                HashAlgorithm.MD5 -> md5Hash
                HashAlgorithm.SHA256 -> sha256Hash
                HashAlgorithm.SHA1 -> sha1Hash
            }

    fun computeHash(algorithm: HashAlgorithm) {
        if (algorithm in computingAlgorithms || hashValue(algorithm) != null) return
        computingAlgorithms = computingAlgorithms + algorithm
        scope.launch(Dispatchers.IO) {
            // 结果必须在 IO 协程内直接写回：快照状态本身线程安全，
            // 而 withContext(Dispatchers.Main) 一旦因作用域取消或 Main 派发失败中断，
            // computingAlgorithms 就永远清不掉，界面会一直停在「计算中…」。
            try {
                val result =
                        runCatching {
                                    when (algorithm) {
                                        HashAlgorithm.MD5 -> HashUtil.md5File(fileInfo.path)
                                        HashAlgorithm.SHA256 -> HashUtil.sha256File(fileInfo.path)
                                        HashAlgorithm.SHA1 -> HashUtil.sha1File(fileInfo.path)
                                    }
                                }
                                .getOrNull()
                when (algorithm) {
                    HashAlgorithm.MD5 -> md5Hash = result
                    HashAlgorithm.SHA256 -> sha256Hash = result
                    HashAlgorithm.SHA1 -> sha1Hash = result
                }
            } finally {
                // 取消或异常也必须清掉「计算中」，否则该行永久卡住。
                computingAlgorithms = computingAlgorithms - algorithm
            }
        }
    }

    fun computeHashes() {
        hashesStarted = true
        listOf(HashAlgorithm.MD5, HashAlgorithm.SHA256, HashAlgorithm.SHA1)
                .forEach { computeHash(it) }
    }

    fun applyPermissions() {
        if (applyingPermissions) return
        applyingPermissions = true
        scope.launch(Dispatchers.IO) {
            val ok = setPermissionBits(file, permissionBits)
            withContext(Dispatchers.Main) {
                applyingPermissions = false
                if (ok) {
                    permissionBits = loadPermissionBits(file)
                    editingPermissions = false
                    toastState.show(strPermissionSaved)
                } else {
                    toastState.show(strPermissionFailed)
                }
            }
        }
    }

    AppDialog(
        onDismiss = onDismiss,
        title = { DialogTitle(fileInfo.name) },
        buttons = {
            DialogTextButton(label = strClose, onClick = onDismiss)
        }
    ) {
        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
            DetailRow(
                label = strPathLabel,
                value = fileInfo.path,
                selectable = true,
                onClick = { copyToClipboard(fileInfo.path) }
            )
            BasicText(
                text = strClickToCopy,
                modifier = Modifier.padding(start = 96.dp, bottom = 4.dp),
                style = OinkTheme.textStyles.micro.copy(color = OinkTheme.colors.text2)
            )
            DetailRow(
                label = strTypeLabel,
                value = if (fileInfo.isDirectory) stringResource(Res.string.type_folder)
                else fileInfo.mimeType.ifBlank { stringResource(Res.string.type_unknown) }
            )
            val sizeValue = when {
                isFtp -> fileInfo.size.formatFileSize()
                fileInfo.isDirectory -> folderSize?.formatFileSize() ?: strComputing
                else -> fileInfo.size.formatFileSize()
            }
            DetailRow(label = strSizeLabel, value = sizeValue)
            if (isFtp) {
                DetailRow(
                    label = stringResource(Res.string.file_detail_mount),
                    value = FtpPathUtils.getProtocol(fileInfo.path)?.uppercase() ?: "REMOTE"
                )
                DetailRow(
                    label = stringResource(Res.string.file_detail_remote_path),
                    value = FtpPathUtils.getRemotePath(fileInfo.path),
                    selectable = true,
                    onClick = { copyToClipboard(FtpPathUtils.getRemotePath(fileInfo.path)) }
                )
            }
            DetailRow(
                label = strModifiedLabel,
                value = fileInfo.lastModified.formatDateTimeWithSeconds()
            )
            if (!isFtp && file.exists()) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        DetailRow(
                            label = strPermissionLabel,
                            value = formatPermissionBits(permissionBits),
                        )
                    }
                    TextButton(onClick = { editingPermissions = true }) {
                        BasicText(
                            text = strPermissionEditHint,
                            style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.accentText),
                        )
                    }
                }
            }
            if (!fileInfo.isDirectory && !isFtp) {
                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(12.dp))
                OinkText(
                    text = strChecksumLabel,
                    style = OinkTheme.textStyles.caption.copy(fontWeight = FontWeight.SemiBold),
                    color = OinkTheme.colors.text2,
                )
                Spacer(modifier = Modifier.height(4.dp))
                OinkText(
                    text = strChecksumHint,
                    style = OinkTheme.textStyles.micro,
                    color = OinkTheme.colors.text2,
                )
                Spacer(modifier = Modifier.height(8.dp))
                if (!hashesStarted) {
                    TextButton(onClick = { computeHashes() }) {
                        BasicText(
                            text = strChecksumCompute,
                            style = OinkTheme.textStyles.body.copy(color = OinkTheme.colors.accentText),
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            HashAlgorithm.MD5 to strMd5Label,
                            HashAlgorithm.SHA256 to strSha256Label,
                            HashAlgorithm.SHA1 to strSha1Label,
                        ).forEach { (algorithm, label) ->
                            val value = hashValue(algorithm)
                            ChecksumRow(
                                label = label,
                                value = value ?: if (algorithm in computingAlgorithms) strComputing else "",
                                expected = expectedByAlgorithm[algorithm].orEmpty(),
                                enabled = value != null,
                                copyLabel = strCopy,
                                compareLabel = strCompare,
                                matchLabel = strMatch,
                                mismatchLabel = strMismatch,
                                onCopy = { value?.let(::copyToClipboard) },
                                onCompare = { compareAlgorithm = algorithm },
                            )
                        }
                    }
                }
            }
        }
    }

    val activeAlgorithm = compareAlgorithm
    val activeValue = activeAlgorithm?.let { hashValue(it) }
    if (activeAlgorithm != null && activeValue != null) {
        val activeLabel =
                when (activeAlgorithm) {
                    HashAlgorithm.MD5 -> strMd5Label
                    HashAlgorithm.SHA256 -> strSha256Label
                    HashAlgorithm.SHA1 -> strSha1Label
                }
        HashCompareDialog(
            algorithmLabel = activeLabel,
            actual = activeValue,
            initialValue = expectedByAlgorithm[activeAlgorithm].orEmpty(),
            onValueChange = { value ->
                expectedByAlgorithm = expectedByAlgorithm + (activeAlgorithm to value)
            },
            onDismiss = { compareAlgorithm = null },
        )
    }

    if (editingPermissions && !isFtp && file.exists()) {
        PermissionEditDialog(
            bits = permissionBits,
            applying = applyingPermissions,
            onBitsChange = { permissionBits = it },
            onApply = { applyPermissions() },
            onDismiss = { if (!applyingPermissions) editingPermissions = false },
        )
    }
}

private enum class HashAlgorithm { MD5, SHA256, SHA1 }

@Composable
private fun ChecksumRow(
    label: String,
    value: String,
    enabled: Boolean,
    expected: String,
    copyLabel: String,
    compareLabel: String,
    matchLabel: String,
    mismatchLabel: String,
    onCopy: () -> Unit,
    onCompare: () -> Unit,
) {
    val isMatch = expected.isNotBlank() && expected.trim().equals(value, ignoreCase = true)
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Row(verticalAlignment = Alignment.Top) {
            BasicText(
                text = label,
                modifier = Modifier.width(96.dp),
                style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text2),
            )
            SelectionContainer(modifier = Modifier.weight(1f)) {
                BasicText(
                    text = value,
                    style = OinkTheme.textStyles.body.copy(
                        color = OinkTheme.colors.text,
                        fontFamily = FontFamily.Monospace,
                    ),
                )
            }
        }
        Row(
            modifier = Modifier.padding(start = 96.dp, top = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = onCopy, enabled = enabled) {
                BasicText(
                    text = copyLabel,
                    style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.accentText),
                )
            }
            TextButton(onClick = onCompare, enabled = enabled) {
                BasicText(
                    text = compareLabel,
                    style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.accentText),
                )
            }
            if (enabled && expected.isNotBlank()) {
                Spacer(modifier = Modifier.width(4.dp))
                BasicText(
                    text = if (isMatch) matchLabel else mismatchLabel,
                    style = OinkTheme.textStyles.caption.copy(
                        color = if (isMatch) OinkTheme.colors.successText else OinkTheme.colors.dangerText,
                    ),
                )
            }
        }
    }
}

@Composable
private fun HashCompareDialog(
    algorithmLabel: String,
    actual: String,
    initialValue: String,
    onValueChange: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var input by remember { mutableStateOf(initialValue) }
    val normalized = input.trim()
    val isMatch = normalized.isNotEmpty() && normalized.equals(actual, ignoreCase = true)

    AppDialog(
        onDismiss = onDismiss,
        title = {
            DialogTitle(stringResource(Res.string.file_detail_checksum_compare_title, algorithmLabel))
        },
        buttons = {
            DialogTextButton(
                label = stringResource(Res.string.file_detail_checksum_clear),
                onClick = {
                    input = ""
                    onValueChange("")
                },
            )
            DialogPrimaryButton(label = stringResource(Res.string.close), onClick = onDismiss)
        },
        maxWidth = 480.dp,
    ) {
        DialogOutlinedInputField(
            value = input,
            onValueChange = {
                input = it
                onValueChange(it)
            },
            label = stringResource(Res.string.file_detail_checksum_expected),
        )
        Spacer(modifier = Modifier.height(12.dp))
        val statusText = when {
            normalized.isEmpty() -> stringResource(Res.string.file_detail_checksum_waiting)
            isMatch -> stringResource(Res.string.file_detail_checksum_match)
            else -> stringResource(Res.string.file_detail_checksum_mismatch)
        }
        val statusColor = when {
            normalized.isEmpty() -> OinkTheme.colors.text2
            isMatch -> OinkTheme.colors.successText
            else -> OinkTheme.colors.dangerText
        }
        OinkText(
            text = statusText,
            style = OinkTheme.textStyles.caption.copy(
                color = statusColor,
                fontWeight = FontWeight.SemiBold,
            ),
        )
        Spacer(modifier = Modifier.height(4.dp))
        OinkText(
            text = stringResource(Res.string.file_detail_checksum_compare_hint),
            style = OinkTheme.textStyles.micro,
            color = OinkTheme.colors.text2,
        )
        Spacer(modifier = Modifier.height(12.dp))
        DetailRow(
            label = stringResource(Res.string.file_detail_checksum_actual),
            value = actual,
            selectable = true,
        )
    }
}

/** 标签-值属性行；selectable 时值可长按选中复制，onClick 时整行可点击复制。 */
@Composable
private fun DetailRow(
    label: String,
    value: String,
    selectable: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.Top
    ) {
        BasicText(
            text = label,
            modifier = Modifier.width(96.dp),
            style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text2)
        )
        if (selectable) {
            SelectionContainer(modifier = Modifier.weight(1f)) {
                BasicText(
                    text = value,
                    style = OinkTheme.textStyles.body.copy(color = OinkTheme.colors.text)
                )
            }
        } else {
            BasicText(
                text = value,
                modifier = Modifier.weight(1f),
                style = OinkTheme.textStyles.body.copy(color = OinkTheme.colors.text)
            )
        }
    }
}

/** 文件权限位：POSIX 九位；不支持时仅 owner 三位（当前用户）。 */
private data class FilePermissionBits(
    val posixSupported: Boolean,
    val ownerR: Boolean,
    val ownerW: Boolean,
    val ownerX: Boolean,
    val groupR: Boolean = false,
    val groupW: Boolean = false,
    val groupX: Boolean = false,
    val othersR: Boolean = false,
    val othersW: Boolean = false,
    val othersX: Boolean = false,
)

private fun loadPermissionBits(file: File): FilePermissionBits {
    val posix = runCatching { Files.getPosixFilePermissions(file.toPath()) }.getOrNull()
    if (posix != null) {
        return FilePermissionBits(
            posixSupported = true,
            ownerR = PosixFilePermission.OWNER_READ in posix,
            ownerW = PosixFilePermission.OWNER_WRITE in posix,
            ownerX = PosixFilePermission.OWNER_EXECUTE in posix,
            groupR = PosixFilePermission.GROUP_READ in posix,
            groupW = PosixFilePermission.GROUP_WRITE in posix,
            groupX = PosixFilePermission.GROUP_EXECUTE in posix,
            othersR = PosixFilePermission.OTHERS_READ in posix,
            othersW = PosixFilePermission.OTHERS_WRITE in posix,
            othersX = PosixFilePermission.OTHERS_EXECUTE in posix,
        )
    }
    return FilePermissionBits(
        posixSupported = false,
        ownerR = file.canRead(),
        ownerW = file.canWrite(),
        ownerX = file.canExecute(),
    )
}

private fun formatPermissionBits(bits: FilePermissionBits): String {
    fun triad(r: Boolean, w: Boolean, x: Boolean): String =
        "${if (r) 'r' else '-'}${if (w) 'w' else '-'}${if (x) 'x' else '-'}"
    fun oct(r: Boolean, w: Boolean, x: Boolean): Int =
        (if (r) 4 else 0) + (if (w) 2 else 0) + (if (x) 1 else 0)
    return if (bits.posixSupported) {
        val sym = triad(bits.ownerR, bits.ownerW, bits.ownerX) +
            triad(bits.groupR, bits.groupW, bits.groupX) +
            triad(bits.othersR, bits.othersW, bits.othersX)
        val mode = "${oct(bits.ownerR, bits.ownerW, bits.ownerX)}" +
            "${oct(bits.groupR, bits.groupW, bits.groupX)}" +
            "${oct(bits.othersR, bits.othersW, bits.othersX)}"
        "$sym ($mode)"
    } else {
        triad(bits.ownerR, bits.ownerW, bits.ownerX)
    }
}

private fun setPermissionBits(file: File, bits: FilePermissionBits): Boolean =
    runCatching {
        if (bits.posixSupported) {
            val set = mutableSetOf<PosixFilePermission>()
            if (bits.ownerR) set += PosixFilePermission.OWNER_READ
            if (bits.ownerW) set += PosixFilePermission.OWNER_WRITE
            if (bits.ownerX) set += PosixFilePermission.OWNER_EXECUTE
            if (bits.groupR) set += PosixFilePermission.GROUP_READ
            if (bits.groupW) set += PosixFilePermission.GROUP_WRITE
            if (bits.groupX) set += PosixFilePermission.GROUP_EXECUTE
            if (bits.othersR) set += PosixFilePermission.OTHERS_READ
            if (bits.othersW) set += PosixFilePermission.OTHERS_WRITE
            if (bits.othersX) set += PosixFilePermission.OTHERS_EXECUTE
            Files.setPosixFilePermissions(file.toPath(), set)
        } else {
            // ownerOnly=false：尽量改到对所有人生效；失败再退回仅当前用户
            val okR = file.setReadable(bits.ownerR, false) || file.setReadable(bits.ownerR)
            val okW = file.setWritable(bits.ownerW, false) || file.setWritable(bits.ownerW)
            val okX = file.setExecutable(bits.ownerX, false) || file.setExecutable(bits.ownerX)
            check(okR && okW && okX)
        }
        true
    }.getOrDefault(false)

@Composable
private fun PermissionEditDialog(
    bits: FilePermissionBits,
    applying: Boolean,
    onBitsChange: (FilePermissionBits) -> Unit,
    onApply: () -> Unit,
    onDismiss: () -> Unit,
) {
    AppDialog(
        onDismiss = onDismiss,
        title = { DialogTitle(stringResource(Res.string.file_detail_permission)) },
        buttons = {
            DialogTextButton(
                label = stringResource(Res.string.cancel),
                onClick = onDismiss,
                enabled = !applying,
            )
            DialogPrimaryButton(
                label = stringResource(Res.string.file_detail_permission_apply),
                onClick = onApply,
                enabled = !applying,
            )
        },
        maxWidth = 480.dp,
    ) {
        PermissionBitsEditor(
            bits = bits,
            applying = applying,
            onBitsChange = onBitsChange,
        )
    }
}

@Composable
private fun PermissionBitsEditor(
    bits: FilePermissionBits,
    applying: Boolean,
    onBitsChange: (FilePermissionBits) -> Unit,
) {
    val ownerLabel = stringResource(Res.string.file_detail_permission_owner)
    val groupLabel = stringResource(Res.string.file_detail_permission_group)
    val othersLabel = stringResource(Res.string.file_detail_permission_others)
    val readLabel = stringResource(Res.string.file_detail_permission_read)
    val writeLabel = stringResource(Res.string.file_detail_permission_write)
    val execLabel = stringResource(Res.string.file_detail_permission_execute)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 8.dp, top = 4.dp, bottom = 8.dp),
    ) {
        PermissionBitRow(
            title = ownerLabel,
            read = bits.ownerR,
            write = bits.ownerW,
            execute = bits.ownerX,
            readLabel = readLabel,
            writeLabel = writeLabel,
            execLabel = execLabel,
            enabled = !applying,
            onRead = { onBitsChange(bits.copy(ownerR = it)) },
            onWrite = { onBitsChange(bits.copy(ownerW = it)) },
            onExecute = { onBitsChange(bits.copy(ownerX = it)) },
        )
        if (bits.posixSupported) {
            PermissionBitRow(
                title = groupLabel,
                read = bits.groupR,
                write = bits.groupW,
                execute = bits.groupX,
                readLabel = readLabel,
                writeLabel = writeLabel,
                execLabel = execLabel,
                enabled = !applying,
                onRead = { onBitsChange(bits.copy(groupR = it)) },
                onWrite = { onBitsChange(bits.copy(groupW = it)) },
                onExecute = { onBitsChange(bits.copy(groupX = it)) },
            )
            PermissionBitRow(
                title = othersLabel,
                read = bits.othersR,
                write = bits.othersW,
                execute = bits.othersX,
                readLabel = readLabel,
                writeLabel = writeLabel,
                execLabel = execLabel,
                enabled = !applying,
                onRead = { onBitsChange(bits.copy(othersR = it)) },
                onWrite = { onBitsChange(bits.copy(othersW = it)) },
                onExecute = { onBitsChange(bits.copy(othersX = it)) },
            )
        }
    }
}

@Composable
private fun PermissionBitRow(
    title: String,
    read: Boolean,
    write: Boolean,
    execute: Boolean,
    readLabel: String,
    writeLabel: String,
    execLabel: String,
    enabled: Boolean,
    onRead: (Boolean) -> Unit,
    onWrite: (Boolean) -> Unit,
    onExecute: (Boolean) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        BasicText(
            text = title,
            style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text2)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PermissionCheck(readLabel, read, enabled, onRead)
            PermissionCheck(writeLabel, write, enabled, onWrite)
            PermissionCheck(execLabel, execute, enabled, onExecute)
        }
    }
}

@Composable
private fun PermissionCheck(
    label: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(end = 8.dp),
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
        )
        BasicText(
            text = label,
            style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text),
            modifier = Modifier.clickable(enabled = enabled) { onCheckedChange(!checked) },
        )
    }
}

@Composable
internal fun ApkInfoDialog(
    apkInfo: zhiqiu.app.fileharbor.core.util.ApkInfo,
    onFeatures: (() -> Unit)? = null,
    onView: () -> Unit,
    onInstall: (() -> Unit)? = null,
    onExtract: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    var showSignatureDetails by remember { mutableStateOf(false) }
    val isAndroid = remember { getPlatform().name.startsWith("Android") }

    AppDialog(
        onDismiss = onDismiss,
        widthFraction = if (isAndroid) 0.92f else 0.60f,
        title = {
            DialogTitle(
                stringResource(
                    if (apkInfo.isHap) Res.string.hap_details_title else Res.string.apk_details_title
                )
            )
        },
        buttons = {
            if (onFeatures != null) {
                DialogOutlinedButton(
                    label = stringResource(Res.string.apk_features),
                    onClick = onFeatures,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            DialogOutlinedButton(
                label = stringResource(Res.string.apk_view),
                onClick = onView,
                modifier = Modifier.weight(1f)
            )
            if (onExtract != null) {
                Spacer(modifier = Modifier.width(8.dp))
                DialogPrimaryButton(
                    label = stringResource(Res.string.apk_extractor_extract),
                    onClick = onExtract,
                    modifier = Modifier.weight(1f)
                )
            }
            if (onInstall != null) {
                Spacer(modifier = Modifier.width(8.dp))
                DialogPrimaryButton(
                    label = stringResource(Res.string.apk_install),
                    onClick = onInstall,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    ) {
        val clipboardManager = LocalClipboardManager.current

        Row(verticalAlignment = Alignment.CenterVertically) {
            apkInfo.icon?.let { imageBitmap ->
                Image(
                    bitmap = imageBitmap,
                    contentDescription = null,
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.width(16.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                BasicText(
                    text = apkInfo.appName,
                    style = OinkTheme.textStyles.label.copy(color = OinkTheme.colors.text),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        val copiedMsg = stringResource(Res.string.copied_to_clipboard)

        // 可复制的字段
        @Composable
        fun CopyableItem(label: String, value: String) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        clipboardManager.setText(AnnotatedString(value))
                        AppToast.state.show(copiedMsg)
                    }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicText(
                    text = label,
                    modifier = Modifier.width(72.dp),
                    style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text2)
                )
                BasicText(
                    text = value,
                    modifier = Modifier.weight(1f),
                    style = OinkTheme.textStyles.body.copy(color = OinkTheme.colors.text),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        CopyableItem(stringResource(Res.string.apk_size), apkInfo.fileSize.formatFileSize())
        if (apkInfo.packageName.isNotBlank()) {
            CopyableItem(stringResource(Res.string.apk_package), apkInfo.packageName)
        }
        if (apkInfo.versionName.isNotBlank() || apkInfo.versionCode > 0L) {
            val versionText = when {
                apkInfo.versionName.isNotBlank() && apkInfo.versionCode > 0L ->
                    "${apkInfo.versionName} (${apkInfo.versionCode})"
                apkInfo.versionName.isNotBlank() -> apkInfo.versionName
                else -> apkInfo.versionCode.toString()
            }
            CopyableItem(stringResource(Res.string.apk_version), versionText)
        }
        if (apkInfo.targetSdkVersion > 0) {
            CopyableItem(stringResource(Res.string.apk_target_sdk), "${apkInfo.targetSdkVersion}")
        }
        apkInfo.minSdkVersion?.takeIf { it > 0 }?.let {
            CopyableItem(stringResource(Res.string.apk_min_sdk), "$it")
        }
        if (apkInfo.signatureReadable) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (apkInfo.isSigned) Modifier.clickable { showSignatureDetails = true }
                        else Modifier
                    )
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicText(
                    text = stringResource(Res.string.apk_signature_status),
                    modifier = Modifier.width(72.dp),
                    style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text2)
                )
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(
                            if (apkInfo.isSigned) Color(0xFF4CAF50) else Color(0xFFF44336),
                            shape = CircleShape
                        )
                )
                Spacer(modifier = Modifier.width(6.dp))
                BasicText(
                    text = if (apkInfo.isSigned) stringResource(Res.string.apk_signature_signed)
                           else stringResource(Res.string.apk_signature_unsigned),
                    style = OinkTheme.textStyles.body.copy(color = if (apkInfo.isSigned) Color(0xFF4CAF50) else Color(0xFFF44336))
                )
            }
        }
        apkInfo.installPath?.let {
            CopyableItem(stringResource(Res.string.apk_install_path), it)
        }
        apkInfo.dataPath?.let {
            CopyableItem(stringResource(Res.string.apk_data_path), it)
        }
    }

    if (showSignatureDetails && apkInfo.signatureDetails != null) {
        ApkSignatureDetailsDialog(
            details = apkInfo.signatureDetails,
            onDismiss = { showSignatureDetails = false }
        )
    }
}

@Composable
private fun ApkSignatureDetailsDialog(
    details: ApkSignatureDetails,
    onDismiss: () -> Unit
) {
    AppDialog(
        onDismiss = onDismiss,
        title = { DialogTitle(stringResource(Res.string.apk_signature_details_title)) },
        buttons = {
            DialogTextButton(label = stringResource(Res.string.close), onClick = onDismiss)
        }
    ) {
        val clipboardManager = LocalClipboardManager.current

        val copiedMsg = stringResource(Res.string.copied_to_clipboard)

        @Composable
        fun DetailRow(label: String, value: String) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        clipboardManager.setText(AnnotatedString(value))
                        AppToast.state.show(copiedMsg)
                    }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.Top
            ) {
                BasicText(
                    text = label,
                    modifier = Modifier.width(72.dp),
                    style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text2)
                )
                BasicText(
                    text = value,
                    modifier = Modifier.weight(1f),
                    style = OinkTheme.textStyles.body.copy(color = OinkTheme.colors.text)
                )
            }
        }

        DetailRow(
            stringResource(Res.string.apk_signature_scheme),
            signingSchemeText(details)
        )

        details.certificates.forEachIndexed { index, cert ->
            if (index > 0) {
                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(8.dp))
            }
            if (details.certificates.size > 1) {
                BasicText(
                    text = stringResource(Res.string.apk_signature_cert_index, index + 1),
                    modifier = Modifier.padding(bottom = 4.dp),
                    style = OinkTheme.textStyles.label.copy(color = LocalContentColor.current)
                )
            }
            DetailRow(stringResource(Res.string.apk_signature_cert_subject), cert.subjectDn)
            DetailRow(stringResource(Res.string.apk_signature_cert_issuer), cert.issuerDn)
            DetailRow(stringResource(Res.string.apk_signature_cert_sha256), cert.sha256Fingerprint)
            DetailRow(stringResource(Res.string.apk_signature_cert_valid_from), cert.notBefore)
            DetailRow(stringResource(Res.string.apk_signature_cert_valid_until), cert.notAfter)
        }
    }
}

@Composable
private fun signingSchemeText(details: ApkSignatureDetails): String {
    details.hapScheme?.let { return it }
    val schemes = buildList {
        if (details.v1Signed) add("V1")
        if (details.v2Signed) add("V2")
        if (details.v3Signed) add("V3")
    }
    return schemes.joinToString(", ").ifEmpty {
        stringResource(Res.string.apk_signature_scheme_none)
    }
}

@Composable
internal fun ApkFeaturesDialog(
    onDexMerge: () -> Unit = {},
    onSignApk: () -> Unit = {},
    onDecompile: () -> Unit = {},
    onDismiss: () -> Unit,
    isHap: Boolean = false,
) {
    AppDialog(
        onDismiss = onDismiss,
        title = { DialogTitle(stringResource(Res.string.apk_features)) },
        buttons = {
            DialogTextButton(label = stringResource(Res.string.close), onClick = onDismiss)
        }
    ) {
        if (!isHap) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onDexMerge() }
                    .padding(vertical = 12.dp, horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.MergeType,
                    contentDescription = null,
                    tint = OinkTheme.colors.accent
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    BasicText(
                        text = stringResource(Res.string.dex_merge_apk),
                        style = OinkTheme.textStyles.bodyLarge.copy(color = LocalContentColor.current)
                    )
                    BasicText(
                        text = stringResource(Res.string.dex_merge_desc),
                        style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text2)
                    )
                }
            }
            HorizontalDivider()
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onSignApk() }
                .padding(vertical = 12.dp, horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicText(
                text = stringResource(Res.string.apk_sign_title),
                style = OinkTheme.textStyles.bodyLarge.copy(color = LocalContentColor.current)
            )
        }
        if (!isHap) {
            HorizontalDivider()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onDecompile() }
                    .padding(vertical = 12.dp, horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Code,
                    contentDescription = null,
                    tint = OinkTheme.colors.accent
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    BasicText(
                        text = stringResource(Res.string.apk_decompile),
                        style = OinkTheme.textStyles.bodyLarge.copy(color = LocalContentColor.current)
                    )
                    BasicText(
                        text = stringResource(Res.string.apk_decompile_desc),
                        style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text2)
                    )
                }
            }
        }
    }
}

@Composable
internal fun ApkSignDialog(
    keystores: List<KeystoreInfo>,
    activeKeystore: KeystoreInfo?,
    onSelectKeystore: (KeystoreInfo?) -> Unit,
    onImportKeystore: (KeystoreInfo) -> Unit,
    onCreateKeystore: (KeystoreInfo) -> Unit,
    onDeleteKeystore: (String) -> Unit,
    onConfirm: (v1Enabled: Boolean, v2Enabled: Boolean, v3Enabled: Boolean) -> Unit,
    onDismiss: () -> Unit,
    isHap: Boolean = false,
) {
    var v1Enabled by remember { mutableStateOf(true) }
    var v2Enabled by remember { mutableStateOf(true) }
    var v3Enabled by remember { mutableStateOf(true) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var showPk8PemImportDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf<KeystoreInfo?>(null) }

    if (showCreateDialog) {
        JksCreateDialog(
            onConfirm = { info ->
                onCreateKeystore(info)
                showCreateDialog = false
            },
            onDismiss = { showCreateDialog = false }
        )
        return
    }

    if (showImportDialog) {
        JksImportDialog(
            sourcePath = null,
            onConfirm = { info ->
                onImportKeystore(info)
                showImportDialog = false
            },
            onDismiss = { showImportDialog = false }
        )
        return
    }

    if (showPk8PemImportDialog) {
        Pk8PemImportDialog(
            onConfirm = { info ->
                onImportKeystore(info)
                showPk8PemImportDialog = false
            },
            onDismiss = { showPk8PemImportDialog = false }
        )
        return
    }

    showDeleteConfirm?.let { ks ->
        ConfirmDialog(
            title = stringResource(Res.string.keystore_delete),
            message = stringResource(Res.string.keystore_delete_confirm, ks.name),
            confirmLabel = stringResource(Res.string.delete),
            onConfirm = {
                onDeleteKeystore(ks.id)
                showDeleteConfirm = null
            },
            onDismiss = { showDeleteConfirm = null },
            isDestructive = true
        )
        return
    }

    AppDialogLayout(
        onDismiss = onDismiss,
        scrollContent = true,
        header = {
            DialogTitle(stringResource(Res.string.apk_sign_title))
        },
        actions = {
            DialogActions {
                DialogTextButton(label = stringResource(Res.string.cancel), onClick = onDismiss)
                DialogPrimaryButton(
                    label = stringResource(Res.string.apk_sign_action),
                    onClick = { onConfirm(v1Enabled, v2Enabled, v3Enabled) },
                    enabled = (isHap || v1Enabled || v2Enabled || v3Enabled) && activeKeystore?.locked != true
                )
            }
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(OinkMetrics.Space3)) {
            ApkSignSectionLabel(stringResource(Res.string.keystore_label))
            ApkSignKeystoreItem(
                keystores = keystores,
                activeKeystore = activeKeystore,
                onSelect = onSelectKeystore,
                onDelete = { showDeleteConfirm = it },
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(OinkMetrics.Space2),
            ) {
                DialogOutlinedButton(label = stringResource(Res.string.keystore_import), onClick = { showImportDialog = true }, modifier = Modifier.weight(1f))
                DialogOutlinedButton(label = "PK8 + X.509", onClick = { showPk8PemImportDialog = true }, modifier = Modifier.weight(1f))
                DialogOutlinedButton(label = stringResource(Res.string.keystore_create), onClick = { showCreateDialog = true }, modifier = Modifier.weight(1f))
            }

            HorizontalDivider()

            if (isHap) {
                ApkSignSectionLabel(stringResource(Res.string.apk_sign_version_hint))
                OinkText(
                    text = stringResource(Res.string.hap_sign_hint),
                    style = OinkTheme.textStyles.caption,
                    color = OinkTheme.colors.text2,
                )
            } else {
                ApkSignSectionLabel(stringResource(Res.string.apk_sign_version_hint))
                Column(verticalArrangement = Arrangement.spacedBy(OinkMetrics.Space1)) {
                    ApkSignSchemeRow(checked = v1Enabled, onCheckedChange = { v1Enabled = it }, label = stringResource(Res.string.apk_sign_v1))
                    ApkSignSchemeRow(checked = v2Enabled, onCheckedChange = { v2Enabled = it }, label = stringResource(Res.string.apk_sign_v2))
                    ApkSignSchemeRow(checked = v3Enabled, onCheckedChange = { v3Enabled = it }, label = stringResource(Res.string.apk_sign_v3))
                }
            }
        }
    }
}

@Composable
private fun ApkSignSectionLabel(text: String) {
    OinkText(
        text = text,
        style = OinkTheme.textStyles.caption,
        color = OinkTheme.colors.text2,
    )
}

/** 简约密钥库选择项：当前选中项一行展示，点击弹出列表；仅一个入口，去掉重复的说明与删除行。 */
@Composable
private fun ApkSignKeystoreItem(
    keystores: List<KeystoreInfo>,
    activeKeystore: KeystoreInfo?,
    onSelect: (KeystoreInfo?) -> Unit,
    onDelete: (KeystoreInfo) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val debugDefault = stringResource(Res.string.keystore_debug_default)
    val lockedLabel = stringResource(Res.string.keystore_status_locked)
    val typeLabel = { ks: KeystoreInfo ->
        when (ks.type) {
            KeystoreType.PK8_PEM -> "PK8"
            KeystoreType.JKS -> "JKS"
            KeystoreType.BKS -> "BKS"
        }
    }
    val summary = remember(activeKeystore, debugDefault, lockedLabel) {
        if (activeKeystore == null) debugDefault
        else buildString {
            append(activeKeystore.name)
            if (activeKeystore.locked) append(" · ").append(lockedLabel)
        }
    }

    Box(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(OinkShape(OinkRadii.r3))
                .background(OinkTheme.colors.well)
                .clickable { expanded = true }
                .padding(horizontal = OinkMetrics.Space3, vertical = OinkMetrics.Space2),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                OinkText(
                    text = summary,
                    style = OinkTheme.textStyles.body,
                    color = OinkTheme.colors.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (activeKeystore != null) {
                    OinkText(
                        text = typeLabel(activeKeystore),
                        style = OinkTheme.textStyles.micro,
                        color = OinkTheme.colors.text2,
                    )
                }
            }
            if (activeKeystore != null) {
                IconButton(
                    onClick = { onDelete(activeKeystore) },
                    modifier = Modifier.size(OinkMetrics.HeightSm),
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = stringResource(Res.string.keystore_delete),
                        tint = OinkTheme.colors.danger,
                        modifier = Modifier.size(OinkMetrics.Space5),
                    )
                }
            }
            Icon(
                imageVector = Icons.Default.ArrowDropDown,
                contentDescription = null,
                tint = OinkTheme.colors.text2,
                modifier = Modifier.size(OinkMetrics.Space5),
            )
        }
        LiquidGlassDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            LiquidGlassDropdownMenuItem(
                text = { OinkText(text = debugDefault, style = OinkTheme.textStyles.body, color = OinkTheme.colors.text) },
                trailingIcon = if (activeKeystore == null) {
                    { Icon(imageVector = Icons.Default.Check, contentDescription = null, tint = OinkTheme.colors.accentText) }
                } else null,
                onClick = { onSelect(null); expanded = false },
            )
            keystores.forEach { ks ->
                LiquidGlassDropdownMenuItem(
                    text = {
                        OinkText(
                            text = buildString {
                                append(ks.name)
                                if (ks.locked) append(" · ").append(lockedLabel)
                                append("  ").append(typeLabel(ks))
                            },
                            style = OinkTheme.textStyles.body,
                            color = OinkTheme.colors.text,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    trailingIcon = if (activeKeystore?.id == ks.id) {
                        { Icon(imageVector = Icons.Default.Check, contentDescription = null, tint = OinkTheme.colors.accentText) }
                    } else null,
                    onClick = { onSelect(ks); expanded = false },
                )
            }
        }
    }
}

/** 签名方案复选行：用复选框而非开关，语义更贴合「多选版本」。 */
@Composable
private fun ApkSignSchemeRow(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    label: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = OinkMetrics.Space1),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OinkCheckbox(checked = checked, onCheckedChange = onCheckedChange)
        Spacer(modifier = Modifier.width(OinkMetrics.Space2))
        OinkText(text = label, style = OinkTheme.textStyles.body, color = OinkTheme.colors.text)
    }
}

@Composable
internal fun JksImportDialog(
    sourcePath: String?,
    onConfirm: (KeystoreInfo) -> Unit,
    onDismiss: () -> Unit,
    existing: KeystoreInfo? = null,
) {
    var selectedPath by remember(sourcePath) { mutableStateOf(sourcePath) }
    val picker = rememberFilePickerLauncher { file -> if (file != null) selectedPath = file.path }
    var alias by remember { mutableStateOf(existing?.alias.orEmpty()) }
    var storePassword by remember { mutableStateOf("") }
    var keyPassword by remember { mutableStateOf("") }
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isValidating by remember { mutableStateOf(false) }

    val fileName = selectedPath?.substringAfterLast("/") ?: ""
    val defaultName = if (fileName.endsWith(".jks", ignoreCase = true)) {
        fileName.removeSuffix(".jks").removeSuffix(".JKS")
    } else if (fileName.endsWith(".keystore", ignoreCase = true)) {
        fileName.removeSuffix(".keystore").removeSuffix(".KEYSTORE")
    } else {
        fileName
    }

    LaunchedEffect(selectedPath) {
        if (name.isBlank() && defaultName.isNotBlank()) {
            name = defaultName
        }
    }

    val importFailedText = stringResource(Res.string.keystore_import_failed)

    AppDialog(
        onDismiss = onDismiss,
        title = { DialogTitle(stringResource(Res.string.keystore_import)) },
        buttons = {
            DialogTextButton(label = stringResource(Res.string.cancel), onClick = onDismiss)
            Spacer(modifier = Modifier.width(8.dp))
            DialogPrimaryButton(
                label = stringResource(Res.string.keystore_import),
                onClick = {
                    val path = selectedPath ?: return@DialogPrimaryButton
                    isValidating = true
                    val id = existing?.id ?: UUID.randomUUID().toString()
                    val valid = ApkSigner.importKeystore(
                        sourcePath = path,
                        id = id,
                        name = name.ifBlank { defaultName },
                        alias = alias,
                        storePassword = storePassword,
                        keyPassword = keyPassword.ifEmpty { storePassword }
                    )
                    isValidating = false
                    if (valid != null) {
                        onConfirm(valid)
                    } else {
                        errorMessage = importFailedText
                    }
                },
                enabled = selectedPath != null && alias.isNotBlank() && !isValidating
            )
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (existing == null) {
                OutlinedButton(onClick = picker::launch) { BasicText("JKS / BKS") }
            }
            selectedPath?.let { path ->
                BasicText(
                    text = path.substringAfterLast("/"),
                    style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text2)
                )
            }

            DialogInputField(
                value = name,
                onValueChange = { name = it },
                label = stringResource(Res.string.keystore_name)
            )
            DialogInputField(
                value = alias,
                onValueChange = { alias = it },
                label = stringResource(Res.string.keystore_alias)
            )
            DialogInputField(
                value = storePassword,
                onValueChange = { storePassword = it },
                label = stringResource(Res.string.keystore_store_password),
                visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
            )
            DialogInputField(
                value = keyPassword,
                onValueChange = { keyPassword = it },
                label = stringResource(Res.string.keystore_key_password),
                visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
            )

            errorMessage?.let {
                BasicText(
                    text = it,
                    style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.danger)
                )
            }
        }
    }
}

@Composable
internal fun JksCreateDialog(
    onConfirm: (KeystoreInfo) -> Unit,
    onDismiss: () -> Unit
) {    var name by remember { mutableStateOf("") }
    var alias by remember { mutableStateOf("") }
    var storePassword by remember { mutableStateOf("") }
    var keyPassword by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isCreating by remember { mutableStateOf(false) }

    AppDialog(
        onDismiss = onDismiss,
        title = { DialogTitle(stringResource(Res.string.keystore_create)) },
        buttons = {
            DialogTextButton(label = stringResource(Res.string.cancel), onClick = onDismiss)
            Spacer(modifier = Modifier.width(8.dp))
            DialogPrimaryButton(
                label = stringResource(Res.string.keystore_create),
                onClick = {
                    isCreating = true
                    val id = UUID.randomUUID().toString()
                    val result = runCatching {
                        val keystoreDir = File(getHomeDir(), ".fileharbor/keystores")
                        keystoreDir.mkdirs()
                        val outputFile = File(keystoreDir, "$id.jks")
                        createKeystoreFile(
                            outputFile = outputFile,
                            alias = alias,
                            storePassword = storePassword,
                            keyPassword = keyPassword
                        )
                        KeystoreInfo(
                            id = id,
                            name = name.ifBlank { alias },
                            filePath = outputFile.absolutePath,
                            alias = alias,
                            storePassword = storePassword,
                            keyPassword = keyPassword
                        )
                    }
                    isCreating = false
                    result.onSuccess { info -> onConfirm(info) }
                        .onFailure { errorMessage = it.message }
                },
                enabled = alias.isNotBlank() && storePassword.isNotBlank() && keyPassword.isNotBlank() && !isCreating
            )
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            DialogInputField(
                value = name,
                onValueChange = { name = it },
                label = stringResource(Res.string.keystore_name)
            )
            DialogInputField(
                value = alias,
                onValueChange = { alias = it },
                label = stringResource(Res.string.keystore_alias)
            )
            DialogInputField(
                value = storePassword,
                onValueChange = { storePassword = it },
                label = stringResource(Res.string.keystore_store_password)
            )
            DialogInputField(
                value = keyPassword,
                onValueChange = { keyPassword = it },
                label = stringResource(Res.string.keystore_key_password)
            )

            errorMessage?.let {
                BasicText(
                    text = it,
                    style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.danger)
                )
            }
        }
    }
}

@Composable
internal fun Pk8PemImportDialog(
    pk8Path: String? = null,
    pemPath: String? = null,
    onConfirm: (KeystoreInfo) -> Unit,
    onDismiss: () -> Unit
) {    var currentPk8Path by remember { mutableStateOf(pk8Path) }
    var currentPemPath by remember { mutableStateOf(pemPath) }
    var name by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isValidating by remember { mutableStateOf(false) }

    val keyPicker = rememberFilePickerLauncher { file -> if (file != null) currentPk8Path = file.path }
    val certPicker = rememberFilePickerLauncher { file -> if (file != null) currentPemPath = file.path }

    val pk8FileName = currentPk8Path?.substringAfterLast("/") ?: ""
    val pemFileName = currentPemPath?.substringAfterLast("/") ?: ""

    LaunchedEffect(currentPk8Path, currentPemPath) {
        if (name.isBlank()) {
            if (pk8FileName.isNotBlank()) {
                name = pk8FileName.removeSuffix(".pk8").removeSuffix(".PK8")
            } else if (pemFileName.isNotBlank()) {
                name = pemFileName.removeSuffix(".pem").removeSuffix(".PEM")
                    .removeSuffix(".x509.pem")
            }
        }
    }

    val pk8PemInvalidText = stringResource(Res.string.keystore_pk8_pem_invalid)

    AppDialog(
        onDismiss = onDismiss,
        title = { DialogTitle(stringResource(Res.string.keystore_pk8_pem_import)) },
        buttons = {
            DialogTextButton(label = stringResource(Res.string.cancel), onClick = onDismiss)
            Spacer(modifier = Modifier.width(8.dp))
            DialogPrimaryButton(
                label = stringResource(Res.string.keystore_import),
                onClick = {
                    val pk8 = currentPk8Path ?: return@DialogPrimaryButton
                    val pem = currentPemPath ?: return@DialogPrimaryButton
                    isValidating = true
                    val imported = ApkSigner.importKeyPair(pk8, pem, UUID.randomUUID().toString(), name.ifBlank { "PK8 + X.509" })
                    isValidating = false
                    if (imported == null) errorMessage = pk8PemInvalidText else onConfirm(imported)
                },
                enabled = currentPk8Path != null && currentPemPath != null && !isValidating
            )
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            BasicText(
                text = stringResource(Res.string.keystore_pk8_pem_hint),
                style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text2)
            )

            DialogInputField(
                value = name,
                onValueChange = { name = it },
                label = stringResource(Res.string.keystore_name)
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = keyPicker::launch) { BasicText("PK8") }
                OutlinedButton(onClick = certPicker::launch) { BasicText("X.509") }
            }

            DialogInputField(
                value = currentPk8Path ?: "",
                onValueChange = { currentPk8Path = it.ifBlank { null } },
                label = stringResource(Res.string.keystore_pk8_file)
            )

            DialogInputField(
                value = currentPemPath ?: "",
                onValueChange = { currentPemPath = it.ifBlank { null } },
                label = stringResource(Res.string.keystore_pem_file)
            )

            if (currentPk8Path != null) {
                BasicText(
                    text = "✓ $pk8FileName",
                    style = OinkTheme.textStyles.micro.copy(color = OinkTheme.colors.accent)
                )
            }
            if (currentPemPath != null) {
                BasicText(
                    text = "✓ $pemFileName",
                    style = OinkTheme.textStyles.micro.copy(color = OinkTheme.colors.accent)
                )
            }

            errorMessage?.let {
                BasicText(
                    text = it,
                    style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.danger)
                )
            }
        }
    }
}

@Composable
internal fun ArchiveSaveConfirmDialog(
    isApk: Boolean,
    hasDeletedEntries: Boolean = false,
    modifiedFileNames: List<String> = emptyList(),
    onSave: (createBackup: Boolean, resign: Boolean) -> Unit,
    onDiscard: () -> Unit,
    onCancel: () -> Unit
) {
    var createBackup by remember { mutableStateOf(false) }

    val contextHint = buildString {
        if (modifiedFileNames.isNotEmpty()) {
            append(modifiedFileNames.take(3).joinToString("、"))
            if (modifiedFileNames.size > 3) append(" 等${modifiedFileNames.size}项")
        }
        if (hasDeletedEntries) {
            if (isNotEmpty()) append(" · ")
            append("含删除")
        }
    }.ifBlank { null }

    AppDialog(
        onDismiss = onCancel,
        title = {
            DialogTitle(
                stringResource(
                    if (isApk) Res.string.archive_apk_changed_title else Res.string.archive_unsaved_title
                )
            )
        },
        contextLine = contextHint,
        buttons = {
            DialogTextButton(
                label = stringResource(Res.string.archive_discard_exit),
                onClick = onDiscard,
                isDestructive = true
            )
            Spacer(modifier = Modifier.width(8.dp))
            DialogTextButton(label = stringResource(Res.string.cancel), onClick = onCancel)
            if (isApk) {
                Spacer(modifier = Modifier.width(8.dp))
                DialogTextButton(
                    label = stringResource(Res.string.archive_save_only_exit),
                    onClick = { onSave(createBackup, false) }
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            DialogPrimaryButton(
                label = stringResource(
                    if (isApk) Res.string.archive_resign_exit else Res.string.archive_save_exit
                ),
                onClick = { onSave(createBackup, true) }
            )
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val messageBuilder = StringBuilder()
            messageBuilder.appendLine(
                stringResource(
                    if (isApk) Res.string.archive_apk_changed_message else Res.string.archive_unsaved_message
                )
            )

            if (modifiedFileNames.isNotEmpty()) {
                messageBuilder.appendLine()
                messageBuilder.appendLine("检测到以下文件已被修改：")
                modifiedFileNames.forEach { name ->
                    messageBuilder.appendLine("• $name")
                }
            }

            if (hasDeletedEntries) {
                messageBuilder.appendLine()
                messageBuilder.appendLine("有文件被标记为删除。")
            }

            BasicText(
                text = messageBuilder.toString(),
                style = OinkTheme.textStyles.body.copy(color = OinkTheme.colors.text2)
            )
            DialogCheckboxRow(
                checked = createBackup,
                onCheckedChange = { createBackup = it },
                label = stringResource(Res.string.archive_create_backup)
            )
        }
    }
}

@Composable
internal fun AudioPlayerDialog(
    fileName: String,
    filePath: String,
    onDismiss: () -> Unit
) {
    val audioPlayer = remember { createAudioPlayer() }
    var isPlaying by remember { mutableStateOf(false) }
    var isPrepared by remember { mutableStateOf(false) }
    var currentPosition by remember { mutableStateOf(0) }
    var duration by remember { mutableStateOf(0) }
    var isSeeking by remember { mutableStateOf(false) }
    var seekPosition by remember { mutableStateOf(0) }

    DisposableEffect(filePath) {
        audioPlayer.setOnPreparedListener {
            isPrepared = true
            duration = audioPlayer.getDuration()
        }
        audioPlayer.setOnCompletionListener {
            isPlaying = false
            currentPosition = 0
        }
        audioPlayer.play(filePath)
        onDispose {
            audioPlayer.stop()
            audioPlayer.release()
        }
    }

    LaunchedEffect(isPlaying) {
        while (isPlaying) {
            delay(200)
            if (!isSeeking) {
                currentPosition = audioPlayer.getPosition()
            }
        }
    }

    AppDialog(
        onDismiss = onDismiss,
        title = { DialogTitle(fileName) },
        maxWidth = 400.dp,
        buttons = {
            DialogTextButton(label = stringResource(Res.string.close), onClick = onDismiss)
        },
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(OinkMetrics.Space4),
        ) {
            Box(
                modifier = Modifier
                    .size(120.dp)
                    .background(
                        OinkTheme.colors.accentSoft,
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.MusicNote,
                    contentDescription = null,
                    modifier = Modifier.size(56.dp),
                    tint = OinkTheme.colors.accentText
                )
            }

            if (!isPrepared) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth()
                )
                BasicText(
                    text = "Loading...",
                    style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text2)
                )
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Slider(
                        value = if (duration > 0) {
                            if (isSeeking) seekPosition.toFloat() else currentPosition.toFloat()
                        } else 0f,
                        onValueChange = { value ->
                            isSeeking = true
                            seekPosition = value.toInt()
                        },
                        onValueChangeFinished = {
                            audioPlayer.seekTo(seekPosition)
                            currentPosition = seekPosition
                            isSeeking = false
                        },
                        valueRange = 0f..duration.toFloat().coerceAtLeast(1f),
                        modifier = Modifier.fillMaxWidth(),
                        colors = SliderDefaults.colors(
                            thumbColor = OinkTheme.colors.accent,
                            activeTrackColor = OinkTheme.colors.accent,
                            inactiveTrackColor = OinkTheme.colors.well
                        )
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        BasicText(
                            text = formatDuration(if (isSeeking) seekPosition else currentPosition),
                            style = OinkTheme.textStyles.micro.copy(color = OinkTheme.colors.text2)
                        )
                        BasicText(
                            text = formatDuration(duration),
                            style = OinkTheme.textStyles.micro.copy(color = OinkTheme.colors.text2)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            val newPos = (currentPosition - 10000).coerceAtLeast(0)
                            audioPlayer.seekTo(newPos)
                            currentPosition = newPos
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Replay,
                            contentDescription = "Rewind 10s",
                            modifier = Modifier.size(28.dp),
                            tint = OinkTheme.colors.text
                        )
                    }

                    FilledIconButton(
                        onClick = {
                            if (isPlaying) {
                                audioPlayer.pause()
                                isPlaying = false
                            } else {
                                audioPlayer.resume()
                                isPlaying = true
                            }
                        },
                        modifier = Modifier.size(64.dp),
                        shape = CircleShape,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = OinkTheme.colors.accent,
                            contentColor = OinkTheme.colors.onAccent
                        )
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            modifier = Modifier.size(36.dp)
                        )
                    }

                    IconButton(
                        onClick = {
                            val newPos = (currentPosition + 10000).coerceAtMost(duration)
                            audioPlayer.seekTo(newPos)
                            currentPosition = newPos
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Forward10,
                            contentDescription = "Forward 10s",
                            modifier = Modifier.size(28.dp),
                            tint = OinkTheme.colors.text
                        )
                    }
                }
            }

        }
    }
}

private fun formatDuration(millis: Int): String {
    val totalSeconds = millis / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%02d:%02d".format(minutes, seconds)
}

private fun createKeystoreFile(
    outputFile: File,
    alias: String,
    storePassword: String,
    keyPassword: String
) {
    val cmd = listOf(
        "keytool", "-genkeypair", "-v",
        "-keystore", outputFile.absolutePath,
        "-storepass", storePassword,
        "-alias", alias,
        "-keypass", keyPassword,
        "-keyalg", "RSA",
        "-keysize", "2048",
        "-validity", "10000",
        "-dname", "CN=FileHarbor,O=FileHarbor,C=US"
    )
    val process = ProcessBuilder(cmd).start()
    val exitCode = process.waitFor()
    if (exitCode != 0) {
        val error = process.errorStream.bufferedReader().readText()
        throw RuntimeException("keytool failed: $error")
    }
}
