package zhiqiu.app.fileobservers.ui.screen.lan

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.isActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import zhiqiu.app.fileobservers.core.lan.security.PinAuthenticator
import zhiqiu.app.fileobservers.core.lan.transport.DeviceInfo
import zhiqiu.app.fileobservers.core.lan.transport.FileMetadata
import zhiqiu.app.fileobservers.core.lan.transport.HttpFileClient
import zhiqiu.app.fileobservers.core.lan.transport.HttpFileServer
import zhiqiu.app.fileobservers.core.lan.transport.TlsCertificateManager
import zhiqiu.app.fileobservers.core.lan.transport.TransferSessionManager
import zhiqiu.app.fileobservers.core.lan.transport.WebSocketMessageChannel
import zhiqiu.app.fileobservers.core.lan.transport.ConnectionState
import zhiqiu.app.fileobservers.core.lan.transport.toDeviceInfo
import zhiqiu.app.fileobservers.core.lan.discovery.DefaultNicknames
import zhiqiu.app.fileobservers.core.lan.discovery.DiscoveryConfig
import zhiqiu.app.fileobservers.core.lan.discovery.LanDiscovery
import zhiqiu.app.fileobservers.core.lan.discovery.LocalSendRegisterDto
import zhiqiu.app.fileobservers.core.lan.discovery.LocalSendRegisterResponseDto
import zhiqiu.app.fileobservers.core.lan.discovery.createLanDiscovery
import zhiqiu.app.fileobservers.core.lan.discovery.bindAppToWifiNetwork
import zhiqiu.app.fileobservers.core.lan.discovery.lanHttpPair
import zhiqiu.app.fileobservers.core.lan.discovery.lanHttpPing
import zhiqiu.app.fileobservers.core.lan.discovery.getLocalLanIpv4
import zhiqiu.app.fileobservers.core.util.AppLogger
import zhiqiu.app.fileobservers.data.SettingsRepository
import zhiqiu.app.fileobservers.getDefaultReceiveDir
import zhiqiu.app.fileobservers.domain.model.DeviceType
import zhiqiu.app.fileobservers.domain.model.FileTransfer
import zhiqiu.app.fileobservers.domain.model.LanDevice
import zhiqiu.app.fileobservers.domain.model.MessageType
import zhiqiu.app.fileobservers.domain.model.TextMessage
import zhiqiu.app.fileobservers.domain.model.MessageAttachment
import zhiqiu.app.fileobservers.domain.model.AttachmentKind
import zhiqiu.app.fileobservers.data.LanChatStore
import zhiqiu.app.fileobservers.domain.model.TransferProgress
import zhiqiu.app.fileobservers.domain.model.TransferStatus
import zhiqiu.app.fileobservers.ui.screen.lan.model.ConnectionStatus
import zhiqiu.app.fileobservers.ui.screen.lan.model.DiscoveryLog
import zhiqiu.app.fileobservers.ui.screen.lan.model.LanDiscoveryPhase
import zhiqiu.app.fileobservers.ui.screen.lan.model.LanEffect
import zhiqiu.app.fileobservers.ui.screen.lan.model.LanEvent
import zhiqiu.app.fileobservers.ui.component.AppToast
import zhiqiu.app.fileobservers.ui.component.CustomToastState
import zhiqiu.app.fileobservers.ui.screen.lan.model.LanState
import zhiqiu.app.fileobservers.ui.screen.lan.model.LogCategory
import zhiqiu.app.fileobservers.ui.screen.lan.model.LogLevel
import zhiqiu.app.fileobservers.ui.screen.lan.model.NetworkDebugInfo
import zhiqiu.app.fileobservers.ui.screen.lan.model.SessionTransferMeta
import java.io.File
import java.io.IOException
import java.net.SocketException
import java.net.SocketTimeoutException
import java.util.UUID
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

/**
 * 合并一条实时进度到现有的 activeTransfers 列表（纯函数，便于单测）。
 *
 * 规则：
 * - 若 [progress] 所属 session 已在 [finished] 中，则忽略（不复活已完成/失败的条目）。
 * - 若列表中已存在同 sessionId，则原地替换为最新进度。
 * - 否则追加。
 *
 * 这保证了高速/小文件接收端也能被服务端 0% 种子及后续进度稳定驱动，而不会因终态覆盖丢失。
 */
internal fun mergeTransferProgress(
    existing: List<TransferProgress>,
    progress: TransferProgress,
    finished: Set<String>
): List<TransferProgress> {
    if (progress.sessionId in finished) return existing
    val result = existing.toMutableList()
    val index = result.indexOfFirst { it.sessionId == progress.sessionId }
    if (index >= 0) {
        result[index] = progress
    } else {
        result.add(progress)
    }
    return result
}

/**
 * 局域网功能 ViewModel（MVI架构）。
 *
 * 当前链路只保证本 App 两台设备互相发现/配对：
 * - UDP 心跳发现：53416
 * - HTTP 配对/文件：53417
 * - WebSocket 聊天：53418
 */
class LanViewModel(
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val _state = MutableStateFlow(LanState())
    val state: StateFlow<LanState> = _state.asStateFlow()

    private val _effect = Channel<LanEffect>(Channel.BUFFERED)
    val effect: Flow<LanEffect> = _effect.receiveAsFlow()

    val toastState: CustomToastState = AppToast.state

    private val tlsManager = TlsCertificateManager()
    private val httpFileServer = HttpFileServer()

    private val httpFileClient = HttpFileClient()

    private val webSocketMessageChannel = WebSocketMessageChannel(tlsManager)

    private val sessionManager = TransferSessionManager()

    private val discovery: LanDiscovery = createLanDiscovery()

    private val localDeviceId: String = "fo-${UUID.randomUUID()}"

    private var receiveDirectory: String = getDefaultReceiveDir()

    private val maxConcurrentTransfers = 3
    private val activeJobs = mutableMapOf<String, Job>()
    private val jobLock = ReentrantLock()

    /** 防止 init 与「点搜索」并发启动 HTTP/WS 互相踩踏 */
    private val transportMutex = Mutex()

    /** LocalSend Legacy Mode：主路径子网 HTTP 扫描（不依赖 UDP） */
    private var activeScanJob: Job? = null

    /** 防止重复 StartDiscovery 并发；取消旧任务再启动新任务 */
    private var discoveryStartJob: Job? = null

    /** 发现会话代际：取消/重入时旧协程自动失效 */
    private var discoverySessionId = 0

    /** 超时计时器 */
    private var timeoutJob: Job? = null

    private val sessionMetaMap = mutableMapOf<String, SessionTransferMeta>()
    val sessionMeta: Map<String, SessionTransferMeta> get() = sessionMetaMap

    private val finishedTransfers = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()

    /** 每对端的连接协议覆盖（peerId -> "http"/"https"），载入自聊天记录存储 */
    private val protocolOverrides = mutableMapOf<String, String>()
    /** 供 UI 读取当前协议覆盖（只读视图） */
    val protocolOverridesView: Map<String, String> get() = protocolOverrides

    /** 本地设备 id（用于判断消息收发方是否为本机） */
    private val selfId: String get() = localDeviceId

    init {
        loadPinSettings()
        loadDeviceName()
        loadLastManualIp()
        loadReceiveDir()
        startTransportServers()
        subscribeSendProgress()
        subscribeWebSocketMessages()
        observeDiscoveredDevices()
        observeDiscoveryErrors()
        observeHttpRegisteredDevices()
        wireDiscoveryCallbacks()
        subscribeIncomingConnections()
        subscribeConnectionStates()
        updateNetworkDebugInfo()
        viewModelScope.launch { loadChatHistory() }
    }

    /**
     * 载入磁盘上的聊天记录到内存态，并恢复各对端的协议覆盖。
     * 账号名（本机设备名）作为「我」的身份，会话按对端 peerId 聚合。
     */
    private suspend fun loadChatHistory() {
        val history = LanChatStore.load()
        protocolOverrides.clear()
        protocolOverrides.putAll(history.protocols)
        val all = history.conversations.values.flatten()
        _state.update { it.copy(messages = all) }
    }

    /**
     * 计算消息所属对端 id（系统提示类消息返回 null 不持久化）。
     * 规则：若发送方为本机，则对端为接收方；否则对端为发送方。
     */
    private fun peerIdOf(msg: TextMessage): String? {
        val senderIsSelf = msg.senderDevice.deviceId == selfId
        val receiverIsSelf = msg.receiverDevice.deviceId == selfId
        if (senderIsSelf && receiverIsSelf) return null
        return if (senderIsSelf) msg.receiverDevice.deviceId else msg.senderDevice.deviceId
    }

    /** 将消息落盘（按对端分桶） */
    private fun persistMessage(msg: TextMessage) {
        val peerId = peerIdOf(msg) ?: return
        viewModelScope.launch { LanChatStore.appendMessage(peerId, msg) }
    }

    /** 应用协议覆盖：若用户为该对端设定过协议，则替换设备的 protocol */
    private fun deviceWithOverride(device: zhiqiu.app.fileobservers.domain.model.LanDevice): zhiqiu.app.fileobservers.domain.model.LanDevice {
        val proto = protocolOverrides[device.deviceId] ?: return device
        return device.copy(protocol = proto)
    }

    /** LocalSend 两阶段发现 + 子网扫描：由 ViewModel 注入 HTTP 能力。 */
    private fun wireDiscoveryCallbacks() {
        discovery.setPeerAnnounceHandler { device -> replyPairToPeer(device) }
        discovery.setSubnetProbeHandler { ip -> probePairAt(ip) }
    }

    /**
     * 收到对端 UDP 心跳后，HTTP 反向 pair，让对端也能发现本机。
     */
    private suspend fun replyPairToPeer(device: LanDevice) {
        val payload = buildLocalRegisterDto()
        val peerPort = if (device.port > 0) device.port else DiscoveryConfig.HTTP_PORT
        AppLogger.logger.i(tag = "LanDiscovery") {
            "replyPairToPeer: 反向 pair -> ${device.ipAddress}:$peerPort${DiscoveryConfig.PAIR_PATH}"
        }
        logDiscovery(LogLevel.INFO, LogCategory.UDP, "收到心跳来自 ${device.ipAddress}", mapOf("设备名" to device.deviceName))
        lanHttpPair(device.ipAddress, peerPort, payload)
    }

    /** 子网 HTTP 扫描：LocalSend Legacy Mode，对每个 IP 直接 POST /fo/lan/pair */
    private suspend fun probePairAt(ip: String): LanDevice? {
        AppLogger.logger.d(tag = "LanDiscovery") {
            "probePairAt: 开始探测 ip=$ip:${DiscoveryConfig.HTTP_PORT}${DiscoveryConfig.PAIR_PATH}"
        }
        val resp = lanHttpPair(ip, DiscoveryConfig.HTTP_PORT, buildLocalRegisterDto())
        if (resp == null) {
            AppLogger.logger.d(tag = "LanDiscovery") {
                "probePairAt: 探测失败 ip=$ip (无响应或超时)"
            }
            return null
        }
        if (!resp.accepted) {
            AppLogger.logger.w(tag = "LanDiscovery") {
                "probePairAt: 对端拒绝 ip=$ip accepted=false"
            }
            return null
        }
        if (resp.deviceId.isBlank()) {
            AppLogger.logger.w(tag = "LanDiscovery") {
                "probePairAt: 对端返回空deviceId ip=$ip"
            }
            return null
        }
        if (resp.deviceId == localDeviceId) {
            AppLogger.logger.d(tag = "LanDiscovery") {
                "probePairAt: 收到自身响应 ip=$ip"
            }
            return null
        }
        val device = deviceFromPairResponse(ip, resp)
        logDiscovery(LogLevel.INFO, LogCategory.HTTP, "发现设备 ${device.deviceName}", mapOf("IP" to ip, "端口" to "${device.port}"))
        AppLogger.logger.i(tag = "LanDiscovery") {
            "probePairAt: 探测成功 ip=$ip name=${device.deviceName} id=${resp.deviceId.take(8)} port=${device.port}"
        }
        return device
    }

    private fun deviceFromPairResponse(ip: String, resp: LocalSendRegisterResponseDto): LanDevice {
        return LanDevice(
            deviceId = resp.deviceId,
            deviceName = resp.alias.ifBlank { "设备" },
            deviceType = DeviceType.fromLocalSend(resp.deviceType),
            ipAddress = ip,
            port = if (resp.port > 0) resp.port else DiscoveryConfig.HTTP_PORT,
            protocolVersion = resp.version.ifBlank { DiscoveryConfig.PROTOCOL_VERSION },
            protocol = resp.protocol.ifBlank { "http" },
            lastSeenTime = System.currentTimeMillis(),
            wsPort = if (resp.wsPort > 0) resp.wsPort else DiscoveryConfig.WS_PORT
        )
    }

    private fun markDiscoveryFailed(message: String) {
        timeoutJob?.cancel()
        timeoutJob = null
        _state.update {
            it.copy(
                discoveryPhase = LanDiscoveryPhase.Failed,
                discoveryStatusMessage = message,
                error = message,
                remainingSeconds = 0,
            )
        }
    }

    private fun stopActiveSubnetScan(resetPhase: Boolean = true) {
        activeScanJob?.cancel()
        activeScanJob = null
        if (resetPhase && _state.value.discoveryPhase == LanDiscoveryPhase.Scanning) {
            _state.update {
                it.copy(
                    discoveryPhase = LanDiscoveryPhase.Idle,
                    discoveryStatusMessage = if (it.discoveredDevices.isEmpty()) {
                        "搜索已停止，点「搜索」重试"
                    } else {
                        "已发现 ${it.discoveredDevices.size} 台设备"
                    },
                )
            }
        }
    }

    /**
     * 主路径发现：LocalSend HTTP Legacy —— 扫本机 /24，对每个 IP POST pair。
     */
    private fun startActiveSubnetScan(session: Int, localIp: String) {
        activeScanJob?.cancel()
        activeScanJob = viewModelScope.launch {
            _state.update { it.copy(discoveryPhase = LanDiscoveryPhase.Scanning) }
            AppLogger.logger.i(tag = "LanDiscovery") {
                "activeScan: session=$session 开始 localIp=$localIp"
            }
            val prefix = localIp.substringBeforeLast('.')
            val subnet = "$prefix.0/24"
            logDiscovery(LogLevel.INFO, LogCategory.HTTP, "开始扫描子网 $subnet")
            val selfOctet = localIp.substringAfterLast('.').toIntOrNull()
            if (selfOctet == null) {
                markDiscoveryFailed("无法解析本机 IP：$localIp")
                return@launch
            }
            var round = 0
            val maxRounds = 5
            val maxRetries = 2
            try {
                while (isActive && session == discoverySessionId && round < maxRounds) {
                    round++
                    AppLogger.logger.i(tag = "LanDiscovery") {
                        "activeScan: 第${round}轮 POST pair 扫描 $prefix.0/24 (本机=$localIp)"
                    }
                    _state.update {
                        it.copy(
                            discoveryStatusMessage = "正在扫描 $prefix.0/24 …（第 ${round} 轮）",
                            scanRound = round
                        )
                    }
                    var foundThisRound = 0
                    var failedThisRound = 0
                    try {
                        coroutineScope {
                            (1..254).chunked(8).forEach { batch ->
                                if (!isActive || session != discoverySessionId) return@coroutineScope
                                batch.map { octet ->
                                    async {
                                        if (octet == selfOctet || !isActive) return@async
                                        val ip = "$prefix.$octet"
                                        var retries = 0
                                        var device: zhiqiu.app.fileobservers.domain.model.LanDevice? = null
                                        while (retries < maxRetries && device == null && isActive) {
                                            device = probePairAt(ip)
                                            if (device == null) {
                                                retries++
                                                if (retries < maxRetries) {
                                                    delay(100)
                                                }
                                            }
                                        }
                                        if (device != null) {
                                            discovery.upsertDevice(device)
                                            foundThisRound++
                                            AppLogger.logger.i(tag = "LanDiscovery") {
                                                "activeScan: 发现 ${device.deviceName} ip=$ip"
                                            }
                                        } else {
                                            failedThisRound++
                                        }
                                    }
                                }.awaitAll()
                            }
                        }
                    } catch (e: Exception) {
                        AppLogger.logger.w(tag = "LanDiscovery") { "activeScan: 异常 ${e.message}" }
                    }
                    AppLogger.logger.i(tag = "LanDiscovery") {
                        "activeScan: 第${round}轮完成 found=$foundThisRound failed=$failedThisRound"
                    }
                    _state.update {
                        it.copy(
                            discoveryStatusMessage = when {
                                foundThisRound > 0 -> "已发现 ${it.discoveredDevices.size} 台设备，继续扫描…"
                                failedThisRound > 0 -> "第 ${round} 轮完成，${failedThisRound} 个IP无响应，继续扫描…"
                                else -> "第 ${round} 轮未发现新设备，继续扫描…"
                            },
                        )
                    }
                    delay(if (round == 1) 4_000 else 8_000)
                }
                if (session == discoverySessionId) {
                    _state.update {
                        it.copy(
                            discoveryPhase = LanDiscoveryPhase.Idle,
                            discoveryStatusMessage = when {
                                it.discoveredDevices.isNotEmpty() ->
                                    "扫描完成，已发现 ${it.discoveredDevices.size} 台设备"
                                else -> "扫描完成，未发现其他设备"
                            },
                        )
                    }
                }
            } finally {
                if (session == discoverySessionId) {
                    _state.update {
                        it.copy(
                            discoveryPhase = LanDiscoveryPhase.Idle,
                            discoveryStatusMessage = when {
                                it.discoveredDevices.isNotEmpty() ->
                                    "已发现 ${it.discoveredDevices.size} 台设备"
                                else -> "搜索已停止，点「搜索」重试"
                            },
                        )
                    }
                    AppLogger.logger.i(tag = "LanDiscovery") {
                        "activeScan: session=$session 结束"
                    }
                }
            }
        }
    }

    /** 把本机 alias 同步到 state，供配对页顶栏展示 */
    private fun loadDeviceName() {
        viewModelScope.launch {
            _state.update { it.copy(deviceName = resolveAlias()) }
        }
    }

    /**
     * 生成一个不会和纯默认昵称混淆的设备显示名。
     */
    private fun generateNickname() {
        viewModelScope.launch {
            val alias = "${DefaultNicknames.random()}-${localDeviceId.takeLast(4)}"
            settingsRepository.setLanDeviceName(alias)
            _state.update { it.copy(deviceName = alias) }
            refreshLocalRegisterInfo()
        }
    }

    /**
     * 订阅组播发现到的设备列表，写入状态（会话列表展示）。
     */
    /**
     * 订阅对端主动 WS 连入：作为接收方，一旦对端连入本机 WS 服务，
     * 自动进入与该设备的聊天页（实现「双方都进入聊天页」）。
     */
    private fun subscribeIncomingConnections() {
        viewModelScope.launch {
            webSocketMessageChannel.incomingConnections.collect { peerId ->
                if (peerId == localDeviceId) return@collect
                if (_state.value.connectionStatus == ConnectionStatus.Connected) return@collect
                val device = discovery.getDiscoveredDevices().firstOrNull { it.deviceId == peerId }
                    ?: return@collect
                AppLogger.logger.i(tag = "LanDiscovery") {
                    "subscribeIncomingConnections: 对端主动连入，进入聊天 peer=${device.deviceName}"
                }
                _state.update { it.copy(connectionStatus = ConnectionStatus.Connected, selectedDevice = device) }
                _effect.send(LanEffect.NavigateToChat(device))
            }
        }
    }

    /**
     * 订阅 WS 连接状态，实时维护对端在线态；对端断开时提示「对方已离线」。
     */
    private fun subscribeConnectionStates() {
        viewModelScope.launch {
            webSocketMessageChannel.connectionStates.collect { states ->
                val onlineMap = states.mapValues { (_, s) -> s == ConnectionState.CONNECTED }
                val previous = _state.value.peerOnlineStatus
                // 合并现有 states，并对「之前在线、现在从连接态中移除（主动断开）」的对端显式置离线，
                // 否则 disconnect 移除 key 后旧在线态会残留，导致本端聊天页误显示在线。
                val updated = _state.value.peerOnlineStatus.toMutableMap().apply {
                    putAll(onlineMap)
                    previous.forEach { (id, wasOnline) ->
                        if (wasOnline && id !in states) put(id, false)
                    }
                }
                _state.update { it.copy(peerOnlineStatus = updated) }
                updated.forEach { (peerId, isOnline) ->
                    if (isOnline) {
                        // 重连成功：清除「已离开」标记，后续若真实掉线应再次提示「已离线」
                        if (_state.value.peerLeftChat.contains(peerId)) {
                            _state.update { it.copy(peerLeftChat = it.peerLeftChat - peerId) }
                        }
                        return@forEach
                    }
                    if (previous[peerId] == true) {
                        if (_state.value.peerLeftChat.contains(peerId)) {
                            // 已通过聊天内的系统提示「对方已离开聊天」说明，避免重复提示掉线
                        } else {
                            val name = discovery.getDiscoveredDevices()
                                .firstOrNull { it.deviceId == peerId }?.deviceName ?: "对方"
                            _effect.send(LanEffect.ShowError("$name 已离线"))
                        }
                    }
                }
            }
        }
    }

    /**
     * 确保本机 WS 聊天服务已启动（绑定 0.0.0.0，同网段可连入）。
     * 正常发现流程也需启动，否则对端无法连入、接收方不会自动进聊天页。
     */
    private suspend fun ensureWsServer(localIp: String): Boolean = transportMutex.withLock {
        if (webSocketMessageChannel.isRunning()) {
            AppLogger.logger.i(tag = "LanDiscovery") {
                "ensureWsServer: 已运行 port=${webSocketMessageChannel.getPort()}"
            }
            return@withLock true
        }
        val alias = resolveAlias()
        val deviceInfo = DeviceInfo(
            deviceId = localDeviceId,
            deviceName = alias,
            deviceType = "PHONE",
            ipAddress = localIp,
            port = httpFileServer.getPort()
        )
        val wsStarted = webSocketMessageChannel.start(deviceInfo)
        AppLogger.logger.i(tag = "LanDiscovery") {
            "ensureWsServer: started=$wsStarted port=${webSocketMessageChannel.getPort()} deviceId=${localDeviceId.take(8)}"
        }
        wsStarted
    }

    private fun observeDiscoveredDevices() {
        viewModelScope.launch {
            discovery.devices.collect { list ->
                _state.update { it.copy(discoveredDevices = list) }
            }
        }
    }

    /**
     * 对端主动 POST /fo/lan/pair 到本机时，把对方写入发现列表。
     */
    private fun observeHttpRegisteredDevices() {
        viewModelScope.launch {
            httpFileServer.registeredDevices.collect { device ->
                discovery.upsertDevice(device)
            }
        }
    }

    private fun loadLastManualIp() {
        viewModelScope.launch {
            val saved = settingsRepository.lanLastManualIpFirst
            if (saved.isNotBlank()) {
                _state.update { it.copy(manualIpInput = saved) }
            }
        }
    }

    /** 载入持久化的接收目录（未配置则用默认下载目录），供文件落盘使用。 */
    private fun loadReceiveDir() {
        viewModelScope.launch {
            receiveDirectory = settingsRepository.lanReceiveDirFirst
            // 确保接收目录（公共下载下的子目录）存在，文件管理器可立即看到。
            runCatching { File(receiveDirectory).mkdirs() }
        }
    }

    private fun persistLastManualIp(ip: String) {
        viewModelScope.launch {
            settingsRepository.setLanLastManualIp(ip)
        }
    }

    /** 解析本机 alias：优先用已配置设备名，否则随机生成并持久化复用。 */
    private fun resolveAlias(): String {
        val configured = settingsRepository.getLanDeviceName()
        if (configured.isNotBlank() && configured !in DefaultNicknames.ALL) return configured

        val base = configured.ifBlank { DefaultNicknames.stableNickname(localDeviceId) }
        val alias = "$base-${localDeviceId.takeLast(4)}"
        viewModelScope.launch { settingsRepository.setLanDeviceName(alias) }
        return alias
    }

    /**
     * 加载 PIN 设置
     */
    private fun loadPinSettings() {
        viewModelScope.launch {
            _state.update {
                it.copy(
                    isPinEnabled = settingsRepository.lanPinEnabledFirst,
                    pinHash = settingsRepository.lanPinFirst
                )
            }
        }
    }

    /**
     * LocalSend 顺序：先 bind WiFi → 再在本机 IP 上起 HTTP → 再 UDP 组播 + HTTP 扫网。
     * 不在 init 提前起 HTTP（否则 Android 可能在移动数据网卡上监听，局域网进不来）。
     */
    private suspend fun ensureDiscoveryTransport(localIp: String): Boolean = transportMutex.withLock {
        if (httpFileServer.isRunning()) {
            AppLogger.logger.i(tag = "LanDiscovery") { "ensureDiscoveryTransport: 停止旧 HTTP，准备在 WiFi 上重启" }
            httpFileServer.stop()
        }
        val host = localIp.ifBlank { "0.0.0.0" }
        val started = httpFileServer.start(bindHost = host)
        AppLogger.logger.i(tag = "LanDiscovery") {
            "ensureDiscoveryTransport: host=$host started=$started port=${httpFileServer.getPort()}"
        }
        if (!started) return@withLock false
        refreshLocalRegisterInfo()
        true
    }

    /**
     * 文件传输等非发现场景：HTTP 已就绪即可。
     */
    private suspend fun ensureTransportReady(): Boolean {
        val httpReady = transportMutex.withLock {
            if (httpFileServer.isRunning()) {
                refreshLocalRegisterInfo()
                AppLogger.logger.i(tag = "LanDiscovery") {
                    "ensureTransportReady: 已就绪 http=true port=${httpFileServer.getPort()}"
                }
                return@withLock true
            }

            AppLogger.logger.i(tag = "LanDiscovery") {
                "ensureTransportReady: 开始启动 http=${httpFileServer.isRunning()} port=${DiscoveryConfig.HTTP_PORT}"
            }

            if (!httpFileServer.isRunning()) {
                val httpStarted = httpFileServer.start(bindHost = "0.0.0.0")
                AppLogger.logger.i(tag = "LanDiscovery") {
                    "ensureTransportReady: HTTP start=$httpStarted port=${httpFileServer.getPort()}"
                }
                if (!httpStarted) {
                    _effect.send(
                        LanEffect.ShowError(
                            "无法启动局域网 HTTP 服务（端口 ${DiscoveryConfig.HTTP_PORT}），请确认没有重复打开本 App 进程"
                        )
                    )
                    return@withLock false
                }
            }

            refreshLocalRegisterInfo()
            val ready = httpFileServer.isRunning()
            AppLogger.logger.i(tag = "LanDiscovery") {
                "ensureTransportReady: HTTP 就绪 ready=$ready port=${httpFileServer.getPort()}"
            }
            ready
        }
        if (!httpReady) return false

        ensureWsServer(state.value.localIpAddress)
        return true
    }

    private fun startTransportServers() {
        viewModelScope.launch {
            launch {
                httpFileServer.receiveRequests.collect { transfer ->
                    handleReceiveRequest(transfer)
                }
            }
            launch {
                httpFileServer.transferProgress.collect { progressData ->
                    val progress = TransferProgress(
                        sessionId = progressData.sessionId,
                        bytesTransferred = progressData.bytesTransferred,
                        totalBytes = progressData.totalBytes,
                        percentage = progressData.percentage,
                        speed = progressData.speed,
                        remainingTime = progressData.remainingTime
                    )
                    handleTransferProgress(progress)
                    if (progressData.percentage == 100) {
                        val meta = sessionMetaMap[progressData.sessionId]
                        if (meta != null && !meta.isOutgoing &&
                            progressData.sessionId !in finishedTransfers
                        ) {
                            handleTransferComplete(progressData.sessionId, meta.fileName)
                        }
                    }
                }
            }
        }
    }

    private fun currentProtocol(): String = "http"

    private fun buildLocalRegisterDto(): LocalSendRegisterDto {
        val alias = resolveAlias()
        return LocalSendRegisterDto(
            alias = alias,
            version = DiscoveryConfig.PROTOCOL_VERSION,
            deviceType = "mobile",
            deviceId = localDeviceId,
            port = httpFileServer.getPort(),
            wsPort = webSocketMessageChannel.getPort(),
            protocol = currentProtocol(),
        )
    }

    private fun refreshLocalRegisterInfo() {
        httpFileServer.setLocalRegisterInfo(buildLocalRegisterDto())
    }

    /**
     * 订阅发送进度更新
     */
    private fun subscribeSendProgress() {
        viewModelScope.launch {
            httpFileClient.sendProgress.collect { progress ->
                handleTransferProgress(progress)
            }
        }
    }

    /**
     * 持续订阅发现层运行期错误。
     */
    private fun observeDiscoveryErrors() {
        viewModelScope.launch {
            discovery.errors.collect { err ->
                if (!err.isNullOrBlank()) {
                    _effect.send(LanEffect.ShowError(err))
                }
            }
        }
    }

    /**
     * 订阅 WebSocket 接收消息
     */
    private fun subscribeWebSocketMessages() {
        viewModelScope.launch {
            webSocketMessageChannel.receivedMessages.collect { message ->
                if (message.messageType == MessageType.SYSTEM) {
                    // 系统提示（如「对方已离开聊天」）：置位离开标记、入聊天流、但不弹 toast
                    val pid = peerIdOf(message)
                    if (pid != null) {
                        _state.update { it.copy(peerLeftChat = it.peerLeftChat + pid) }
                    }
                    _state.update { it.copy(messages = it.messages + message) }
                    persistMessage(message)
                } else {
                    _state.update { it.copy(messages = it.messages + message) }
                    persistMessage(message)
                    _effect.send(LanEffect.ShowMessage(message))
                }
            }
        }
    }

    /**
     * 处理接收请求
     */
    private suspend fun handleReceiveRequest(transfer: FileTransfer) {
        if (_state.value.isPinEnabled) {
            _state.update { it.copy(
                pendingReceiveRequests = it.pendingReceiveRequests + transfer
            )}
            _effect.send(LanEffect.ShowPinInputDialog(transfer.sessionId))
        } else {
            autoAcceptReceive(transfer)
        }
    }

    /**
     * 自动接收文件（无 PIN 场景）：记录会话元数据、授权服务端写盘、监听完成。
     */
    private fun autoAcceptReceive(transfer: FileTransfer) {
        recordIncomingTransfer(transfer)
        httpFileServer.acceptTransfer(transfer.sessionId)
    }

    /**
     * 记录一笔接收：写会话元数据 + 立即插入一条附件消息（localPath 待落盘后回填），
     * 使接收端立刻显示气泡与进度。完成时由常驻收集器回填路径。
     */
    private fun recordIncomingTransfer(transfer: FileTransfer) {
        sessionMetaMap[transfer.sessionId] = SessionTransferMeta(
            deviceId = transfer.sourceDevice.deviceId,
            isOutgoing = false,
            fileName = transfer.fileName,
            fileSize = transfer.fileSize,
            startTime = System.currentTimeMillis()
        )
        val inMessage = TextMessage(
            messageId = UUID.randomUUID().toString(),
            content = "",
            senderDevice = peerDeviceById(transfer.sourceDevice.deviceId, transfer.sourceDevice.deviceName),
            receiverDevice = selfLanDevice(),
            timestamp = System.currentTimeMillis(),
            attachment = MessageAttachment(
                sessionId = transfer.sessionId,
                fileName = transfer.fileName,
                fileSize = transfer.fileSize,
                kind = AttachmentKind.of(transfer.fileName),
                localPath = null,
                durationMs = AttachmentKind.voiceDurationOf(transfer.fileName)
            )
        )
        _state.update { st ->
            st.copy(
                messages = st.messages + inMessage,
                // 种子进度：让接收端气泡立刻由 live 进度驱动（而非依赖 localPath 兜底），
                // 高速/小文件场景下也不会全程卡在 0%。
                activeTransfers = st.activeTransfers + TransferProgress(
                    sessionId = transfer.sessionId,
                    bytesTransferred = 0,
                    totalBytes = transfer.fileSize,
                    percentage = 0,
                    speed = 0,
                    remainingTime = 0
                )
            )
        }
    }

    /**
     * 处理传输进度
     */
    private fun handleTransferProgress(progress: TransferProgress) {
        if (progress.sessionId in finishedTransfers) return
        _state.update { state ->
            state.copy(activeTransfers = mergeTransferProgress(state.activeTransfers, progress, finishedTransfers))
        }
    }

    fun onEvent(event: LanEvent) {
        if (event is LanEvent.StartDiscovery) {
            handleStartDiscovery()
            return
        }
        viewModelScope.launch {
            when (event) {
                is LanEvent.StartDiscovery -> Unit
                is LanEvent.StopDiscovery -> {
                    handleStopDiscovery()
                }
                is LanEvent.RefreshDiscovery -> {
                    handleRefreshDiscovery()
                }
                is LanEvent.GenerateNickname -> {
                    generateNickname()
                }
                is LanEvent.SelectDevice -> {
                    handleSelectDevice(event.device)
                }
                is LanEvent.ConnectToDevice -> {
                    handleConnectToDevice(event.device)
                }
                is LanEvent.DisconnectFromDevice -> {
                    handleDisconnectFromDevice()
                }
                is LanEvent.SendFile -> {
                    handleSendFile(event.file, event.targetDevice)
                }
                is LanEvent.SendMessage -> {
                    handleSendMessage(event.text, event.targetDevice)
                }
                is LanEvent.DeleteMessage -> {
                    handleDeleteMessage(event.peerId, event.messageId)
                }
                is LanEvent.ClearConversation -> {
                    handleClearConversation(event.peerId)
                }
                is LanEvent.ClearAllMessages -> {
                    handleClearAllMessages()
                }
                is LanEvent.SetProtocol -> {
                    handleSetProtocol(event.peerId, event.protocol)
                }
                is LanEvent.RemoveTransfer -> {
                    handleRemoveTransfer(event.sessionId)
                }
                is LanEvent.LeaveChat -> {
                    handleLeaveChat(event.deviceId)
                }
                is LanEvent.AcceptReceive -> {
                    handleAcceptReceive(event.sessionId)
                }
                is LanEvent.RejectReceive -> {
                    handleRejectReceive(event.sessionId)
                }
                is LanEvent.SetDeviceName -> {
                    handleSetDeviceName(event.name)
                }
                is LanEvent.SetLanPin -> {
                    handleSetLanPin(event.pin, event.enabled)
                }
                is LanEvent.ValidatePinForReceive -> {
                    handleValidatePinForReceive(event.sessionId, event.pin)
                }
                is LanEvent.ManualConnect -> {
                    persistLastManualIp(event.ip)
                    handleManualConnect(event.ip)
                }
                is LanEvent.ManualIpChanged -> {
                    _state.update { it.copy(manualIpInput = event.ip) }
                }
                is LanEvent.SelfTest -> {
                    handleSelfTest()
                }
            }
        }
    }

    private fun handleStartDiscovery() {
        val session = ++discoverySessionId
        AppLogger.logger.i(tag = "LanDiscovery") {
            "handleStartDiscovery: session=$session 开始 HTTP 子网扫描"
        }
        discoveryStartJob?.cancel()
        stopActiveSubnetScan(resetPhase = false)
        timeoutJob?.cancel()
        timeoutJob = null

        val startTime = System.currentTimeMillis()
        _state.update {
            it.copy(
                discoveryPhase = LanDiscoveryPhase.Preparing,
                discoveryStatusMessage = "正在启动局域网服务…",
                error = null,
                discoveryStartTime = startTime,
                discoveryTimeoutMs = 30_000L,
                remainingSeconds = 30,
            )
        }

        viewModelScope.launch {
            while (session == discoverySessionId) {
                val elapsed = System.currentTimeMillis() - startTime
                val timeout = _state.value.discoveryTimeoutMs
                val remaining = ((timeout - elapsed) / 1000).toInt().coerceAtLeast(0)
                _state.update { it.copy(remainingSeconds = remaining) }
                delay(1000)
                if (remaining <= 0) break
            }
        }

        discoveryStartJob = viewModelScope.launch {
            try {
                if (session != discoverySessionId) return@launch
                val boundIp = bindAppToWifiNetwork()
                val localIp = boundIp ?: getLocalLanIpv4().orEmpty()
                AppLogger.logger.i(tag = "LanDiscovery") {
                    "handleStartDiscovery: session=$session bindWifi ip=$localIp"
                }
                if (session != discoverySessionId) return@launch
                if (localIp.isBlank()) {
                    markDiscoveryFailed("未获取到 Wi‑Fi IP，请连接 Wi‑Fi 后重试")
                    _effect.send(LanEffect.ShowError("请先连接 Wi‑Fi"))
                    return@launch
                }
                val ready = ensureDiscoveryTransport(localIp)
                if (session != discoverySessionId) return@launch
                if (!ready) {
                    markDiscoveryFailed("HTTP 服务未就绪（端口 ${DiscoveryConfig.HTTP_PORT}）")
                    _effect.send(LanEffect.ShowError("局域网 HTTP 未启动，请重试"))
                    return@launch
                }
                ensureWsServer(localIp)
                val alias = resolveAlias()
                discovery.setLocalInfo(
                    deviceId = localDeviceId,
                    alias = alias,
                    port = httpFileServer.getPort(),
                    deviceType = "mobile",
                    protocol = currentProtocol(),
                )
                discovery.stop(clearDevices = false)
                if (session != discoverySessionId) return@launch

                logDiscovery(LogLevel.INFO, LogCategory.UDP, "启动UDP组播/广播", mapOf(
                    "端口" to DiscoveryConfig.UDP_PORT.toString(),
                    "组播地址" to DiscoveryConfig.MULTICAST_ADDRESS
                ))

                val udpOk = discovery.start(viewModelScope)

                if (udpOk) {
                    logDiscovery(LogLevel.INFO, LogCategory.UDP, "UDP启动成功", mapOf(
                        "组播" to DiscoveryConfig.MULTICAST_ADDRESS,
                        "端口" to DiscoveryConfig.UDP_PORT.toString()
                    ))
                } else {
                    logDiscovery(LogLevel.WARN, LogCategory.UDP, "UDP启动失败，回退HTTP扫描", mapOf(
                        "错误" to (discovery.errors.value ?: "未知")
                    ))
                }

                AppLogger.logger.i(tag = "LanDiscovery") {
                    "handleStartDiscovery: session=$session localIp=$localIp udp=$udpOk port=${DiscoveryConfig.UDP_PORT}"
                }
                val selfPing = lanHttpPing(localIp, httpFileServer.getPort())
                AppLogger.logger.i(tag = "LanDiscovery") {
                    "handleStartDiscovery: LAN 自测 http://$localIp:${httpFileServer.getPort()} " +
                        "ping=${selfPing?.deviceId?.take(8) ?: "FAIL"}"
                }

                val scanStartTime = System.currentTimeMillis()
                _state.update {
                    it.copy(
                        discoveryPhase = LanDiscoveryPhase.Scanning,
                        discoveryStartTime = scanStartTime,
                        discoveryTimeoutMs = 60_000L,
                        remainingSeconds = 60,
                        localIpAddress = localIp,
                        discoveryStatusMessage = buildString {
                            append("正在扫描 ${localIp.substringBeforeLast('.')}.0/24")
                            if (udpOk) append(" · UDP组播+广播")
                            else append(" · 仅HTTP")
                        },
                    )
                }

                updateNetworkDebugInfo()
                startActiveSubnetScan(session, localIp)
                if (!udpOk) {
                    AppLogger.logger.w(tag = "LanDiscovery") {
                        "handleStartDiscovery: UDP 不可用(${discovery.errors.value})，依赖 HTTP 扫描"
                    }
                    _state.update {
                        it.copy(
                            discoveryStatusMessage =
                                "UDP 组播未启动(${discovery.errors.value ?: "未知"})，使用 HTTP 扫描 ${localIp.substringBeforeLast('.')}.0/24",
                        )
                    }
                }
            } catch (e: CancellationException) {
                if (session == discoverySessionId) {
                    _state.update {
                        it.copy(
                            discoveryPhase = LanDiscoveryPhase.Idle,
                            discoveryStatusMessage = "搜索已取消",
                            remainingSeconds = 0,
                        )
                    }
                }
                throw e
            } catch (e: Exception) {
                AppLogger.logger.e(tag = "LanDiscovery") {
                    "handleStartDiscovery: session=$session ${e::class.java.simpleName}: ${e.message}"
                }
                logDiscovery(LogLevel.ERROR, LogCategory.ERROR, "发生错误", mapOf("异常" to (e.message ?: "未知错误")))
                if (session == discoverySessionId) {
                    markDiscoveryFailed("搜索失败：${e.message ?: "未知错误"}")
                    _effect.send(LanEffect.ShowError("局域网搜索失败：${e.message ?: "未知错误"}"))
                }
            }
        }

        timeoutJob = viewModelScope.launch {
            delay(30_000)
            if (session != discoverySessionId) return@launch
            if (_state.value.discoveryPhase == LanDiscoveryPhase.Preparing) {
                AppLogger.logger.w(tag = "LanDiscovery") {
                    "handleStartDiscovery: Preparing阶段超时（30秒），强制切换到Scanning"
                }
                logDiscovery(LogLevel.WARN, LogCategory.ERROR, "Preparing阶段超时", mapOf(
                    "耗时" to "30秒",
                    "原因" to "HTTP服务启动超时"
                ))
                _state.update {
                    it.copy(
                        discoveryPhase = LanDiscoveryPhase.Scanning,
                        discoveryStatusMessage = "Preparing超时，进入HTTP扫描",
                        discoveryTimeoutMs = 60_000L,
                        remainingSeconds = 60,
                    )
                }
            }

            delay(30_000)
            if (session != discoverySessionId) return@launch
            if (_state.value.discoveryPhase == LanDiscoveryPhase.Scanning) {
                AppLogger.logger.w(tag = "LanDiscovery") {
                    "handleStartDiscovery: Scanning阶段超时（60秒），标记为Failed"
                }
                logDiscovery(LogLevel.WARN, LogCategory.ERROR, "Scanning阶段超时", mapOf(
                    "耗时" to "60秒",
                    "原因" to "HTTP扫描未发现设备"
                ))
                markDiscoveryFailed("搜索超时（60秒），未发现设备。请确认对方已打开局域网页且同一Wi-Fi")
                _state.update { it.copy(remainingSeconds = 0) }
            }
        }
    }

    private fun handleStopDiscovery() {
        discoverySessionId++
        discoveryStartJob?.cancel()
        discoveryStartJob = null
        timeoutJob?.cancel()
        timeoutJob = null
        stopActiveSubnetScan(resetPhase = true)
        discovery.stop(clearDevices = true)
        _state.update {
            it.copy(
                discoveryPhase = LanDiscoveryPhase.Idle,
                discoveryStatusMessage = "",
                discoveredDevices = emptyList(),
                remainingSeconds = 0,
            )
        }
    }

    /**
     * 退出局域网功能（从配对页返回上级）时，彻底停止所有服务：
     * UDP 发现、HTTP 文件服务、WS 聊天服务、进行中的传输。
     */
    fun shutdownAll() {
        discoverySessionId++
        discoveryStartJob?.cancel()
        discoveryStartJob = null
        timeoutJob?.cancel()
        timeoutJob = null
        stopActiveSubnetScan(resetPhase = true)
        discovery.stop(clearDevices = true)
        viewModelScope.launch {
            runCatching { httpFileServer.stop() }
            runCatching { webSocketMessageChannel.stop() }
        }
        jobLock.withLock {
            activeJobs.values.forEach { it.cancel() }
            activeJobs.clear()
        }
        _state.update {
            it.copy(
                discoveryPhase = LanDiscoveryPhase.Idle,
                discoveryStatusMessage = "",
                discoveredDevices = emptyList(),
                remainingSeconds = 0,
                connectionStatus = ConnectionStatus.Disconnected,
                peerOnlineStatus = emptyMap(),
            )
        }
    }

    /**
     * 进入聊天页时停止发现扫描（释放 UDP 组播、子网扫描协程），
     * 但保留已发现设备列表与 HTTP/WS 服务（聊天/文件仍需使用）。
     */
    fun stopDiscoveryForChat() {
        discoverySessionId++
        discoveryStartJob?.cancel()
        discoveryStartJob = null
        timeoutJob?.cancel()
        timeoutJob = null
        stopActiveSubnetScan(resetPhase = true)
        discovery.stop(clearDevices = false)
        _state.update {
            it.copy(
                discoveryPhase = LanDiscoveryPhase.Idle,
                remainingSeconds = 0,
            )
        }
    }

    private fun handleRefreshDiscovery() {
        _state.update { it.copy(isRefreshing = true) }
        viewModelScope.launch {
            handleStartDiscovery()
            _state.update { it.copy(isRefreshing = false) }
        }
    }

    private fun handleSelectDevice(device: zhiqiu.app.fileobservers.domain.model.LanDevice) {
        _state.update { it.copy(selectedDevice = device) }
    }

    /**
     * 点击设备 = 本 App `/fo/lan/pair` 握手。
     * 成功后进入聊天页；聊天消息仍可走 WebSocket（可选）。
     */
    private fun handleConnectToDevice(device: zhiqiu.app.fileobservers.domain.model.LanDevice) {
        if (_state.value.connectionStatus == ConnectionStatus.Connecting) {
            AppLogger.logger.d(tag = "LanDiscovery") { "handleConnectToDevice: 正在连接中，忽略重复点击" }
            return
        }
        viewModelScope.launch {
            _state.update {
                it.copy(
                    connectionStatus = ConnectionStatus.Connecting,
                    selectedDevice = device
                )
            }
            toastState.show("正在连接 ${device.deviceName}…")
            val payload = buildLocalRegisterDto()
            val peerPort = if (device.port > 0) device.port else DiscoveryConfig.HTTP_PORT
            AppLogger.logger.i(tag = "LanDiscovery") {
                "handleConnectToDevice: pair -> ${device.ipAddress}:$peerPort${DiscoveryConfig.PAIR_PATH}"
            }
            val resp = httpFileClient.pair(
                ip = device.ipAddress,
                port = peerPort,
                payload = payload
            )
            if (resp != null && resp.accepted && resp.deviceId.isNotBlank()) {
                val confirmed = device.copy(
                    deviceName = resp.alias.ifBlank { device.deviceName },
                    protocolVersion = resp.version.ifBlank { device.protocolVersion },
                    port = if (resp.port > 0) resp.port else peerPort,
                    protocol = protocolOverrides[device.deviceId] ?: resp.protocol.ifBlank { "http" },
                    lastSeenTime = System.currentTimeMillis(),
                    wsPort = if (resp.wsPort > 0) resp.wsPort else DiscoveryConfig.WS_PORT
                )
                discovery.upsertDevice(confirmed)
                logDiscovery(LogLevel.INFO, LogCategory.PAIR, "配对成功 ${confirmed.deviceName}", mapOf("IP" to confirmed.ipAddress))
                _state.update {
                    it.copy(
                        connectionStatus = ConnectionStatus.Connected,
                        selectedDevice = confirmed
                    )
                }
                _effect.send(LanEffect.NavigateToChat(confirmed))
                viewModelScope.launch {
                    withTimeoutOrNull(8_000) {
                        runCatching { webSocketMessageChannel.connectSession(confirmed) }
                    }
                }
            } else {
                _state.update { it.copy(connectionStatus = ConnectionStatus.Failed) }
                val errorMsg =
                    "配对失败：无法访问 ${device.ipAddress}:$peerPort${DiscoveryConfig.PAIR_PATH}。请确认对方已打开局域网页且同一 Wi‑Fi"
                AppLogger.logger.e(tag = "LanDiscovery") { "handleConnectToDevice: $errorMsg" }
                logDiscovery(LogLevel.WARN, LogCategory.PAIR, "配对失败 ${device.deviceName}", mapOf("原因" to errorMsg))
                _effect.send(LanEffect.ShowError(errorMsg))
            }
        }
    }

    private fun handleDisconnectFromDevice() {
        val deviceId = _state.value.selectedDevice?.deviceId ?: return
        viewModelScope.launch {
            webSocketMessageChannel.disconnect(deviceId)
            _state.update { it.copy(connectionStatus = ConnectionStatus.Disconnected) }
        }
    }

    /**
     * 离开与指定对端的聊天页：先向对端发送一条 SYSTEM 系统提示「对方已离开聊天」，
     * 再主动关闭 WS 会话（发送关闭帧）。对端收到系统提示后会在聊天流中显示居中说明，
     * 并在本端连接断开时不再重复弹出「已离线」；若为进程被强杀等真实掉线，则仍提示「已离线」。
     */
    private fun handleLeaveChat(deviceId: String) {
        viewModelScope.launch {
            val peer = discovery.getDiscoveredDevices().firstOrNull { it.deviceId == deviceId }
                ?: _state.value.selectedDevice?.takeIf { it.deviceId == deviceId }
            if (peer != null) {
                runCatching {
                    webSocketMessageChannel.sendMessage(
                        text = "对方已离开聊天",
                        targetDevice = peer,
                        messageType = MessageType.SYSTEM
                    )
                }
            }
            webSocketMessageChannel.disconnect(deviceId)
            _state.update { it.copy(connectionStatus = ConnectionStatus.Disconnected) }
        }
    }

    private fun handleSendFile(
        file: zhiqiu.app.fileobservers.domain.model.FileInfo,
        targetDevice: zhiqiu.app.fileobservers.domain.model.LanDevice
    ) {
        viewModelScope.launch {
            val canStartNewTransfer = jobLock.withLock {
                activeJobs.size < maxConcurrentTransfers
            }

            if (!canStartNewTransfer) {
                _effect.send(LanEffect.ShowError("发送队列已满，请稍后再试"))
                return@launch
            }

            ensureTransportReady()

            val fileMetadata = FileMetadata(name = file.name, size = file.size, mimeType = file.mimeType)

            val sourceDeviceInfo = DeviceInfo(
                deviceId = localDeviceId,
                deviceName = _state.value.deviceName,
                deviceType = "PHONE",
                ipAddress = "",
                port = 0
            )

            val targetDeviceInfo = DeviceInfo(
                deviceId = targetDevice.deviceId,
                deviceName = targetDevice.deviceName,
                deviceType = targetDevice.deviceType.name,
                ipAddress = targetDevice.ipAddress,
                port = targetDevice.port
            )

            val session = sessionManager.create(sourceDeviceInfo, targetDeviceInfo, listOf(fileMetadata))
            val sessionId = session.sessionId

            sessionMetaMap[sessionId] = SessionTransferMeta(
                deviceId = targetDevice.deviceId,
                isOutgoing = true,
                fileName = file.name,
                fileSize = file.size,
                startTime = System.currentTimeMillis()
            )

            val outMessage = TextMessage(
                messageId = UUID.randomUUID().toString(),
                content = "",
                senderDevice = selfLanDevice(),
                receiverDevice = targetDevice,
                timestamp = System.currentTimeMillis(),
                attachment = MessageAttachment(
                    sessionId = sessionId,
                    fileName = file.name,
                    fileSize = file.size,
                    mimeType = file.mimeType,
                    kind = AttachmentKind.of(file.name, file.mimeType),
                    localPath = file.path,
                    durationMs = AttachmentKind.voiceDurationOf(file.name)
                )
            )
            _state.update { it.copy(messages = it.messages + outMessage) }
            persistMessage(outMessage)

            val job = launch {
                try {
                    sessionManager.startProgress(sessionId)

                    val effectiveTarget = deviceWithOverride(targetDevice)
                    val scheme = if (effectiveTarget.protocol.equals("http", ignoreCase = true)) "http" else "https"
                    val targetAddress = "$scheme://${effectiveTarget.ipAddress}:${effectiveTarget.port}"
                    val transferStatus = httpFileClient.sendTransferRequest(
                        targetAddress = targetAddress,
                        sessionId = sessionId,
                        fileName = file.name,
                        fileSize = file.size,
                        sourceDevice = sourceDeviceInfo
                    )

                    when (transferStatus) {
                        TransferStatus.ACCEPTED -> {
                            val success = httpFileClient.sendFile(targetAddress, sessionId, File(file.path))
                            if (success) {
                                sessionManager.complete(sessionId)
                                finishedTransfers.add(sessionId)
                                _state.update { it.copy(
                                    activeTransfers = it.activeTransfers.filter { t -> t.sessionId != sessionId }
                                )}
                            } else {
                                handleTransferError(sessionId, "文件发送失败：${file.name}")
                            }
                        }
                        TransferStatus.REJECTED -> {
                            sessionManager.cancel(sessionId)
                            finishedTransfers.add(sessionId)
                            _effect.send(LanEffect.ShowError("传输被拒绝：${file.name}"))
                            _state.update { it.copy(
                                activeTransfers = it.activeTransfers.filter { t -> t.sessionId != sessionId }
                            )}
                        }
                        else -> {
                            handleTransferError(sessionId, "传输请求失败：${file.name}")
                        }
                    }
                } catch (e: SocketException) {
                    handleTransferError(sessionId, "网络连接错误：${e.message}")
                } catch (e: SocketTimeoutException) {
                    handleTransferError(sessionId, "连接超时：${e.message}")
                } catch (e: IOException) {
                    handleTransferError(sessionId, "文件读写错误：${e.message}")
                } catch (e: Exception) {
                    handleTransferError(sessionId, "发送失败：${e.message}")
                } finally {
                    jobLock.withLock {
                        activeJobs.remove(sessionId)
                    }
                }
            }

            jobLock.withLock {
                activeJobs[sessionId] = job
            }
        }
    }

    private suspend fun handleTransferError(sessionId: String, errorMessage: String) {
        sessionManager.error(sessionId, errorMessage)
        finishedTransfers.add(sessionId)
        _effect.send(LanEffect.ShowError(errorMessage))
        _state.update { st ->
            val others = st.activeTransfers.filter { it.sessionId != sessionId }
            st.copy(activeTransfers = others + TransferProgress(
                sessionId = sessionId,
                bytesTransferred = 0,
                totalBytes = 0,
                percentage = -1,
                speed = 0,
                remainingTime = 0
            ))
        }
    }

    private fun handleSendMessage(
        text: String,
        targetDevice: zhiqiu.app.fileobservers.domain.model.LanDevice
    ) {
        viewModelScope.launch {
            try {
                val result = webSocketMessageChannel.sendMessage(text, targetDevice)
                if (result.isSuccess) {
                    val message = result.getOrNull()
                    if (message != null) {
                        _state.update { it.copy(messages = it.messages + message) }
                        persistMessage(message)
                    }
                } else {
                    val error = result.exceptionOrNull()?.message ?: "发送失败"
                    _effect.send(LanEffect.ShowError(error))
                }
            } catch (e: Exception) {
                _effect.send(LanEffect.ShowError("消息发送失败：${e.message}"))
            }
        }
    }

    /**
     * 删除单条消息（内存 + 磁盘）
     */
    private fun handleDeleteMessage(peerId: String, messageId: String) {
        _state.update { it.copy(messages = it.messages.filter { m -> m.messageId != messageId }) }
        viewModelScope.launch { LanChatStore.deleteMessage(peerId, messageId) }
    }

    /**
     * 清空与指定对端的全部聊天记录（内存 + 磁盘）
     */
    private fun handleClearConversation(peerId: String) {
        _state.update { state ->
            state.copy(messages = state.messages.filter { peerIdOf(it) != peerId })
        }
        viewModelScope.launch { LanChatStore.clearConversation(peerId) }
    }

    /**
     * 清空全部聊天记录（内存 + 磁盘）
     */
    private fun handleClearAllMessages() {
        _state.update { it.copy(messages = emptyList()) }
        viewModelScope.launch { LanChatStore.clearAll() }
    }

    /**
     * 设定与指定对端的连接协议覆盖（内存 + 磁盘），并同步已选设备
     */
    private fun handleSetProtocol(peerId: String, protocol: String) {
        protocolOverrides[peerId] = protocol
        viewModelScope.launch { LanChatStore.setProtocol(peerId, protocol) }
        _state.update { state ->
            val selected = state.selectedDevice
            if (selected?.deviceId == peerId) {
                state.copy(selectedDevice = selected.copy(protocol = protocol))
            } else {
                state
            }
        }
    }

    /**
     * 从会话列表移除一条进行中的文件传输记录（仅影响内存态 UI）
     */
    private fun handleRemoveTransfer(sessionId: String) {
        sessionMetaMap.remove(sessionId)
        _state.update { it.copy(activeTransfers = it.activeTransfers.filter { t -> t.sessionId != sessionId }) }
    }

    /**
     * 接受接收请求
     */
    private suspend fun handleAcceptReceive(sessionId: String) {
        val transfer = _state.value.pendingReceiveRequests.find { it.sessionId == sessionId }
        if (transfer == null) {
            _effect.send(LanEffect.ShowError("未找到传输请求"))
            return
        }

        recordIncomingTransfer(transfer)

        _state.update { it.copy(
            pendingReceiveRequests = it.pendingReceiveRequests.filter { req ->
                req.sessionId != sessionId
            }
        )}

        httpFileServer.acceptTransfer(sessionId)
    }

    /**
     * 拒绝接收请求
     */
    private suspend fun handleRejectReceive(sessionId: String) {
        val transfer = _state.value.pendingReceiveRequests.find { it.sessionId == sessionId }
        if (transfer == null) {
            _effect.send(LanEffect.ShowError("未找到传输请求"))
            return
        }

        _state.update { it.copy(
            pendingReceiveRequests = it.pendingReceiveRequests.filter { req ->
                req.sessionId != sessionId
            }
        )}

        httpFileServer.rejectTransfer(sessionId)

        httpFileServer.cleanupTempFile(sessionId, transfer.fileName)
    }

    /**
     * 处理传输完成
     */
    private suspend fun handleTransferComplete(sessionId: String, fileName: String) {
        finishedTransfers.add(sessionId)
        val result = httpFileServer.moveFileToDestination(sessionId, fileName, receiveDirectory)

        if (result.isSuccess) {
            val targetFile = result.getOrNull()
            val path = targetFile?.absolutePath
            var persisted: TextMessage? = null
            _state.update { st ->
                val msgs = st.messages.map { m ->
                    val att = m.attachment
                    if (att != null && att.sessionId == sessionId && m.receiverDevice.deviceId == selfId) {
                        m.copy(attachment = att.copy(localPath = path)).also { persisted = it }
                    } else m
                }
                st.copy(
                    messages = msgs,
                    activeTransfers = st.activeTransfers.filter { t -> t.sessionId != sessionId }
                )
            }
            persisted?.let { persistMessage(it) }
        } else {
            val exception = result.exceptionOrNull()
            _effect.send(LanEffect.ShowError(
                "文件接收失败：${exception?.message ?: "未知错误"}"
            ))

            httpFileServer.cleanupTempFile(sessionId, fileName)

            // 落盘失败：保留一条 -1（失败态）进度，避免气泡因 localPath 为 null 而永久卡在 0%。
            // 注意：finishedTransfers 已包含该 session，handleTransferProgress 不会再覆盖此条目。
            _state.update { st ->
                st.copy(
                    activeTransfers = st.activeTransfers
                        .filter { t -> t.sessionId != sessionId }
                        + TransferProgress(
                            sessionId = sessionId,
                            bytesTransferred = 0,
                            totalBytes = 0,
                            percentage = -1,
                            speed = 0,
                            remainingTime = 0
                        )
                )
            }
        }
    }

    private fun handleSetDeviceName(name: String) {
        _state.update { it.copy(deviceName = name) }
    }

    /**
     * 设置 LAN PIN
     */
    private suspend fun handleSetLanPin(pin: String, enabled: Boolean) {
        val pinHash = if (pin.isNotEmpty()) PinAuthenticator.hashPin(pin) else ""

        settingsRepository.setLanPin(pinHash)
        settingsRepository.setLanPinEnabled(enabled)

        _state.update {
            it.copy(
                isPinEnabled = enabled,
                pinHash = pinHash
            )
        }

        _effect.send(LanEffect.ShowMessage(
            systemMessage(if (enabled) "PIN 已启用" else "PIN 已禁用")
        ))
    }

    /**
     * 验证 PIN 以接收文件
     */
    private suspend fun handleValidatePinForReceive(sessionId: String, pin: String) {
        val storedPinHash = _state.value.pinHash

        if (PinAuthenticator.validatePin(pin, storedPinHash)) {

            _effect.send(LanEffect.ShowMessage(
                systemMessage("PIN 验证成功")
            ))
        } else {
            _effect.send(LanEffect.ShowError("PIN 验证失败，请重试"))
        }
    }

    /**
     * 手动连接：调用 probePairAt 探测目标 IP
     */
    private suspend fun handleManualConnect(ip: String) {
        if (_state.value.connectionStatus == ConnectionStatus.Connecting) {
            AppLogger.logger.d(tag = "LanDiscovery") { "handleManualConnect: 正在连接中，忽略重复请求" }
            return
        }

        _state.update {
            it.copy(
                connectionStatus = ConnectionStatus.Connecting,
                selectedDevice = null
            )
        }
        toastState.show("正在连接 $ip …")

        AppLogger.logger.i(tag = "LanDiscovery") {
            "handleManualConnect: 开始手动连接 ip=$ip"
        }
        logDiscovery(LogLevel.INFO, LogCategory.HTTP, "开始手动连接 $ip")

        try {
            logDiscovery(LogLevel.INFO, LogCategory.HTTP, "手动连接：启动HTTP/WS服务", mapOf("目标IP" to ip))
            val ready = ensureTransportReady()
            if (!ready) {
                _state.update { it.copy(connectionStatus = ConnectionStatus.Failed) }
                _effect.send(LanEffect.ShowError("HTTP 服务未就绪"))
                logDiscovery(LogLevel.ERROR, LogCategory.ERROR, "手动连接失败", mapOf("原因" to "HTTP服务未就绪"))
                return
            }
            logDiscovery(LogLevel.INFO, LogCategory.HTTP, "手动连接：HTTP/WS服务已就绪", mapOf(
                "本机IP" to state.value.localIpAddress,
                "HTTP端口" to httpFileServer.getPort().toString(),
                "WS端口" to webSocketMessageChannel.getPort().toString()
            ))

            logDiscovery(LogLevel.INFO, LogCategory.HTTP, "手动连接：ping 探测", mapOf("目标IP" to ip, "端口" to DiscoveryConfig.HTTP_PORT.toString()))
            val pingResp = withTimeoutOrNull(5_000L) { lanHttpPing(ip, DiscoveryConfig.HTTP_PORT) }
            if (pingResp == null) {
                logDiscovery(LogLevel.ERROR, LogCategory.HTTP, "手动连接：ping 无响应", mapOf(
                    "目标IP" to ip,
                    "建议" to "确认对方已打开局域网页面，且IP正确"
                ))
                _state.update { it.copy(connectionStatus = ConnectionStatus.Failed) }
                _effect.send(LanEffect.ShowError("无法 ping 通 $ip，请确认目标设备在线"))
                return
            }
            logDiscovery(LogLevel.INFO, LogCategory.HTTP, "手动连接：ping 成功", mapOf(
                "目标IP" to ip,
                "设备名" to pingResp.alias,
                "deviceId" to pingResp.deviceId.take(8)
            ))

            logDiscovery(LogLevel.INFO, LogCategory.HTTP, "手动连接：发送 pair 请求", mapOf("目标IP" to ip))
            val device = withTimeoutOrNull(10_000L) {
                probePairAt(ip)
            }

            if (device != null) {
                discovery.upsertDevice(device)
                logDiscovery(LogLevel.INFO, LogCategory.HTTP, "手动连接：pair 成功", mapOf(
                    "目标IP" to ip,
                    "设备名" to device.deviceName,
                    "deviceId" to device.deviceId.take(8)
                ))
                _state.update {
                    it.copy(
                        connectionStatus = ConnectionStatus.Connected,
                        selectedDevice = device
                    )
                }
                toastState.show("成功连接到 ${device.deviceName} ($ip)")
                logDiscovery(LogLevel.INFO, LogCategory.HTTP, "手动连接成功", mapOf("设备名" to device.deviceName, "IP" to ip))
                AppLogger.logger.i(tag = "LanDiscovery") {
                    "handleManualConnect: 成功连接 ip=$ip name=${device.deviceName}"
                }
                _effect.send(LanEffect.NavigateToChat(device))
                viewModelScope.launch {
                    withTimeoutOrNull(8_000) {
                        runCatching { webSocketMessageChannel.connectSession(device) }
                    }
                }
            } else {
                _state.update { it.copy(connectionStatus = ConnectionStatus.Failed) }
                val errorMsg = "无法连接到 $ip，请确认目标设备已打开局域网功能且在同一 WiFi 下"
                _effect.send(LanEffect.ShowError(errorMsg))
                logDiscovery(LogLevel.ERROR, LogCategory.ERROR, "手动连接失败", mapOf("IP" to ip, "原因" to errorMsg))
                AppLogger.logger.e(tag = "LanDiscovery") {
                    "handleManualConnect: 连接失败 ip=$ip"
                }
            }
        } catch (e: Exception) {
            _state.update { it.copy(connectionStatus = ConnectionStatus.Failed) }
            val errorMsg = "连接失败：${e.message ?: "未知错误"}"
            _effect.send(LanEffect.ShowError(errorMsg))
            logDiscovery(LogLevel.ERROR, LogCategory.ERROR, "手动连接异常", mapOf(
                "IP" to ip,
                "异常类型" to e::class.java.simpleName,
                "异常" to (e.message ?: "未知错误")
            ))
            AppLogger.logger.e(tag = "LanDiscovery") {
                "handleManualConnect: 异常 ip=$ip error=${e.message}"
            }
        }
    }

    /**
     * 设置接收目录（同时持久化，重启后保留）
     */
    fun setReceiveDirectory(directory: String) {
        this.receiveDirectory = directory
        // 立即创建该目录（公共下载下），方便用户在文件管理器中定位。
        runCatching { File(directory).mkdirs() }
        viewModelScope.launch { settingsRepository.setLanReceiveDir(directory) }
    }

    /**
     * 自测：确保本机 HTTP 服务就绪后，向本机 IP:port 发 ping，验证局域网回环可达。
     */
    private fun handleSelfTest() {
        viewModelScope.launch {
            val localIp = getLocalLanIpv4().orEmpty()
            if (localIp.isBlank()) {
                logDiscovery(LogLevel.ERROR, LogCategory.HTTP, "自测失败：未获取到 Wi‑Fi IP")
                _effect.send(LanEffect.ShowError("未获取到 Wi‑Fi IP，请连接 Wi‑Fi 后重试"))
                return@launch
            }
            val ready = ensureTransportReady()
            if (!ready) {
                logDiscovery(LogLevel.ERROR, LogCategory.HTTP, "自测失败：HTTP 服务未就绪")
                _effect.send(LanEffect.ShowError("HTTP 服务未就绪，无法自测"))
                return@launch
            }
            val port = httpFileServer.getPort()
            logDiscovery(LogLevel.INFO, LogCategory.HTTP, "开始自测 http://$localIp:$port")
            val ping = lanHttpPing(localIp, port)
            if (ping != null && ping.deviceId.isNotBlank()) {
                logDiscovery(
                    LogLevel.INFO,
                    LogCategory.HTTP,
                    "自测成功",
                    mapOf("deviceId" to ping.deviceId.take(8), "端口" to "$port")
                )
                toastState.show("自测成功：本机 HTTP 服务正常 ($localIp:$port)")
            } else {
                logDiscovery(LogLevel.ERROR, LogCategory.HTTP, "自测失败：本机无响应")
                _effect.send(LanEffect.ShowError("自测失败：本机 HTTP 服务无响应"))
            }
        }
    }

    /**
     * 构造一条本地系统通知消息（用于成功/提示类 UI 反馈）
     */
    private fun systemMessage(content: String): TextMessage {
        val device = selfLanDevice()
        return TextMessage(
            messageId = UUID.randomUUID().toString(),
            content = content,
            senderDevice = device,
            receiverDevice = device,
            timestamp = System.currentTimeMillis()
        )
    }

    /** 构造代表本机的 LanDevice（deviceId 与 selfId 一致，用于消息归属判定）。 */
    private fun selfLanDevice(): LanDevice = LanDevice(
        deviceId = localDeviceId,
        deviceName = _state.value.deviceName.ifEmpty { "Local" },
        deviceType = DeviceType.COMPUTER,
        ipAddress = "",
        port = 0,
        protocolVersion = "1.0",
        lastSeenTime = System.currentTimeMillis()
    )

    /** 按 deviceId 查已发现设备；找不到时返回一个占位 LanDevice。 */
    private fun peerDeviceById(deviceId: String, fallbackName: String = "设备"): LanDevice {
        return discovery.getDiscoveredDevices().firstOrNull { it.deviceId == deviceId }
            ?: _state.value.selectedDevice?.takeIf { it.deviceId == deviceId }
            ?: LanDevice(
                deviceId = deviceId,
                deviceName = fallbackName,
                deviceType = DeviceType.PHONE,
                ipAddress = "",
                port = 0,
                protocolVersion = "1.0",
                lastSeenTime = System.currentTimeMillis()
            )
    }

    /**
     * 记录发现日志
     */
    private fun logDiscovery(
        level: LogLevel,
        category: LogCategory,
        message: String,
        details: Map<String, String> = emptyMap()
    ) {
        val log = DiscoveryLog(
            timestamp = System.currentTimeMillis(),
            level = level,
            category = category,
            message = message,
            details = details
        )
        _state.update { state ->
            state.copy(
                debugLogs = (state.debugLogs + log).takeLast(100)
            )
        }
        if (level == LogLevel.ERROR) {
            _state.update { state ->
                state.copy(
                    errorLogs = (state.errorLogs + log).takeLast(20)
                )
            }
        }
    }

    /**
     * 更新网络调试信息
     */
    private fun updateNetworkDebugInfo() {
        val actualLocalIp = getLocalLanIpv4()
        if (actualLocalIp != null) {
            AppLogger.logger.i(tag = "LanDiscovery") {
                "updateNetworkDebugInfo: IP获取成功 ip=$actualLocalIp"
            }
        } else {
            AppLogger.logger.w(tag = "LanDiscovery") {
                "updateNetworkDebugInfo: IP获取失败，无可用局域网网卡"
            }
        }
        _state.update { state ->
            val effectiveIp = actualLocalIp ?: state.localIpAddress
            state.copy(
                localIpAddress = if (effectiveIp.isNotBlank()) effectiveIp else state.localIpAddress,
                networkDebugInfo = NetworkDebugInfo(
                    localIp = effectiveIp,
                    udpPort = DiscoveryConfig.UDP_PORT,
                    httpPort = httpFileServer.getPort(),
                    networkInterfaceName = getNetworkInterfaceName(),
                    broadcastAddress = getBroadcastAddress(),
                    multicastLockAcquired = true,
                    httpServerRunning = httpFileServer.isRunning(),
                    lastError = state.error ?: "",
                    scanRound = state.scanRound
                )
            )
        }
    }

    /**
     * 获取网络接口名称
     */
    private fun getNetworkInterfaceName(): String {
        return try {
            "N/A"
        } catch (e: Exception) {
            "error: ${e.message}"
        }
    }

    /**
     * 获取广播地址
     */
    private fun getBroadcastAddress(): String {
        return try {
            "N/A"
        } catch (e: Exception) {
            "error: ${e.message}"
        }
    }

    /**
     * 测试网络连通性
     */
    fun testNetworkConnectivity() {
        viewModelScope.launch {
            _state.update { it.copy(discoveryStatusMessage = "正在测试网络连通性...") }

            val localIp = getLocalLanIpv4()
            if (localIp == null) {
                _effect.send(LanEffect.ShowError("无法获取本地IP地址，请检查WiFi连接"))
                _state.update { it.copy(discoveryStatusMessage = "网络连通性测试失败：无法获取本地IP") }
                return@launch
            }

            if (!httpFileServer.isRunning()) {
                _effect.send(LanEffect.ShowError("HTTP 服务器未运行，请重启应用"))
                _state.update { it.copy(discoveryStatusMessage = "网络连通性测试失败：HTTP服务器未运行") }
                return@launch
            }

            try {
                val response = lanHttpPing(localIp, httpFileServer.getPort())
                if (response != null) {
                    _state.update { it.copy(discoveryStatusMessage = "网络连通性测试通过：本机HTTP服务正常") }
                    AppLogger.logger.i(tag = "LanDiscovery") { "testNetworkConnectivity: 本机HTTP服务正常" }
                } else {
                    _effect.send(LanEffect.ShowError("本机HTTP服务无响应"))
                    _state.update { it.copy(discoveryStatusMessage = "网络连通性测试失败：本机HTTP服务无响应") }
                }
            } catch (e: Exception) {
                _effect.send(LanEffect.ShowError("网络连通性测试异常：${e.message}"))
                _state.update { it.copy(discoveryStatusMessage = "网络连通性测试异常：${e.message}") }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        httpFileClient.close()
        stopActiveSubnetScan()
        discovery.stop()
        viewModelScope.launch {
            httpFileServer.stop()
            webSocketMessageChannel.stop()
        }
        jobLock.withLock {
            activeJobs.values.forEach { it.cancel() }
            activeJobs.clear()
        }
    }
}
