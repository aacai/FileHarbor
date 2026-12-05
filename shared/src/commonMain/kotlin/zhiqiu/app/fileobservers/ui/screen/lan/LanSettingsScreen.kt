package zhiqiu.app.fileobservers.ui.screen.lan
import zhiqiu.applewidgets.kmp.theme.LocalContentColor
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import androidx.compose.foundation.text.BasicText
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
import zhiqiu.app.fileobservers.ui.m3.ExperimentalMaterial3Api
import zhiqiu.app.fileobservers.ui.m3.Icon
import zhiqiu.app.fileobservers.ui.m3.IconButton
import zhiqiu.app.fileobservers.ui.m3.Button
import zhiqiu.app.fileobservers.ui.m3.ButtonDefaults
import zhiqiu.app.fileobservers.ui.m3.OutlinedButton
import zhiqiu.app.fileobservers.ui.m3.OutlinedTextField
import zhiqiu.app.fileobservers.ui.m3.Scaffold
import zhiqiu.switcher.PillSwitcher
import zhiqiu.app.fileobservers.ui.m3.TopAppBar
import zhiqiu.app.fileobservers.ui.m3.TopAppBarDefaults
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
        containerColor = OinkTheme.colors.surface,
        topBar = {
            TopAppBar(
                title = {
                    BasicText(
                        text = stringResource(Res.string.lan_settings_title),
                        style = OinkTheme.textStyles.h3.copy(color = LocalContentColor.current)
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
                    containerColor = OinkTheme.colors.surface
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
            BasicText(
                text = stringResource(Res.string.lan_settings_device_name),
                style = OinkTheme.textStyles.h4.copy(color = OinkTheme.colors.text)
            )

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = editedDeviceName,
                onValueChange = { editedDeviceName = it },
                placeholder = { BasicText(
                    text = stringResource(Res.string.lan_settings_device_name_hint),
                    style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                ) },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(24.dp))

            // PIN 保护开关
            BasicText(
                text = stringResource(Res.string.lan_settings_pin),
                style = OinkTheme.textStyles.h4.copy(color = OinkTheme.colors.text)
            )

            BasicText(
                text = stringResource(Res.string.lan_settings_pin_summary),
                style = OinkTheme.textStyles.body.copy(color = OinkTheme.colors.text2)
            )

            Spacer(modifier = Modifier.height(8.dp))

            PillSwitcher(
                checked = editedPinEnabled,
                onCheckedChange = { editedPinEnabled = it }
            )

            if (editedPinEnabled) {
                Spacer(modifier = Modifier.height(16.dp))

                BasicText(
                    text = stringResource(Res.string.lan_settings_pin_set),
                    style = OinkTheme.textStyles.h4.copy(color = OinkTheme.colors.text)
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = editedPin,
                    onValueChange = { input ->
                        if (input.length <= 6 && input.all { it.isDigit() }) {
                            editedPin = input
                        }
                    },
                    placeholder = { BasicText(
                        text = stringResource(Res.string.lan_settings_pin_hint),
                        style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                    ) },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // 文件保存路径
            Spacer(modifier = Modifier.height(24.dp))
            BasicText(
                text = stringResource(Res.string.lan_recv_dir_title),
                style = OinkTheme.textStyles.h4.copy(color = OinkTheme.colors.text)
            )
            BasicText(
                text = stringResource(Res.string.lan_recv_dir_hint),
                style = OinkTheme.textStyles.body.copy(color = OinkTheme.colors.text2)
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = editedReceiveDir,
                onValueChange = { editedReceiveDir = it },
                placeholder = { BasicText(
                    text = getDefaultReceiveDir(),
                    style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                ) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            val pathScope = rememberCoroutineScope()
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { editedReceiveDir = getDefaultReceiveDir() }) {
                    BasicText(
                        text = stringResource(Res.string.lan_recv_dir_default),
                        style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                    )
                }
                OutlinedButton(onClick = {
                    val dir = editedReceiveDir.trim()
                    if (dir.isNotEmpty()) {
                        pathScope.launch { settingsRepository.setLanReceiveDir(dir) }
                        LanViewModelHolder.current()?.setReceiveDirectory(dir)
                    }
                }) {
                    BasicText(
                        text = stringResource(Res.string.lan_recv_dir_apply),
                        style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                    )
                }
                OutlinedButton(onClick = {
                    val dir = editedReceiveDir.trim()
                    if (dir.isNotEmpty()) openFileWithSystem(dir)
                }) {
                    BasicText(
                        text = stringResource(Res.string.lan_recv_dir_open),
                        style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                    )
                }
            }

            // 聊天记录
            Spacer(modifier = Modifier.height(24.dp))
            BasicText(
                text = stringResource(Res.string.lan_chat_clear_all),
                style = OinkTheme.textStyles.h4.copy(color = OinkTheme.colors.text)
            )
            Spacer(modifier = Modifier.height(8.dp))

            val scope = rememberCoroutineScope()
            var showClearAll by remember { mutableStateOf(false) }

            Button(
                onClick = { showClearAll = true },
                colors = ButtonDefaults.buttonColors(
                    containerColor = OinkTheme.colors.dangerSoft,
                    contentColor = OinkTheme.colors.danger
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                BasicText(
                    text = stringResource(Res.string.lan_chat_clear_all),
                    style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                )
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
