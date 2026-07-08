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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import zhiqiu.app.fileobservers.core.ftp.FtpClientManager
import zhiqiu.app.fileobservers.core.ftp.FtpServerManager
import zhiqiu.app.fileobservers.core.ftp.startFtpForegroundService
import zhiqiu.app.fileobservers.core.ftp.stopFtpForegroundService
import zhiqiu.app.fileobservers.core.ftp.isBatteryOptimizationExempted
import zhiqiu.app.fileobservers.core.ftp.requestBatteryOptimizationExemption
import zhiqiu.app.fileobservers.core.ftp.requestNotificationPermission
import zhiqiu.app.fileobservers.data.room.FtpMountEntity
import zhiqiu.app.fileobservers.ui.component.QrCode
import zhiqiu.app.fileobservers.ui.component.DirectoryPickerDialog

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

    var authExpanded by remember { mutableStateOf(false) }
    var batteryExempted by remember { mutableStateOf(isBatteryOptimizationExempted()) }
    var isTestingSelf by remember { mutableStateOf(false) }
    var selfTestResult by remember { mutableStateOf<String?>(null) }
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
            // Status
            item {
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

            // Server Config
            item {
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
                            text = "服务器配置",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = port.toString(),
                            onValueChange = { value ->
                                value.toIntOrNull()?.let { ftpManager.setPort(it) }
                            },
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
                                onValueChange = { ftpManager.setSharedDir(it) },
                                label = { Text(stringResource(Res.string.ftp_shared_dir)) },
                                modifier = Modifier.weight(1f),
                                shape = textFieldShape,
                                colors = textFieldColors,
                                enabled = !isRunning,
                                singleLine = true
                            )
                            if (!isRunning) {
                                Spacer(modifier = Modifier.width(8.dp))
                                IconButton(
                                    onClick = { showDirectoryPicker = true }
                                ) {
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

                        // Collapsible auth section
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
                                text = "认证设置",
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
                                        onCheckedChange = { ftpManager.setAnonymousEnabled(it) },
                                        enabled = !isRunning
                                    )
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                OutlinedTextField(
                                    value = username,
                                    onValueChange = { ftpManager.setUsername(it) },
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
                                    onValueChange = { ftpManager.setPassword(it) },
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
                }
            }

            // Start/Stop button
            item {
                Button(
                    onClick = {
                    if (isRunning) {
                        ftpManager.stop()
                        stopFtpForegroundService()
                    } else {
                        requestNotificationPermission()
                        startFtpForegroundService()
                        ftpManager.start()
                    }
                },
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

            // Error message
            errorMessage?.let { error ->
                item {
                    Text(
                        text = stringResource(Res.string.ftp_server_error, error),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }

            // Battery optimization
            if (isRunning && !batteryExempted) {
                item {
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
                        Text("申请电池优化排除")
                    }
                }
            }

            // Connection info
            if (isRunning) {
                item {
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

                    val ftpUrl = ftpManager.getFtpUrl()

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
                                    val result = withContext(Dispatchers.IO) {
                                        FtpClientManager.listFiles(mount, "/")
                                    }
                                    selfTestResult = result.fold(
                                        onSuccess = { files -> "自测成功！共 ${files.size} 个文件/目录" },
                                        onFailure = { e -> "自测失败：${e.message}" }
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
                                text = if (isTestingSelf) "自测中..." else "自测 FTP 服务",
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }

                        if (isTestingSelf) {
                            Spacer(modifier = Modifier.width(12.dp))
                            androidx.compose.material3.CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp
                            )
                        }
                    }

                    selfTestResult?.let { result ->
                        Spacer(modifier = Modifier.height(8.dp))
                        val isError = result.startsWith("自测失败")
                        Text(
                            text = result,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                        )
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
                }

                // Connected clients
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
                    items(clients.size) { index ->
                        val client = clients[index]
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