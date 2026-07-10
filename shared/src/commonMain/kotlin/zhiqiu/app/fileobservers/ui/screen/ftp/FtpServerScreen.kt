package zhiqiu.app.fileobservers.ui.screen.ftp

import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.ftp_anonymous
import fileobserverskm.shared.generated.resources.ftp_auth_settings
import fileobserverskm.shared.generated.resources.ftp_clients
import fileobserverskm.shared.generated.resources.ftp_connection_info
import fileobserverskm.shared.generated.resources.ftp_no_clients
import fileobserverskm.shared.generated.resources.ftp_password
import fileobserverskm.shared.generated.resources.ftp_port
import fileobserverskm.shared.generated.resources.ftp_request_battery_exemption
import fileobserverskm.shared.generated.resources.ftp_scan_to_connect
import fileobserverskm.shared.generated.resources.ftp_self_test
import fileobserverskm.shared.generated.resources.ftp_self_test_failed
import fileobserverskm.shared.generated.resources.ftp_self_test_success
import fileobserverskm.shared.generated.resources.ftp_self_testing
import fileobserverskm.shared.generated.resources.ftp_server_config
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

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Circle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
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
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ClipboardManager
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import zhiqiu.app.fileobservers.core.ftp.FtpClientInfo
import zhiqiu.app.fileobservers.core.ftp.FtpClientManager
import zhiqiu.app.fileobservers.core.ftp.FtpServerManager
import zhiqiu.app.fileobservers.core.ftp.isBatteryOptimizationExempted
import zhiqiu.app.fileobservers.core.ftp.requestBatteryOptimizationExemption
import zhiqiu.app.fileobservers.core.ftp.requestNotificationPermission
import zhiqiu.app.fileobservers.core.ftp.startFtpForegroundService
import zhiqiu.app.fileobservers.core.ftp.stopFtpForegroundService
import zhiqiu.app.fileobservers.data.room.FtpMountEntity
import zhiqiu.app.fileobservers.ui.component.DirectoryPickerDialog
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

    val isRunning = state == FtpServerManager.ServerState.RUNNING
    val clipboardManager = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    var showDirectoryPicker by remember { mutableStateOf(false) }

    val textFieldShape = RoundedCornerShape(12.dp)
    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
    )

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
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            item { StatusCard(isRunning = isRunning) }

            item {
                ServerConfigCard(
                    port = port,
                    sharedDir = sharedDir,
                    anonymousEnabled = anonymousEnabled,
                    username = username,
                    password = password,
                    isRunning = isRunning,
                    ftpManager = ftpManager,
                    onPickDirectory = { showDirectoryPicker = true },
                    textFieldShape = textFieldShape,
                    textFieldColors = textFieldColors
                )
            }

            item {
                StartStopButton(
                    isRunning = isRunning,
                    onToggle = {
                        if (isRunning) {
                            ftpManager.stop()
                            stopFtpForegroundService()
                        } else {
                            requestNotificationPermission()
                            startFtpForegroundService()
                            ftpManager.start()
                        }
                    }
                )
            }

            errorMessage?.let { error ->
                item { ErrorMessageText(error = error) }
            }

            if (isRunning) {
                item { BatteryOptimizationButton() }

                item {
                    ConnectionInfoCard(
                        ftpManager = ftpManager,
                        port = port,
                        username = username,
                        password = password,
                        clipboardManager = clipboardManager,
                        scope = scope,
                        textFieldShape = textFieldShape,
                        textFieldColors = textFieldColors
                    )
                }

                ConnectedClientsSection(clients = clients)
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    if (showDirectoryPicker) {
        DirectoryPickerDialog(
            initialPath = sharedDir,
            onDismiss = { showDirectoryPicker = false },
            onConfirm = { selectedPath ->
                ftpManager.setSharedDir(selectedPath)
                showDirectoryPicker = false
            }
        )
    }
}

// region Status
@Composable
private fun StatusCard(isRunning: Boolean) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp),
        shape = RoundedCornerShape(16.dp),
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
            Icon(
                imageVector = Icons.Filled.Circle,
                contentDescription = null,
                modifier = Modifier.size(12.dp),
                tint = if (isRunning) Color(0xFF4CAF50) else Color(0xFF9E9E9E)
            )
        }
    }
}
// endregion

// region Server config
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ServerConfigCard(
    port: Int,
    sharedDir: String,
    anonymousEnabled: Boolean,
    username: String,
    password: String,
    isRunning: Boolean,
    ftpManager: FtpServerManager,
    onPickDirectory: () -> Unit,
    textFieldShape: RoundedCornerShape,
    textFieldColors: TextFieldColors
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(Res.string.ftp_server_config),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = port.toString(),
                onValueChange = { it.toIntOrNull()?.let(ftpManager::setPort) },
                label = { Text(stringResource(Res.string.ftp_port)) },
                modifier = Modifier.fillMaxWidth(),
                shape = textFieldShape,
                colors = textFieldColors,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                enabled = !isRunning,
                singleLine = true
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = sharedDir,
                    onValueChange = ftpManager::setSharedDir,
                    label = { Text(stringResource(Res.string.ftp_shared_dir)) },
                    modifier = Modifier.weight(1f),
                    shape = textFieldShape,
                    colors = textFieldColors,
                    enabled = !isRunning,
                    singleLine = true
                )
                if (!isRunning) {
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(onClick = onPickDirectory) {
                        Icon(
                            imageVector = Icons.Default.Folder,
                            contentDescription = "选择文件夹",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            AuthSection(
                anonymousEnabled = anonymousEnabled,
                username = username,
                password = password,
                isRunning = isRunning,
                ftpManager = ftpManager,
                textFieldShape = textFieldShape,
                textFieldColors = textFieldColors
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthSection(
    anonymousEnabled: Boolean,
    username: String,
    password: String,
    isRunning: Boolean,
    ftpManager: FtpServerManager,
    textFieldShape: RoundedCornerShape,
    textFieldColors: TextFieldColors
) {
    var authExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { authExpanded = !authExpanded }
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (authExpanded)
                Icons.Default.KeyboardArrowUp
            else
                Icons.Default.KeyboardArrowDown,
            contentDescription = "展开/折叠",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = stringResource(Res.string.ftp_auth_settings),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
    }

    AnimatedVisibility(
        visible = authExpanded,
        enter = expandVertically(),
        exit = shrinkVertically()
    ) {
        Column {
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
                    onCheckedChange = ftpManager::setAnonymousEnabled,
                    enabled = !isRunning
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = username,
                onValueChange = ftpManager::setUsername,
                label = { Text(stringResource(Res.string.ftp_username)) },
                modifier = Modifier.fillMaxWidth(),
                shape = textFieldShape,
                colors = textFieldColors,
                enabled = !isRunning,
                singleLine = true
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = password,
                onValueChange = ftpManager::setPassword,
                label = { Text(stringResource(Res.string.ftp_password)) },
                modifier = Modifier.fillMaxWidth(),
                shape = textFieldShape,
                colors = textFieldColors,
                enabled = !isRunning,
                singleLine = true
            )
        }
    }
}
// endregion

// region Start/Stop
@Composable
private fun StartStopButton(isRunning: Boolean, onToggle: () -> Unit) {
    Button(
        onClick = onToggle,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp),
        shape = RoundedCornerShape(12.dp),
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
}
// endregion

// region Error
@Composable
private fun ErrorMessageText(error: String) {
    Text(
        text = stringResource(Res.string.ftp_server_error, error),
        color = MaterialTheme.colorScheme.error,
        style = MaterialTheme.typography.bodySmall,
        modifier = Modifier.padding(top = 8.dp)
    )
}
// endregion

// region Battery optimization
@Composable
private fun BatteryOptimizationButton() {
    var batteryExempted by remember { mutableStateOf(isBatteryOptimizationExempted()) }
    if (!batteryExempted) {
        Button(
            onClick = {
                requestBatteryOptimizationExemption()
                batteryExempted = isBatteryOptimizationExempted()
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer
            )
        ) {
            Text(stringResource(Res.string.ftp_request_battery_exemption))
        }
    }
}
// endregion

// region Connection info
private sealed interface SelfTestResult {
    data class Success(val count: Int) : SelfTestResult
    data class Failure(val message: String) : SelfTestResult
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ConnectionInfoCard(
    ftpManager: FtpServerManager,
    port: Int,
    username: String,
    password: String,
    clipboardManager: ClipboardManager,
    scope: CoroutineScope,
    textFieldShape: RoundedCornerShape,
    textFieldColors: TextFieldColors
) {
    var isTestingSelf by remember { mutableStateOf(false) }
    var selfTestResult by remember { mutableStateOf<SelfTestResult?>(null) }

    val ftpUrl = ftpManager.getFtpUrl()

    HorizontalDivider(
        modifier = Modifier.padding(top = 20.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    )
    Spacer(modifier = Modifier.height(16.dp))

    Text(
        text = stringResource(Res.string.ftp_connection_info),
        style = MaterialTheme.typography.titleMedium
    )

    Spacer(modifier = Modifier.height(8.dp))

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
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
    }

    Spacer(modifier = Modifier.height(16.dp))

    Row(verticalAlignment = Alignment.CenterVertically) {
        Button(
            onClick = {
                isTestingSelf = true
                selfTestResult = null
                scope.launch {
                    val mount = FtpMountEntity(
                        displayName = "self-test",
                        host = "127.0.0.1",
                        port = port,
                        username = username,
                        password = password,
                        rootPath = "/",
                        protocol = "ftp"
                    )
                    selfTestResult = withContext(Dispatchers.IO) {
                        FtpClientManager.listFiles(mount, "/")
                    }.fold(
                        onSuccess = { SelfTestResult.Success(it.size) },
                        onFailure = { SelfTestResult.Failure(it.message ?: "") }
                    )
                    isTestingSelf = false
                }
            },
            enabled = !isTestingSelf,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer
            )
        ) {
            Text(
                text = if (isTestingSelf)
                    stringResource(Res.string.ftp_self_testing)
                else
                    stringResource(Res.string.ftp_self_test),
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }

        if (isTestingSelf) {
            Spacer(modifier = Modifier.width(12.dp))
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp
            )
        }
    }

    selfTestResult?.let { result ->
        Spacer(modifier = Modifier.height(8.dp))
        val (text, isError) = when (result) {
            is SelfTestResult.Success ->
                stringResource(Res.string.ftp_self_test_success, result.count) to false
            is SelfTestResult.Failure ->
                stringResource(Res.string.ftp_self_test_failed, result.message) to true
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
        )
    }

    Spacer(modifier = Modifier.height(16.dp))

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
            size = 180.dp
        )
    }

    Spacer(modifier = Modifier.height(16.dp))
}
// endregion

// region Connected clients
private fun LazyListScope.ConnectedClientsSection(clients: List<FtpClientInfo>) {
    item {
        Text(
            text = stringResource(Res.string.ftp_clients),
            style = MaterialTheme.typography.titleMedium
        )
        Spacer(modifier = Modifier.height(8.dp))
    }

    if (clients.isEmpty()) {
        item {
            Text(
                text = stringResource(Res.string.ftp_no_clients),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    } else {
        items(clients, key = { it.address }) { client ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                shape = RoundedCornerShape(12.dp)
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
// endregion
