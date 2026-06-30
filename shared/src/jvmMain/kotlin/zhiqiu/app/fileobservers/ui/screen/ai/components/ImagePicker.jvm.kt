package zhiqiu.app.fileobservers.ui.screen.ai.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import java.awt.FileDialog
import java.awt.Frame
import java.io.File

@Composable
actual fun rememberImagePickerLauncher(
    onImageSelected: (String) -> Unit
): ImagePickerLauncher {
    return remember {
        object : ImagePickerLauncher {
            override fun launch() {
                val frame = Frame()
                val fileDialog = FileDialog(frame, "选择图片", FileDialog.LOAD)
                fileDialog.isMultipleMode = false
                fileDialog.setFilenameFilter { _, name ->
                    name.endsWith(".jpg") || name.endsWith(".jpeg") ||
                    name.endsWith(".png") || name.endsWith(".gif") ||
                    name.endsWith(".bmp") || name.endsWith(".webp")
                }
                fileDialog.isVisible = true
                
                val file = fileDialog.files?.firstOrNull()
                if (file != null) {
                    onImageSelected(file.toURI().toString())
                }
                frame.dispose()
            }
        }
    }
}

@Composable
actual fun rememberCameraLauncher(
    onImageCaptured: (String) -> Unit
): CameraLauncher {
    // 桌面端不支持拍照，返回一个空实现
    return remember {
        object : CameraLauncher {
            override fun launch() {
                // 桌面端不支持拍照功能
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
    // 桌面端使用系统文件对话框，不需要自定义 Compose 对话框
    // 图片选择通过 launcher 实现
}
