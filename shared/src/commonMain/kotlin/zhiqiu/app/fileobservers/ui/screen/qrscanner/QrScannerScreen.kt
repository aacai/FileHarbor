package zhiqiu.app.fileobservers.ui.screen.qrscanner

import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.cancel
import fileobserverskm.shared.generated.resources.confirm
import fileobserverskm.shared.generated.resources.ftp_scan_to_connect
import org.jetbrains.compose.resources.stringResource

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import java.net.URI

data class FtpUrlParams(
    val host: String = "",
    val port: Int = 21,
    val username: String = "",
    val password: String = "",
    val path: String = "",
    val protocol: String = "ftp"
)

fun parseFtpUrl(url: String): FtpUrlParams {
    return try {
        val uri = URI(url)
        val protocol = uri.scheme ?: "ftp"
        val host = uri.host ?: ""
        val port = if (uri.port > 0) uri.port else if (protocol == "sftp") 22 else 21
        val userInfo = uri.userInfo
        val username = userInfo?.substringBefore(':') ?: ""
        val password = userInfo?.substringAfter(':') ?: ""
        val path = uri.path?.trimStart('/') ?: ""

        FtpUrlParams(
            host = host,
            port = port,
            username = username,
            password = password,
            path = path,
            protocol = protocol
        )
    } catch (_: Exception) {
        FtpUrlParams()
    }
}

class QrScannerScreen : Screen {

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val uriHandler = LocalUriHandler.current

        QrScannerScreenContent(
            onBack = { navigator.pop() },
            onUrlScanned = { url ->
                navigator.pop()
                if (url.startsWith("ftp://") || url.startsWith("sftp://")) {
                    // FTP/SFTP URL - the caller will handle opening the add dialog
                } else {
                    // HTTP/HTTPS or other URL - open in system browser
                    uriHandler.openUri(url)
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QrScannerScreenContent(
    onBack: () -> Unit,
    onUrlScanned: (String) -> Unit
) {
    var inputUrl by remember { mutableStateOf("") }
    val uriHandler = LocalUriHandler.current

    val isFtpUrl = inputUrl.startsWith("ftp://") || inputUrl.startsWith("sftp://")
    val isHttpUrl = inputUrl.startsWith("http://") || inputUrl.startsWith("https://")
    val isValidUrl = inputUrl.isNotBlank() && (isFtpUrl || isHttpUrl)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.ftp_scan_to_connect)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "back"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CameraPreview(
                onQrCodeScanned = { url ->
                    inputUrl = url
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = inputUrl,
                onValueChange = { inputUrl = it },
                label = { Text("URL") },
                placeholder = { Text("ftp:// or https://") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = {
                    if (isValidUrl) {
                        onUrlScanned(inputUrl)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = isValidUrl
            ) {
                Text(
                    text = if (isFtpUrl) stringResource(Res.string.confirm)
                    else "Open in Browser"
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            TextButton(onClick = onBack) {
                Text(stringResource(Res.string.cancel))
            }
        }
    }
}

@Composable
expect fun CameraPreview(
    onQrCodeScanned: (String) -> Unit,
    modifier: Modifier = Modifier
)
