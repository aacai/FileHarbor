package zhiqiu.app.fileobservers.ui.screen.lan
import zhiqiu.applewidgets.kmp.theme.LocalContentColor
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.BasicText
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
import zhiqiu.app.fileobservers.ui.m3.ExperimentalMaterial3Api
import zhiqiu.app.fileobservers.ui.m3.HorizontalDivider
import zhiqiu.app.fileobservers.ui.m3.Icon
import zhiqiu.app.fileobservers.ui.m3.IconButton
import zhiqiu.app.fileobservers.ui.component.liquidglass.LiquidGlassDropdownMenu
import zhiqiu.app.fileobservers.ui.component.liquidglass.LiquidGlassDropdownMenuItem
import zhiqiu.app.fileobservers.core.util.formatFileSize
import zhiqiu.app.fileobservers.core.util.formatSpeed
import zhiqiu.app.fileobservers.core.util.formatDuration
import zhiqiu.app.fileobservers.core.util.formatHm
import zhiqiu.app.fileobservers.ui.m3.LinearProgressIndicator
import zhiqiu.app.fileobservers.ui.m3.MaterialTheme
import zhiqiu.app.fileobservers.ui.m3.Scaffold
import zhiqiu.app.fileobservers.ui.basic.Surface
import zhiqiu.app.fileobservers.ui.m3.TopAppBar
import zhiqiu.app.fileobservers.ui.m3.TopAppBarDefaults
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
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.collectLatest
import org.jetbrains.compose.resources.stringResource
import zhiqiu.app.fileobservers.domain.model.DeviceType
import zhiqiu.app.fileobservers.domain.model.FileInfo
import zhiqiu.app.fileobservers.domain.model.LanDevice
import zhiqiu.app.fileobservers.domain.model.MessageType
import zhiqiu.app.fileobservers.domain.model.TextMessage
import zhiqiu.app.fileobservers.domain.model.TransferProgress
import zhiqiu.app.fileobservers.domain.model.TransferStatus
import zhiqiu.app.fileobservers.ui.component.rememberCustomToastState
import zhiqiu.applewidgets.kmp.oink.overlay.OinkToastVariant
import zhiqiu.app.fileobservers.ui.screen.lan.components.LanChatInputBar
import zhiqiu.app.fileobservers.ui.screen.lan.components.rememberFilePickerLauncher
import zhiqiu.app.fileobservers.ui.screen.lan.components.AttachmentBubble
import zhiqiu.app.fileobservers.ui.screen.lan.components.AudioMiniPlayer
import zhiqiu.app.fileobservers.ui.screen.lan.components.rememberChatMediaController
import zhiqiu.app.fileobservers.ui.screen.lan.components.rememberAudioRecordPermission
import zhiqiu.app.fileobservers.core.media.createAudioRecorder
import zhiqiu.app.fileobservers.domain.model.AttachmentKind
import zhiqiu.app.fileobservers.domain.model.MessageAttachment
import zhiqiu.app.fileobservers.openFileWithSystem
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
import fileobserverskm.shared.generated.resources.lan_chat_greeting
import fileobserverskm.shared.generated.resources.lan_chat_offline
import fileobserverskm.shared.generated.resources.lan_chat_just_now
import fileobserverskm.shared.generated.resources.lan_chat_completed
import fileobserverskm.shared.generated.resources.lan_screen_transfer_failed
import fileobserverskm.shared.generated.resources.lan_chat_delete_message
import fileobserverskm.shared.generated.resources.lan_chat_protocol
import fileobserverskm.shared.generated.resources.lan_chat_protocol_http
import fileobserverskm.shared.generated.resources.lan_chat_protocol_https

/**
 * 局域网设备聊天页（独立会话界面，参考微信/QQ 私聊布局）。
 * 进入：配对页点击某设备。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeviceChatContent(
    peer: LanDevice,
    onBack: () -> Unit,
    onOpenImage: (String) -> Unit,
    onOpenFile: (String) -> Unit,
    viewModel: LanViewModel = remember { LanViewModelHolder.getViewModel() }
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val toastState = rememberCustomToastState()
    val colors = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val imeVisible = WindowInsets.ime.getBottom(density) > 0
    val mediaController = rememberChatMediaController()

    var input by remember { mutableStateOf(TextFieldValue("")) }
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
    val filePicker = rememberFilePickerLauncher { fileInfo ->
        fileInfo?.let { viewModel.onEvent(LanEvent.SendFile(it, peer)) }
    }
    val currentProtocol = viewModel.protocolOverridesView[peer.deviceId] ?: peer.protocol

    // ── 语音录制 ──
    val recorder = remember { createAudioRecorder() }
    var isRecording by remember { mutableStateOf(false) }
    var recordSeconds by remember { mutableStateOf(0) }
    var voicePath by remember { mutableStateOf<String?>(null) }
    var recordStartMs by remember { mutableStateOf(0L) }

    LaunchedEffect(isRecording) {
        while (isRecording) {
            recordSeconds = ((System.currentTimeMillis() - recordStartMs) / 1000).toInt()
            kotlinx.coroutines.delay(500)
        }
    }
    val startVoice = {
        val dir = System.getProperty("java.io.tmpdir") ?: "."
        val f = java.io.File(dir, "${AttachmentKind.VOICE_PREFIX}${System.currentTimeMillis()}.${recorder.fileExtension}")
        if (recorder.start(f.absolutePath)) {
            voicePath = f.absolutePath
            recordStartMs = System.currentTimeMillis()
            recordSeconds = 0
            isRecording = true
        } else {
            toastState.show("无法开始录音", variant = OinkToastVariant.Danger)
        }
    }
    val micPermission = rememberAudioRecordPermission { granted ->
        if (granted) startVoice() else toastState.show("需要录音权限", variant = OinkToastVariant.Danger)
    }
    val finishVoice: (Boolean) -> Unit = { send ->
        val dur = recorder.stop()
        isRecording = false
        val p = voicePath
        voicePath = null
        if (send && dur > 0 && p != null) {
            // 在文件名中嵌入时长：voice_<ts>_<durMs>.<ext>，供对端解析显示
            val src = java.io.File(p)
            val base = src.name.substringBeforeLast('.')
            val ext = src.name.substringAfterLast('.', recorder.fileExtension)
            val named = java.io.File(src.parentFile, "${base}_${dur}.$ext")
            val finalFile = if (src.renameTo(named)) named else src
            viewModel.onEvent(LanEvent.SendFile(
                FileInfo(
                    name = finalFile.name,
                    path = finalFile.absolutePath,
                    size = finalFile.length(),
                    lastModified = finalFile.lastModified(),
                    isDirectory = false,
                    mimeType = "audio/mp4"
                ),
                peer
            ))
        } else if (p != null) {
            runCatching { java.io.File(p).delete() }
            if (send) toastState.show("录音太短", variant = OinkToastVariant.Danger)
        }
    }

    // 进入聊天页即停止扫描，释放 UDP/子网扫描资源
    LaunchedEffect(Unit) {
        viewModel.stopDiscoveryForChat()
    }

    // 实时在线状态：优先取 ViewModel 维护的连接态，回退到 lastSeenTime 心跳窗口
    val online = state.peerOnlineStatus[peer.deviceId]
        ?: (System.currentTimeMillis() - peer.lastSeenTime < 30_000)
    val listState = rememberLazyListState()

    val items = remember(state.messages, state.activeTransfers, peer.deviceId) {
        buildSessionItems(
            messages = state.messages,
            transfers = state.activeTransfers,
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
                toastState.show(effect.message, variant = OinkToastVariant.Danger)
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
                            BasicText(
                                text = peer.deviceName,
                                style = OinkTheme.textStyles.h4.copy(
                                    fontWeight = FontWeight.SemiBold
                                ).copy(color = colors.onSurface),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(if (online) LanOnline else colors.outline)
                                )
                                Spacer(Modifier.width(4.dp))
                                BasicText(
                                    text = if (online) {
                                        stringResource(Res.string.lan_device_connected)
                                    } else {
                                        stringResource(Res.string.lan_device_offline)
                                    },
                                    style = OinkTheme.textStyles.micro.copy(color = if (online) LanOnline else colors.onSurfaceVariant)
                                )
                            }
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
                            LiquidGlassDropdownMenu(
                                expanded = showMoreMenu,
                                onDismissRequest = { showMoreMenu = false }
                            ) {
                                LiquidGlassDropdownMenuItem(
                                    text = { BasicText(
                                        text = stringResource(Res.string.lan_chat_protocol),
                                        style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                                    ) },
                                    trailingIcon = {
                                        BasicText(
                                            text = "${stringResource(Res.string.lan_chat_protocol_http)} / ${stringResource(Res.string.lan_chat_protocol_https)}",
                                            style = OinkTheme.textStyles.micro.copy(color = colors.onSurfaceVariant)
                                        )
                                    },
                                    onClick = { showMoreMenu = false }
                                )
                                LiquidGlassDropdownMenuItem(
                                    text = { BasicText(
                                        text = stringResource(Res.string.lan_chat_protocol_http),
                                        style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                                    ) },
                                    leadingIcon = if (currentProtocol.equals("http", ignoreCase = true)) {
                                        ({ Icon(Icons.Default.Check, contentDescription = null, tint = colors.primary) })
                                    } else null,
                                    onClick = {
                                        viewModel.onEvent(LanEvent.SetProtocol(peer.deviceId, "http"))
                                        showMoreMenu = false
                                    }
                                )
                                LiquidGlassDropdownMenuItem(
                                    text = { BasicText(
                                        text = stringResource(Res.string.lan_chat_protocol_https),
                                        style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                                    ) },
                                    leadingIcon = if (currentProtocol.equals("https", ignoreCase = true)) {
                                        ({ Icon(Icons.Default.Check, contentDescription = null, tint = colors.primary) })
                                    } else null,
                                    onClick = {
                                        viewModel.onEvent(LanEvent.SetProtocol(peer.deviceId, "https"))
                                        showMoreMenu = false
                                    }
                                )
                                HorizontalDivider()
                                LiquidGlassDropdownMenuItem(
                                    text = {
                                        BasicText(
                                            text = stringResource(Res.string.lan_chat_clear_conversation, peer.deviceName),
                                            style = OinkTheme.textStyles.body.copy(color = colors.error)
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
                AudioMiniPlayer(controller = mediaController)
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
                    BasicText(
                        text = if (online) {
                            stringResource(Res.string.lan_chat_greeting)
                        } else {
                            stringResource(Res.string.lan_chat_offline)
                        },
                        modifier = Modifier.align(Alignment.Center),
                        style = OinkTheme.textStyles.body.copy(color = colors.onSurfaceVariant)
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
                                is SessionItem.Attachment -> AttachmentRow(
                                    item = item,
                                    peerType = peer.deviceType,
                                    online = online,
                                    controller = mediaController,
                                    onOpenImage = onOpenImage,
                                    onOpenFile = onOpenFile,
                                    onDelete = { deleteText(item.id) }
                                )
                                is SessionItem.System -> SystemNote(item.content)
                            }
                        }
                    }
                }
            }

            // 输入栏区域 - 应用 imePadding 以正确处理键盘弹出
            LanChatInputBar(
                text = input,
                onTextChange = { input = it },
                onSend = {
                    val t = input.text.trim()
                    if (t.isNotEmpty()) {
                        viewModel.onEvent(LanEvent.SendMessage(t, peer))
                        input = TextFieldValue("")
                    }
                },
                attachPanelOpen = showAttachPanel,
                onToggleAttachPanel = { showAttachPanel = !showAttachPanel },
                onPickFile = {
                    showAttachPanel = false
                    filePicker.launch()
                },
                enabled = online,
                isRecording = isRecording,
                recordSeconds = recordSeconds,
                onStartVoice = { micPermission() },
                onSendVoice = { finishVoice(true) },
                onCancelVoice = { finishVoice(false) },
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

    data class Attachment(
        override val time: Long,
        val id: String,
        val outgoing: Boolean,
        val attachment: MessageAttachment,
        val percent: Int,
        val speed: Long
    ) : SessionItem {
        override val key get() = "a_$id"
    }

    /** 居中系统提示（如「对方已离开聊天」），不作为气泡显示 */
    data class System(
        override val time: Long,
        val id: String,
        val content: String
    ) : SessionItem {
        override val key get() = "s_$id"
    }
}

/**
 * 计算接收/发送气泡应显示的百分比。
 *
 * 优先使用实时进度 [live]（包含服务端一开始就上报的 0% 种子、以及 -1 失败态）；
 * 仅当没有任何实时进度时，才用 [hasLocalPath] 兜底：有本地路径视为完成(100)，否则进行中(0)。
 *
 * 注意：高速/小文件接收端曾因节流跳过中间进度、live 长期为 null 而全程显示 0%，
 * 现由服务端 0% 种子 + 会话建立时的 activeTransfers 种子保证 live 一定存在，此兜底仅作最后防线。
 */
internal fun resolveAttachmentPercent(live: TransferProgress?, hasLocalPath: Boolean): Int =
    live?.percentage ?: if (hasLocalPath) 100 else 0

private fun buildSessionItems(
    messages: List<TextMessage>,
    transfers: List<TransferProgress>,
    peerId: String
): List<SessionItem> {
    val progressBySession = transfers.associateBy { it.sessionId }
    val raw = buildList {
        messages.forEach { msg ->
            val hit = msg.senderDevice.deviceId == peerId ||
                msg.receiverDevice.deviceId == peerId
            if (!hit) return@forEach
            val outgoing = msg.senderDevice.deviceId != peerId
            val att = msg.attachment
            if (msg.messageType == MessageType.SYSTEM) {
                add(
                    SessionItem.System(
                        time = msg.timestamp,
                        id = msg.messageId,
                        content = msg.content
                    )
                )
            } else if (att != null) {
                val live = progressBySession[att.sessionId]
                val percent = resolveAttachmentPercent(live, att.localPath != null)
                add(
                    SessionItem.Attachment(
                        time = msg.timestamp,
                        id = msg.messageId,
                        outgoing = outgoing,
                        attachment = att,
                        percent = percent,
                        speed = live?.speed ?: 0L
                    )
                )
            } else {
                add(
                    SessionItem.Text(
                        time = msg.timestamp,
                        id = msg.messageId,
                        outgoing = outgoing,
                        content = msg.content
                    )
                )
            }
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
                    BasicText(
                        text = item.content,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        style = OinkTheme.textStyles.bodyLarge.copy(color = bubbleFg)
                    )
                }
            }
        }
        LiquidGlassDropdownMenu(
            expanded = showMenu,
            onDismissRequest = { showMenu = false }
        ) {
            LiquidGlassDropdownMenuItem(
                text = { BasicText(
                    text = stringResource(Res.string.lan_chat_copy),
                    style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                ) },
                onClick = {
                    showMenu = false
                    onCopy(item.content)
                }
            )
            LiquidGlassDropdownMenuItem(
                text = {
                    BasicText(
                        text = stringResource(Res.string.lan_chat_delete_message),
                        style = OinkTheme.textStyles.body.copy(color = colors.error)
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
private fun AttachmentRow(
    item: SessionItem.Attachment,
    peerType: DeviceType,
    online: Boolean,
    controller: zhiqiu.app.fileobservers.ui.screen.lan.components.ChatMediaController,
    onOpenImage: (String) -> Unit,
    onOpenFile: (String) -> Unit,
    onDelete: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var showMenu by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(onClick = {}, onLongClick = { showMenu = true }),
            horizontalArrangement = if (item.outgoing) Arrangement.End else Arrangement.Start,
            verticalAlignment = Alignment.Top
        ) {
            if (!item.outgoing) {
                Avatar(peerType, online)
                Spacer(Modifier.width(8.dp))
            }
            AttachmentBubble(
                attachment = item.attachment,
                outgoing = item.outgoing,
                percent = item.percent,
                speed = item.speed,
                controller = controller,
                onOpenImage = onOpenImage,
                onOpenFile = onOpenFile
            )
        }
        LiquidGlassDropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
            LiquidGlassDropdownMenuItem(
                text = { BasicText(
                    text = stringResource(Res.string.lan_chat_delete_message),
                    style = OinkTheme.textStyles.body.copy(color = colors.error)
                ) },
                onClick = { showMenu = false; onDelete() }
            )
        }
    }
}

@Composable
private fun TimeChip(time: Long) {
    val colors = MaterialTheme.colorScheme
    val text = formatTime(time, stringResource(Res.string.lan_chat_just_now))
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        BasicText(
            text = text,
            modifier = Modifier
                .clip(RoundedCornerShape(4.dp))
                .background(colors.surfaceVariant.copy(alpha = 0.8f))
                .padding(horizontal = 8.dp, vertical = 2.dp),
            style = OinkTheme.textStyles.micro.copy(color = colors.onSurfaceVariant)
        )
    }
}

/** 居中系统提示（如「对方已离开聊天」），采用低调的说明样式，非气泡、不可长按菜单 */
@Composable
private fun SystemNote(content: String) {
    val colors = MaterialTheme.colorScheme
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        BasicText(
            text = content,
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(colors.surfaceVariant.copy(alpha = 0.55f))
                .padding(horizontal = 12.dp, vertical = 6.dp),
            style = OinkTheme.textStyles.caption.copy(color = colors.onSurfaceVariant)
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

private fun formatTime(time: Long, justNow: String): String {
    if (System.currentTimeMillis() - time < 60_000) return justNow
    return time.formatHm()
}
