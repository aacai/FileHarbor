package zhiqiu.app.fileobservers.core.lan.transport

import io.ktor.client.*
import io.ktor.client.call.body
import io.ktor.client.engine.cio.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.utils.io.ByteWriteChannel
import io.ktor.utils.io.writeFully
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import zhiqiu.app.fileobservers.core.lan.discovery.DiscoveryConfig
import zhiqiu.app.fileobservers.core.lan.discovery.LocalSendRegisterDto
import zhiqiu.app.fileobservers.core.lan.discovery.LocalSendRegisterResponseDto
import zhiqiu.app.fileobservers.core.util.AppLogger
import zhiqiu.app.fileobservers.domain.model.TransferStatus
import java.io.File
import java.io.FileInputStream
import java.net.SocketException
import kotlin.math.min

/**
 * HTTP文件发送客户端
 * 向目标设备发送文件元数据和数据；并实现本 App `/fo/lan/pair` 配对握手。
 */
class HttpFileClient {
    private val jsonConfig = Json {
        prettyPrint = false
        isLenient = true
        ignoreUnknownKeys = true
    }

    private val client = HttpClient(CIO) {
        install(ContentNegotiation) {
            json(jsonConfig)
        }

        install(HttpTimeout) {
            requestTimeoutMillis = 30000
            connectTimeoutMillis = 10000
            socketTimeoutMillis = 30000
        }

        // 信任所有证书（自签名证书）
        engine {
            https {
                trustManager = TrustAllTrustManager
            }
        }
    }

    /** 子网扫描专用：短超时，避免 254 个 IP 扫描过慢 */
    private val probeClient = HttpClient(CIO) {
        install(ContentNegotiation) {
            json(jsonConfig)
        }
        install(HttpTimeout) {
            requestTimeoutMillis = 1200
            connectTimeoutMillis = 800
            socketTimeoutMillis = 1200
        }
    }

    /**
     * 文件传输专用：请求不设总超时（大文件耗时不可预估），仅保留连接与
     * socket 空闲超时以侦测断连。避免大文件因 30s 总超时被中断。
     */
    private val fileClient = HttpClient(CIO) {
        install(HttpTimeout) {
            requestTimeoutMillis = Long.MAX_VALUE // 不设总超时：大文件耗时不可预估
            connectTimeoutMillis = 10000
            socketTimeoutMillis = 60000
        }
        engine {
            https {
                trustManager = TrustAllTrustManager
            }
        }
    }

    // 进度流：带缓冲且溢出丢弃最旧，emit 永不挂起，避免拖慢写入
    private val _sendProgress = MutableSharedFlow<zhiqiu.app.fileobservers.domain.model.TransferProgress>(
        extraBufferCapacity = 64,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val sendProgress: Flow<zhiqiu.app.fileobservers.domain.model.TransferProgress> = _sendProgress.asSharedFlow()

    /**
     * 本 App 配对握手：`POST /fo/lan/pair`
     * @return 对端返回的本机信息；失败返回 null
     */
    suspend fun pair(
        ip: String,
        port: Int,
        payload: LocalSendRegisterDto
    ): LocalSendRegisterResponseDto? = withContext(Dispatchers.IO) {
        val url = "http://$ip:$port${DiscoveryConfig.PAIR_PATH}"
        try {
            val response = client.post(url) {
                contentType(ContentType.Application.Json)
                setBody(payload)
            }
            if (response.status == HttpStatusCode.OK) {
                val body = response.body<LocalSendRegisterResponseDto>()
                AppLogger.logger.i(tag = "LanDiscovery") {
                    "pair: 成功 -> $url peer=${body.alias} id=${body.deviceId.take(8)}"
                }
                body
            } else {
                AppLogger.logger.w(tag = "LanDiscovery") {
                    "pair: 失败 status=${response.status} -> $url"
                }
                null
            }
        } catch (e: Exception) {
            AppLogger.logger.w(tag = "LanDiscovery") {
                "pair: 异常 ${e::class.java.simpleName}: ${e.message} -> $url"
            }
            null
        }
    }

    /** 子网扫描：短超时 GET `/fo/lan/ping` */
    suspend fun probePing(
        ip: String,
        port: Int,
    ): LocalSendRegisterResponseDto? = withContext(Dispatchers.IO) {
        val url = "http://$ip:$port${DiscoveryConfig.PING_PATH}"
        try {
            val response = probeClient.get(url)
            if (response.status == HttpStatusCode.OK) {
                response.body<LocalSendRegisterResponseDto>()
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * 子网快速探测：短超时 POST `/fo/lan/pair`，仅用于扫描兜底。
     */
    suspend fun probePair(
        ip: String,
        port: Int,
        payload: LocalSendRegisterDto
    ): LocalSendRegisterResponseDto? = withContext(Dispatchers.IO) {
        val url = "http://$ip:$port${DiscoveryConfig.PAIR_PATH}"
        try {
            val response = probeClient.post(url) {
                contentType(ContentType.Application.Json)
                setBody(payload)
            }
            if (response.status == HttpStatusCode.OK) {
                response.body<LocalSendRegisterResponseDto>()
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * 发送文件传输请求（元数据）。
     * 关键：必须发送服务端期望的 [FileTransferRequest] 结构，且携带客户端生成的
     * sessionId，使收发双方使用同一 sessionId（否则接收端授权/写盘 sessionId 不匹配）。
     * @param targetAddress 目标设备地址（格式：http(s)://ip:port）
     * @return 传输状态（ACCEPTED / REJECTED / FAILED）
     */
    suspend fun sendTransferRequest(
        targetAddress: String,
        sessionId: String,
        fileName: String,
        fileSize: Long,
        sourceDevice: DeviceInfo
    ): TransferStatus = withContext(Dispatchers.IO) {
        try {
            val response = client.post("$targetAddress/api/transfer/request") {
                contentType(ContentType.Application.Json)
                setBody(
                    FileTransferRequest(
                        sessionId = sessionId,
                        fileName = fileName,
                        fileSize = fileSize,
                        sourceDevice = sourceDevice
                    )
                )
            }

            when (response.status) {
                HttpStatusCode.OK -> {
                    val transferResponse = response.body<TransferRequestResponse>()
                    if (transferResponse.accepted) {
                        TransferStatus.ACCEPTED
                    } else {
                        TransferStatus.REJECTED
                    }
                }
                HttpStatusCode.Forbidden -> TransferStatus.REJECTED
                else -> TransferStatus.FAILED
            }
        } catch (e: Exception) {
            AppLogger.logger.w(tag = "LanDiscovery") {
                "sendTransferRequest: 异常 ${e::class.java.simpleName}: ${e.message}"
            }
            TransferStatus.FAILED
        }
    }
    
    /**
     * 发送文件数据（流式传输）
     * @param targetAddress 目标设备地址（格式：https://ip:port）
     * @param sessionId 会话ID
     * @param file 要发送的文件
     * @return 是否发送成功
     */
    suspend fun sendFile(
        targetAddress: String,
        sessionId: String,
        file: File
    ): Boolean = withContext(Dispatchers.IO) {
        val fileSize = file.length()
        var bytesTransferred = 0L
        val startTime = System.currentTimeMillis()

        try {
            val response = fileClient.post("$targetAddress/api/transfer/file") {
                parameter("sessionId", sessionId)
                parameter("fileName", file.name)
                parameter("fileSize", fileSize)

                // 流式发送文件内容（64KB chunks，进度按 100ms 节流上报）
                setBody(object : io.ktor.http.content.OutgoingContent.WriteChannelContent() {
                    override val contentType: ContentType? = ContentType.Application.OctetStream
                    override val contentLength: Long? = fileSize

                    override suspend fun writeTo(channel: ByteWriteChannel) {
                        FileInputStream(file).use { input ->
                            val buffer = ByteArray(256 * 1024) // 256KB
                            var read: Int
                            var lastEmit = 0L
                            var chunkCount = 0
                            while (input.read(buffer).also { read = it } != -1) {
                                channel.writeFully(buffer, 0, read)
                                bytesTransferred += read

                                // 节流：至多每100ms或每4个chunk上报一次进度
                                chunkCount++
                                val now = System.currentTimeMillis()
                                if (chunkCount % 4 == 0 || now - lastEmit >= 100L) {
                                    emitProgress(sessionId, bytesTransferred, fileSize, startTime)
                                    lastEmit = now
                                }
                            }
                        }
                    }
                })
            }

            // 收尾：补发 100% 进度
            emitProgress(sessionId, fileSize, fileSize, startTime)
            response.status == HttpStatusCode.OK
        } catch (e: SocketException) {
            emitFailure(sessionId, bytesTransferred, fileSize)
            false
        } catch (e: Exception) {
            emitFailure(sessionId, bytesTransferred, fileSize)
            false
        }
    }

    /** 计算速度/剩余时间并非挂起地上报进度 */
    private fun emitProgress(
        sessionId: String,
        bytesTransferred: Long,
        fileSize: Long,
        startTime: Long
    ) {
        val elapsedTime = System.currentTimeMillis() - startTime
        val speed = if (elapsedTime > 0) (bytesTransferred * 1000L) / elapsedTime else 0L
        val remainingBytes = fileSize - bytesTransferred
        val remainingTime = if (speed > 0) (remainingBytes * 1000L) / speed else 0L
        val percentage = if (fileSize > 0) ((bytesTransferred * 100) / fileSize).toInt() else 100
        _sendProgress.tryEmit(
            zhiqiu.app.fileobservers.domain.model.TransferProgress(
                sessionId = sessionId,
                bytesTransferred = bytesTransferred,
                totalBytes = fileSize,
                percentage = percentage,
                speed = speed,
                remainingTime = remainingTime
            )
        )
    }

    /** 传输失败时上报（percentage=-1 供 UI 判定失败） */
    private fun emitFailure(sessionId: String, bytesTransferred: Long, fileSize: Long) {
        _sendProgress.tryEmit(
            zhiqiu.app.fileobservers.domain.model.TransferProgress(
                sessionId = sessionId,
                bytesTransferred = bytesTransferred,
                totalBytes = fileSize,
                percentage = -1,
                speed = 0,
                remainingTime = 0
            )
        )
    }

    /**
     * 关闭客户端连接
     */
    fun close() {
        client.close()
        probeClient.close()
        fileClient.close()
    }
}

/**
 * 信任所有证书的TrustManager
 * 用于支持自签名证书
 */
private object TrustAllTrustManager : javax.net.ssl.X509TrustManager {
    override fun checkClientTrusted(chain: Array<java.security.cert.X509Certificate>, authType: String) {}
    override fun checkServerTrusted(chain: Array<java.security.cert.X509Certificate>, authType: String) {}
    override fun getAcceptedIssuers(): Array<java.security.cert.X509Certificate> = arrayOf()
}
