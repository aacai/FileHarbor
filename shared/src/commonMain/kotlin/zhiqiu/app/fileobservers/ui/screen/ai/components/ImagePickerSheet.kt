package zhiqiu.app.fileobservers.ui.screen.ai.components
import zhiqiu.applewidgets.kmp.theme.LocalContentColor
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PhotoLibrary
import zhiqiu.app.fileobservers.ui.m3.ExperimentalMaterial3Api
import zhiqiu.app.fileobservers.ui.m3.Icon
import zhiqiu.app.fileobservers.ui.m3.ModalBottomSheet
import zhiqiu.app.fileobservers.ui.m3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.image_picker_pick_from_gallery
import fileobserverskm.shared.generated.resources.image_picker_take_photo

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImagePickerSheet(
    show: Boolean,
    onDismiss: () -> Unit,
    onPickFromGallery: () -> Unit,
    onTakePhoto: () -> Unit
) {
    if (!show) return

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(modifier = Modifier.padding(bottom = 32.dp)) {
            // 从相册选择
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        onPickFromGallery()
                        onDismiss()
                    }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.PhotoLibrary,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                    tint = OinkTheme.colors.text
                )
                Spacer(modifier = Modifier.width(12.dp))
                BasicText(
                    text = stringResource(Res.string.image_picker_pick_from_gallery),
                    modifier = Modifier.weight(1f),
                    style = OinkTheme.textStyles.bodyLarge.copy(color = LocalContentColor.current)
                )
            }

            // 拍照
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        onTakePhoto()
                        onDismiss()
                    }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.CameraAlt,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                    tint = OinkTheme.colors.text
                )
                Spacer(modifier = Modifier.width(12.dp))
                BasicText(
                    text = stringResource(Res.string.image_picker_take_photo),
                    modifier = Modifier.weight(1f),
                    style = OinkTheme.textStyles.bodyLarge.copy(color = LocalContentColor.current)
                )
            }
        }
    }
}
