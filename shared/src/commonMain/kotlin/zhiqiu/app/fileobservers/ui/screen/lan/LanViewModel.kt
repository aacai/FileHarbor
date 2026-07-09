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
import zhiqiu.app.fileobservers.core.lan.security.PinAuthenticator
import zhiqiu.app.fileobservers.core.lan.transport.DeviceInfo
import zhiqiu.app.fileobservers.core.lan.transport.FileMetadata
import zhiqiu.app.fileobservers.core.lan.transport.HttpFileClient
import zhiqiu.app.fileobservers.core.lan.transport.HttpFileServer
import zhiqiu.app.fileobservers.core.lan.transport.TlsCertificateManager
import zhiqiu.app.fileobservers.core.lan.transport.TransferRequest
import zhiqiu.app.fileobservers.core.lan.transport.TransferSessionManager
import zhiqiu.app.fileobservers.core.lan.transport.WebSocketMessageChannel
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
import zhiqiu.app.fileobservers.domain.model.DeviceType
import zhiqiu.app.fileobservers.domain.model.FileTransfer
import zhiqiu.app.fileobservers.domain.model.LanDevice
import zhiqiu.app.fileobservers.domain.model.TextMessage
import zhiqiu.app.fileobservers.domain.model.TransferProgress
import zhiqiu.app.fileobservers.domain.model.TransferStatus
import zhiqiu.app.fileobservers.ui.screen.lan.model.ConnectionStatus
import zhiqiu.app.fileobservers.ui.screen.lan.model.LanDiscoveryPhase
import zhiqiu.app.fileobservers.ui.screen.lan.model.LanEffect
import zhiqiu.app.fileobservers.ui.screen.lan.model.LanEvent
import zhiqiu.app.fileobservers.ui.screen.lan.model.LanState
import java.io.File
import java.io.IOException
import java.net.SocketException
import java.net.SocketTimeoutException
import java.util.UUID
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

/**
 * 会话内传输的轻量元数据（仅内存，用于「传输会话」详情页按设备过滤气泡）。
 * 注意：历史记录落库（Room）属于后续 C 步，这里只服务当前进行中的传输展示。
 */
data class SessionTransferMeta(
    val deviceId: String,
    val isOutgoing: Boolean,
    val fileName: String,
    val fileSize: Long,
    val startTime: Long
)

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

    // HTTP 文件/配对服务器（本 App 固定 53417）
    private val tlsManager = TlsCertificateManager()
    private val httpFileServer = HttpFileServer()

    // HTTP 文件/配对客户端
    private val httpFileClient = HttpFileClient()

    // WebSocket 消息通道（聊天用，独立端口；配对握手不再依赖它）
    private val webSocketMessageChannel = WebSocketMessageChannel(tlsManager)

    // 传输会话管理器
    private val sessionManager = TransferSessionManager()

    // 本 App UDP 心跳发现服务
    private val discovery: LanDiscovery = createLanDiscovery()

    // 会话级本机 ID：用于排除自身和配对；后续可按需持久化。
    private val localDeviceId: String = "fo-${UUID.randomUUID()}"

    // 接收目录（可通过配置设置）
    private var receiveDirectory: String = System.getProperty("user.home")

    // 并发控制：最多同时发送3个文件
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

    // 会话内传输元数据（sessionId -> meta），供详情页按设备过滤、显示文件名
    private val sessionMetaMap = mutableMapOf<String, SessionTransferMeta>()
    val sessionMeta: Map<String, SessionTransferMeta> get() = sessionMetaMap

    init {
        loadPinSettings()
        loadDeviceName()
        // HTTP → WS；发现不依赖 TLS
        startTransportServers()
        subscribeSendProgress()
        subscribeWebSocketMessages()
        observeDiscoveredDevices()
        observeDiscoveryErrors()
        observeHttpRegisteredDevices()
        wireDiscoveryCallbacks()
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
        lanHttpPair(device.ipAddress, peerPort, payload)
    }

    /** 子网 HTTP 扫描：LocalSend Legacy Mode，对每个 IP 直接 POST /fo/lan/pair */
    private suspend fun probePairAt(ip: String): LanDevice? {
        val resp = lanHttpPair(ip, DiscoveryConfig.HTTP_PORT, buildLocalRegisterDto()) ?: return null
        if (!resp.accepted || resp.deviceId.isBlank() || resp.deviceId == localDeviceId) return null
        return deviceFromPairResponse(ip, resp)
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
            lastSeenTime = System.currentTimeMillis()
        )
    }

    private fun markDiscoveryFailed(message: String) {
        _state.update {
            it.copy(
                discoveryPhase = LanDiscoveryPhase.Failed,
                discoveryStatusMessage = message,
                error = message,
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
            val selfOctet = localIp.substringAfterLast('.').toIntOrNull()
            if (selfOctet == null) {
                markDiscoveryFailed("无法解析本机 IP：$localIp")
                return@launch
            }
            var round = 0
            try {
                while (isActive && session == discoverySessionId) {
                    round++
                    AppLogger.logger.i(tag = "LanDiscovery") {
                        "activeScan: 第${round}轮 POST pair 扫描 $prefix.0/24 (本机=$localIp)"
                    }
                    _state.update {
                        it.copy(discoveryStatusMessage = "正在扫描 $prefix.0/24 …（第 ${round} 轮）")
                    }
                    var foundThisRound = 0
                    try {
                        coroutineScope {
                            (1..254).chunked(8).forEach { batch ->
                                if (!isActive || session != discoverySessionId) return@coroutineScope
                                batch.map { octet ->
                                    async {
                                        if (octet == selfOctet || !isActive) return@async
                                        val ip = "$prefix.$octet"
                                        val device = probePairAt(ip) ?: return@async
                                        discovery.upsertDevice(device)
                                        foundThisRound++
                                        AppLogger.logger.i(tag = "LanDiscovery") {
                                            "activeScan: 发现 ${device.deviceName} ip=$ip"
                                        }
                                    }
                                }.awaitAll()
                            }
                        }
                    } catch (e: Exception) {
                        AppLogger.logger.w(tag = "LanDiscovery") { "activeScan: 异常 ${e.message}" }
                    }
                    AppLogger.logger.i(tag = "LanDiscovery") {
                        "activeScan: 第${round}轮完成 found=$foundThisRound"
                    }
                    _state.update {
                        it.copy(
                            discoveryStatusMessage = if (foundThisRound > 0) {
                                "已发现 ${it.discoveredDevices.size} 台设备，继续扫描…"
                            } else {
                                "第 ${round} 轮未发现新设备，继续扫描…"
                            },
                        )
                    }
                    delay(if (round == 1) 4_000 else 8_000)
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
            _state.update { it.copy(deviceName = alias, nickname = "") }
            refreshLocalRegisterInfo()
        }
    }

    /**
     * 订阅组播发现到的设备列表，写入状态（会话列表展示）。
     */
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

    /** 解析本机 alias：优先用已配置设备名，否则随机生成并持久化复用。 */
    private fun resolveAlias(): String {
        val configured = settingsRepository.getLanDeviceName()
        if (configured.isNotBlank() && configured !in DefaultNicknames.ALL) return configured

        // 默认昵称池很小，两台手机很容易撞名；给自动生成名加短 ID，用户自定义名则不追加。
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

        // WS 可选：在 mutex 外启动，避免阻塞发现/子网扫描
        if (!webSocketMessageChannel.isRunning()) {
            val alias = resolveAlias()
            val deviceInfo = DeviceInfo(
                deviceId = alias,
                deviceName = alias,
                deviceType = "PHONE",
                ipAddress = "",
                port = httpFileServer.getPort()
            )
            val wsStarted = webSocketMessageChannel.start(deviceInfo)
            AppLogger.logger.i(tag = "LanDiscovery") {
                "ensureTransportReady: WS start=$wsStarted port=${webSocketMessageChannel.getPort()} (可选)"
            }
        }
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
                _state.update { it.copy(messages = it.messages + message) }
                _effect.send(LanEffect.ShowMessage(message))
            }
        }
    }

    /**
     * 处理接收请求
     */
    private suspend fun handleReceiveRequest(transfer: FileTransfer) {
        // 检查是否启用 PIN 保护
        if (_state.value.isPinEnabled) {
            // 显示 PIN 输入对话框
            _state.update { it.copy(
                pendingSessionId = transfer.sessionId,
                showPinDialog = true
            )}
            _effect.send(LanEffect.ShowPinInputDialog(transfer.sessionId))
        } else {
            // 直接显示接收请求
            _state.update { it.copy(
                pendingReceiveRequests = it.pendingReceiveRequests + transfer
            )}
            _effect.send(LanEffect.ShowReceiveRequest(transfer))
        }
    }

    /**
     * 处理传输进度
     */
    private fun handleTransferProgress(progress: TransferProgress) {
        _state.update { state ->
            val existingTransfers = state.activeTransfers.toMutableList()
            val index = existingTransfers.indexOfFirst { it.sessionId == progress.sessionId }

            if (index >= 0) {
                existingTransfers[index] = progress
            } else {
                existingTransfers.add(progress)
            }

            state.copy(activeTransfers = existingTransfers)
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
        _state.update {
            it.copy(
                discoveryPhase = LanDiscoveryPhase.Preparing,
                discoveryStatusMessage = "正在启动局域网服务…",
                error = null,
            )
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
                val udpOk = discovery.start(viewModelScope)
                AppLogger.logger.i(tag = "LanDiscovery") {
                    "handleStartDiscovery: session=$session localIp=$localIp udp=$udpOk port=${DiscoveryConfig.UDP_PORT}"
                }
                val selfPing = lanHttpPing(localIp, httpFileServer.getPort())
                AppLogger.logger.i(tag = "LanDiscovery") {
                    "handleStartDiscovery: LAN 自测 http://$localIp:${httpFileServer.getPort()} " +
                        "ping=${selfPing?.deviceId?.take(8) ?: "FAIL"}"
                }
                _state.update {
                    it.copy(
                        localIpAddress = localIp,
                        discoveryStatusMessage = buildString {
                            append("正在扫描 ${localIp.substringBeforeLast('.')}.0/24")
                            if (udpOk) append(" · UDP组播+广播")
                            else append(" · 仅HTTP")
                        },
                    )
                }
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
                        )
                    }
                }
                throw e
            } catch (e: Exception) {
                AppLogger.logger.e(tag = "LanDiscovery") {
                    "handleStartDiscovery: session=$session ${e::class.java.simpleName}: ${e.message}"
                }
                if (session == discoverySessionId) {
                    markDiscoveryFailed("搜索失败：${e.message ?: "未知错误"}")
                    _effect.send(LanEffect.ShowError("局域网搜索失败：${e.message ?: "未知错误"}"))
                }
            }
        }
    }

    private fun handleStopDiscovery() {
        discoverySessionId++
        discoveryStartJob?.cancel()
        discoveryStartJob = null
        stopActiveSubnetScan(resetPhase = true)
        discovery.stop(clearDevices = true)
        _state.update {
            it.copy(
                discoveryPhase = LanDiscoveryPhase.Idle,
                discoveryStatusMessage = "",
                discoveredDevices = emptyList(),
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
            _effect.send(LanEffect.ShowSnackbar("正在连接 ${device.deviceName}…"))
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
                // 用对端返回信息刷新列表项，并尝试建立聊天 WS（失败不阻断进入）
                val confirmed = device.copy(
                    deviceName = resp.alias.ifBlank { device.deviceName },
                    protocolVersion = resp.version.ifBlank { device.protocolVersion },
                    port = if (resp.port > 0) resp.port else peerPort,
                    protocol = resp.protocol.ifBlank { "http" },
                    lastSeenTime = System.currentTimeMillis()
                )
                discovery.upsertDevice(confirmed)
                runCatching { webSocketMessageChannel.connectSession(confirmed) }
                _state.update {
                    it.copy(
                        connectionStatus = ConnectionStatus.Connected,
                        selectedDevice = confirmed
                    )
                }
                _effect.send(LanEffect.NavigateToChat(confirmed))
            } else {
                _state.update { it.copy(connectionStatus = ConnectionStatus.Failed) }
                val errorMsg =
                    "配对失败：无法访问 ${device.ipAddress}:$peerPort${DiscoveryConfig.PAIR_PATH}。请确认对方已打开局域网页且同一 Wi‑Fi"
                AppLogger.logger.e(tag = "LanDiscovery") { "handleConnectToDevice: $errorMsg" }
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

            // 记录会话元数据，供「传输会话」详情页按设备过滤、显示文件名
            sessionMetaMap[sessionId] = SessionTransferMeta(
                deviceId = targetDevice.deviceId,
                isOutgoing = true,
                fileName = file.name,
                fileSize = file.size,
                startTime = System.currentTimeMillis()
            )

            val transferRequest = TransferRequest(
                deviceName = sourceDeviceInfo.deviceName,
                deviceType = sourceDeviceInfo.deviceType,
                files = listOf(fileMetadata)
            )

            val job = launch {
                try {
                    sessionManager.startProgress(sessionId)

                    val scheme = if (targetDevice.protocol.equals("http", ignoreCase = true)) "http" else "https"
                    val targetAddress = "$scheme://${targetDevice.ipAddress}:${targetDevice.port}"
                    val transferStatus = httpFileClient.sendTransferRequest(targetAddress, transferRequest)

                    when (transferStatus) {
                        TransferStatus.ACCEPTED -> {
                            val success = httpFileClient.sendFile(targetAddress, sessionId, File(file.path))
                            if (success) {
                                sessionManager.complete(sessionId)
                                _effect.send(LanEffect.ShowMessage(
                                    systemMessage("文件发送成功：${file.name}")
                                ))
                                _state.update { it.copy(
                                    activeTransfers = it.activeTransfers.filter { t -> t.sessionId != sessionId }
                                )}
                            } else {
                                handleTransferError(sessionId, "文件发送失败：${file.name}")
                            }
                        }
                        TransferStatus.REJECTED -> {
                            sessionManager.cancel(sessionId)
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
        _effect.send(LanEffect.ShowError(errorMessage))
        _state.update { it.copy(
            activeTransfers = it.activeTransfers.filter { t -> t.sessionId != sessionId }
        )}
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
                        // 添加到消息列表
                        _state.update { it.copy(messages = it.messages + message) }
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
     * 接受接收请求
     */
    private suspend fun handleAcceptReceive(sessionId: String) {
        val transfer = _state.value.pendingReceiveRequests.find { it.sessionId == sessionId }
        if (transfer == null) {
            _effect.send(LanEffect.ShowError("未找到传输请求"))
            return
        }

        // 记录会话元数据（接收方向：来自对方设备）
        sessionMetaMap[sessionId] = SessionTransferMeta(
            deviceId = transfer.sourceDevice.deviceId,
            isOutgoing = false,
            fileName = transfer.fileName,
            fileSize = transfer.fileSize,
            startTime = System.currentTimeMillis()
        )

        // 从待处理列表中移除
        _state.update { it.copy(
            pendingReceiveRequests = it.pendingReceiveRequests.filter { req ->
                req.sessionId != sessionId
            }
        )}

        // 通知服务器接受请求
        httpFileServer.acceptTransfer(sessionId)

        // 创建接收会话
        // 注意：这里使用 TransferSessionManager 可能需要适配
        // 由于 TransferSessionManager 使用 DeviceInfo，这里暂时不调用

        // 更新状态为已接受
        val acceptedTransfer = transfer.copy(transferStatus = TransferStatus.ACCEPTED)
        _state.update { it.copy(
            pendingReceiveRequests = it.pendingReceiveRequests + acceptedTransfer
        )}

        // 监听传输完成
        viewModelScope.launch {
            monitorTransferCompletion(sessionId, transfer.fileName)
        }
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

        // 从待处理列表中移除
        _state.update { it.copy(
            pendingReceiveRequests = it.pendingReceiveRequests.filter { req ->
                req.sessionId != sessionId
            }
        )}

        // 通知服务器拒绝请求
        httpFileServer.rejectTransfer(sessionId)

        // 清理临时文件（如果有的话）
        httpFileServer.cleanupTempFile(sessionId, transfer.fileName)
    }

    /**
     * 监控传输完成
     */
    private suspend fun monitorTransferCompletion(sessionId: String, fileName: String) {
        // 订阅进度，等待完成
        httpFileServer.transferProgress.collect { progress ->
            if (progress.sessionId == sessionId && progress.percentage == 100) {
                // 传输完成，移动文件
                handleTransferComplete(sessionId, fileName)
                return@collect
            }
        }
    }

    /**
     * 处理传输完成
     */
    private suspend fun handleTransferComplete(sessionId: String, fileName: String) {
        // 移动文件到目标目录
        val result = httpFileServer.moveFileToDestination(sessionId, fileName, receiveDirectory)

        if (result.isSuccess) {
            val targetFile = result.getOrNull()
            _effect.send(LanEffect.ShowMessage(
                systemMessage("文件接收成功：${targetFile?.name ?: fileName}")
            ))

            // 从活动传输列表中移除
            _state.update { it.copy(
                activeTransfers = it.activeTransfers.filter { t -> t.sessionId != sessionId }
            )}
        } else {
            val exception = result.exceptionOrNull()
            _effect.send(LanEffect.ShowError(
                "文件接收失败：${exception?.message ?: "未知错误"}"
            ))

            // 清理临时文件
            httpFileServer.cleanupTempFile(sessionId, fileName)

            // 从活动传输列表中移除
            _state.update { it.copy(
                activeTransfers = it.activeTransfers.filter { t -> t.sessionId != sessionId }
            )}
        }
    }

    private fun handleSetDeviceName(name: String) {
        _state.update { it.copy(deviceName = name) }
        // TODO: 持久化设备名称配置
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
            // PIN 验证成功，清除对话框状态
            _state.update { it.copy(
                showPinDialog = false,
                pendingSessionId = null
            )}
            
            // 查找对应的传输请求并添加到待处理列表
            // 注意：这里需要根据实际的数据结构调整
            // 假设 httpFileServer 有一个方法来获取等待 PIN 验证的传输请求
            // 如果验证成功，应该显示接收请求
            
            _effect.send(LanEffect.ShowMessage(
                systemMessage("PIN 验证成功")
            ))
        } else {
            // PIN 验证失败，显示错误
            _effect.send(LanEffect.ShowError("PIN 验证失败，请重试"))
        }
    }

    /**
     * 设置接收目录
     */
    fun setReceiveDirectory(directory: String) {
        this.receiveDirectory = directory
    }

    /**
     * 构造一条本地系统通知消息（用于成功/提示类 UI 反馈）
     */
    private fun systemMessage(content: String): TextMessage {
        val device = LanDevice(
            deviceId = localDeviceId,
            deviceName = _state.value.deviceName.ifEmpty { "Local" },
            deviceType = DeviceType.COMPUTER,
            ipAddress = "",
            port = 0,
            protocolVersion = "1.0",
            lastSeenTime = System.currentTimeMillis()
        )
        return TextMessage(
            messageId = UUID.randomUUID().toString(),
            content = content,
            senderDevice = device,
            receiverDevice = device,
            timestamp = System.currentTimeMillis()
        )
    }

    override fun onCleared() {
        super.onCleared()
        // 关闭客户端
        httpFileClient.close()
        // 停止局域网发现（释放组播套接字）
        stopActiveSubnetScan()
        discovery.stop()
        // 停止服务器
        viewModelScope.launch {
            httpFileServer.stop()
            webSocketMessageChannel.stop()
        }
        // 取消所有活动任务
        jobLock.withLock {
            activeJobs.values.forEach { it.cancel() }
            activeJobs.clear()
        }
    }
}