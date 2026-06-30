package zhiqiu.app.fileobservers.ui.screen.ai.provider

import zhiqiu.app.fileobservers.core.util.AppLogger
import zhiqiu.app.fileobservers.ui.screen.ai.model.AiMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.URL
import javax.net.ssl.HttpsURLConnection

data class AiConfig(
    val temperature: Float = 0.7f,
    val topP: Float = 1.0f,
    val maxTokens: Int = 4096,
    val frequencyPenalty: Float = 0.0f,
    val presencePenalty: Float = 0.0f,
    val stream: Boolean = true,
    val timeoutSeconds: Int = 300
)

fun parseAiErrorBody(code: Int, errorBody: String): String {
    val rawMessage = try {
        val json = Json.parseToJsonElement(errorBody).jsonObject
        json["error"]?.jsonObject?.let { errorObj ->
            errorObj["message"]?.jsonPrimitive?.content
        } ?: json["errors"]?.jsonArray?.firstOrNull()?.jsonObject?.let { errorObj ->
            errorObj["message"]?.jsonPrimitive?.content
        } ?: json["message"]?.jsonPrimitive?.content
    } catch (_: Exception) {
        null
    }

    val cleaned = rawMessage
        ?.replace(Regex("^AiError:\\s*"), "")
        ?.replace(Regex("^Error:\\s*"), "")
        ?.trim()
        ?.takeIf { it.isNotBlank() }

    return when {
        code == 429 -> cleaned ?: "请求过于频繁，请稍后再试"
        code == 401 -> cleaned ?: "API Key 无效或已过期"
        code == 403 -> cleaned ?: "没有访问权限"
        code == 404 -> cleaned ?: "请求的模型或接口不存在"
        code in 500..599 -> cleaned ?: "服务器错误，请稍后再试"
        cleaned != null -> cleaned
        else -> "HTTP $code"
    }
}

interface AiChatProvider {

    val id: String
    val name: String
    val defaultBaseUrl: String
    val defaultModels: List<Pair<String, String>>

    suspend fun chat(
        messages: List<AiMessage>,
        model: String,
        baseUrl: String,
        apiKey: String,
        systemPrompt: String?,
        config: AiConfig = AiConfig()
    ): Result<String>

    fun chatStream(
        messages: List<AiMessage>,
        model: String,
        baseUrl: String,
        apiKey: String,
        systemPrompt: String?,
        config: AiConfig = AiConfig()
    ): Flow<String>

    fun buildRequestBody(
        messages: List<AiMessage>,
        model: String,
        systemPrompt: String?,
        config: AiConfig
    ): String

    fun parseResponse(response: String): String

    suspend fun sendRequest(
        url: String,
        body: String,
        headers: Map<String, String>,
        timeoutSeconds: Int = 300
    ): String = withContext(Dispatchers.IO) {
        val maskedHeaders = headers.mapValues { (k, v) ->
            if (k.equals("Authorization", ignoreCase = true) || k.equals("x-api-key", ignoreCase = true))
                "${v.take(8)}..." else v
        }
        AppLogger.logger.d(tag = "AiProvider") { "sendRequest >> url=$url, headers=$maskedHeaders, body=$body" }
        val connection = URL(url).openConnection() as HttpsURLConnection
        connection.requestMethod = "POST"
        connection.doOutput = true
        connection.connectTimeout = timeoutSeconds * 1000
        connection.readTimeout = timeoutSeconds * 1000
        connection.setRequestProperty("Content-Type", "application/json")
        headers.forEach { (key, value) ->
            connection.setRequestProperty(key, value)
        }
        OutputStreamWriter(connection.outputStream).use { it.write(body) }
        val code = connection.responseCode
        val stream = if (code in 200..299) connection.inputStream else connection.errorStream
        val response = stream.bufferedReader().use { it.readText() }
        connection.disconnect()
        AppLogger.logger.d(tag = "AiProvider") { "sendRequest << code=$code, response=${response.take(500)}" }
        if (code in 200..299) response else throw Exception(parseAiErrorBody(code, response))
    }

    fun sendStreamRequest(
        url: String,
        body: String,
        headers: Map<String, String>,
        timeoutSeconds: Int = 300
    ): Flow<String> = flow {
        val maskedHeaders = headers.mapValues { (k, v) ->
            if (k.equals("Authorization", ignoreCase = true) || k.equals("x-api-key", ignoreCase = true))
                "${v.take(8)}..." else v
        }
        AppLogger.logger.d(tag = "AiProvider") { "sendStreamRequest >> url=$url, headers=$maskedHeaders, body=$body" }
        val connection = URL(url).openConnection() as HttpsURLConnection
        connection.requestMethod = "POST"
        connection.doOutput = true
        connection.connectTimeout = timeoutSeconds * 1000
        connection.readTimeout = timeoutSeconds * 1000
        connection.setRequestProperty("Content-Type", "application/json")
        connection.setRequestProperty("Cache-Control", "no-cache")
        headers.forEach { (key, value) ->
            connection.setRequestProperty(key, value)
        }
        OutputStreamWriter(connection.outputStream).use { it.write(body) }
        val code = connection.responseCode
        AppLogger.logger.d(tag = "AiProvider") { "sendStreamRequest responseCode=$code" }
        if (code !in 200..299) {
            val errorBody = connection.errorStream?.bufferedReader()?.readText() ?: "no error body"
            AppLogger.logger.e(tag = "AiProvider") { "sendStreamRequest error: HTTP $code, body=$errorBody" }
            connection.disconnect()
            throw Exception(parseAiErrorBody(code, errorBody))
        }
        try {
            val reader = BufferedReader(InputStreamReader(connection.inputStream))
            var line: String?
            var lineCount = 0
            while (reader.readLine().also { line = it } != null) {
                val currentLine = line ?: continue
                if (currentLine.startsWith("data: ")) {
                    val data = currentLine.removePrefix("data: ").trim()
                    if (data == "[DONE]") break
                    lineCount++
                    if (lineCount <= 50) {
                        AppLogger.logger.v(tag = "AiProvider") { "sendStreamRequest chunk #$lineCount: $data" }
                    }
                    emit(data)
                }
            }
            AppLogger.logger.d(tag = "AiProvider") { "sendStreamRequest completed: $lineCount chunks received" }
            reader.close()
        } finally {
            connection.disconnect()
        }
    }.flowOn(Dispatchers.IO)
}
