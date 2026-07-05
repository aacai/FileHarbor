package zhiqiu.app.fileobservers.core.util

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.URLEncoder

interface TranslateProvider {
    val id: String
    val displayName: String
    suspend fun translate(text: String, from: String, to: String): Result<String>
}

object TranslateProviders {
    const val DEFAULT_ID = "mymemory"

    val all: List<TranslateProvider> = listOf(
        MyMemoryTranslateProvider,
        GoogleTranslateProvider,
        LibreTranslateProvider
    )

    fun byId(id: String): TranslateProvider =
        all.firstOrNull { it.id == id } ?: all.first()
}

object MyMemoryTranslateProvider : TranslateProvider {
    override val id = "mymemory"
    override val displayName = "MyMemory"

    override suspend fun translate(text: String, from: String, to: String): Result<String> {
        if (text.isBlank()) return Result.success("")
        val encoded = withContext(Dispatchers.IO) { URLEncoder.encode(text, "UTF-8") }
        val url = "https://api.mymemory.translated.net/get?q=$encoded&langpair=$from|$to"
        return HttpUtils.get(url).mapCatching { parseResponse(it) }
    }

    private fun parseResponse(json: String): String {
        val match = """"translatedText"\s*:\s*"((?:[^"\\]|\\.)*)"""".toRegex().find(json)
            ?: throw IllegalStateException("Failed to parse MyMemory response")
        return unescapeJsonString(match.groupValues[1])
    }
}

object GoogleTranslateProvider : TranslateProvider {
    override val id = "google"
    override val displayName = "Google"

    override suspend fun translate(text: String, from: String, to: String): Result<String> {
        if (text.isBlank()) return Result.success("")
        val encoded = withContext(Dispatchers.IO) { URLEncoder.encode(text, "UTF-8") }
        val url = "https://translate.googleapis.com/translate_a/single?client=gtx" +
            "&sl=$from&tl=$to&dt=t&q=$encoded"
        return HttpUtils.get(url).mapCatching { parseResponse(it) }
    }

    private fun parseResponse(json: String): String {
        // 响应形如 [[["translated","original",null,null,1],...],...]
        // 提取每个内层数组的第一个字符串拼接
        val pattern = """\["((?:[^"\\]|\\.)*)","(?:[^"\\]|\\.)*"(?:,[^]]*)?\]""".toRegex()
        val matches = pattern.findAll(json).toList()
        if (matches.isEmpty()) throw IllegalStateException("Failed to parse Google response")
        return matches.joinToString("") { unescapeJsonString(it.groupValues[1]) }
    }
}

object LibreTranslateProvider : TranslateProvider {
    override val id = "libre"
    override val displayName = "LibreTranslate"

    private const val ENDPOINT = "https://translate.terraprint.co/translate"

    override suspend fun translate(text: String, from: String, to: String): Result<String> {
        if (text.isBlank()) return Result.success("")
        val src = mapLang(from)
        val tgt = mapLang(to)
        val body = """{"q":${JsonStringEncoder.encode(text)},"source":"$src","target":"$tgt","format":"text"}"""
        return HttpUtils.post(ENDPOINT, body).mapCatching { parseResponse(it) }
    }

    private fun mapLang(code: String): String = code.substringBefore('-').lowercase()

    private fun parseResponse(json: String): String {
        val match = """"translatedText"\s*:\s*"((?:[^"\\]|\\.)*)"""".toRegex().find(json)
            ?: throw IllegalStateException("Failed to parse LibreTranslate response")
        return unescapeJsonString(match.groupValues[1])
    }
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

private object JsonStringEncoder {
    fun encode(s: String): String {
        val sb = StringBuilder("\"")
        for (c in s) {
            when (c) {
                '\\' -> sb.append("\\\\")
                '"' -> sb.append("\\\"")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                else -> if (c.code < 0x20) sb.append("\\u%04x".format(c.code)) else sb.append(c)
            }
        }
        sb.append('"')
        return sb.toString()
    }
}
