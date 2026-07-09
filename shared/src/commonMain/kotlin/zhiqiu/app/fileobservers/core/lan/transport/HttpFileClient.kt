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

    private val _sendProgress = MutableSharedFlow<zhiqiu.app.fileobservers.domain.model.TransferProgress>()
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
     * 发送文件传输请求（元数据）
     * @param targetAddress 目标设备地址（格式：https://ip:port）
     * @param request 传输请求
     * @return 传输状态（ACCEPTED 或 REJECTED）
     */
    suspend fun sendTransferRequest(
        targetAddress: String,
        request: TransferRequest
    ): TransferStatus = withContext(Dispatchers.IO) {
        try {
            val response = client.post("$targetAddress/api/transfer/request") {
                contentType(ContentType.Application.Json)
                setBody(request)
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
            val response = client.post("$targetAddress/api/transfer/file") {
                parameter("sessionId", sessionId)
                parameter("fileName", file.name)
                parameter("fileSize", fileSize)

                // 流式发送文件内容（8KB chunks）
                setBody(object : io.ktor.http.content.OutgoingContent.WriteChannelContent() {
                    override val contentType: ContentType? = ContentType.Application.OctetStream
                    override val contentLength: Long? = fileSize

                    override suspend fun writeTo(channel: ByteWriteChannel) {
                        FileInputStream(file).use { input ->
                            val buffer = ByteArray(8192) // 8KB
                            var read: Int
                            while (input.read(buffer).also { read = it } != -1) {
                                channel.writeFully(buffer, 0, read)
                                channel.flush()
                                bytesTransferred += read

                                // 计算并发送进度
                                val elapsedTime = System.currentTimeMillis() - startTime
                                val speed = if (elapsedTime > 0) {
                                    (bytesTransferred * 1000L) / elapsedTime
                                } else {
                                    0L
                                }
                                val remainingBytes = fileSize - bytesTransferred
                                val remainingTime = if (speed > 0) {
                                    (remainingBytes * 1000L) / speed
                                } else {
                                    0L
                                }

                                val progress = zhiqiu.app.fileobservers.domain.model.TransferProgress(
                                    sessionId = sessionId,
                                    bytesTransferred = bytesTransferred,
                                    totalBytes = fileSize,
                                    percentage = ((bytesTransferred * 100) / fileSize).toInt(),
                                    speed = speed,
                                    remainingTime = remainingTime
                                )
                                _sendProgress.emit(progress)
                            }
                        }
                    }
                })
            }

            response.status == HttpStatusCode.OK
        } catch (e: SocketException) {
            _sendProgress.emit(
                zhiqiu.app.fileobservers.domain.model.TransferProgress(
                    sessionId = sessionId,
                    bytesTransferred = bytesTransferred,
                    totalBytes = fileSize,
                    percentage = ((bytesTransferred * 100) / fileSize).toInt(),
                    speed = 0,
                    remainingTime = 0
                )
            )
            false
        } catch (e: Exception) {
            _sendProgress.emit(
                zhiqiu.app.fileobservers.domain.model.TransferProgress(
                    sessionId = sessionId,
                    bytesTransferred = bytesTransferred,
                    totalBytes = fileSize,
                    percentage = ((bytesTransferred * 100) / fileSize).toInt(),
                    speed = 0,
                    remainingTime = 0
                )
            )
            false
        }
    }
    
    /**
     * 关闭客户端连接
     */
    fun close() {
        client.close()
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