package zhiqiu.app.fileobservers.ui.screen.ai.components

import androidx.compose.runtime.Composable

@Composable
expect fun rememberImagePickerLauncher(
    onImageSelected: (String) -> Unit
): ImagePickerLauncher

@Composable
expect fun rememberCameraLauncher(
    onImageCaptured: (String) -> Unit
): CameraLauncher

interface ImagePickerLauncher {
    fun launch()
}

interface CameraLauncher {
    fun launch()
}

@Composable
expect fun ImagePickerDialog(
    show: Boolean,
    onDismiss: () -> Unit,
    onImageSelected: (String) -> Unit
)
