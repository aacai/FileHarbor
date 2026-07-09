package zhiqiu.app.fileobservers.ui.screen.lan

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import kotlinx.coroutines.flow.collectLatest
import org.jetbrains.compose.resources.stringResource
import zhiqiu.app.fileobservers.domain.model.DeviceType
import zhiqiu.app.fileobservers.domain.model.LanDevice
import zhiqiu.app.fileobservers.domain.model.TextMessage
import zhiqiu.app.fileobservers.domain.model.TransferProgress
import zhiqiu.app.fileobservers.domain.model.TransferStatus
import zhiqiu.app.fileobservers.ui.component.CustomToastHost
import zhiqiu.app.fileobservers.ui.component.ToastPosition
import zhiqiu.app.fileobservers.ui.component.rememberCustomToastState
import zhiqiu.app.fileobservers.ui.screen.lan.components.LanChatInputBar
import zhiqiu.app.fileobservers.ui.screen.lan.model.LanEffect
import zhiqiu.app.fileobservers.ui.screen.lan.model.LanEvent
import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.cancel
import fileobserverskm.shared.generated.resources.lan_back
import fileobserverskm.shared.generated.resources.lan_device_connected
import fileobserverskm.shared.generated.resources.lan_device_offline
import fileobserverskm.shared.generated.resources.lan_file_picker_placeholder
import fileobserverskm.shared.generated.resources.lan_transfer_send_files

/**
 * 局域网设备聊天页（独立会话界面，参考微信/QQ 私聊布局）。
 * 进入：配对页点击某设备。
 */
class DeviceTransferScreen(
    private val device: LanDevice
) : Screen {

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        DeviceChatContent(
            peer = device,
            onBack = { navigator.pop() }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DeviceChatContent(
    peer: LanDevice,
    onBack: () -> Unit,
    viewModel: LanViewModel = remember { LanViewModelHolder.getViewModel() }
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val toastState = rememberCustomToastState()
    val colors = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val imeVisible = WindowInsets.ime.getBottom(density) > 0

    var input by remember { mutableStateOf("") }
    var showAttachPanel by remember { mutableStateOf(false) }
    var showFilePicker by remember { mutableStateOf(false) }

    val online = System.currentTimeMillis() - peer.lastSeenTime < 30_000
    val listState = rememberLazyListState()

    val items = remember(state.messages, state.activeTransfers, viewModel.sessionMeta, peer.deviceId) {
        buildSessionItems(
            messages = state.messages,
            transfers = state.activeTransfers,
            meta = viewModel.sessionMeta,
            peerId = peer.deviceId
        )
    }

    // 自动滚动到最新消息
    LaunchedEffect(items.size) {
        if (items.isNotEmpty()) {
            listState.animateScrollToItem(items.lastIndex)
        }
    }

    // IME 弹出时自动滚动到底部
    LaunchedEffect(imeVisible) {
        if (imeVisible && items.isNotEmpty()) {
            listState.animateScrollToItem(items.lastIndex)
        }
    }

    LaunchedEffect(viewModel.effect) {
        viewModel.effect.collectLatest { effect ->
            if (effect is LanEffect.ShowError) {
                toastState.show(effect.message, position = ToastPosition.Top)
            }
        }
    }

    if (showFilePicker) {
        AlertDialog(
            onDismissRequest = { showFilePicker = false },
            title = { Text(stringResource(Res.string.lan_transfer_send_files)) },
            text = {
                Text(stringResource(Res.string.lan_file_picker_placeholder))
            },
            confirmButton = {
                TextButton(onClick = { showFilePicker = false }) {
                    Text(stringResource(Res.string.cancel))
                }
            }
        )
    }

    Scaffold(
        containerColor = colors.background,
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = peer.deviceName,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.SemiBold
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = colors.onSurface
                            )
                            Text(
                                text = if (online) {
                                    stringResource(Res.string.lan_device_connected)
                                } else {
                                    stringResource(Res.string.lan_device_offline)
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (online) Color(0xFF07C160) else colors.onSurfaceVariant
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(Res.string.lan_back),
                                tint = colors.onSurface
                            )
                        }
                    },
                    actions = {
                        IconButton(onClick = { /* 更多 */ }) {
                            Icon(
                                Icons.Default.MoreVert,
                                contentDescription = null,
                                tint = colors.onSurface
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = colors.surface,
                        titleContentColor = colors.onSurface
                    )
                )
                HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.5f))
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // 消息列表区域
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(colors.surfaceVariant.copy(alpha = 0.35f))
            ) {
                if (items.isEmpty()) {
                    Text(
                        text = if (online) "还没有消息，打个招呼吧" else "设备离线",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.Center)
                    )
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(items = items, key = { it.key }) { item ->
                            when (item) {
                                is SessionItem.Time -> TimeChip(item.time)
                                is SessionItem.Text -> TextBubbleRow(item, peer.deviceType, online)
                                is SessionItem.File -> FileBubbleRow(item, peer.deviceType, online)
                            }
                        }
                    }
                }
                CustomToastHost(toastState = toastState)
            }

            // 输入栏区域 - 应用 imePadding 以正确处理键盘弹出
            LanChatInputBar(
                text = input,
                onTextChange = { input = it },
                onSend = {
                    val t = input.trim()
                    if (t.isNotEmpty()) {
                        viewModel.onEvent(LanEvent.SendMessage(t, peer))
                        input = ""
                    }
                },
                attachPanelOpen = showAttachPanel,
                onToggleAttachPanel = { showAttachPanel = !showAttachPanel },
                onPickFile = {
                    showAttachPanel = false
                    showFilePicker = true
                },
                enabled = online,
                modifier = Modifier.imePadding()
            )
        }
    }
}

// ── 会话条目 ─────────────────────────────────────────────────

private sealed interface SessionItem {
    val key: String
    val time: Long

    data class Time(override val time: Long) : SessionItem {
        override val key get() = "t_$time"
    }

    data class Text(
        override val time: Long,
        val id: String,
        val outgoing: Boolean,
        val content: String
    ) : SessionItem {
        override val key get() = "m_$id"
    }

    data class File(
        override val time: Long,
        val sessionId: String,
        val outgoing: Boolean,
        val name: String,
        val size: Long,
        val percent: Int,
        val status: TransferStatus
    ) : SessionItem {
        override val key get() = "f_$sessionId"
    }
}

private fun buildSessionItems(
    messages: List<TextMessage>,
    transfers: List<TransferProgress>,
    meta: Map<String, SessionTransferMeta>,
    peerId: String
): List<SessionItem> {
    val raw = buildList {
        messages.forEach { msg ->
            val hit = msg.senderDevice.deviceId == peerId ||
                msg.receiverDevice.deviceId == peerId
            if (!hit) return@forEach
            add(
                SessionItem.Text(
                    time = msg.timestamp,
                    id = msg.messageId,
                    outgoing = msg.senderDevice.deviceId != peerId,
                    content = msg.content
                )
            )
        }
        transfers.forEach { p ->
            val m = meta[p.sessionId] ?: return@forEach
            if (m.deviceId != peerId) return@forEach
            val status = when {
                p.percentage == 100 -> TransferStatus.COMPLETED
                p.percentage == -1 -> TransferStatus.FAILED
                else -> TransferStatus.IN_PROGRESS
            }
            add(
                SessionItem.File(
                    time = m.startTime,
                    sessionId = p.sessionId,
                    outgoing = m.isOutgoing,
                    name = m.fileName,
                    size = m.fileSize,
                    percent = p.percentage,
                    status = status
                )
            )
        }
    }.sortedBy { it.time }

    return buildList {
        var last: Long? = null
        for (item in raw) {
            if (last == null || item.time - last > 5 * 60_000L) {
                add(SessionItem.Time(item.time))
            }
            add(item)
            last = item.time
        }
    }
}

// ── 气泡 ─────────────────────────────────────────────────────

@Composable
private fun TextBubbleRow(
    item: SessionItem.Text,
    peerType: DeviceType,
    online: Boolean
) {
    val colors = MaterialTheme.colorScheme
    // 自己：primary；对方：surface（深浅色都可读）
    val bubbleBg = if (item.outgoing) colors.primary else colors.surface
    val bubbleFg = if (item.outgoing) colors.onPrimary else colors.onSurface

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (item.outgoing) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Top
    ) {
        if (!item.outgoing) {
            Avatar(peerType, online)
            Spacer(Modifier.width(8.dp))
        }
        Surface(
            shape = bubbleShape(item.outgoing),
            color = bubbleBg,
            shadowElevation = 1.dp,
            modifier = Modifier.widthIn(max = 280.dp)
        ) {
            Text(
                text = item.content,
                style = MaterialTheme.typography.bodyLarge,
                color = bubbleFg,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
            )
        }
        if (item.outgoing) {
            Spacer(Modifier.width(8.dp))
            Avatar(DeviceType.PHONE, true)
        }
    }
}

@Composable
private fun FileBubbleRow(
    item: SessionItem.File,
    peerType: DeviceType,
    online: Boolean
) {
    val colors = MaterialTheme.colorScheme
    val bubbleBg = if (item.outgoing) colors.primary else colors.surface
    val titleFg = if (item.outgoing) colors.onPrimary else colors.onSurface
    val subFg = if (item.outgoing) colors.onPrimary.copy(alpha = 0.85f) else colors.onSurfaceVariant

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (item.outgoing) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Top
    ) {
        if (!item.outgoing) {
            Avatar(peerType, online)
            Spacer(Modifier.width(8.dp))
        }
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = bubbleBg,
            shadowElevation = 1.dp,
            modifier = Modifier.widthIn(max = 260.dp)
        ) {
            Column(Modifier.padding(12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (item.outgoing) colors.onPrimary.copy(alpha = 0.2f)
                                else colors.primaryContainer
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.InsertDriveFile,
                            contentDescription = null,
                            tint = if (item.outgoing) colors.onPrimary else colors.primary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.name,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = titleFg,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = formatSize(item.size),
                            style = MaterialTheme.typography.labelSmall,
                            color = subFg
                        )
                    }
                    when (item.status) {
                        TransferStatus.COMPLETED -> Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = if (item.outgoing) colors.onPrimary else Color(0xFF07C160),
                            modifier = Modifier.size(18.dp)
                        )
                        TransferStatus.FAILED -> Icon(
                            Icons.Default.Error,
                            contentDescription = null,
                            tint = colors.error,
                            modifier = Modifier.size(18.dp)
                        )
                        else -> Unit
                    }
                }
                when (item.status) {
                    TransferStatus.IN_PROGRESS -> {
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { item.percent.coerceIn(0, 100) / 100f },
                            modifier = Modifier.fillMaxWidth(),
                            color = if (item.outgoing) colors.onPrimary else colors.primary,
                            trackColor = if (item.outgoing) {
                                colors.onPrimary.copy(alpha = 0.25f)
                            } else {
                                colors.primary.copy(alpha = 0.2f)
                            }
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${item.percent.coerceIn(0, 100)}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = subFg
                        )
                    }
                    TransferStatus.COMPLETED -> {
                        Spacer(Modifier.height(4.dp))
                        Text("已完成", style = MaterialTheme.typography.labelSmall, color = subFg)
                    }
                    TransferStatus.FAILED -> {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "传输失败",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (item.outgoing) colors.onPrimary else colors.error
                        )
                    }
                    else -> Unit
                }
            }
        }
        if (item.outgoing) {
            Spacer(Modifier.width(8.dp))
            Avatar(DeviceType.PHONE, true)
        }
    }
}

@Composable
private fun TimeChip(time: Long) {
    val colors = MaterialTheme.colorScheme
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Text(
            text = formatTime(time),
            style = MaterialTheme.typography.labelSmall,
            color = colors.onSurfaceVariant,
            modifier = Modifier
                .clip(RoundedCornerShape(4.dp))
                .background(colors.surfaceVariant.copy(alpha = 0.8f))
                .padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun Avatar(type: DeviceType, online: Boolean) {
    val colors = MaterialTheme.colorScheme
    Box(contentAlignment = Alignment.BottomEnd) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(colors.primary),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = when (type) {
                    DeviceType.PHONE -> Icons.Default.PhoneAndroid
                    DeviceType.COMPUTER -> Icons.Default.Computer
                    DeviceType.DESKTOP -> Icons.Default.DesktopWindows
                },
                contentDescription = null,
                tint = colors.onPrimary,
                modifier = Modifier.size(22.dp)
            )
        }
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(if (online) Color(0xFF07C160) else colors.outline)
                .border(1.5.dp, colors.background, CircleShape)
        )
    }
}

private fun bubbleShape(outgoing: Boolean) = RoundedCornerShape(
    topStart = if (outgoing) 12.dp else 4.dp,
    topEnd = if (outgoing) 4.dp else 12.dp,
    bottomStart = 12.dp,
    bottomEnd = 12.dp
)

private fun formatSize(bytes: Long): String = when {
    bytes < 1024 -> "$bytes B"
    bytes < 1024 * 1024 -> "%.1f KB".format(bytes / 1024.0)
    bytes < 1024 * 1024 * 1024 -> "%.1f MB".format(bytes / (1024.0 * 1024.0))
    else -> "%.2f GB".format(bytes / (1024.0 * 1024.0 * 1024.0))
}

private fun formatTime(time: Long): String {
    if (System.currentTimeMillis() - time < 60_000) return "刚刚"
    val cal = java.util.Calendar.getInstance().apply { timeInMillis = time }
    return "%02d:%02d".format(
        cal.get(java.util.Calendar.HOUR_OF_DAY),
        cal.get(java.util.Calendar.MINUTE)
    )
}
