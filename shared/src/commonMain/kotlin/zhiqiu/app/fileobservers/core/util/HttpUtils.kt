package zhiqiu.app.fileobservers.core.util

import io.ktor.client.*
import io.ktor.client.call.body
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.utils.io.readUTF8Line
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext

/**
 * 统一的 HTTP 工具。所有普通 HTTP 请求都应走这里，避免在各处散落 java.net / 平台相关实现。
 * 客户端引擎使用跨平台的 CIO。
 */
object HttpUtils {

    private val client = HttpClient(CIO) {
        install(HttpTimeout)
    }

    suspend fun get(
        url: String,
        headers: Map<String, String> = emptyMap(),
        timeoutMs: Int? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val response = client.get(url) {
                timeoutMs?.let { timeout { requestTimeoutMillis = it.toLong() } }
                if (!headers.containsKey("Accept")) accept(ContentType.Application.Json)
                headers.forEach { (k, v) -> header(k, v) }
            }
            val body = response.bodyAsText()
            if (response.status.value in 200..299) body
            else throw HttpException(response.status.value, body)
        }
    }

    suspend fun post(
        url: String,
        body: String,
        headers: Map<String, String> = emptyMap(),
        timeoutMs: Int? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val response = client.post(url) {
                timeoutMs?.let { timeout { requestTimeoutMillis = it.toLong() } }
                if (!headers.containsKey("Content-Type")) contentType(ContentType.Application.Json)
                if (!headers.containsKey("Accept")) accept(ContentType.Application.Json)
                headers.forEach { (k, v) -> header(k, v) }
                setBody(body)
            }
            val respBody = response.bodyAsText()
            if (response.status.value in 200..299) respBody
            else throw HttpException(response.status.value, respBody)
        }
    }

    suspend fun postBytes(
        url: String,
        body: String,
        headers: Map<String, String> = emptyMap(),
        timeoutMs: Int? = null
    ): Result<ByteArray> = withContext(Dispatchers.IO) {
        runCatching {
            val response = client.post(url) {
                timeoutMs?.let { timeout { requestTimeoutMillis = it.toLong() } }
                if (!headers.containsKey("Content-Type")) contentType(ContentType.Application.Json)
                headers.forEach { (k, v) -> header(k, v) }
                setBody(body)
            }
            val bytes = response.body<ByteArray>()
            if (response.status.value in 200..299) bytes
            else throw HttpException(response.status.value, bytes.decodeToString())
        }
    }

    fun postStream(
        url: String,
        body: String,
        headers: Map<String, String> = emptyMap(),
        timeoutMs: Int? = null,
        errorFormatter: ((code: Int, body: String) -> String)? = null
    ): Flow<String> = flow {
        val response = client.post(url) {
            timeoutMs?.let { timeout { requestTimeoutMillis = it.toLong() } }
            if (!headers.containsKey("Content-Type")) contentType(ContentType.Application.Json)
            headers.forEach { (k, v) -> header(k, v) }
            setBody(body)
        }
        if (response.status.value !in 200..299) {
            val err = response.bodyAsText()
            val message = errorFormatter?.invoke(response.status.value, err)
                ?: "HTTP ${response.status.value}: $err"
            throw Exception(message)
        }
        val channel = response.bodyAsChannel()
        var line: String?
        while (channel.readUTF8Line().also { line = it } != null) {
            val current = line ?: continue
            if (current.startsWith("data: ")) {
                val data = current.removePrefix("data: ").trim()
                if (data != "[DONE]") emit(data)
            }
        }
    }.flowOn(Dispatchers.IO)
}

class HttpException(val code: Int, val body: String) : Exception("HTTP $code: $body")
