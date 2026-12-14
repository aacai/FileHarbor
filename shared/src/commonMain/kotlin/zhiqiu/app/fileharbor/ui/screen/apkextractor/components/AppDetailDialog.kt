package zhiqiu.app.fileharbor.ui.screen.apkextractor.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import fileharbor.shared.generated.resources.Res
import fileharbor.shared.generated.resources.apk_extractor_details_title
import fileharbor.shared.generated.resources.apk_extractor_extract
import fileharbor.shared.generated.resources.apk_extractor_tab_system
import fileharbor.shared.generated.resources.apk_extractor_tab_user
import fileharbor.shared.generated.resources.apk_extractor_type
import fileharbor.shared.generated.resources.apk_extractor_updated
import fileharbor.shared.generated.resources.apk_install_path
import fileharbor.shared.generated.resources.apk_package
import fileharbor.shared.generated.resources.apk_size
import fileharbor.shared.generated.resources.apk_version
import fileharbor.shared.generated.resources.apk_view
import org.jetbrains.compose.resources.stringResource
import zhiqiu.applewidgets.kmp.oink.theme.OinkMetrics
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import zhiqiu.app.fileharbor.InstalledAppInfo
import zhiqiu.app.fileharbor.core.util.formatFileSize
import zhiqiu.app.fileharbor.ui.component.DialogOutlinedButton
import zhiqiu.app.fileharbor.ui.component.DialogPrimaryButton
import zhiqiu.app.fileharbor.ui.component.DialogTitle
import zhiqiu.app.fileharbor.ui.component.AppDialog
import zhiqiu.app.fileharbor.ui.m3.Icon
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AppDetailDialog(
    app: InstalledAppInfo,
    icon: ImageBitmap?,
    onView: () -> Unit,
    onExtract: () -> Unit,
    onDismiss: () -> Unit
) {
    val versionText = when {
        app.versionName.isNotBlank() && app.versionCode > 0 -> "${app.versionName} (${app.versionCode})"
        app.versionName.isNotBlank() -> app.versionName
        app.versionCode > 0 -> app.versionCode.toString()
        else -> "—"
    }
    val typeLabel = stringResource(
        if (app.isSystemApp) Res.string.apk_extractor_tab_system else Res.string.apk_extractor_tab_user
    )
    val updatedText = rememberDate(app.lastUpdateTime)

    AppDialog(
        onDismiss = onDismiss,
        title = { DialogTitle(stringResource(Res.string.apk_extractor_details_title)) },
        buttons = {
            DialogOutlinedButton(
                label = stringResource(Res.string.apk_view),
                onClick = onView,
                modifier = Modifier.weight(1f)
            )
            DialogPrimaryButton(
                label = stringResource(Res.string.apk_extractor_extract),
                onClick = onExtract,
                modifier = Modifier.weight(1f)
            )
        }
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            when (val bitmap = icon) {
                null -> Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(OinkTheme.colors.well),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Android,
                        contentDescription = null,
                        tint = OinkTheme.colors.text2
                    )
                }
                else -> Image(
                    bitmap = bitmap,
                    contentDescription = null,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(13.dp))
                )
            }
            Spacer(modifier = Modifier.width(OinkMetrics.Space3))
            Column(modifier = Modifier.weight(1f)) {
                BasicText(
                    text = app.appName,
                    style = OinkTheme.textStyles.label.copy(color = OinkTheme.colors.text),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                BasicText(
                    text = versionText,
                    style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text2),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.height(OinkMetrics.Space3))

        InfoRow(stringResource(Res.string.apk_package), app.packageName)
        InfoRow(stringResource(Res.string.apk_extractor_type), typeLabel)
        InfoRow(stringResource(Res.string.apk_version), versionText)
        InfoRow(stringResource(Res.string.apk_extractor_updated), updatedText)
        if (app.fileSize > 0) {
            InfoRow(stringResource(Res.string.apk_size), app.fileSize.formatFileSize())
        }
        val installDir = remember(app.sourceDir) {
            java.io.File(app.sourceDir).parent ?: app.sourceDir
        }
        InfoRow(stringResource(Res.string.apk_install_path), installDir)
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = OinkMetrics.Space1),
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

@Composable
private fun rememberDate(timestamp: Long): String = remember(timestamp) {
    if (timestamp <= 0L) {
        "—"
    } else {
        runCatching {
            SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(timestamp))
        }.getOrDefault("—")
    }
}
