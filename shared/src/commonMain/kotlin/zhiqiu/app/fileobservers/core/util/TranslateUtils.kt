package zhiqiu.app.fileobservers.core.util

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.URLEncoder

object TranslateUtils {

    suspend fun translate(
        text: String,
        from: String,
        to: String
    ): Result<String> {
        if (text.isBlank()) return Result.success("")
        val encoded = withContext(Dispatchers.IO) {
            URLEncoder.encode(text, "UTF-8")
        }
        val url = "https://api.mymemory.translated.net/get?q=$encoded&langpair=$from|$to"
        return HttpUtils.get(url).mapCatching { json ->
            parseResponse(json)
        }
    }

    private fun parseResponse(json: String): String {
        val match = """"translatedText"\s*:\s*"((?:[^"\\]|\\.)*)"""".toRegex().find(json)
            ?: throw IllegalStateException("Failed to parse translation response")
        return match.groupValues[1]
            .replace("\\\\", "\u0000")
            .replace("\\n", "\n")
            .replace("\\\"", "\"")
            .replace("\\/", "/")
            .replace("\\\\u([0-9a-fA-F]{4})".toRegex()) { match ->
                match.groupValues[1].toInt(16).toChar().toString()
            }
            .replace("\u0000", "\\")
    }
}