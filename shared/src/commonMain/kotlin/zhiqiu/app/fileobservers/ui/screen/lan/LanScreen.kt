package zhiqiu.app.fileobservers.ui.screen.lan

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiFind
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import kotlinx.coroutines.flow.collectLatest
import org.jetbrains.compose.resources.stringResource
import zhiqiu.app.fileobservers.domain.model.DeviceType
import zhiqiu.app.fileobservers.domain.model.FileTransfer
import zhiqiu.app.fileobservers.domain.model.LanDevice
import zhiqiu.app.fileobservers.ui.component.CustomToastHost
import zhiqiu.app.fileobservers.ui.component.ToastPosition
import zhiqiu.app.fileobservers.ui.component.rememberCustomToastState
import zhiqiu.app.fileobservers.ui.screen.lan.components.PinInputDialog
import zhiqiu.app.fileobservers.ui.screen.lan.components.ReceiveConfirmDialog
import zhiqiu.app.fileobservers.ui.screen.lan.components.LocalDeviceBanner
import zhiqiu.app.fileobservers.ui.screen.lan.components.EmptyDiscoveryState
import zhiqiu.app.fileobservers.ui.screen.lan.components.PairingDeviceRow
import zhiqiu.app.fileobservers.ui.screen.lan.components.LanDebugSection
import zhiqiu.app.fileobservers.ui.screen.lan.components.LanPrimary
import zhiqiu.app.fileobservers.ui.screen.lan.components.PairBlue
import zhiqiu.app.fileobservers.ui.screen.lan.components.PairBlueDark
import zhiqiu.app.fileobservers.ui.screen.lan.components.PairOnline
import zhiqiu.app.fileobservers.ui.screen.lan.model.ConnectionStatus
import zhiqiu.app.fileobservers.ui.screen.lan.model.DiscoveryLog
import zhiqiu.app.fileobservers.ui.screen.lan.model.LanDiscoveryPhase
import zhiqiu.app.fileobservers.ui.screen.lan.model.LanEffect
import zhiqiu.app.fileobservers.ui.screen.lan.model.LanEvent
import zhiqiu.app.fileobservers.ui.screen.lan.model.NetworkDebugInfo
import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.lan_back
import fileobserverskm.shared.generated.resources.lan_device_connected
import fileobserverskm.shared.generated.resources.lan_device_none
import fileobserverskm.shared.generated.resources.lan_device_offline
import fileobserverskm.shared.generated.resources.lan_device_searching
import fileobserverskm.shared.generated.resources.lan_refresh
import fileobserverskm.shared.generated.resources.lan_screen_title
import fileobserverskm.shared.generated.resources.lan_settings

/**
 * 局域网配对页：只负责发现附近设备；点击设备进入聊天页。
 */
class LanScreen : Screen {

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        LanScreenContent(
            onBack = { navigator.pop() },
            onNavigateToSettings = { navigator.push(LanSettingsScreen()) },
            onOpenDevice = { navigator.push(DeviceTransferScreen(it)) }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LanScreenContent(
    onBack: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onOpenDevice: (LanDevice) -> Unit,
    viewModel: LanViewModel = remember { LanViewModelHolder.getViewModel() }
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val toastState = rememberCustomToastState()

    var showReceiveConfirmDialog by remember { mutableStateOf<FileTransfer?>(null) }
    var showPinInputDialog by remember { mutableStateOf(false) }
    var pendingSessionId by remember { mutableStateOf<String?>(null) }
    var permissionTrigger by remember { mutableStateOf(0) }
    var permissionGranted by remember { mutableStateOf<Boolean?>(null) }
    var debugExpanded by remember { mutableStateOf(false) }
    var advancedExpanded by remember { mutableStateOf(false) }

    RequestLanLocalNetworkPermission(permissionTrigger) { granted ->
        permissionGranted = granted
        if (!granted) {
            toastState.show("需要「本地网络」权限才能搜索附近设备", position = ToastPosition.Top)
        }
    }

    LaunchedEffect(Unit) {
        permissionTrigger++
    }

    LaunchedEffect(permissionGranted) {
        if (permissionGranted == true) {
            viewModel.onEvent(LanEvent.StartDiscovery)
        }
    }

    // 真正退出局域网功能（返回上级）时彻底关闭所有服务
    val exitLan: () -> Unit = {
        viewModel.shutdownAll()
        LanViewModelHolder.clearViewModel()
        onBack()
    }

    LaunchedEffect(viewModel.effect) {
        viewModel.effect.collectLatest { effect ->
            when (effect) {
                is LanEffect.ShowReceiveRequest -> showReceiveConfirmDialog = effect.transfer
                is LanEffect.ShowMessage -> {
                    toastState.show(
                        "${effect.message.senderDevice.deviceName}: ${effect.message.content}",
                        position = ToastPosition.Bottom
                    )
                }
                is LanEffect.ShowError -> {
                    toastState.show(effect.message, position = ToastPosition.Top)
                }
                is LanEffect.ShowPinInputDialog -> {
                    pendingSessionId = effect.sessionId
                    showPinInputDialog = true
                }
                is LanEffect.NavigateToSettings -> onNavigateToSettings()
                is LanEffect.NavigateToChat -> onOpenDevice(effect.device)
                is LanEffect.NavigateBack -> exitLan()
                is LanEffect.ShowSnackbar -> toastState.show(effect.message, position = ToastPosition.Bottom)
                is LanEffect.ShowTransferProgress -> Unit
            }
        }
    }

    showReceiveConfirmDialog?.let { transfer ->
        ReceiveConfirmDialog(
            fileTransfer = transfer,
            onAccept = { viewModel.onEvent(LanEvent.AcceptReceive(transfer.sessionId)) },
            onReject = { viewModel.onEvent(LanEvent.RejectReceive(transfer.sessionId)) },
            onDismiss = { showReceiveConfirmDialog = null }
        )
    }

    if (showPinInputDialog && pendingSessionId != null) {
        PinInputDialog(
            onConfirm = { pin ->
                viewModel.onEvent(LanEvent.ValidatePinForReceive(pendingSessionId!!, pin))
                showPinInputDialog = false
                pendingSessionId = null
            },
            onDismiss = {
                showPinInputDialog = false
                pendingSessionId = null
            }
        )
    }


    Scaffold(
        containerColor = Color.Transparent,
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
        topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = stringResource(Res.string.lan_screen_title),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold)
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = exitLan) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(Res.string.lan_back)
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { viewModel.onEvent(LanEvent.RefreshDiscovery) },
                            enabled = state.discoveryPhase != LanDiscoveryPhase.Scanning &&
                                state.discoveryPhase != LanDiscoveryPhase.Preparing &&
                                !state.isRefreshing
                        ) {
                            Icon(
                                Icons.Default.Refresh,
                                contentDescription = stringResource(Res.string.lan_refresh),
                                tint = if (
                                    state.discoveryPhase == LanDiscoveryPhase.Scanning ||
                                    state.discoveryPhase == LanDiscoveryPhase.Preparing ||
                                    state.isRefreshing
                                ) {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                } else {
                                    LanPrimary
                                }
                            )
                        }
                        IconButton(onClick = onNavigateToSettings) {
                            Icon(
                                Icons.Default.Settings,
                                contentDescription = stringResource(Res.string.lan_settings)
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )
            }
        ) { innerPadding ->
        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = { viewModel.onEvent(LanEvent.RefreshDiscovery) },
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                LocalDeviceBanner(
                    deviceName = state.deviceName.ifBlank { "本机" },
                    localIp = state.localIpAddress,
                    phase = state.discoveryPhase,
                    statusMessage = state.discoveryStatusMessage,
                    deviceCount = state.discoveredDevices.size,
                    onSearch = { permissionTrigger++ }
                )

                // 扫描进度（内联细条，紧跟本机卡，不单独成块）
                if (state.isDiscovering) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .weight(1f)
                                .height(3.dp)
                                .clip(RoundedCornerShape(2.dp)),
                            color = LanPrimary,
                            trackColor = LanPrimary.copy(alpha = 0.15f)
                        )
                        Text(
                            text = when {
                                state.remainingSeconds > 0 -> "剩余 ${state.remainingSeconds}s"
                                state.discoveredDevices.isNotEmpty() -> "已发现 ${state.discoveredDevices.size} 台"
                                else -> when (state.discoveryPhase) {
                                    LanDiscoveryPhase.Scanning -> "HTTP扫描中…"
                                    LanDiscoveryPhase.Preparing -> "UDP广播中…"
                                    else -> state.discoveryStatusMessage
                                }
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (state.discoveredDevices.isEmpty()) {
                    EmptyDiscoveryState(
                        phase = state.discoveryPhase,
                        statusMessage = state.discoveryStatusMessage,
                        onSearch = { permissionTrigger++ },
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                } else {
                    Text(
                        text = "附近设备 · ${state.discoveredDevices.size}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
                    )
                    val displayDevices = remember(state.discoveredDevices) {
                        state.discoveredDevices
                            .distinctBy { it.deviceId }
                            .sortedByDescending { it.lastSeenTime }
                    }
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(
                            items = displayDevices,
                            key = { it.deviceId }
                        ) { device ->
                            val isConnecting =
                                state.connectionStatus == ConnectionStatus.Connecting &&
                                    state.selectedDevice?.deviceId == device.deviceId
                            PairingDeviceRow(
                                device = device,
                                isConnecting = isConnecting,
                                enabled = state.connectionStatus != ConnectionStatus.Connecting,
                                onClick = {
                                    viewModel.onEvent(LanEvent.ConnectToDevice(device))
                                }
                            )
                        }
                    }
                }

                // 底部「更多选项」：手动连接 + 调试信息，默认折叠，主界面更清爽
                Column(modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { advancedExpanded = !advancedExpanded }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Tune,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "更多选项",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.weight(1f))
                        Icon(
                            imageVector = if (advancedExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    AnimatedVisibility(
                        visible = advancedExpanded,
                        enter = expandVertically(),
                        exit = shrinkVertically()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            val ipRegex = remember { Regex("^192\\.168\\.\\d{1,3}\\.\\d{1,3}$") }
                            val isManualIpValid = state.manualIpInput.matches(ipRegex) &&
                                state.manualIpInput.split(".").all { it.toIntOrNull()?.let { n -> n in 0..255 } ?: false }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = state.manualIpInput,
                                    onValueChange = { input ->
                                        if (input.length <= 15 && input.all { it.isDigit() || it == '.' }) {
                                            viewModel.onEvent(LanEvent.ManualIpChanged(input))
                                        }
                                    },
                                    label = { Text("手动连接 IP") },
                                    placeholder = { Text("192.168.x.x") },
                                    singleLine = true,
                                    isError = state.manualIpInput.isNotBlank() && !isManualIpValid,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(8.dp))
                                FilledTonalButton(
                                    onClick = { viewModel.onEvent(LanEvent.ManualConnect(state.manualIpInput)) },
                                    enabled = isManualIpValid
                                ) {
                                    Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                            }

                            LanDebugSection(
                                networkDebugInfo = state.networkDebugInfo,
                                discoveryPhase = state.discoveryPhase,
                                deviceCount = state.discoveredDevices.size,
                                debugLogs = state.debugLogs,
                                errorLogs = state.errorLogs,
                                expanded = debugExpanded,
                                onToggle = { debugExpanded = !debugExpanded }
                            )
                        }
                    }
                }
            }

            CustomToastHost(toastState = toastState)
        }
    }
}


