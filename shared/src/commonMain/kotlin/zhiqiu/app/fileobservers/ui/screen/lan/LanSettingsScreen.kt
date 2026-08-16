package zhiqiu.app.fileobservers.ui.screen.lan

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import zhiqiu.app.fileobservers.data.LanChatStore
import zhiqiu.app.fileobservers.data.SettingsRepository
import zhiqiu.app.fileobservers.getDefaultReceiveDir
import zhiqiu.app.fileobservers.openFileWithSystem
import zhiqiu.app.fileobservers.ui.component.MessageDialog
import zhiqiu.app.fileobservers.ui.screen.lan.model.LanEvent
import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.lan_settings_title
import fileobserverskm.shared.generated.resources.lan_settings_device_name
import fileobserverskm.shared.generated.resources.lan_settings_device_name_hint
import fileobserverskm.shared.generated.resources.lan_settings_pin
import fileobserverskm.shared.generated.resources.lan_settings_pin_summary
import fileobserverskm.shared.generated.resources.lan_settings_pin_set
import fileobserverskm.shared.generated.resources.lan_settings_pin_hint
import fileobserverskm.shared.generated.resources.lan_recv_dir_title
import fileobserverskm.shared.generated.resources.lan_recv_dir_hint
import fileobserverskm.shared.generated.resources.lan_recv_dir_default
import fileobserverskm.shared.generated.resources.lan_recv_dir_apply
import fileobserverskm.shared.generated.resources.lan_recv_dir_open
import fileobserverskm.shared.generated.resources.lan_back
import fileobserverskm.shared.generated.resources.lan_chat_clear_all
import fileobserverskm.shared.generated.resources.lan_chat_clear_all_confirm
import fileobserverskm.shared.generated.resources.cancel

/**
 * 局域网设置页面
 */
class LanSettingsScreen : Screen {

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        LanSettingsScreenContent(
            onBack = { navigator.pop() }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LanSettingsScreenContent(
    onBack: () -> Unit,
    settingsRepository: SettingsRepository = remember { SettingsRepository() }
) {
    val deviceName by settingsRepository.lanDeviceName.collectAsState(initial = "")
    val pinEnabled by settingsRepository.lanPinEnabled.collectAsState(initial = SettingsRepository.VALUE_FALSE)
    val receiveDir by settingsRepository.lanReceiveDir.collectAsState(initial = settingsRepository.lanReceiveDirFirst)
    var editedReceiveDir by remember { mutableStateOf(receiveDir) }
    LaunchedEffect(receiveDir) { editedReceiveDir = receiveDir }

    var editedDeviceName by remember { mutableStateOf(deviceName) }
    var editedPin by remember { mutableStateOf("") }
    var editedPinEnabled by remember { mutableStateOf(pinEnabled == SettingsRepository.VALUE_TRUE) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(Res.string.lan_settings_title),
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(Res.string.lan_back)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
        ) {
            // 设备名称
            Text(
                text = stringResource(Res.string.lan_settings_device_name),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = editedDeviceName,
                onValueChange = { editedDeviceName = it },
                placeholder = { Text(stringResource(Res.string.lan_settings_device_name_hint)) },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(24.dp))

            // PIN 保护开关
            Text(
                text = stringResource(Res.string.lan_settings_pin),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = stringResource(Res.string.lan_settings_pin_summary),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(8.dp))

            Switch(
                checked = editedPinEnabled,
                onCheckedChange = { editedPinEnabled = it }
            )

            if (editedPinEnabled) {
                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = stringResource(Res.string.lan_settings_pin_set),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = editedPin,
                    onValueChange = { input ->
                        if (input.length <= 6 && input.all { it.isDigit() }) {
                            editedPin = input
                        }
                    },
                    placeholder = { Text(stringResource(Res.string.lan_settings_pin_hint)) },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // 文件保存路径
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = stringResource(Res.string.lan_recv_dir_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(Res.string.lan_recv_dir_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = editedReceiveDir,
                onValueChange = { editedReceiveDir = it },
                placeholder = { Text(getDefaultReceiveDir()) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            val pathScope = rememberCoroutineScope()
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { editedReceiveDir = getDefaultReceiveDir() }) {
                    Text(stringResource(Res.string.lan_recv_dir_default))
                }
                OutlinedButton(onClick = {
                    val dir = editedReceiveDir.trim()
                    if (dir.isNotEmpty()) {
                        pathScope.launch { settingsRepository.setLanReceiveDir(dir) }
                        LanViewModelHolder.current()?.setReceiveDirectory(dir)
                    }
                }) {
                    Text(stringResource(Res.string.lan_recv_dir_apply))
                }
                OutlinedButton(onClick = {
                    val dir = editedReceiveDir.trim()
                    if (dir.isNotEmpty()) openFileWithSystem(dir)
                }) {
                    Text(stringResource(Res.string.lan_recv_dir_open))
                }
            }

            // 聊天记录
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = stringResource(Res.string.lan_chat_clear_all),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))

            val scope = rememberCoroutineScope()
            var showClearAll by remember { mutableStateOf(false) }

            Button(
                onClick = { showClearAll = true },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.error
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(Res.string.lan_chat_clear_all))
            }

            if (showClearAll) {
                MessageDialog(
                    title = stringResource(Res.string.lan_chat_clear_all),
                    message = stringResource(Res.string.lan_chat_clear_all_confirm),
                    confirmLabel = stringResource(Res.string.lan_chat_clear_all),
                    dismissLabel = stringResource(Res.string.cancel),
                    destructive = true,
                    onConfirm = {
                        showClearAll = false
                        scope.launch { LanChatStore.clearAll() }
                        LanViewModelHolder.current()?.onEvent(LanEvent.ClearAllMessages)
                    },
                    onDismiss = { showClearAll = false }
                )
            }
        }
    }
}
