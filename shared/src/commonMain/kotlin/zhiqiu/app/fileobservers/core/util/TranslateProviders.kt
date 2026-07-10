package zhiqiu.app.fileobservers.core.util

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.URLEncoder

interface TranslateProvider {
    val id: String
    val displayName: String
    suspend fun translate(text: String, from: String, to: String): Result<String>
}

/**
 * 基于 HTTP 的翻译供应商基类。
 * - 持有多个端点，按顺序回退（前一个失败自动尝试下一个）。
 * - 每个端点带超时，避免无限挂起。
 * 子类只需实现请求构造 (performRequest) 与响应解析 (parse)。
 */
abstract class HttpTranslateProvider(
    override val id: String,
    override val displayName: String,
    protected val endpoints: List<String>,
    protected val timeoutMs: Int = 8000
) : TranslateProvider {

    final override suspend fun translate(text: String, from: String, to: String): Result<String> {
        if (text.isBlank()) return Result.success("")
        var lastError: Throwable? = null
        for (endpoint in endpoints) {
            performRequest(endpoint, text, from, to)
                .onSuccess { return Result.success(parse(it)) }
                .onFailure { lastError = it }
        }
        return Result.failure(lastError ?: IllegalStateException("No endpoints configured"))
    }

    protected abstract suspend fun performRequest(
        endpoint: String,
        text: String,
        from: String,
        to: String
    ): Result<String>

    internal abstract fun parse(json: String): String
}

object TranslateProviders {
    const val DEFAULT_ID = "mymemory"

    val all: List<TranslateProvider> = listOf(
        MyMemoryTranslateProvider,
        GoogleTranslateProvider,
        AutoTranslateProvider
    )

    fun byId(id: String): TranslateProvider =
        all.firstOrNull { it.id == id } ?: all.first()
}

object MyMemoryTranslateProvider : HttpTranslateProvider(
    id = "mymemory",
    displayName = "MyMemory",
    endpoints = listOf("https://api.mymemory.translated.net")
) {
    override suspend fun performRequest(endpoint: String, text: String, from: String, to: String): Result<String> {
        val encoded = withContext(Dispatchers.IO) { URLEncoder.encode(text, "UTF-8") }
        val url = "$endpoint/get?q=$encoded&langpair=$from|$to"
        return HttpUtils.get(url, timeoutMs = timeoutMs)
    }

    override fun parse(json: String): String {
        val match = """"translatedText"\s*:\s*"((?:[^"\\]|\\.)*)"""".toRegex().find(json)
            ?: throw IllegalStateException("Failed to parse MyMemory response")
        return unescapeJsonString(match.groupValues[1])
    }
}

object GoogleTranslateProvider : HttpTranslateProvider(
    id = "google",
    displayName = "Google",
    endpoints = listOf("https://translate.googleapis.com")
) {
    override suspend fun performRequest(endpoint: String, text: String, from: String, to: String): Result<String> {
        val encoded = withContext(Dispatchers.IO) { URLEncoder.encode(text, "UTF-8") }
        val url = "$endpoint/translate_a/single?client=gtx&sl=$from&tl=$to&dt=t&q=$encoded"
        return HttpUtils.get(url, timeoutMs = timeoutMs)
    }

    override fun parse(json: String): String {
        val pattern = """\["((?:[^"\\]|\\.)*)","(?:[^"\\]|\\.)*"(?:,[^]]*)?\]""".toRegex()
        val matches = pattern.findAll(json).toList()
        if (matches.isEmpty()) throw IllegalStateException("Failed to parse Google response")
        return matches.joinToString("") { unescapeJsonString(it.groupValues[1]) }
    }
}

object AutoTranslateProvider : TranslateProvider {
    override val id = "auto"
    override val displayName = "Auto"
    override suspend fun translate(text: String, from: String, to: String): Result<String> =
        TranslateUtils.autoTranslate(text, from, to)
}

private fun unescapeJsonString(s: String): String = s
    .replace("\\\\", "\u0000")
    .replace("\\n", "\n")
    .replace("\\\"", "\"")
    .replace("\\/", "/")
    .replace("\\\\u([0-9a-fA-F]{4})".toRegex()) { m ->
        m.groupValues[1].toInt(16).toChar().toString()
    }
    .replace("\u0000", "\\")
