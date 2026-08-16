package zhiqiu.app.fileobservers.core.lan.transport

import io.ktor.server.engine.*
import io.ktor.server.cio.*
import io.ktor.server.routing.*
import io.ktor.server.application.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.server.plugins.origin
import io.ktor.utils.io.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.net.SocketException
import java.nio.ByteBuffer
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import zhiqiu.app.fileobservers.core.lan.discovery.DiscoveryConfig
import zhiqiu.app.fileobservers.core.lan.discovery.LocalSendRegisterDto
import zhiqiu.app.fileobservers.core.lan.discovery.LocalSendRegisterResponseDto
import zhiqiu.app.fileobservers.core.util.AppLogger
import zhiqiu.app.fileobservers.domain.model.FileTransfer
import zhiqiu.app.fileobservers.domain.model.LanDevice
import zhiqiu.app.fileobservers.domain.model.TransferStatus

/**
 * 本 App 专用 HTTP 文件/配对服务器。
 * 固定监听 53417；Android 上用 CIO 引擎（Netty 在部分机型会 NoClassDefFoundError）。
 */
class HttpFileServer(
    preferredPort: Int = DiscoveryConfig.HTTP_PORT,
    private val tempDirectory: String = System.getProperty("java.io.tmpdir")
) {
    private var server: EmbeddedServer<*, *>? = null
    private var isRunning = false
    private var tlsEnabled = false
    /** 实际监听端口（可能因占用从 preferredPort 回退） */
    private var port: Int = preferredPort

    /** 本机在 pair/ping 中对外声明的信息（由 ViewModel 在启动后注入）。 */
    @Volatile
    private var localRegisterInfo: LocalSendRegisterDto? = null

    // 待确认的请求（sessionId -> 是否接受）
    private val pendingDecisions = ConcurrentHashMap<String, Boolean>()

    // 决定等待通道
    private val decisionChannels = ConcurrentHashMap<String, Channel<Boolean>>()

    // 接收请求流
    private val _receiveRequests = Channel<FileTransfer>(Channel.BUFFERED)
    val receiveRequests: Flow<FileTransfer> = _receiveRequests.receiveAsFlow()

    // 传输进度流
    private val _transferProgress = MutableSharedFlow<TransferProgressData>(replay = 0, extraBufferCapacity = 64)
    val transferProgress: Flow<TransferProgressData> = _transferProgress.asSharedFlow()

    // 活动传输会话
    private val _activeTransfers = MutableStateFlow<List<ActiveTransfer>>(emptyList())
    val activeTransfers: StateFlow<List<ActiveTransfer>> = _activeTransfers

    /** 对端通过 /fo/lan/pair 主动配对到本机的设备。 */
    private val _registeredDevices = MutableSharedFlow<LanDevice>(replay = 0, extraBufferCapacity = 64)
    val registeredDevices: Flow<LanDevice> = _registeredDevices.asSharedFlow()

    /** 本机真实 deviceId，pair 回退时避免返回 unknown */
    private var localDeviceIdFallback: String = ""

    /**
     * 注入本机身份，供 /fo/lan/pair /ping 响应使用。
     */
    fun setLocalRegisterInfo(info: LocalSendRegisterDto) {
        localRegisterInfo = info
        if (info.deviceId.isNotBlank()) {
            localDeviceIdFallback = info.deviceId
        }
    }

    /**
     * 服务器模块配置（HTTP 与 HTTPS 共用）
     */
    private val serverModule: Application.() -> Unit = {
        install(ContentNegotiation) {
            json(Json {
                prettyPrint = false
                isLenient = true
                ignoreUnknownKeys = true
            })
        }

        routing {
            get(DiscoveryConfig.PING_PATH) {
                handlePing(call)
            }
            post(DiscoveryConfig.PAIR_PATH) {
                handlePair(call)
            }

            // 接收文件传输请求
            post("/api/transfer/request") {
                handleTransferRequest(call)
            }

            // 接收文件数据（流式）
            post("/api/transfer/file") {
                handleFileReceive(call)
            }
        }
    }

    /**
     * 本 App `POST /fo/lan/pair`：
     * 把对端登记进本机设备列表，并返回本机信息。
     */
    private suspend fun handlePair(call: ApplicationCall) {
        AppLogger.logger.i(tag = "LanDiscovery") {
            "handlePair: 收到请求 remote=${call.request.origin.remoteHost}:${call.request.origin.remotePort}"
        }
        try {
            val body = call.receive<LocalSendRegisterDto>()
            val local = localRegisterInfo
            if (local != null && body.deviceId.isNotBlank() && body.deviceId == local.deviceId) {
                // 自身发现：按协议忽略
                call.respond(HttpStatusCode.OK, LocalSendRegisterResponseDto(
                    accepted = true,
                    alias = local.alias,
                    version = local.version,
                    deviceType = local.deviceType,
                    deviceId = local.deviceId,
                    port = local.port,
                    wsPort = local.wsPort,
                    protocol = local.protocol
                ))
                return
            }
            val sourceIp = resolveClientIp(call)
            if (body.deviceId.isNotBlank() && sourceIp.isNotBlank()) {
                val device = body.toLanDevice(sourceIp)
                _registeredDevices.emit(device)
                AppLogger.logger.i(tag = "LanDiscovery") {
                    "handlePair: 对端配对 name=${device.deviceName} ip=$sourceIp port=${device.port} protocol=${device.protocol}"
                }
            } else if (body.deviceId.isNotBlank()) {
                AppLogger.logger.w(tag = "LanDiscovery") {
                    "handlePair: 收到 pair 但无法解析对端 IP，deviceId=${body.deviceId.take(8)}"
                }
            }
            val resp = local ?: LocalSendRegisterDto(
                alias = "未命名设备",
                deviceId = localDeviceIdFallback.ifBlank { "fo-${System.currentTimeMillis()}" },
                port = port,
                protocol = "http"
            )
            call.respond(
                HttpStatusCode.OK,
                LocalSendRegisterResponseDto(
                    accepted = true,
                    alias = resp.alias,
                    version = resp.version,
                    deviceType = resp.deviceType,
                    deviceId = resp.deviceId,
                    port = resp.port,
                    wsPort = resp.wsPort,
                    protocol = resp.protocol
                )
            )
            AppLogger.logger.i(tag = "LanDiscovery") {
                "handlePair: 响应 local=${resp.alias} id=${resp.deviceId.take(8)} port=${resp.port}"
            }
        } catch (e: Exception) {
            AppLogger.logger.e(tag = "LanDiscovery") { "handlePair: 失败 ${e.message}" }
            call.respond(HttpStatusCode.BadRequest, ErrorResponse("Invalid pair", e.message ?: ""))
        }
    }

    private suspend fun handlePing(call: ApplicationCall) {
        val local = localRegisterInfo
        if (local == null) {
            call.respond(HttpStatusCode.ServiceUnavailable, ErrorResponse("Not ready", "local info not set"))
            return
        }
        call.respond(
            HttpStatusCode.OK,
            LocalSendRegisterResponseDto(
                accepted = true,
                alias = local.alias,
                version = local.version,
                deviceType = local.deviceType,
                deviceId = local.deviceId,
                port = local.port,
                wsPort = local.wsPort,
                protocol = local.protocol
            )
        )
    }

    /** 解析对端 IP；Netty/Android 上 remoteHost 有时为空，需多路兜底。 */
    private fun resolveClientIp(call: ApplicationCall): String {
        val origin = call.request.origin
        val candidates = listOf(
            origin.remoteHost,
            origin.localHost,
            call.request.headers["X-Local-Device-Ip"]?.trim().orEmpty(),
            call.request.headers["X-Forwarded-For"]?.substringBefore(',')?.trim().orEmpty(),
            call.request.headers["X-Real-IP"]?.trim().orEmpty(),
        )
        return candidates.firstOrNull { ip ->
            ip.isNotBlank() &&
                !ip.equals("unknown", ignoreCase = true) &&
                ip != "0:0:0:0:0:0:0:1" &&
                ip != "::1"
        }?.substringBefore('%').orEmpty()
    }

    /**
     * 启动 HTTP 服务器。
     * @param bindHost LocalSend 做法：绑定本机 Wi‑Fi IP；0.0.0.0 表示所有网卡
     *
     * 注意：不要在外层再套 withContext(Dispatchers.IO)。
     * embeddedServer(...).start(wait = false) 本身是非阻塞的，在 runBlocking /
     * viewModelScope 等上下文中直接调用即可；包一层 Dispatchers.IO 反而会在
     * runBlocking 环境下导致启动协程挂起不返回（实测卡死 ~8s）。
     */
    suspend fun start(bindHost: String = "0.0.0.0"): Boolean {
        if (isRunning) {
            AppLogger.logger.i(tag = "LanDiscovery") {
                "HttpFileServer.start: 已在运行 port=$port host=$bindHost"
            }
            return true
        }

        return try {
            AppLogger.logger.i(tag = "LanDiscovery") {
                "HttpFileServer.start: 绑定 $bindHost:$port"
            }
            tlsEnabled = false
            val engine = embeddedServer(
                factory = CIO,
                host = bindHost,
                port = port,
                module = serverModule
            )
            engine.start(wait = false)
            server = engine
            delay(200)
            isRunning = true
            AppLogger.logger.i(tag = "LanDiscovery") {
                "HttpFileServer.start: 成功 $bindHost:$port"
            }
            true
        } catch (e: Exception) {
            isRunning = false
            server = null
            AppLogger.logger.e(tag = "LanDiscovery") {
                "HttpFileServer.start: 失败 port=$port ${e::class.java.simpleName}: ${e.message}"
            }
            false
        }
    }

    /**
     * 服务器是否启用了 TLS
     */
    fun isTlsEnabled(): Boolean = tlsEnabled

    /**
     * 处理传输请求
     */
    private suspend fun handleTransferRequest(call: ApplicationCall) {
        try {
            val request = call.receive<FileTransferRequest>()
            val sessionId = request.sessionId.ifEmpty {
                UUID.randomUUID().toString()
            }

            // 创建决定等待通道
            val decisionChannel = Channel<Boolean>(1)
            decisionChannels[sessionId] = decisionChannel

            // 创建 FileTransfer 对象
            val fileTransfer = FileTransfer(
                sessionId = sessionId,
                fileName = request.fileName,
                fileSize = request.fileSize,
                sourceDevice = request.sourceDevice.toLanDevice(),
                targetDevice = null,
                transferStatus = TransferStatus.PENDING
            )

            // 推送请求到 Flow
            _receiveRequests.send(fileTransfer)

            // 等待 ViewModel 决定（超时 60 秒）
            val accepted = try {
                decisionChannel.receive()
            } catch (e: Exception) {
                false
            }

            // 清理
            decisionChannels.remove(sessionId)

            if (accepted) {
                call.respond(HttpStatusCode.OK, TransferRequestResponse(
                    sessionId = sessionId,
                    accepted = true,
                    message = "Transfer request accepted"
                ))
            } else {
                call.respond(HttpStatusCode.Forbidden, TransferRequestResponse(
                    sessionId = sessionId,
                    accepted = false,
                    message = "Transfer request rejected"
                ))
            }
        } catch (e: Exception) {
            call.respond(HttpStatusCode.BadRequest, ErrorResponse(
                error = "Invalid request",
                message = e.message ?: "Unknown error"
            ))
        }
    }

    /**
     * 处理文件接收
     */
    private suspend fun handleFileReceive(call: ApplicationCall) {
        val sessionId = call.request.queryParameters["sessionId"]
        val fileName = call.request.queryParameters["fileName"]
        val fileSize = call.request.queryParameters["fileSize"]?.toLongOrNull()

        if (sessionId == null || fileName == null || fileSize == null) {
            call.respond(HttpStatusCode.BadRequest, ErrorResponse(
                error = "Missing parameters",
                message = "sessionId, fileName, and fileSize required"
            ))
            return
        }

        // 检查是否已接受该会话
        if (!pendingDecisions.getOrDefault(sessionId, false)) {
            call.respond(HttpStatusCode.Forbidden, ErrorResponse(
                error = "Session not accepted",
                message = "Transfer session was not accepted or has expired"
            ))
            return
        }

        // 创建临时目录
        val tempDir = File(tempDirectory, "lan-transfer")
        if (!tempDir.exists()) {
            tempDir.mkdirs()
        }

        // 临时文件名：sessionId_fileName
        val tempFileName = "${sessionId}_${fileName}"
        val tempFile = File(tempDir, tempFileName)

        // 记录活动传输
        val activeTransfer = ActiveTransfer(
            sessionId = sessionId,
            fileName = fileName,
            fileSize = fileSize,
            tempFilePath = tempFile.absolutePath
        )
        _activeTransfers.value = _activeTransfers.value + activeTransfer

        // 立即上报 0% 进度：接收端即使极快完成，也能先进入“进行中”态，
        // 而不依赖终态 100% 与 localPath 回填（否则小文件/高性能接收端会全程显示 0%）。
        _transferProgress.emit(
            TransferProgressData(
                sessionId = sessionId,
                fileName = fileName,
                bytesTransferred = 0,
                totalBytes = fileSize,
                percentage = 0,
                speed = 0,
                remainingTime = 0
            )
        )

        try {
            val channel = call.request.receiveChannel()
            val buffer = ByteArray(256 * 1024) // 256KB chunks
            var totalRead = 0L
            var startTime = System.currentTimeMillis()
            var lastProgressTime = startTime
            var chunkCount = 0

            java.io.BufferedOutputStream(FileOutputStream(tempFile)).use { output ->
                while (totalRead < fileSize) {
                    val read = channel.readAvailable(buffer, 0, buffer.size)
                    if (read <= 0) break
                    output.write(buffer, 0, read)
                    totalRead += read

                    // 每4个chunk或每100ms更新一次进度
                    chunkCount++
                    val now = System.currentTimeMillis()
                    if (chunkCount % 4 == 0 || now - lastProgressTime >= 100) {
                        val elapsedTime = now - startTime
                        val speed = if (elapsedTime > 0) totalRead * 1000 / elapsedTime else 0L
                        val remainingBytes = fileSize - totalRead
                        val remainingTime = if (speed > 0) remainingBytes * 1000 / speed else 0L
                        val percentage = ((totalRead * 100) / fileSize).toInt()

                        val progress = TransferProgressData(
                            sessionId = sessionId,
                            fileName = fileName,
                            bytesTransferred = totalRead,
                            totalBytes = fileSize,
                            percentage = percentage,
                            speed = speed,
                            remainingTime = remainingTime
                        )
                        _transferProgress.emit(progress)
                        lastProgressTime = now
                    }
                }
            }

            // 发送最终进度
            val finalProgress = TransferProgressData(
                sessionId = sessionId,
                fileName = fileName,
                bytesTransferred = totalRead,
                totalBytes = fileSize,
                percentage = 100,
                speed = 0,
                remainingTime = 0
            )
            _transferProgress.emit(finalProgress)

            call.respond(HttpStatusCode.OK, FileTransferResponse(
                sessionId = sessionId,
                fileName = fileName,
                received = true,
                bytesReceived = totalRead
            ))
        } catch (e: SocketException) {
            // 连接中断
            call.respond(HttpStatusCode.InternalServerError, ErrorResponse(
                error = "Connection lost",
                message = e.message ?: "Connection interrupted"
            ))
        } catch (e: Exception) {
            // 删除临时文件
            if (tempFile.exists()) {
                tempFile.delete()
            }
            call.respond(HttpStatusCode.InternalServerError, ErrorResponse(
                error = "Transfer failed",
                message = e.message ?: "Unknown error"
            ))
        } finally {
            // 从活动传输列表中移除
            _activeTransfers.value = _activeTransfers.value.filter { it.sessionId != sessionId }
        }
    }

    /**
     * 接受传输请求
     */
    fun acceptTransfer(sessionId: String) {
        pendingDecisions[sessionId] = true
        decisionChannels[sessionId]?.trySend(true)
    }

    /**
     * 拒绝传输请求
     */
    fun rejectTransfer(sessionId: String) {
        pendingDecisions[sessionId] = false
        decisionChannels[sessionId]?.trySend(false)
    }

    /**
     * 移动文件到目标目录（处理文件名冲突）
     */
    fun moveFileToDestination(sessionId: String, fileName: String, destinationDir: String): Result<File> {
        val tempDir = File(tempDirectory, "lan-transfer")

        // 用 sessionId_ 前缀定位临时文件，而非精确重建 "sessionId_fileName"。
        // 发送端在 /api/transfer/file 的 query 参数里会把 fileName 做 URL 编码，
        // 而 /api/transfer/request 的 JSON 元数据里是原文；两端 fileName 在接收端可能不一致，
        // 精确拼接会找不到临时文件 → moveFileToDestination 失败 → 接收端图片长期失败态
        // （气泡显示感叹号且无法预览）。sessionId 全局唯一，用它做前缀即可无歧义定位。
        val tempFile = tempDir.listFiles { f -> f.isFile && f.name.startsWith("${sessionId}_") }
            ?.firstOrNull()
            ?: return Result.failure(FileNotFoundException("Temporary file not found for session: $sessionId"))

        val destDir = File(destinationDir)
        if (!destDir.exists()) {
            destDir.mkdirs()
        }

        // 处理文件名冲突
        var targetFile = File(destDir, fileName)
        var counter = 1
        while (targetFile.exists()) {
            val dotIndex = fileName.lastIndexOf('.')
            val newName = if (dotIndex > 0) {
                val baseName = fileName.substring(0, dotIndex)
                val extension = fileName.substring(dotIndex)
                "${baseName}_$counter$extension"
            } else {
                "${fileName}_$counter"
            }
            targetFile = File(destDir, newName)
            counter++
        }

        return try {
            val success = tempFile.renameTo(targetFile)
            if (success) {
                Result.success(targetFile)
            } else {
                // renameTo 可能跨文件系统失败，尝试复制
                tempFile.copyTo(targetFile)
                tempFile.delete()
                Result.success(targetFile)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * 清理临时文件
     */
    fun cleanupTempFile(sessionId: String, fileName: String) {
        val tempDir = File(tempDirectory, "lan-transfer")
        // 与 moveFileToDestination 保持一致：用 sessionId_ 前缀定位，避免文件名编码差异。
        tempDir.listFiles { f -> f.isFile && f.name.startsWith("${sessionId}_") }
            ?.forEach { it.delete() }
    }

    /**
     * 停止HTTP服务器
     *
     * 实现说明：
     * 1. 整个流程包在 [kotlinx.coroutines.NonCancellable] 中，保证即使外层
     *    ViewModel / lifecycleScope 被取消也能跑完收尾——否则 netty engine.stop
     *    在断网/切前后台等场景下只关一半，下次 start 会卡住端口。
     * 2. 所有 IO 步骤单独 try-catch，避免一个失败把整个 stop 链路带崩。
     * 3. 用 [runInterruptible] 包 server.stop，让 [Job] 取消时能真正中断
     *    阻塞的 close 等待，而不是让 continuation 栈被反射重建。
     *
     * 之前版本用 suspend withContext(Dispatchers.IO) + 整体 lambda，
     * 编译产生 HttpFileServer$stop$2 内部类。协程被取消时
     * DiagnosticCoroutineContextException 触发 stack recovery 反射
     * Class.forName 找不到这个 inner class（部分桌面端 ClassLoader 场景），
     * 表现为日志里 ClassNotFoundException 噪音但不影响 stop 实际收尾。
     */
    suspend fun stop() {
        withContext(NonCancellable + Dispatchers.IO) {
            // 1. 关闭所有决定通道（让等决定的协程收到取消/异常退出）
            try {
                decisionChannels.values.forEach { runCatching { it.close() } }
                decisionChannels.clear()
                pendingDecisions.clear()
            } catch (e: Exception) {
                AppLogger.logger.w(tag = "LanDiscovery") {
                    "HttpFileServer.stop: 关闭 decisionChannels 失败 ${e.message}"
                }
            }

            // 2. 停 server 引擎（关键步骤，必须跑完）
            val srv = server
            server = null
            if (srv != null) {
                try {
                    runInterruptible(Dispatchers.IO) {
                        srv.stop(1000, 2000)
                    }
                } catch (e: Exception) {
                    AppLogger.logger.w(tag = "LanDiscovery") {
                        "HttpFileServer.stop: server.stop 异常 ${e::class.java.simpleName}: ${e.message}"
                    }
                }
            }
            isRunning = false
        }
    }

    /**
     * 检查服务器是否运行
     */
    fun isRunning(): Boolean = isRunning

    /**
     * 获取服务器端口
     */
    fun getPort(): Int = port
}

/**
 * 文件传输请求（接收端接收的请求）
 */
@Serializable
data class FileTransferRequest(
    val sessionId: String,
    val fileName: String,
    val fileSize: Long,
    val sourceDevice: DeviceInfo
)

/**
 * 文件传输请求（原有，保持兼容）
 */
@Serializable
data class TransferRequest(
    val deviceName: String,
    val deviceType: String,
    val files: List<FileMetadata>,
    val timestamp: Long = System.currentTimeMillis()
)

/**
 * 文件元数据
 */
@Serializable
data class FileMetadata(
    val name: String,
    val size: Long,
    val mimeType: String? = null,
    val checksum: String? = null
)

/**
 * 传输请求响应
 */
@Serializable
data class TransferRequestResponse(
    val sessionId: String,
    val accepted: Boolean,
    val message: String
)

/**
 * 文件传输响应
 */
@Serializable
data class FileTransferResponse(
    val sessionId: String,
    val fileName: String,
    val received: Boolean,
    val bytesReceived: Long
)

/**
 * 错误响应
 */
@Serializable
data class ErrorResponse(
    val error: String,
    val message: String
)

/**
 * 传输进度数据
 */
@Serializable
data class TransferProgressData(
    val sessionId: String,
    val fileName: String,
    val bytesTransferred: Long,
    val totalBytes: Long,
    val percentage: Int,
    val speed: Long,
    val remainingTime: Long
)

/**
 * 活动传输信息
 */
data class ActiveTransfer(
    val sessionId: String,
    val fileName: String,
    val fileSize: Long,
    val tempFilePath: String
)

/**
 * 文件未找到异常
 */
class FileNotFoundException(message: String) : Exception(message)

/**
 * DeviceInfo 扩展函数：转换为 LanDevice
 */
private fun DeviceInfo.toLanDevice(): zhiqiu.app.fileobservers.domain.model.LanDevice {
    // 安全转换 deviceType
    val deviceTypeEnum = try {
        zhiqiu.app.fileobservers.domain.model.DeviceType.valueOf(this.deviceType.uppercase())
    } catch (e: IllegalArgumentException) {
        // 默认使用 COMPUTER 类型
        zhiqiu.app.fileobservers.domain.model.DeviceType.COMPUTER
    }

    return zhiqiu.app.fileobservers.domain.model.LanDevice(
        deviceId = this.deviceId,
        deviceName = this.deviceName,
        deviceType = deviceTypeEnum,
        ipAddress = this.ipAddress,
        port = this.port,
        protocolVersion = "1.0",
        lastSeenTime = System.currentTimeMillis()
    )
}
