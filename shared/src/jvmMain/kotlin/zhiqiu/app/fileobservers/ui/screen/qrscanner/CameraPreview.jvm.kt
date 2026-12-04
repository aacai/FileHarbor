package zhiqiu.app.fileobservers.ui.screen.qrscanner
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.layout.fillMaxSize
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
        BasicText(
            text = "QR code scanning is not available on Desktop.\nPlease enter the FTP URL manually.",
            style = OinkTheme.textStyles.body.copy(color = OinkTheme.colors.text2)
        )
    }
}
