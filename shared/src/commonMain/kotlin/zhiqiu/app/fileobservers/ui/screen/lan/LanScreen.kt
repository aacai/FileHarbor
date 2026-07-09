package zhiqiu.app.fileobservers.ui.screen.lan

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
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiFind
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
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
import zhiqiu.app.fileobservers.ui.screen.lan.model.ConnectionStatus
import zhiqiu.app.fileobservers.ui.screen.lan.model.LanDiscoveryPhase
import zhiqiu.app.fileobservers.ui.screen.lan.model.LanEffect
import zhiqiu.app.fileobservers.ui.screen.lan.model.LanEvent
import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.lan_back
import fileobserverskm.shared.generated.resources.lan_device_connected
import fileobserverskm.shared.generated.resources.lan_device_none
import fileobserverskm.shared.generated.resources.lan_device_offline
import fileobserverskm.shared.generated.resources.lan_device_searching
import fileobserverskm.shared.generated.resources.lan_refresh
import fileobserverskm.shared.generated.resources.lan_screen_title
import fileobserverskm.shared.generated.resources.lan_settings

/** QQ 蓝 */
private val PairBlue = Color(0xFF12B7F5)
private val PairBlueDark = Color(0xFF0A8FD6)
private val PairOnline = Color(0xFF07C160)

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
                is LanEffect.NavigateBack -> onBack()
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
        containerColor = MaterialTheme.colorScheme.background,
        modifier = Modifier.safeDrawingPadding(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(Res.string.lan_screen_title),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold)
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
                                PairBlue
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
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(
                            items = state.discoveredDevices,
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
            }

            CustomToastHost(toastState = toastState)
        }
    }
}

@Composable
private fun LocalDeviceBanner(
    deviceName: String,
    localIp: String,
    phase: LanDiscoveryPhase,
    statusMessage: String,
    deviceCount: Int,
    onSearch: () -> Unit
) {
    val isScanning = phase == LanDiscoveryPhase.Scanning
    val isPreparing = phase == LanDiscoveryPhase.Preparing
    val isFailed = phase == LanDiscoveryPhase.Failed
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Brush.linearGradient(listOf(PairBlue, PairBlueDark))),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Wifi,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(26.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = deviceName,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = buildString {
                    if (localIp.isNotBlank()) append("本机 $localIp · ")
                    when {
                        statusMessage.isNotBlank() -> append(statusMessage)
                        isScanning -> append(stringResource(Res.string.lan_device_searching))
                        isPreparing -> append("正在准备…")
                        deviceCount > 0 -> append("已发现 $deviceCount 台设备，点击进入聊天")
                        else -> append("同一 Wi‑Fi 下的设备会出现在这里")
                    }
                },
                style = MaterialTheme.typography.bodySmall,
                color = when {
                    isFailed -> MaterialTheme.colorScheme.error
                    isScanning || isPreparing -> PairBlue
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        when {
            isScanning -> {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    strokeWidth = 2.dp,
                    color = PairBlue
                )
            }
            isPreparing -> {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    strokeWidth = 2.dp,
                    color = PairBlue.copy(alpha = 0.5f)
                )
            }
            else -> {
                FilledTonalButton(onClick = onSearch) {
                    Text("搜索")
                }
            }
        }
    }
}

@Composable
private fun EmptyDiscoveryState(
    phase: LanDiscoveryPhase,
    statusMessage: String,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isScanning = phase == LanDiscoveryPhase.Scanning
    val isPreparing = phase == LanDiscoveryPhase.Preparing
    val isFailed = phase == LanDiscoveryPhase.Failed
    val isBusy = isScanning || isPreparing
    Column(
        modifier = modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(88.dp)
                .clip(CircleShape)
                .background(PairBlue.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.WifiFind,
                contentDescription = null,
                modifier = Modifier.size(44.dp),
                tint = PairBlue
            )
        }
        Spacer(Modifier.height(20.dp))
        Text(
            text = when {
                statusMessage.isNotBlank() -> statusMessage
                isScanning -> stringResource(Res.string.lan_device_searching)
                isPreparing -> "正在启动局域网服务…"
                isFailed -> "搜索失败"
                else -> stringResource(Res.string.lan_device_none)
            },
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
            textAlign = TextAlign.Center,
            color = if (isFailed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = when {
                isFailed || statusMessage.contains("未获取") || statusMessage.contains("未就绪") ->
                    "请连接 Wi‑Fi 后点击下方「搜索」重试"
                isPreparing -> "正在绑定 Wi‑Fi 并启动 HTTP 服务…"
                isScanning -> "正在扫描同网段设备，请保持对方也打开局域网页"
                else -> "请确保对方也打开了「局域网」功能，\n并连接在同一个 Wi‑Fi 网络。"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (isBusy) {
            Spacer(Modifier.height(20.dp))
            CircularProgressIndicator(
                modifier = Modifier.size(28.dp),
                strokeWidth = 2.5.dp,
                color = PairBlue,
            )
        } else {
            Spacer(Modifier.height(24.dp))
            FilledTonalButton(onClick = onSearch) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(Res.string.lan_refresh))
            }
        }
    }
}

@Composable
private fun PairingDeviceRow(
    device: LanDevice,
    isConnecting: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val isOnline = System.currentTimeMillis() - device.lastSeenTime < 30_000

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(contentAlignment = Alignment.BottomEnd) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Brush.linearGradient(listOf(PairBlue, PairBlueDark))),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = deviceTypeIcon(device.deviceType),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(26.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(if (isOnline) PairOnline else Color(0xFFBDBDBD))
                    .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape)
            )
        }

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = device.deviceName,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = when {
                    isConnecting -> "正在连接…"
                    else -> buildString {
                        append(
                            if (isOnline) stringResource(Res.string.lan_device_connected)
                            else stringResource(Res.string.lan_device_offline)
                        )
                        append(" · ")
                        append(device.ipAddress)
                    }
                },
                style = MaterialTheme.typography.bodySmall,
                color = when {
                    isConnecting -> PairBlue
                    isOnline -> PairOnline
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (isConnecting) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = PairBlue
            )
        } else {
            Text(
                text = formatLastSeen(device.lastSeenTime),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun formatLastSeen(time: Long): String {
    val diff = System.currentTimeMillis() - time
    return when {
        diff < 60_000 -> "刚刚"
        diff < 3_600_000 -> "${diff / 60_000} 分钟前"
        else -> {
            val cal = java.util.Calendar.getInstance().apply { timeInMillis = time }
            "%02d:%02d".format(
                cal.get(java.util.Calendar.HOUR_OF_DAY),
                cal.get(java.util.Calendar.MINUTE)
            )
        }
    }
}

private fun deviceTypeIcon(deviceType: DeviceType): ImageVector = when (deviceType) {
    DeviceType.PHONE -> Icons.Default.PhoneAndroid
    DeviceType.COMPUTER -> Icons.Default.Computer
    DeviceType.DESKTOP -> Icons.Default.DesktopWindows
}

/**
 * ViewModel 持有者（单例管理）
 */
object LanViewModelHolder {
    private var viewModel: LanViewModel? = null

    fun getViewModel(): LanViewModel {
        return viewModel ?: LanViewModel(
            settingsRepository = zhiqiu.app.fileobservers.data.SettingsRepository()
        ).also { viewModel = it }
    }

    fun clearViewModel() {
        viewModel = null
    }
}
