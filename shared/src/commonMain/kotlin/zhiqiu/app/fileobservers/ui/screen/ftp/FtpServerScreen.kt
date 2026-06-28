package zhiqiu.app.fileobservers.ui.screen.ftp

import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.ftp_anonymous
import fileobserverskm.shared.generated.resources.ftp_clients
import fileobserverskm.shared.generated.resources.ftp_connection_info
import fileobserverskm.shared.generated.resources.ftp_no_clients
import fileobserverskm.shared.generated.resources.ftp_password
import fileobserverskm.shared.generated.resources.ftp_port
import fileobserverskm.shared.generated.resources.ftp_scan_to_connect
import fileobserverskm.shared.generated.resources.ftp_server_error
import fileobserverskm.shared.generated.resources.ftp_server_running
import fileobserverskm.shared.generated.resources.ftp_server_stopped
import fileobserverskm.shared.generated.resources.ftp_server_status
import fileobserverskm.shared.generated.resources.ftp_server_title
import fileobserverskm.shared.generated.resources.ftp_shared_dir
import fileobserverskm.shared.generated.resources.ftp_start
import fileobserverskm.shared.generated.resources.ftp_stop
import fileobserverskm.shared.generated.resources.ftp_url
import fileobserverskm.shared.generated.resources.ftp_username
import fileobserverskm.shared.generated.resources.ok
import org.jetbrains.compose.resources.stringResource

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import zhiqiu.app.fileobservers.core.ftp.FtpServerManager
import zhiqiu.app.fileobservers.ui.component.QrCode

class FtpServerScreen : Screen {

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val ftpManager = FtpServerManager.instance

        FtpServerScreenContent(
            onBack = { navigator.pop() },
            ftpManager = ftpManager
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FtpServerScreenContent(
    onBack: () -> Unit,
    ftpManager: FtpServerManager
) {
    val state by ftpManager.state.collectAsState()
    val port by ftpManager.port.collectAsState()
    val anonymousEnabled by ftpManager.anonymousEnabled.collectAsState()
    val username by ftpManager.username.collectAsState()
    val password by ftpManager.password.collectAsState()
    val sharedDir by ftpManager.sharedDir.collectAsState()
    val clients by ftpManager.clients.collectAsState()
    val errorMessage by ftpManager.errorMessage.collectAsState()
    val serverIp by ftpManager.serverIp.collectAsState()

    val isRunning = state == FtpServerManager.ServerState.RUNNING
    val clipboardManager = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.ftp_server_title)) },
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
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // Status
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = if (isRunning)
                        MaterialTheme.colorScheme.primaryContainer
                    else
                        MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(Res.string.ftp_server_status),
                            style = MaterialTheme.typography.labelLarge
                        )
                        Text(
                            text = if (isRunning)
                                stringResource(Res.string.ftp_server_running)
                            else
                                stringResource(Res.string.ftp_server_stopped),
                            style = MaterialTheme.typography.titleMedium,
                            color = if (isRunning)
                                MaterialTheme.colorScheme.onPrimaryContainer
                            else
                                MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (state == FtpServerManager.ServerState.RUNNING) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 2.dp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Port
            OutlinedTextField(
                value = port.toString(),
                onValueChange = { value ->
                    value.toIntOrNull()?.let { ftpManager.setPort(it) }
                },
                label = { Text(stringResource(Res.string.ftp_port)) },
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                enabled = !isRunning,
                singleLine = true
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Anonymous access
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(Res.string.ftp_anonymous),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = anonymousEnabled,
                    onCheckedChange = { ftpManager.setAnonymousEnabled(it) },
                    enabled = !isRunning
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Username
            OutlinedTextField(
                value = username,
                onValueChange = { ftpManager.setUsername(it) },
                label = { Text(stringResource(Res.string.ftp_username)) },
                modifier = Modifier.fillMaxWidth(),
                enabled = !isRunning,
                singleLine = true
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Password
            OutlinedTextField(
                value = password,
                onValueChange = { ftpManager.setPassword(it) },
                label = { Text(stringResource(Res.string.ftp_password)) },
                modifier = Modifier.fillMaxWidth(),
                enabled = !isRunning,
                singleLine = true
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Shared directory
            OutlinedTextField(
                value = sharedDir,
                onValueChange = { ftpManager.setSharedDir(it) },
                label = { Text(stringResource(Res.string.ftp_shared_dir)) },
                modifier = Modifier.fillMaxWidth(),
                enabled = !isRunning,
                singleLine = true
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Start/Stop button
            Button(
                onClick = {
                    if (isRunning) {
                        ftpManager.stop()
                    } else {
                        ftpManager.start()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = if (isRunning)
                    ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                else
                    ButtonDefaults.buttonColors()
            ) {
                Text(
                    text = if (isRunning)
                        stringResource(Res.string.ftp_stop)
                    else
                        stringResource(Res.string.ftp_start)
                )
            }

            // Error message
            errorMessage?.let { error ->
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(Res.string.ftp_server_error, error),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            // Connection info
            if (isRunning) {
                Spacer(modifier = Modifier.height(20.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = stringResource(Res.string.ftp_connection_info),
                    style = MaterialTheme.typography.titleMedium
                )

                Spacer(modifier = Modifier.height(8.dp))

                val ftpUrl = ftpManager.getFtpUrl()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(Res.string.ftp_url),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = ftpUrl,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = {
                        clipboardManager.setText(AnnotatedString(ftpUrl))
                    }) {
                        Icon(
                            Icons.Default.ContentCopy,
                            contentDescription = "Copy"
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // QR Code
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = stringResource(Res.string.ftp_scan_to_connect),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    QrCode(
                        content = ftpUrl,
                        size = 180.dp,
                        modifier = Modifier
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Connected clients
                Text(
                    text = stringResource(Res.string.ftp_clients),
                    style = MaterialTheme.typography.titleMedium
                )

                Spacer(modifier = Modifier.height(8.dp))

                if (clients.isEmpty()) {
                    Text(
                        text = stringResource(Res.string.ftp_no_clients),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    clients.forEach { client ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = client.address,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Text(
                                    text = client.username,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
