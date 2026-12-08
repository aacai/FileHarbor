package zhiqiu.app.fileobservers.ui.component
import zhiqiu.applewidgets.kmp.theme.LocalContentColor

import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.archive_password_optional
import fileobserverskm.shared.generated.resources.archive_split_size_mb
import fileobserverskm.shared.generated.resources.batch_rename_hint
import fileobserverskm.shared.generated.resources.batch_rename_preview
import fileobserverskm.shared.generated.resources.apk_data_path
import fileobserverskm.shared.generated.resources.apk_details_title
import fileobserverskm.shared.generated.resources.apk_extractor_extract
import fileobserverskm.shared.generated.resources.apk_features
import fileobserverskm.shared.generated.resources.apk_decompile
import fileobserverskm.shared.generated.resources.apk_decompile_desc
import fileobserverskm.shared.generated.resources.apk_install
import fileobserverskm.shared.generated.resources.apk_install_path
import fileobserverskm.shared.generated.resources.apk_min_sdk
import fileobserverskm.shared.generated.resources.apk_package
import fileobserverskm.shared.generated.resources.apk_sign_action
import fileobserverskm.shared.generated.resources.apk_sign_desc
import fileobserverskm.shared.generated.resources.apk_signature_details_title
import fileobserverskm.shared.generated.resources.apk_signature_scheme
import fileobserverskm.shared.generated.resources.apk_signature_scheme_none
import fileobserverskm.shared.generated.resources.apk_signature_cert_index
import fileobserverskm.shared.generated.resources.apk_signature_cert_issuer
import fileobserverskm.shared.generated.resources.apk_signature_cert_sha256
import fileobserverskm.shared.generated.resources.apk_signature_cert_subject
import fileobserverskm.shared.generated.resources.apk_signature_cert_valid_from
import fileobserverskm.shared.generated.resources.apk_signature_cert_valid_until
import fileobserverskm.shared.generated.resources.apk_signature_signed
import fileobserverskm.shared.generated.resources.apk_signature_status
import fileobserverskm.shared.generated.resources.apk_signature_unsigned
import fileobserverskm.shared.generated.resources.apk_sign_title
import fileobserverskm.shared.generated.resources.apk_sign_v1
import fileobserverskm.shared.generated.resources.apk_sign_v2
import fileobserverskm.shared.generated.resources.apk_sign_v3
import fileobserverskm.shared.generated.resources.apk_sign_version_hint
import fileobserverskm.shared.generated.resources.apk_size
import fileobserverskm.shared.generated.resources.apk_target_sdk
import fileobserverskm.shared.generated.resources.apk_version
import fileobserverskm.shared.generated.resources.apk_view
import fileobserverskm.shared.generated.resources.archive_compress
import fileobserverskm.shared.generated.resources.archive_apk_changed_message
import fileobserverskm.shared.generated.resources.archive_apk_changed_title
import fileobserverskm.shared.generated.resources.archive_create_backup
import fileobserverskm.shared.generated.resources.archive_discard_exit
import fileobserverskm.shared.generated.resources.archive_resign_exit
import fileobserverskm.shared.generated.resources.archive_save_only_exit
import fileobserverskm.shared.generated.resources.archive_format
import fileobserverskm.shared.generated.resources.archive_method
import fileobserverskm.shared.generated.resources.archive_output_name
import fileobserverskm.shared.generated.resources.archive_password
import fileobserverskm.shared.generated.resources.archive_progress
import fileobserverskm.shared.generated.resources.archive_save_exit
import fileobserverskm.shared.generated.resources.archive_split
import fileobserverskm.shared.generated.resources.archive_split_by_size
import fileobserverskm.shared.generated.resources.archive_split_by_count
import fileobserverskm.shared.generated.resources.archive_split_size
import fileobserverskm.shared.generated.resources.archive_split_count
import fileobserverskm.shared.generated.resources.archive_split_mode
import fileobserverskm.shared.generated.resources.archive_split_preview
import fileobserverskm.shared.generated.resources.archive_split_calculating
import fileobserverskm.shared.generated.resources.archive_split_error_min_size
import fileobserverskm.shared.generated.resources.archive_split_error_max_count
import fileobserverskm.shared.generated.resources.archive_unsaved_message
import fileobserverskm.shared.generated.resources.archive_unsaved_title
import fileobserverskm.shared.generated.resources.archive_use_password
import fileobserverskm.shared.generated.resources.archive_format_7z
import fileobserverskm.shared.generated.resources.archive_format_tar
import fileobserverskm.shared.generated.resources.archive_format_tar_bz2
import fileobserverskm.shared.generated.resources.archive_format_tar_gz
import fileobserverskm.shared.generated.resources.archive_format_tar_xz
import fileobserverskm.shared.generated.resources.archive_format_tar_zst
import fileobserverskm.shared.generated.resources.archive_format_zip
import fileobserverskm.shared.generated.resources.archive_7z_bzip2
import fileobserverskm.shared.generated.resources.archive_7z_deflate
import fileobserverskm.shared.generated.resources.archive_7z_lzma
import fileobserverskm.shared.generated.resources.archive_7z_lzma2
import fileobserverskm.shared.generated.resources.archive_7z_store
import fileobserverskm.shared.generated.resources.archive_zip_deflate
import fileobserverskm.shared.generated.resources.archive_zip_store
import fileobserverskm.shared.generated.resources.archive_zip_zstd
import fileobserverskm.shared.generated.resources.archive_level_fast
import fileobserverskm.shared.generated.resources.archive_level_fastest
import fileobserverskm.shared.generated.resources.archive_level_maximum
import fileobserverskm.shared.generated.resources.archive_level_normal
import fileobserverskm.shared.generated.resources.archive_level_ultra
import fileobserverskm.shared.generated.resources.batch_rename
import fileobserverskm.shared.generated.resources.batch_rename_more
import fileobserverskm.shared.generated.resources.cancel
import fileobserverskm.shared.generated.resources.close
import fileobserverskm.shared.generated.resources.confirm
import fileobserverskm.shared.generated.resources.delete
import fileobserverskm.shared.generated.resources.dex_merge_apk
import fileobserverskm.shared.generated.resources.dex_merge_desc
import fileobserverskm.shared.generated.resources.copied_to_clipboard
import fileobserverskm.shared.generated.resources.file_detail_modified
import fileobserverskm.shared.generated.resources.file_detail_mount
import fileobserverskm.shared.generated.resources.file_detail_path
import fileobserverskm.shared.generated.resources.file_detail_remote_path
import fileobserverskm.shared.generated.resources.file_detail_permission
import fileobserverskm.shared.generated.resources.file_detail_permission_apply
import fileobserverskm.shared.generated.resources.file_detail_permission_edit
import fileobserverskm.shared.generated.resources.file_detail_permission_execute
import fileobserverskm.shared.generated.resources.file_detail_permission_failed
import fileobserverskm.shared.generated.resources.file_detail_permission_group
import fileobserverskm.shared.generated.resources.file_detail_permission_others
import fileobserverskm.shared.generated.resources.file_detail_permission_owner
import fileobserverskm.shared.generated.resources.file_detail_permission_read
import fileobserverskm.shared.generated.resources.file_detail_permission_saved
import fileobserverskm.shared.generated.resources.file_detail_permission_write
import fileobserverskm.shared.generated.resources.file_detail_size
import fileobserverskm.shared.generated.resources.file_detail_type
import fileobserverskm.shared.generated.resources.keystore_alias
import fileobserverskm.shared.generated.resources.keystore_create
import fileobserverskm.shared.generated.resources.keystore_debug_default
import fileobserverskm.shared.generated.resources.keystore_delete
import fileobserverskm.shared.generated.resources.keystore_delete_confirm
import fileobserverskm.shared.generated.resources.keystore_import
import fileobserverskm.shared.generated.resources.keystore_import_failed
import fileobserverskm.shared.generated.resources.keystore_key_password
import fileobserverskm.shared.generated.resources.keystore_label
import fileobserverskm.shared.generated.resources.keystore_name
import fileobserverskm.shared.generated.resources.keystore_none_hint
import fileobserverskm.shared.generated.resources.keystore_pem_file
import fileobserverskm.shared.generated.resources.keystore_pk8_file
import fileobserverskm.shared.generated.resources.keystore_pk8_pem_hint
import fileobserverskm.shared.generated.resources.keystore_pk8_pem_import
import fileobserverskm.shared.generated.resources.keystore_pk8_pem_invalid
import fileobserverskm.shared.generated.resources.keystore_select
import fileobserverskm.shared.generated.resources.keystore_store_password
import fileobserverskm.shared.generated.resources.file_detail_checksum
import fileobserverskm.shared.generated.resources.file_detail_checksum_compute
import fileobserverskm.shared.generated.resources.file_detail_computing
import fileobserverskm.shared.generated.resources.file_detail_click_to_copy
import fileobserverskm.shared.generated.resources.file_detail_md5
import fileobserverskm.shared.generated.resources.file_detail_sha256
import fileobserverskm.shared.generated.resources.file_detail_sha1
import fileobserverskm.shared.generated.resources.type_folder
import fileobserverskm.shared.generated.resources.type_unknown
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.MergeType
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import zhiqiu.app.fileobservers.ui.m3.AppIcon
import zhiqiu.app.fileobservers.ui.m3.Checkbox
import zhiqiu.app.fileobservers.ui.m3.FilledIconButton
import zhiqiu.app.fileobservers.ui.m3.FilterChip
import zhiqiu.app.fileobservers.ui.m3.HorizontalDivider
import zhiqiu.app.fileobservers.ui.m3.Icon
import zhiqiu.app.fileobservers.ui.m3.IconButton
import zhiqiu.app.fileobservers.ui.m3.IconButtonDefaults
import zhiqiu.app.fileobservers.ui.m3.LinearProgressIndicator
import zhiqiu.app.fileobservers.ui.m3.MaterialTheme
import zhiqiu.app.fileobservers.ui.m3.OutlinedButton
import zhiqiu.app.fileobservers.ui.m3.Slider
import zhiqiu.app.fileobservers.ui.m3.SliderDefaults
import zhiqiu.app.fileobservers.ui.basic.Surface
import zhiqiu.app.fileobservers.ui.m3.TextButton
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
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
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
import zhiqiu.app.fileobservers.getHomeDir
import zhiqiu.app.fileobservers.getPlatform
import zhiqiu.app.fileobservers.core.util.formatDateTimeWithSeconds
import zhiqiu.app.fileobservers.core.util.FtpPathUtils
import zhiqiu.app.fileobservers.core.util.HashUtil
import zhiqiu.app.fileobservers.core.util.FileHashes
import zhiqiu.app.fileobservers.core.archive.ArchiveCreateOptions
import zhiqiu.app.fileobservers.core.util.ApkSignatureDetails
import zhiqiu.app.fileobservers.core.util.ApkSigner
import zhiqiu.app.fileobservers.core.util.formatFileSize
import zhiqiu.app.fileobservers.data.KeystoreInfo
import zhiqiu.app.fileobservers.data.KeystoreType
import zhiqiu.app.fileobservers.core.archive.ArchiveFormat
import zhiqiu.app.fileobservers.core.archive.CompressionLevel
import zhiqiu.app.fileobservers.core.archive.SevenZCompressionMethod
import zhiqiu.app.fileobservers.core.archive.ArchiveManager
import zhiqiu.app.fileobservers.core.archive.SplitMode
import zhiqiu.app.fileobservers.core.archive.ZipCompressionMethod
import zhiqiu.app.fileobservers.core.media.createAudioPlayer
import zhiqiu.app.fileobservers.domain.model.FileInfo
import androidx.compose.material.icons.filled.Close
import zhiqiu.applewidgets.kmp.oink.basic.OinkButton
import zhiqiu.applewidgets.kmp.oink.basic.OinkButtonSize
import zhiqiu.applewidgets.kmp.oink.basic.OinkButtonVariant
import zhiqiu.applewidgets.kmp.oink.basic.OinkIcon
import zhiqiu.applewidgets.kmp.oink.basic.OinkIconButton
import zhiqiu.applewidgets.kmp.oink.basic.OinkText
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import zhiqiu.applewidgets.kmp.oink.theme.OinkMetrics
import zhiqiu.applewidgets.kmp.oink.theme.OinkRadii
import zhiqiu.applewidgets.kmp.oink.theme.OinkShape
import androidx.compose.foundation.border
import androidx.compose.ui.draw.clip

@Composable
fun ActionGridDialog(
    title: String,
    actions: List<ActionItem>,
    columns: Int = 2,
    onDismiss: () -> Unit
) {
    val isAndroid = remember { getPlatform().name.startsWith("Android") }
    AnimatedDialog(
        visible = true,
        onDismiss = onDismiss,
        guardInitialPointerUp = true,
        widthFraction = if (isAndroid) 0.92f else 0.60f,
    ) { interactionEnabled ->
        OinkDialogPaper {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OinkText(
                    text = title,
                    style = OinkTheme.textStyles.h3,
                    color = OinkTheme.colors.text,
                    modifier = Modifier.weight(1f),
                )
                OinkIconButton(
                    icon = Icons.Default.Close,
                    onClick = onDismiss,
                    contentDescription = stringResource(Res.string.close),
                    size = zhiqiu.applewidgets.kmp.oink.basic.OinkButtonSize.Sm,
                    variant = zhiqiu.applewidgets.kmp.oink.basic.OinkButtonVariant.Ghost,
                )
            }
            Spacer(modifier = Modifier.height(OinkMetrics.Space3))
            Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                actions.chunked(columns).forEach { rowActions ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = OinkMetrics.Space2),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        rowActions.forEach { action ->
                            OinkButton(
                                text = action.label,
                                onClick = { if (interactionEnabled) action.onClick() },
                                modifier = Modifier.weight(1f).then(
                                    if (action.testTag != null) Modifier.semantics { testTag = action.testTag } else Modifier
                                ),
                                enabled = interactionEnabled && action.enabled,
                                variant = if (action.destructive) OinkButtonVariant.Danger else OinkButtonVariant.Soft,
                                size = OinkButtonSize.Lg,
                                leadingIcon = action.icon,
                            )
                        }
                        if (rowActions.size < columns) {
                            repeat(columns - rowActions.size) { Spacer(modifier = Modifier.weight(1f)) }
                        }
                    }
                }
            }
        }
    }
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
    val strPermissionApply = stringResource(Res.string.file_detail_permission_apply)
    val strPermissionSaved = stringResource(Res.string.file_detail_permission_saved)
    val strPermissionFailed = stringResource(Res.string.file_detail_permission_failed)
    val strMd5Label = stringResource(Res.string.file_detail_md5)
    val strSha256Label = stringResource(Res.string.file_detail_sha256)
    val strSha1Label = stringResource(Res.string.file_detail_sha1)
    val strComputing = stringResource(Res.string.file_detail_computing)
    val strChecksumCompute = stringResource(Res.string.file_detail_checksum_compute)
    val strClickToCopy = stringResource(Res.string.file_detail_click_to_copy)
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

    // 三种摘要（普通文件）：点击才计算，一次读取同时算完，结果逐行可点击复制。
    var hashes by remember(fileInfo.path) { mutableStateOf<FileHashes?>(null) }
    var isComputingHashes by remember(fileInfo.path) { mutableStateOf(false) }

    var permissionBits by remember(fileInfo.path) { mutableStateOf(loadPermissionBits(file)) }
    var editingPermissions by remember(fileInfo.path) { mutableStateOf(false) }
    var applyingPermissions by remember(fileInfo.path) { mutableStateOf(false) }

    fun copyToClipboard(text: String) {
        clipboardManager.setText(AnnotatedString(text))
        toastState.show(strCopied)
    }

    fun computeHashes() {
        if (isComputingHashes || hashes != null) return
        isComputingHashes = true
        scope.launch(Dispatchers.IO) {
            val result = runCatching { HashUtil.hashFile(fileInfo.path) }.getOrNull()
            hashes = result
            isComputingHashes = false
        }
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
                DetailRow(
                    label = strPermissionLabel,
                    value = formatPermissionBits(permissionBits),
                    onClick = { editingPermissions = !editingPermissions },
                )
                BasicText(
                    text = strPermissionEditHint,
                    modifier = Modifier.padding(start = 96.dp, bottom = 4.dp),
                    style = OinkTheme.textStyles.micro.copy(color = OinkTheme.colors.text2)
                )
                AnimatedVisibility(visible = editingPermissions) {
                    PermissionBitsEditor(
                        bits = permissionBits,
                        applying = applyingPermissions,
                        applyLabel = strPermissionApply,
                        onBitsChange = { permissionBits = it },
                        onApply = { applyPermissions() },
                    )
                }
            }
            if (!fileInfo.isDirectory && !isFtp) {
                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(12.dp))
                val currentHashes = hashes
                if (currentHashes == null) {
                    DetailRow(
                        label = stringResource(Res.string.file_detail_checksum),
                        value = if (isComputingHashes) strComputing else strChecksumCompute,
                        onClick = { computeHashes() },
                    )
                } else {
                    DetailRow(
                        label = strMd5Label,
                        value = currentHashes.md5,
                        selectable = true,
                        onClick = { copyToClipboard(currentHashes.md5) },
                    )
                    DetailRow(
                        label = strSha256Label,
                        value = currentHashes.sha256,
                        selectable = true,
                        onClick = { copyToClipboard(currentHashes.sha256) },
                    )
                    DetailRow(
                        label = strSha1Label,
                        value = currentHashes.sha1,
                        selectable = true,
                        onClick = { copyToClipboard(currentHashes.sha1) },
                    )
                    BasicText(
                        text = strClickToCopy,
                        modifier = Modifier.padding(start = 96.dp, top = 4.dp),
                        style = OinkTheme.textStyles.micro.copy(color = OinkTheme.colors.text2)
                    )
                }
            }
        }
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
private fun PermissionBitsEditor(
    bits: FilePermissionBits,
    applying: Boolean,
    applyLabel: String,
    onBitsChange: (FilePermissionBits) -> Unit,
    onApply: () -> Unit,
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
        Spacer(modifier = Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            DialogPrimaryButton(
                label = applyLabel,
                onClick = onApply,
                enabled = !applying,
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
        modifier = Modifier
            .padding(end = 8.dp)
            .clickable(enabled = enabled) { onCheckedChange(!checked) },
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
        )
        BasicText(
            text = label,
            style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text)
        )
    }
}

@Composable
internal fun ApkInfoDialog(
    apkInfo: zhiqiu.app.fileobservers.core.util.ApkInfo,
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
        title = { DialogTitle(stringResource(Res.string.apk_details_title)) },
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
    onDismiss: () -> Unit
) {
    AppDialog(
        onDismiss = onDismiss,
        title = { DialogTitle(stringResource(Res.string.apk_features)) },
        buttons = {
            DialogTextButton(label = stringResource(Res.string.close), onClick = onDismiss)
        }
    ) {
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
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onSignApk() }
                .padding(vertical = 12.dp, horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.VerifiedUser,
                contentDescription = null,
                tint = OinkTheme.colors.accent
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                BasicText(
                    text = stringResource(Res.string.apk_sign_title),
                    style = OinkTheme.textStyles.bodyLarge.copy(color = LocalContentColor.current)
                )
                BasicText(
                    text = stringResource(Res.string.apk_sign_desc),
                    style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text2)
                )
            }
        }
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

@Composable
internal fun ApkSignDialog(
    keystores: List<KeystoreInfo>,
    activeKeystore: KeystoreInfo?,
    onSelectKeystore: (KeystoreInfo?) -> Unit,
    onImportKeystore: (KeystoreInfo) -> Unit,
    onCreateKeystore: (KeystoreInfo) -> Unit,
    onDeleteKeystore: (String) -> Unit,
    onConfirm: (v1Enabled: Boolean, v2Enabled: Boolean, v3Enabled: Boolean) -> Unit,
    onDismiss: () -> Unit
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

    AppDialog(
        onDismiss = onDismiss,
        title = { DialogTitle(stringResource(Res.string.apk_sign_title)) },
        buttons = {
            DialogTextButton(label = stringResource(Res.string.cancel), onClick = onDismiss)
            Spacer(modifier = Modifier.width(8.dp))
            DialogPrimaryButton(
                label = stringResource(Res.string.apk_sign_action),
                onClick = { onConfirm(v1Enabled, v2Enabled, v3Enabled) },
                enabled = v1Enabled || v2Enabled || v3Enabled
            )
        }
    ) {
        BasicText(
            text = stringResource(Res.string.keystore_label),
            style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text2)
        )
        Spacer(modifier = Modifier.height(8.dp))

        if (keystores.isNotEmpty()) {
            val debugDefaultLabel = stringResource(Res.string.keystore_debug_default)
            DialogDropdownField(
                value = activeKeystore,
                values = listOf(null) + keystores,
                label = stringResource(Res.string.keystore_select),
                displayName = { ks ->
                    if (ks == null) debugDefaultLabel
                    else {
                        val typeTag = when (ks.type) {
                            KeystoreType.PK8_PEM -> "[PK8] "
                            KeystoreType.JKS -> ""
                        }
                        "$typeTag${ks.name}"
                    }
                },
                onSelect = { onSelectKeystore(it) }
            )

            if (activeKeystore != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = { showDeleteConfirm = activeKeystore }) {
                        BasicText(
                            text = stringResource(Res.string.keystore_delete),
                            style = OinkTheme.textStyles.body.copy(color = OinkTheme.colors.danger)
                        )
                    }
                }
            }
        } else {
            BasicText(
                text = stringResource(Res.string.keystore_none_hint),
                style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text2)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OutlinedButton(
                onClick = { showImportDialog = true },
                modifier = Modifier.weight(1f)
            ) {
                BasicText(
                    text = stringResource(Res.string.keystore_import),
                    style = OinkTheme.textStyles.micro.copy(color = LocalContentColor.current)
                )
            }
            OutlinedButton(
                onClick = { showPk8PemImportDialog = true },
                modifier = Modifier.weight(1f)
            ) {
                BasicText(
                    text = "PK8+PEM",
                    style = OinkTheme.textStyles.micro.copy(color = LocalContentColor.current)
                )
            }
            OutlinedButton(
                onClick = { showCreateDialog = true },
                modifier = Modifier.weight(1f)
            ) {
                BasicText(
                    text = stringResource(Res.string.keystore_create),
                    style = OinkTheme.textStyles.micro.copy(color = LocalContentColor.current)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        HorizontalDivider()
        Spacer(modifier = Modifier.height(12.dp))

        BasicText(
            text = stringResource(Res.string.apk_sign_version_hint),
            style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text2)
        )
        Spacer(modifier = Modifier.height(8.dp))
        DialogCheckboxRow(
            checked = v1Enabled,
            onCheckedChange = { v1Enabled = it },
            label = stringResource(Res.string.apk_sign_v1)
        )
        DialogCheckboxRow(
            checked = v2Enabled,
            onCheckedChange = { v2Enabled = it },
            label = stringResource(Res.string.apk_sign_v2)
        )
        DialogCheckboxRow(
            checked = v3Enabled,
            onCheckedChange = { v3Enabled = it },
            label = stringResource(Res.string.apk_sign_v3)
        )
    }
}

@Composable
internal fun JksImportDialog(
    sourcePath: String?,
    onConfirm: (KeystoreInfo) -> Unit,
    onDismiss: () -> Unit
) {    var alias by remember { mutableStateOf("") }
    var storePassword by remember { mutableStateOf("") }
    var keyPassword by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isValidating by remember { mutableStateOf(false) }

    val fileName = sourcePath?.substringAfterLast("/") ?: ""
    val defaultName = if (fileName.endsWith(".jks", ignoreCase = true)) {
        fileName.removeSuffix(".jks").removeSuffix(".JKS")
    } else if (fileName.endsWith(".keystore", ignoreCase = true)) {
        fileName.removeSuffix(".keystore").removeSuffix(".KEYSTORE")
    } else {
        fileName
    }

    LaunchedEffect(sourcePath) {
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
                    if (sourcePath == null) return@DialogPrimaryButton
                    isValidating = true
                    val id = UUID.randomUUID().toString()
                    val valid = ApkSigner.importKeystore(
                        sourcePath = sourcePath,
                        id = id,
                        name = name.ifBlank { defaultName },
                        alias = alias,
                        storePassword = storePassword,
                        keyPassword = keyPassword
                    )
                    isValidating = false
                    if (valid != null) {
                        onConfirm(valid)
                    } else {
                        errorMessage = importFailedText
                    }
                },
                enabled = sourcePath != null && alias.isNotBlank() && storePassword.isNotBlank() && keyPassword.isNotBlank() && !isValidating
            )
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (sourcePath != null) {
                BasicText(
                    text = sourcePath.substringAfterLast("/"),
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
                        val keystoreDir = File(getHomeDir(), ".fileobservers/keystores")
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
                    val pk8File = File(pk8)
                    val pemFile = File(pem)
                    val valid = validatePk8Pem(pk8File, pemFile)
                    isValidating = false
                    if (valid) {
                        val id = UUID.randomUUID().toString()
                        val keystoreDir = File(getHomeDir(), ".fileobservers/keystores")
                        keystoreDir.mkdirs()
                        val pk8Dest = File(keystoreDir, "$id.pk8")
                        val pemDest = File(keystoreDir, "$id.pem")
                        pk8File.copyTo(pk8Dest, overwrite = true)
                        pemFile.copyTo(pemDest, overwrite = true)
                        onConfirm(
                            KeystoreInfo(
                                id = id,
                                name = name.ifBlank { "PK8+PEM" },
                                filePath = pk8Dest.absolutePath,
                                alias = "signer",
                                storePassword = "",
                                keyPassword = pemDest.absolutePath,
                                type = KeystoreType.PK8_PEM
                            )
                        )
                    } else {
                        errorMessage = pk8PemInvalidText
                    }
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

    AnimatedDialog(visible = true, onDismiss = {
        audioPlayer.stop()
        audioPlayer.release()
        onDismiss()
    }) { _ ->
        OinkDialogPaper(modifier = Modifier.widthIn(min = 320.dp, max = 400.dp)) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                BasicText(
                    text = fileName,
                    modifier = Modifier.fillMaxWidth(),
                    style = OinkTheme.textStyles.h4.copy(color = OinkTheme.colors.text),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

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

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    DialogTextButton(
                        label = stringResource(Res.string.close),
                        onClick = {
                            audioPlayer.stop()
                            audioPlayer.release()
                            onDismiss()
                        },
                    )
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
        "-dname", "CN=FileObservers,O=FileObservers,C=US"
    )
    val process = ProcessBuilder(cmd).start()
    val exitCode = process.waitFor()
    if (exitCode != 0) {
        val error = process.errorStream.bufferedReader().readText()
        throw RuntimeException("keytool failed: $error")
    }
}

private fun validatePk8Pem(pk8File: File, pemFile: File): Boolean {
    return runCatching {
        if (!pk8File.exists() || !pemFile.exists()) return false
        val keyBytes = pk8File.readBytes()
        java.security.KeyFactory.getInstance("RSA")
            .generatePrivate(java.security.spec.PKCS8EncodedKeySpec(keyBytes))
        java.security.cert.CertificateFactory.getInstance("X.509")
            .generateCertificate(pemFile.inputStream())
        true
    }.getOrDefault(false)
}
