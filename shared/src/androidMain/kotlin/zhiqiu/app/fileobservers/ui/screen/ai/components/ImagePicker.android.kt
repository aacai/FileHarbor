package zhiqiu.app.fileobservers.ui.screen.ai.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import java.io.File

@Composable
actual fun rememberImagePickerLauncher(
    onImageSelected: (String) -> Unit
): ImagePickerLauncher {
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            onImageSelected(it.toString())
        }
    }
    return remember {
        object : ImagePickerLauncher {
            override fun launch() {
                launcher.launch("image/*")
            }
        }
    }
}

@Composable
actual fun rememberCameraLauncher(
    onImageCaptured: (String) -> Unit
): CameraLauncher {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success: Boolean ->
        if (success) {
            // 获取临时文件的 URI
            val tempFile = File(context.cacheDir, "camera_photo_${System.currentTimeMillis()}.jpg")
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                tempFile
            )
            onImageCaptured(uri.toString())
        }
    }
    return remember {
        object : CameraLauncher {
            override fun launch() {
                val tempFile = File(context.cacheDir, "camera_photo_${System.currentTimeMillis()}.jpg")
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    tempFile
                )
                launcher.launch(uri)
            }
        }
    }
}

@Composable
actual fun ImagePickerDialog(
    show: Boolean,
    onDismiss: () -> Unit,
    onImageSelected: (String) -> Unit
) {
    // Android 使用系统相册选择器，不需要自定义对话框
    // 图片选择通过 launcher 实现
}
