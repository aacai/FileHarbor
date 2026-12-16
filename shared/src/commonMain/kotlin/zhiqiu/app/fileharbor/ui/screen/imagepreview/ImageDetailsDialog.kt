package zhiqiu.app.fileharbor.ui.screen.imagepreview

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import fileharbor.shared.generated.resources.Res
import fileharbor.shared.generated.resources.close
import fileharbor.shared.generated.resources.file_detail_modified
import fileharbor.shared.generated.resources.file_detail_path
import fileharbor.shared.generated.resources.file_detail_size
import fileharbor.shared.generated.resources.file_detail_type
import fileharbor.shared.generated.resources.image_details
import fileharbor.shared.generated.resources.image_dimensions
import fileharbor.shared.generated.resources.image_dimensions_value
import fileharbor.shared.generated.resources.image_set_wallpaper
import fileharbor.shared.generated.resources.image_wallpaper_unavailable
import fileharbor.shared.generated.resources.type_unknown
import java.io.File
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
import zhiqiu.app.fileharbor.core.util.formatFileSize
import zhiqiu.app.fileharbor.readImageDimensions
import zhiqiu.app.fileharbor.readImageFormat
import zhiqiu.app.fileharbor.setImageWallpaper
import zhiqiu.app.fileharbor.supportsImageWallpaper
import zhiqiu.app.fileharbor.ui.component.AppDialog
import zhiqiu.app.fileharbor.ui.component.DialogTextButton
import zhiqiu.app.fileharbor.ui.component.DialogTitle
import zhiqiu.app.fileharbor.ui.component.rememberCustomToastState
import zhiqiu.applewidgets.kmp.oink.basic.OinkText
import zhiqiu.applewidgets.kmp.oink.theme.OinkMetrics
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme

private data class ImageDetails(
    val bytes: Long?,
    val modified: String?,
    val dimensions: Pair<Int, Int>?,
    val format: String?,
)

@Composable
internal fun ImageDetailsDialog(path: String, onDismiss: () -> Unit) {
    val file = remember(path) { File(path) }
    val details by produceState<ImageDetails?>(initialValue = null, path) {
        value = withContext(Dispatchers.IO) {
            val exists = file.isFile
            ImageDetails(
                bytes = if (exists) file.length() else null,
                modified = file.lastModified().takeIf { it > 0 }?.let {
                    DateFormat.getDateTimeInstance().format(Date(it))
                },
                dimensions = readImageDimensions(path),
                format = readImageFormat(path),
            )
        }
    }
    val scope = rememberCoroutineScope()
    val toast = rememberCustomToastState()
    val unavailable = stringResource(Res.string.image_wallpaper_unavailable)
    val wallpaperSupported = remember { supportsImageWallpaper() }

    AppDialog(
        onDismiss = onDismiss,
        title = { DialogTitle(stringResource(Res.string.image_details)) },
        contextLine = file.name,
        scrollContent = true,
        buttons = {
            if (wallpaperSupported) {
                DialogTextButton(label = stringResource(Res.string.image_set_wallpaper), onClick = {
                    scope.launch {
                        if (setImageWallpaper(path)) onDismiss() else toast.show(unavailable)
                    }
                })
            }
            DialogTextButton(label = stringResource(Res.string.close), onClick = onDismiss)
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(OinkMetrics.Space2)) {
            details?.dimensions?.let { (width, height) ->
                ImageDetailField(
                    stringResource(Res.string.image_dimensions),
                    stringResource(Res.string.image_dimensions_value, width, height),
                )
            }
            details?.let {
                ImageDetailField(
                    stringResource(Res.string.file_detail_type),
                    it.format ?: stringResource(Res.string.type_unknown),
                )
            }
            details?.bytes?.let { ImageDetailField(stringResource(Res.string.file_detail_size), it.formatFileSize()) }
            details?.modified?.let { ImageDetailField(stringResource(Res.string.file_detail_modified), it) }
            ImageDetailField(stringResource(Res.string.file_detail_path), path)
        }
    }
}

@Composable
private fun ImageDetailField(label: String, value: String) {
    Column {
        OinkText(text = label, style = OinkTheme.textStyles.caption, color = OinkTheme.colors.text2)
        OinkText(text = value, style = OinkTheme.textStyles.body, color = OinkTheme.colors.text)
    }
}
