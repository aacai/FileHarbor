package zhiqiu.app.fileobservers.core.lan.transport

import io.ktor.client.*
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.websocket.WebSockets as ClientWebSockets
import io.ktor.client.plugins.websocket.webSocketSession
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.application.*
import io.ktor.server.engine.*
import io.ktor.server.engine.sslConnector
import io.ktor.server.cio.*
import io.ktor.server.netty.Netty
import io.ktor.server.routing.*
import io.ktor.server.websocket.WebSockets
import io.ktor.server.websocket.webSocket
import io.ktor.server.websocket.WebSocketServerSession
import io.ktor.websocket.*
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import zhiqiu.app.fileobservers.core.lan.discovery.DiscoveryConfig
import zhiqiu.app.fileobservers.core.lan.im.MessageChannel
import zhiqiu.app.fileobservers.core.util.AppLogger
import zhiqiu.app.fileobservers.domain.model.LanDevice
import zhiqiu.app.fileobservers.domain.model.TextMessage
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
) : MessageChannel {
    private var server: EmbeddedServer<*, *>? = null
    private var isRunning = false
    private var tlsEnabled = false

    // WebSocket 客户端连接（信任自签名证书，与 HttpFileClient 一致）
    private val client = HttpClient(CIO) {
        install(ClientWebSockets)
        engine {
            https {
                trustManager = WsTrustAllManager
            }
        }
    }

    // 连接会话管理
    private val activeSessions = ConcurrentHashMap<String, WebSocketSession>()
    private val sessionLock = Any()

    // 接收消息流
    private val _receivedMessages = MutableSharedFlow<TextMessage>(replay = 0, extraBufferCapacity = 64)
    val receivedMessages: Flow<TextMessage> = _receivedMessages.asSharedFlow()

    // 连接状态流
    private val _connectionStates = MutableStateFlow<Map<String, ConnectionState>>(emptyMap())
    val connectionStates: StateFlow<Map<String, ConnectionState>> = _connectionStates.asStateFlow()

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
            pingPeriodMillis = 15_000
            timeoutMillis = 30_000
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
     */
    suspend fun start(deviceInfo: DeviceInfo): Boolean = withContext(Dispatchers.IO) {
        if (isRunning) {
            AppLogger.logger.i(tag = "WsChannel") { "start: 已在运行 port=$port" }
            return@withContext true
        }

        currentDeviceInfo = deviceInfo

        try {
            val keyStore = tlsManager.getKeyStore()
            server = if (keyStore != null) {
                // TLS WebSocket 仍走 Netty（桌面调试用）；Android 局域网当前走 http/ws 明文
                tlsEnabled = true
                embeddedServer(
                    factory = Netty,
                    configure = {
                        sslConnector(
                            keyStore = keyStore,
                            keyAlias = tlsManager.getKeyAlias(),
                            keyStorePassword = { tlsManager.getKeyStorePassword() },
                            privateKeyPassword = { tlsManager.getKeyPassword() }
                        ) {
                            port = this@WebSocketMessageChannel.port
                        }
                    },
                    module = wsModule
                )
            } else {
                tlsEnabled = false
                embeddedServer(
                    factory = io.ktor.server.cio.CIO,
                    host = "0.0.0.0",
                    port = this@WebSocketMessageChannel.port,
                    module = wsModule
                )
            }.start(wait = false)

            isRunning = true
            AppLogger.logger.i(tag = "WsChannel") { "start: 成功 port=$port tls=$tlsEnabled" }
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

        try {
            // 接收消息循环
            for (frame in session.incoming) {
                if (frame is Frame.Text) {
                    try {
                        val messageJson = frame.readText()
                        val wsMessage = json.decodeFromString<WebSocketMessage>(messageJson)

                        // 转换为 TextMessage
                        val textMessage = TextMessage(
                            messageId = wsMessage.messageId,
                            content = wsMessage.content,
                            senderDevice = wsMessage.senderDevice.toLanDevice(),
                            receiverDevice = currentDeviceInfo!!.toLanDevice(),
                            timestamp = wsMessage.timestamp
                        )

                        // 发送到接收流
                        _receivedMessages.emit(textMessage)
                    } catch (e: Exception) {
                        // 解析错误,忽略此消息
                    }
                }
            }
        } catch (e: Exception) {
            // 连接异常关闭
        } finally {
            // 移除会话
            synchronized(sessionLock) {
                activeSessions.remove(deviceId)
            }
        }
    }

    /**
     * 连接到目标设备的 WebSocket 服务
     */
    suspend fun connectSession(targetDevice: LanDevice): Result<WebSocketSession> = withContext(Dispatchers.IO) {
        try {
            val deviceId = currentDeviceInfo?.deviceId ?: return@withContext Result.failure(
                IllegalStateException("Current device info not set")
            )

            // 根据目标设备公告的 protocol 选择 WS/WSS，避免协议不匹配
            val useTls = targetDevice.protocol.equals("https", ignoreCase = true)
            val wsProtocol = if (useTls) URLProtocol.WSS else URLProtocol.WS

            val session = client.webSocketSession {
                url {
                    protocol = wsProtocol
                    host = targetDevice.ipAddress
                    port = this@WebSocketMessageChannel.port
                    path("ws/message")
                    parameters.append("deviceId", deviceId)
                }
            }

            // 保存会话
            synchronized(sessionLock) {
                activeSessions[targetDevice.deviceId] = session
            }

            // 更新连接状态
            _connectionStates.value = _connectionStates.value + (targetDevice.deviceId to ConnectionState.CONNECTED)

            // 启动接收协程
            launch {
                try {
                    for (frame in session.incoming) {
                        if (frame is Frame.Text) {
                            try {
                                val messageJson = frame.readText()
                                val wsMessage = json.decodeFromString<WebSocketMessage>(messageJson)

                                val textMessage = TextMessage(
                                    messageId = wsMessage.messageId,
                                    content = wsMessage.content,
                                    senderDevice = wsMessage.senderDevice.toLanDevice(),
                                    receiverDevice = currentDeviceInfo!!.toLanDevice(),
                                    timestamp = wsMessage.timestamp
                                )

                                _receivedMessages.emit(textMessage)
                            } catch (e: Exception) {
                                // 解析错误,忽略
                            }
                        }
                    }
                } catch (e: Exception) {
                    // 连接断开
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
     * 发送文本消息到目标设备
     */
    suspend fun sendMessage(
        text: String,
        targetDevice: LanDevice,
        maxRetries: Int = 3,
        retryDelayMs: Long = 5000
    ): Result<TextMessage> = withContext(Dispatchers.IO) {
        val message = TextMessage(
            messageId = UUID.randomUUID().toString(),
            content = text,
            senderDevice = currentDeviceInfo!!.toLanDevice(),
            receiverDevice = targetDevice,
            timestamp = System.currentTimeMillis()
        )

        // 检查是否已有连接
        var session = synchronized(sessionLock) { activeSessions[targetDevice.deviceId] }

        // 如果没有连接,尝试连接
        if (session == null) {
            val connectResult = connectSession(targetDevice)
            if (connectResult.isFailure) {
                return@withContext Result.failure(connectResult.exceptionOrNull()!!)
            }
            session = connectResult.getOrNull()!!
        }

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
            timestamp = message.timestamp
        )

        val messageJson = json.encodeToString(WebSocketMessage.serializer(), wsMessage)

        // 发送消息,带重试机制
        var lastException: Exception? = null
        repeat(maxRetries) { attempt ->
            try {
                session!!.send(Frame.Text(messageJson))
                return@withContext Result.success(message)
            } catch (e: Exception) {
                lastException = e
                if (attempt < maxRetries - 1) {
                    // 尝试重连
                    delay(retryDelayMs)
                    val reconnectResult = connectSession(targetDevice)
                    if (reconnectResult.isSuccess) {
                        session = reconnectResult.getOrNull()!!
                    }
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
                targetDevice = message.receiverDevice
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
    val timestamp: Long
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
        zhiqiu.app.fileobservers.domain.model.DeviceType.valueOf(this.deviceType.uppercase())
    } catch (e: IllegalArgumentException) {
        zhiqiu.app.fileobservers.domain.model.DeviceType.COMPUTER
    }

    return LanDevice(
        deviceId = this.deviceId,
        deviceName = this.deviceName,
        deviceType = deviceTypeEnum,
        ipAddress = this.ipAddress,
        port = this.port,
        protocolVersion = "1.0",
        lastSeenTime = System.currentTimeMillis()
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

/**
 * 信任所有证书的 TrustManager
 * 用于支持自签名证书的 WSS 连接（与 HttpFileClient 一致）
 */
private object WsTrustAllManager : javax.net.ssl.X509TrustManager {
    override fun checkClientTrusted(chain: Array<java.security.cert.X509Certificate>, authType: String) {}
    override fun checkServerTrusted(chain: Array<java.security.cert.X509Certificate>, authType: String) {}
    override fun getAcceptedIssuers(): Array<java.security.cert.X509Certificate> = arrayOf()
}