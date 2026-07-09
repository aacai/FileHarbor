package zhiqiu.app.fileobservers.core.lan.discovery

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import zhiqiu.app.fileobservers.core.util.AppLogger
import java.net.HttpURLConnection
import java.net.URL

/**
 * 局域网 HTTP 探测：用 [HttpURLConnection] + Wi‑Fi 网络绑定，比 Ktor CIO 客户端在 Android 上更可靠。
 */
internal object LanHttpProbe {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    suspend fun ping(
        ip: String,
        port: Int,
        timeoutMs: Int = 1_200,
    ): LocalSendRegisterResponseDto? = withContext(Dispatchers.IO) {
        request(
            ip = ip,
            port = port,
            path = DiscoveryConfig.PING_PATH,
            method = "GET",
            body = null,
            timeoutMs = timeoutMs,
        )
    }

    suspend fun pair(
        ip: String,
        port: Int,
        payload: LocalSendRegisterDto,
        timeoutMs: Int = 1_200,
    ): LocalSendRegisterResponseDto? = withContext(Dispatchers.IO) {
        request(
            ip = ip,
            port = port,
            path = DiscoveryConfig.PAIR_PATH,
            method = "POST",
            body = json.encodeToString(LocalSendRegisterDto.serializer(), payload),
            timeoutMs = timeoutMs,
        )
    }

    private fun request(
        ip: String,
        port: Int,
        path: String,
        method: String,
        body: String?,
        timeoutMs: Int,
    ): LocalSendRegisterResponseDto? {
        val url = URL("http://$ip:$port$path")
        var conn: HttpURLConnection? = null
        return try {
            conn = openLanConnection(url)
            conn.connectTimeout = timeoutMs
            conn.readTimeout = timeoutMs
            conn.requestMethod = method
            conn.useCaches = false
            conn.setRequestProperty("Connection", "close")
            if (method == "POST" && path == DiscoveryConfig.PAIR_PATH) {
                getLocalLanIpv4()?.takeIf { it.isNotBlank() }?.let { localIp ->
                    conn.setRequestProperty("X-Local-Device-Ip", localIp)
                }
            }
            if (body != null) {
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", "application/json")
                conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            }
            val code = conn.responseCode
            if (code != HttpURLConnection.HTTP_OK) {
                AppLogger.logger.d(tag = "LanDiscovery") {
                    "LanHttpProbe: $method $url -> HTTP $code"
                }
                return null
            }
            val text = conn.inputStream.bufferedReader().readText()
            val result = json.decodeFromString<LocalSendRegisterResponseDto>(text)
            if (method == "POST" && path == DiscoveryConfig.PAIR_PATH && result.deviceId.isNotBlank()) {
                AppLogger.logger.i(tag = "LanDiscovery") {
                    "LanHttpProbe: pair $ip:$port OK device=${result.alias} id=${result.deviceId.take(8)}"
                }
            }
            result
        } catch (e: Exception) {
            AppLogger.logger.d(tag = "LanDiscovery") {
                "LanHttpProbe: $method $url 失败 ${e::class.java.simpleName}: ${e.message}"
            }
            null
        } finally {
            conn?.disconnect()
        }
    }
}
