package zhiqiu.app.fileobservers.ui.screen.lan

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.systemBars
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import zhiqiu.app.fileobservers.core.util.formatFileSize
import zhiqiu.app.fileobservers.core.util.formatSpeed
import zhiqiu.app.fileobservers.core.util.formatDuration
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import zhiqiu.app.fileobservers.ui.component.MessageDialog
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.ClipboardManager
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import kotlinx.coroutines.flow.collectLatest
import org.jetbrains.compose.resources.stringResource
import zhiqiu.app.fileobservers.domain.model.DeviceType
import zhiqiu.app.fileobservers.domain.model.FileInfo
import zhiqiu.app.fileobservers.domain.model.LanDevice
import zhiqiu.app.fileobservers.domain.model.TextMessage
import zhiqiu.app.fileobservers.domain.model.TransferProgress
import zhiqiu.app.fileobservers.domain.model.TransferStatus
import zhiqiu.app.fileobservers.ui.component.CustomToastHost
import zhiqiu.app.fileobservers.ui.component.ToastPosition
import zhiqiu.app.fileobservers.ui.component.rememberCustomToastState
import zhiqiu.app.fileobservers.ui.screen.lan.components.LanChatInputBar
import zhiqiu.app.fileobservers.ui.screen.lan.components.rememberFilePickerLauncher
import zhiqiu.app.fileobservers.ui.screen.lan.components.LanOnline
import zhiqiu.app.fileobservers.ui.screen.lan.components.LanPrimary
import zhiqiu.app.fileobservers.ui.screen.lan.components.LanPrimaryDark
import zhiqiu.app.fileobservers.ui.screen.lan.model.LanEffect
import zhiqiu.app.fileobservers.ui.screen.lan.model.LanEvent
import zhiqiu.app.fileobservers.ui.screen.lan.model.SessionTransferMeta
import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.cancel
import fileobserverskm.shared.generated.resources.lan_back
import fileobserverskm.shared.generated.resources.lan_device_connected
import fileobserverskm.shared.generated.resources.lan_device_offline
import fileobserverskm.shared.generated.resources.lan_chat_clear_all
import fileobserverskm.shared.generated.resources.lan_chat_clear_conversation
import fileobserverskm.shared.generated.resources.lan_chat_clear_all_confirm
import fileobserverskm.shared.generated.resources.lan_chat_copy
import fileobserverskm.shared.generated.resources.lan_chat_copied
import fileobserverskm.shared.generated.resources.lan_chat_delete_message
import fileobserverskm.shared.generated.resources.lan_chat_protocol
import fileobserverskm.shared.generated.resources.lan_chat_protocol_http
import fileobserverskm.shared.generated.resources.lan_chat_protocol_https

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
    var showMoreMenu by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }
    val clipboard: ClipboardManager = LocalClipboardManager.current
    val copiedText = stringResource(Res.string.lan_chat_copied)

    val copyText: (String) -> Unit = { text ->
        clipboard.setText(AnnotatedString(text))
        toastState.show(copiedText)
    }
    val deleteText: (String) -> Unit = { id ->
        viewModel.onEvent(LanEvent.DeleteMessage(peer.deviceId, id))
    }
    val deleteFile: (String) -> Unit = { sessionId ->
        viewModel.onEvent(LanEvent.RemoveTransfer(sessionId))
    }
    val filePicker = rememberFilePickerLauncher { fileInfo ->
        fileInfo?.let { viewModel.onEvent(LanEvent.SendFile(it, peer)) }
    }
    val currentProtocol = viewModel.protocolOverridesView[peer.deviceId] ?: peer.protocol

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

    if (showClearConfirm) {
        MessageDialog(
            title = stringResource(Res.string.lan_chat_clear_conversation, peer.deviceName),
            message = stringResource(Res.string.lan_chat_clear_all_confirm),
            confirmLabel = stringResource(Res.string.lan_chat_clear_all),
            dismissLabel = stringResource(Res.string.cancel),
            destructive = true,
            onConfirm = {
                showClearConfirm = false
                viewModel.onEvent(LanEvent.ClearConversation(peer.deviceId))
            },
            onDismiss = { showClearConfirm = false }
        )
    }

    Scaffold(
        containerColor = colors.background,
        // Scaffold 默认 contentWindowInsets 已含 IME；为避免与输入栏的 imePadding 叠加成双倍，
        // 这里只保留系统栏（状态栏+导航栏），IME 内边距交由底部输入栏单独处理。
        contentWindowInsets = WindowInsets.systemBars,
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(listOf(LanPrimary, LanPrimaryDark))),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = deviceTypeIcon(peer.deviceType),
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(Modifier.width(10.dp))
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
                            color = if (online) LanOnline else colors.onSurfaceVariant
                            )
                        }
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
                        Box {
                            IconButton(onClick = { showMoreMenu = true }) {
                                Icon(
                                    Icons.Default.MoreVert,
                                    contentDescription = null,
                                    tint = colors.onSurface
                                )
                            }
                            DropdownMenu(
                                expanded = showMoreMenu,
                                onDismissRequest = { showMoreMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(Res.string.lan_chat_protocol)) },
                                    trailingIcon = {
                                        Text(
                                            "${stringResource(Res.string.lan_chat_protocol_http)} / ${stringResource(Res.string.lan_chat_protocol_https)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.onSurfaceVariant
                                        )
                                    },
                                    onClick = { showMoreMenu = false }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(Res.string.lan_chat_protocol_http)) },
                                    leadingIcon = if (currentProtocol.equals("http", ignoreCase = true)) {
                                        ({ Icon(Icons.Default.Check, contentDescription = null, tint = colors.primary) })
                                    } else null,
                                    onClick = {
                                        viewModel.onEvent(LanEvent.SetProtocol(peer.deviceId, "http"))
                                        showMoreMenu = false
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(Res.string.lan_chat_protocol_https)) },
                                    leadingIcon = if (currentProtocol.equals("https", ignoreCase = true)) {
                                        ({ Icon(Icons.Default.Check, contentDescription = null, tint = colors.primary) })
                                    } else null,
                                    onClick = {
                                        viewModel.onEvent(LanEvent.SetProtocol(peer.deviceId, "https"))
                                        showMoreMenu = false
                                    }
                                )
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            stringResource(Res.string.lan_chat_clear_conversation, peer.deviceName),
                                            color = colors.error
                                        )
                                    },
                                    onClick = {
                                        showMoreMenu = false
                                        showClearConfirm = true
                                    }
                                )
                            }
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
                    .background(colors.surfaceVariant.copy(alpha = 0.55f))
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
                                is SessionItem.Text -> TextBubbleRow(
                                    item = item,
                                    peerType = peer.deviceType,
                                    online = online,
                                    onCopy = copyText,
                                    onDelete = deleteText
                                )
                                is SessionItem.File -> FileBubbleRow(
                                    item = item,
                                    peerType = peer.deviceType,
                                    online = online,
                                    onDelete = deleteFile
                                )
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
                    filePicker.launch()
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
        val status: TransferStatus,
        val speed: Long = 0L,
        val remainingTime: Long = 0L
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
                    status = status,
                    speed = p.speed,
                    remainingTime = p.remainingTime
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
    online: Boolean,
    onCopy: (String) -> Unit,
    onDelete: (String) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    // 自己：品牌色气泡 + 白字；对方：表面色气泡 + 阴影（深浅色都可读）
    val bubbleBg = if (item.outgoing) LanPrimary else colors.surface
    val bubbleFg = if (item.outgoing) Color.White else colors.onSurface

    var showMenu by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = {},
                    onLongClick = { showMenu = true }
                ),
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
                // SelectionContainer 支持长按选取部分文本并复制
                SelectionContainer {
                    Text(
                        text = item.content,
                        style = MaterialTheme.typography.bodyLarge,
                        color = bubbleFg,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
            }
        }
        DropdownMenu(
            expanded = showMenu,
            onDismissRequest = { showMenu = false }
        ) {
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.lan_chat_copy)) },
                onClick = {
                    showMenu = false
                    onCopy(item.content)
                }
            )
            DropdownMenuItem(
                text = {
                    Text(
                        stringResource(Res.string.lan_chat_delete_message),
                        color = colors.error
                    )
                },
                onClick = {
                    showMenu = false
                    onDelete(item.id)
                }
            )
        }
    }
}

@Composable
private fun FileBubbleRow(
    item: SessionItem.File,
    peerType: DeviceType,
    online: Boolean,
    onDelete: (String) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val bubbleBg = if (item.outgoing) LanPrimary else colors.surface
    val titleFg = if (item.outgoing) Color.White else colors.onSurface
    val subFg = if (item.outgoing) Color.White.copy(alpha = 0.85f) else colors.onSurfaceVariant

    var showMenu by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = {},
                    onLongClick = { showMenu = true }
                ),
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
                                if (item.outgoing) Color.White.copy(alpha = 0.2f)
                                else LanPrimary.copy(alpha = 0.12f)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.InsertDriveFile,
                            contentDescription = null,
                            tint = if (item.outgoing) Color.White else LanPrimary,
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
                            text = item.size.formatFileSize(),
                            style = MaterialTheme.typography.labelSmall,
                            color = subFg
                        )
                    }
                    when (item.status) {
                        TransferStatus.COMPLETED -> Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = if (item.outgoing) Color.White else LanOnline,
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
                            color = if (item.outgoing) Color.White else LanPrimary,
                            trackColor = if (item.outgoing) {
                                Color.White.copy(alpha = 0.25f)
                            } else {
                                LanPrimary.copy(alpha = 0.2f)
                            }
                        )
                        Spacer(Modifier.height(4.dp))
                        val speedText = item.speed.formatSpeed()
                        val etaText = item.remainingTime.formatDuration()
                        val progressLine = buildString {
                            append("${item.percent.coerceIn(0, 100)}%")
                            if (speedText.isNotEmpty()) append("  ·  $speedText")
                            if (etaText.isNotEmpty()) append("  ·  $etaText")
                        }
                        Text(
                            text = progressLine,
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
                            color = if (item.outgoing) Color.White else colors.error
                        )
                    }
                    else -> Unit
                }
            }
        }
        DropdownMenu(
            expanded = showMenu,
            onDismissRequest = { showMenu = false }
        ) {
            DropdownMenuItem(
                text = {
                    Text(
                        stringResource(Res.string.lan_chat_delete_message),
                        color = colors.error
                    )
                },
                onClick = {
                    showMenu = false
                    onDelete(item.sessionId)
                }
            )
        }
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
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(LanPrimary, LanPrimaryDark))),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = deviceTypeIcon(type),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(22.dp)
            )
        }
        Box(
            modifier = Modifier
                .size(11.dp)
                .clip(CircleShape)
                .background(if (online) LanOnline else colors.outline)
                .border(2.dp, colors.surface, CircleShape)
        )
    }
}

private fun bubbleShape(outgoing: Boolean) = RoundedCornerShape(
    topStart = if (outgoing) 12.dp else 4.dp,
    topEnd = if (outgoing) 4.dp else 12.dp,
    bottomStart = 12.dp,
    bottomEnd = 12.dp
)

private fun deviceTypeIcon(type: DeviceType) = when (type) {
    DeviceType.PHONE -> Icons.Default.PhoneAndroid
    DeviceType.COMPUTER -> Icons.Default.Computer
    DeviceType.DESKTOP -> Icons.Default.DesktopWindows
}

private fun formatTime(time: Long): String {    if (System.currentTimeMillis() - time < 60_000) return "刚刚"
    val cal = java.util.Calendar.getInstance().apply { timeInMillis = time }
    return "%02d:%02d".format(
        cal.get(java.util.Calendar.HOUR_OF_DAY),
        cal.get(java.util.Calendar.MINUTE)
    )
}
