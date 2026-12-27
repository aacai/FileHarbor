package zhiqiu.app.fileharbor.core.lan.transport
import zhiqiu.app.fileharbor.currentTimeMillis

import io.ktor.client.*
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.websocket.WebSockets as ClientWebSockets
import io.ktor.client.plugins.websocket.webSocketSession
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.application.*
import io.ktor.server.engine.*
import io.ktor.server.cio.*
import io.ktor.server.routing.*
import io.ktor.server.websocket.WebSockets
import io.ktor.server.websocket.webSocket
import io.ktor.server.websocket.WebSocketServerSession
import io.ktor.websocket.*
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import zhiqiu.app.fileharbor.core.lan.discovery.DiscoveryConfig
import zhiqiu.app.fileharbor.core.lan.im.MessageChannel
import zhiqiu.app.fileharbor.core.util.AppLogger
import zhiqiu.app.fileharbor.domain.model.LanDevice
import zhiqiu.app.fileharbor.domain.model.MessageType
import zhiqiu.app.fileharbor.domain.model.TextMessage
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * WebSocket 消息传输通道
 * 用于设备间实时文本消息通信
 * 实现 MessageChannel 接口，支持后续替换为 IM SDK 实现
 */
class WebSocketMessageChannel(
    private val tlsManager: TlsCertificateManager,
    private val port: Int = DiscoveryConfig.WS_PORT
) : MessageChannel, AutoCloseable {
    private var server: EmbeddedServer<*, *>? = null
    private var isRunning = false
    private var tlsEnabled = false

    // 通道生命周期作用域：承载各会话的接收协程，stop() 时统一取消
    private val channelScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    // WebSocket 客户端连接（局域网明文 WS）
    private val client = HttpClient(CIO) {
        install(ClientWebSockets)
        // 连接建立需有超时，否则对端不可达 / 自连异常时会无限挂起
        install(HttpTimeout) {
            connectTimeoutMillis = 5_000
            socketTimeoutMillis = 15_000
        }
    }

    // 连接会话管理
    private val activeSessions = ConcurrentHashMap<String, WebSocketSession>()
    private val sessionLock = Any()

    // 每对端一个连接互斥锁，避免并发重连产生重复会话（多轮互发的竞态根因之一）
    private val connectMutexes = ConcurrentHashMap<String, Mutex>()
    private fun connectMutexFor(deviceId: String): Mutex =
        connectMutexes.getOrPut(deviceId) { Mutex() }

    // 接收消息流
    private val _receivedMessages = MutableSharedFlow<TextMessage>(replay = 0, extraBufferCapacity = 64)
    val receivedMessages: Flow<TextMessage> = _receivedMessages.asSharedFlow()

    // 连接状态流
    private val _connectionStates = MutableStateFlow<Map<String, ConnectionState>>(emptyMap())
    val connectionStates: StateFlow<Map<String, ConnectionState>> = _connectionStates.asStateFlow()

    // 对端主动连入（本机作为 WS 服务端收到连接）的设备ID流，用于接收方自动进入聊天页
    private val _incomingConnections = MutableSharedFlow<String>(replay = 0, extraBufferCapacity = 32)
    val incomingConnections: Flow<String> = _incomingConnections.asSharedFlow()

    // 当前设备信息
    private var currentDeviceInfo: DeviceInfo? = null

    // JSON 序列化器
    private val json = Json {
        prettyPrint = false
        isLenient = true
        ignoreUnknownKeys = true
    }

    /**
     * 服务器模块配置（HTTP 与 HTTPS 共用）
     */
    private val wsModule: Application.() -> Unit = {
        install(WebSockets) {
            pingPeriodMillis = 10_000
            timeoutMillis = 20_000
            maxFrameSize = Long.MAX_VALUE
            masking = false
        }

        routing {
            webSocket("/ws/message") {
                handleIncomingConnection(this)
            }
        }
    }

    /**
     * 启动 WebSocket 服务器
     * @param deviceInfo 本机设备信息
     * @param bindHost 绑定地址；默认 0.0.0.0（同网段可连入）。自连测试可传 127.0.0.1。
     *
     * 注意：不要在外层套 withContext(Dispatchers.IO)。embeddedServer(...).start(wait=false)
     * 本身非阻塞，包一层 Dispatchers.IO 会在 runBlocking 下导致启动协程挂死。
     */
    suspend fun start(deviceInfo: DeviceInfo, bindHost: String = "0.0.0.0"): Boolean {
        if (isRunning) {
            AppLogger.logger.i(tag = "WsChannel") { "start: 已在运行 port=$port" }
            return true
        }

        currentDeviceInfo = deviceInfo

        return try {
            // 局域网内统一使用明文 WS，避免自签名证书问题；绑定 0.0.0.0 让同网段都能连入
            tlsEnabled = false
            server = embeddedServer(
                factory = io.ktor.server.cio.CIO,
                host = bindHost,
                port = this@WebSocketMessageChannel.port,
                module = wsModule
            ).start(wait = false)

            isRunning = true
            AppLogger.logger.i(tag = "WsChannel") { "start: 成功 port=$port host=$bindHost" }
            true
        } catch (e: Exception) {
            AppLogger.logger.e(tag = "WsChannel") {
                "start: WebSocket 服务器启动失败: ${e::class.java.simpleName}: ${e.message}"
            }
            false
        }
    }

    /**
     * 服务器是否启用了 TLS
     */
    fun isTlsEnabled(): Boolean = tlsEnabled

    /**
     * 处理传入的 WebSocket 连接
     */
    private suspend fun handleIncomingConnection(session: WebSocketServerSession) {
        val deviceId = session.call.request.queryParameters["deviceId"] ?: run {
            session.close(CloseReason(CloseReason.Codes.VIOLATED_POLICY, "Missing deviceId"))
            return
        }

        // 保存会话
        synchronized(sessionLock) {
            activeSessions[deviceId] = session
        }

        // 标记对端在线（服务端方向）
        _connectionStates.value = _connectionStates.value + (deviceId to ConnectionState.CONNECTED)

        // 通知上层：对端主动连入，可用于接收方自动进入聊天页
        _incomingConnections.tryEmit(deviceId)

        try {
            // 接收消息循环
            for (frame in session.incoming) {
                if (frame is Frame.Text) {
                    try {
                        val messageJson = frame.readText()
                        AppLogger.logger.d(tag = "WsChannel") { "handleIncomingConnection: raw=$messageJson" }
                        val wsMessage = json.decodeFromString<WebSocketMessage>(messageJson)

                        // 转换为 TextMessage
                        val textMessage = TextMessage(
                            messageId = wsMessage.messageId,
                            content = wsMessage.content,
                            senderDevice = wsMessage.senderDevice.toLanDevice(),
                            receiverDevice = currentDeviceInfo!!.toLanDevice(),
                            timestamp = wsMessage.timestamp,
                            messageType = wsMessage.messageType
                        )

                        // 发送到接收流
                        _receivedMessages.emit(textMessage)
                        AppLogger.logger.i(tag = "WsChannel") { "handleIncomingConnection: 收到消息 from=${wsMessage.senderDevice.deviceName}" }
                    } catch (e: Exception) {
                        AppLogger.logger.w(tag = "WsChannel") { "handleIncomingConnection: 解析消息失败 ${e.message}" }
                    }
                }
            }
        } catch (e: Exception) {
            AppLogger.logger.w(tag = "WsChannel") { "handleIncomingConnection: 连接异常 ${e.message}" }
        } finally {
            // 移除会话并标记对端离线
            synchronized(sessionLock) {
                activeSessions.remove(deviceId)
            }
            _connectionStates.value = _connectionStates.value + (deviceId to ConnectionState.DISCONNECTED)
        }
    }

    /**
     * 连接到目标设备的 WebSocket 服务
     */
    suspend fun connectSession(targetDevice: LanDevice): Result<WebSocketSession> = withContext(Dispatchers.IO) {
        // 同一对端的连接过程串行化，避免并发重连产生多个会话导致收发错乱
        connectMutexFor(targetDevice.deviceId).withLock {
            // 双检：进入锁后若已有存活会话则直接复用
            val existing = synchronized(sessionLock) { activeSessions[targetDevice.deviceId] }
            if (existing != null && existing.isActive) {
                return@withContext Result.success(existing)
            }
            connectSessionLocked(targetDevice)
        }
    }

    private suspend fun connectSessionLocked(targetDevice: LanDevice): Result<WebSocketSession> {
        return try {
            val deviceId = currentDeviceInfo?.deviceId ?: return Result.failure(
                IllegalStateException("Current device info not set")
            )

            // 局域网内统一使用明文 WS；自签名 TLS 在跨端首次连接时容易失败
            val wsProtocol = URLProtocol.WS

            // WS 握手：Ktor CIO 的 HttpTimeout 插件不作用于 webSocketSession，
            // 需在此显式加超时，否则对端不可达/握手异常时会无限挂起，调用方（含连接页）卡死。
            // 必须连接对端的 WS 端口（wsPort）；未知时回退到本通道默认 WS 端口。
            // 注意：targetDevice.port 是 HTTP 端口，不能用于 WS 连接。
            val targetPort = if (targetDevice.wsPort > 0) targetDevice.wsPort else this@WebSocketMessageChannel.port
            val session = withTimeout(8_000) {
                client.webSocketSession {
                    url {
                        protocol = wsProtocol
                        host = targetDevice.ipAddress
                        port = targetPort
                        path("ws/message")
                        parameters.append("deviceId", deviceId)
                    }
                }
            }

            // 客户端心跳：定时发送 ping 帧，对端自动回 pong。
            // 使本端能探测「对端进程被直接关闭（未发关闭帧）」导致的僵尸连接，
            // 在对端 timeoutMillis 窗口内自动判定离线。
            (session as? DefaultWebSocketSession)?.pingInterval = 10.seconds

            // 保存会话
            synchronized(sessionLock) {
                activeSessions[targetDevice.deviceId] = session
            }

            // 更新连接状态
            _connectionStates.value = _connectionStates.value + (targetDevice.deviceId to ConnectionState.CONNECTED)

            // 启动接收协程（使用通道自身作用域，避免绑定到调用方协程被提前取消）
            channelScope.launch {
                try {
                    for (frame in session.incoming) {
                        if (frame is Frame.Text) {
                            try {
                                val messageJson = frame.readText()
                                AppLogger.logger.d(tag = "WsChannel") { "connectSession: raw=$messageJson" }
                                val wsMessage = json.decodeFromString<WebSocketMessage>(messageJson)

                                val textMessage = TextMessage(
                                    messageId = wsMessage.messageId,
                                    content = wsMessage.content,
                                    senderDevice = wsMessage.senderDevice.toLanDevice(),
                                    receiverDevice = currentDeviceInfo!!.toLanDevice(),
                                    timestamp = wsMessage.timestamp,
                                    messageType = wsMessage.messageType
                                )

                                _receivedMessages.emit(textMessage)
                                AppLogger.logger.i(tag = "WsChannel") { "connectSession: 收到消息 from=${wsMessage.senderDevice.deviceName}" }
                            } catch (e: Exception) {
                                AppLogger.logger.w(tag = "WsChannel") { "connectSession: 解析消息失败 ${e.message}" }
                            }
                        }
                    }
                } catch (e: Exception) {
                    AppLogger.logger.w(tag = "WsChannel") { "connectSession: 连接断开 ${e.message}" }
                } finally {
                    synchronized(sessionLock) {
                        activeSessions.remove(targetDevice.deviceId)
                    }
                    _connectionStates.value = _connectionStates.value + (targetDevice.deviceId to ConnectionState.DISCONNECTED)
                }
            }

            Result.success(session)
        } catch (e: Exception) {
            _connectionStates.value = _connectionStates.value + (targetDevice.deviceId to ConnectionState.ERROR)
            AppLogger.logger.e(tag = "WsChannel") {
                "connectSession: 连接 ${targetDevice.ipAddress}:$port 失败: ${e::class.java.simpleName}: ${e.message}"
            }
            Result.failure(e)
        }
    }

    /**
     * 获取一个存活的会话：复用现有存活会话，否则重连。
     */
    private suspend fun obtainLiveSession(targetDevice: LanDevice): WebSocketSession {
        val existing = synchronized(sessionLock) { activeSessions[targetDevice.deviceId] }
        if (existing != null && existing.isActive) return existing
        if (existing != null) invalidateSession(targetDevice.deviceId)
        val result = connectSession(targetDevice)
        return result.getOrElse { throw it }
    }

    /**
     * 使某对端的会话失效并从缓存移除（不阻塞关闭）。
     */
    private fun invalidateSession(deviceId: String) {
        val session = synchronized(sessionLock) { activeSessions.remove(deviceId) }
        if (session != null) {
            channelScope.launch {
                runCatching { session.close(CloseReason(CloseReason.Codes.NORMAL, "Stale session")) }
            }
        }
        _connectionStates.value = _connectionStates.value + (deviceId to ConnectionState.DISCONNECTED)
    }

    /**
     * 发送文本消息到目标设备
     * @param messageType 消息类型，默认 NORMAL；离开聊天时传 SYSTEM 让对端显示系统提示而非气泡
     */
    suspend fun sendMessage(
        text: String,
        targetDevice: LanDevice,
        messageType: MessageType = MessageType.NORMAL,
        maxRetries: Int = 3,
        retryDelayMs: Long = 1000
    ): Result<TextMessage> = withContext(Dispatchers.IO) {
        val message = TextMessage(
            messageId = UUID.randomUUID().toString(),
            content = text,
            senderDevice = currentDeviceInfo!!.toLanDevice(),
            receiverDevice = targetDevice,
            timestamp = currentTimeMillis(),
            messageType = messageType
        )

        // 准备 WebSocket 消息
        val wsMessage = WebSocketMessage(
            messageId = message.messageId,
            content = message.content,
            senderDevice = DeviceInfo(
                deviceId = message.senderDevice.deviceId,
                deviceName = message.senderDevice.deviceName,
                deviceType = message.senderDevice.deviceType.name,
                ipAddress = message.senderDevice.ipAddress,
                port = message.senderDevice.port
            ),
            timestamp = message.timestamp,
            messageType = message.messageType
        )

        val messageJson = json.encodeToString(WebSocketMessage.serializer(), wsMessage)

        // 发送消息，带重试机制：每轮都获取「存活」会话，失效则失效缓存并重连
        var lastException: Exception? = null
        repeat(maxRetries) { attempt ->
            try {
                val session = obtainLiveSession(targetDevice)
                session.send(Frame.Text(messageJson))
                return@withContext Result.success(message)
            } catch (e: Exception) {
                lastException = e
                // 发送失败：清除失效会话，下一轮强制重连
                invalidateSession(targetDevice.deviceId)
                if (attempt < maxRetries - 1) {
                    delay(retryDelayMs)
                }
            }
        }

        Result.failure(lastException ?: Exception("Failed to send message"))
    }

    /**
     * 断开与目标设备的连接
     */
    suspend fun disconnect(deviceId: String) = withContext(Dispatchers.IO) {
        val session = synchronized(sessionLock) { activeSessions.remove(deviceId) }
        session?.close(CloseReason(CloseReason.Codes.NORMAL, "Disconnect"))
        _connectionStates.value = _connectionStates.value - deviceId
    }

    /**
     * 停止 WebSocket 服务器
     */
    suspend fun stop() = withContext(Dispatchers.IO) {
        // 关闭所有活动会话
        val sessions = synchronized(sessionLock) {
            activeSessions.values.toList().also { activeSessions.clear() }
        }
        sessions.forEach { session ->
            try {
                session.close(CloseReason(CloseReason.Codes.NORMAL, "Server shutting down"))
            } catch (e: Exception) {
                // 忽略关闭错误
            }
        }

        // 取消所有会话接收协程（保留 scope 以便再次 start）
        channelScope.coroutineContext.cancelChildren()

        server?.stop(1000, 2000)
        server = null
        isRunning = false
        _connectionStates.value = emptyMap()
    }

    /**
     * 检查服务器是否运行
     */
    fun isRunning(): Boolean = isRunning

    /**
     * Closeable 实现：释放 WS 服务器资源（供测试 use{} 使用）
     */
    override fun close() {
        runBlocking { stop() }
    }

    /**
     * 获取服务器端口
     */
    fun getPort(): Int = port

    // ========== MessageChannel 接口实现 ==========

    /**
     * 连接到目标设备（MessageChannel 接口实现）
     */
    override suspend fun connect(targetDevice: LanDevice): Boolean {
        return try {
            val result = this.connectSession(targetDevice)
            result.isSuccess
        } catch (e: Exception) {
            false
        }
    }

    /**
     * 发送消息（MessageChannel 接口实现）
     */
    override suspend fun sendMessage(message: TextMessage): Boolean {
        return try {
            val result = this.sendMessage(
                text = message.content,
                targetDevice = message.receiverDevice,
                messageType = message.messageType
            )
            result.isSuccess
        } catch (e: Exception) {
            false
        }
    }

    /**
     * 接收消息流（MessageChannel 接口实现）
     */
    override fun receiveMessages(): Flow<TextMessage> {
        return receivedMessages
    }

    /**
     * 断开所有连接（MessageChannel 接口实现）
     */
    override suspend fun disconnect() {
        stop()
    }

    /**
     * 检查连接状态（MessageChannel 接口实现）
     * 返回是否有任意活动的连接
     */
    override fun isConnected(): Boolean {
        return isRunning && activeSessions.isNotEmpty()
    }
}

/**
 * WebSocket 消息格式
 */
@Serializable
data class WebSocketMessage(
    val messageId: String,
    val content: String,
    val senderDevice: DeviceInfo,
    val timestamp: Long,
    val messageType: MessageType = MessageType.NORMAL
)

/**
 * 连接状态
 */
enum class ConnectionState {
    CONNECTED,
    DISCONNECTED,
    CONNECTING,
    ERROR
}

/**
 * DeviceInfo 扩展函数：转换为 LanDevice
 */
private fun DeviceInfo.toLanDevice(): LanDevice {
    val deviceTypeEnum = try {
        zhiqiu.app.fileharbor.domain.model.DeviceType.valueOf(this.deviceType.uppercase())
    } catch (e: IllegalArgumentException) {
        zhiqiu.app.fileharbor.domain.model.DeviceType.COMPUTER
    }

    return LanDevice(
        deviceId = this.deviceId,
        deviceName = this.deviceName,
        deviceType = deviceTypeEnum,
        ipAddress = this.ipAddress,
        port = this.port,
        protocolVersion = "1.0",
        lastSeenTime = currentTimeMillis()
    )
}

/**
 * LanDevice 扩展函数：转换为 DeviceInfo
 */
fun LanDevice.toDeviceInfo(): DeviceInfo {
    return DeviceInfo(
        deviceId = this.deviceId,
        deviceName = this.deviceName,
        deviceType = this.deviceType.name,
        ipAddress = this.ipAddress,
        port = this.port
    )
}
