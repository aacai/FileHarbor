package zhiqiu.app.fileobservers.ui.screen.qrscanner
import zhiqiu.applewidgets.kmp.theme.LocalContentColor
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import androidx.compose.foundation.text.BasicText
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
import zhiqiu.app.fileobservers.ui.m3.Button
import zhiqiu.app.fileobservers.ui.m3.ExperimentalMaterial3Api
import zhiqiu.app.fileobservers.ui.m3.Icon
import zhiqiu.app.fileobservers.ui.m3.IconButton
import zhiqiu.app.fileobservers.ui.m3.OutlinedTextField
import zhiqiu.app.fileobservers.ui.m3.Scaffold
import zhiqiu.app.fileobservers.ui.m3.TextButton
import zhiqiu.app.fileobservers.ui.m3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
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
                title = { BasicText(
                    text = stringResource(Res.string.ftp_scan_to_connect),
                    style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                ) },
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
                label = { BasicText(
                    text = "URL",
                    style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                ) },
                placeholder = { BasicText(
                    text = "ftp:// or https://",
                    style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                ) },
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
                BasicText(
                    text = if (isFtpUrl) stringResource(Res.string.confirm)
                    else "Open in Browser",
                    style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            TextButton(onClick = onBack) {
                BasicText(
                    text = stringResource(Res.string.cancel),
                    style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                )
            }
        }
    }
}

@Composable
expect fun CameraPreview(
    onQrCodeScanned: (String) -> Unit,
    modifier: Modifier = Modifier
)
