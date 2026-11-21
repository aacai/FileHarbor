package zhiqiu.app.fileobservers.ui.screen.qrscanner

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import zhiqiu.app.fileobservers.ui.m3.MaterialTheme
import zhiqiu.app.fileobservers.ui.m3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

@Composable
actual fun CameraPreview(
    onQrCodeScanned: (String) -> Unit,
    modifier: Modifier
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "QR code scanning is not available on Desktop.\nPlease enter the FTP URL manually.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
