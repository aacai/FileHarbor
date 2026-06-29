package zhiqiu.app.fileobservers.core.util

import com.google.gson.Gson
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object AiUtils {

    private const val ACCOUNT_ID = "a4f028827fef5bb3bc90fe7d22893299"
    private const val API_TOKEN = "cfut_ICmJp4U4MTAGWAxmYkbsp4uBLw12Z4U8QYh0YhQB0b7e00b5"
    private const val BASE_URL = "https://api.cloudflare.com/client/v4/accounts/$ACCOUNT_ID/ai/run"

    enum class Model(val path: String, val displayName: String) {
        KIMI_K2_6("@cf/moonshotai/kimi-k2.6", "Kimi K2.6"),
        KIMI_K2_7_CODE("@cf/moonshotai/kimi-k2.7-code", "Kimi K2.7 Code"),
        DEEPSEEK_R1("@cf/deepseek-ai/deepseek-r1-distill-qwen-32b", "DeepSeek R1")
    }

    data class ChatMessage(val role: String, val content: String)

    data class AiResponse(
        val content: String,
        val reasoningContent: String? = null
    )

    suspend fun chat(
        messages: List<ChatMessage>,
        model: Model = Model.KIMI_K2_6,
        maxTokens: Int = 2048
    ): Result<AiResponse> = withContext(Dispatchers.IO) {
        runCatching {
            val body = Gson().toJson(mapOf(
                "messages" to messages.map { mapOf("role" to it.role, "content" to it.content) },
                "max_tokens" to maxTokens
            ))
            val headers = mapOf(
                "Authorization" to "Bearer $API_TOKEN",
                "Content-Type" to "application/json",
                "Accept" to "application/json"
            )
            val url = "$BASE_URL/${model.path}"
            val response = HttpUtils.post(url, body, headers).getOrThrow()
            parseResponse(response)
        }
    }

    suspend fun ask(
        prompt: String,
        systemPrompt: String = "你是一个有用的AI助手。",
        model: Model = Model.KIMI_K2_6,
        maxTokens: Int = 2048
    ): Result<AiResponse> {
        val messages = mutableListOf<ChatMessage>()
        if (systemPrompt.isNotBlank()) {
            messages.add(ChatMessage("system", systemPrompt))
        }
        messages.add(ChatMessage("user", prompt))
        return chat(messages, model, maxTokens)
    }

    suspend fun explainCode(
        code: String,
        model: Model = Model.KIMI_K2_7_CODE
    ): Result<AiResponse> {
        return ask(
            prompt = "请解释以下代码的功能和逻辑：\n\n```\n$code\n```",
            systemPrompt = "你是一个专业的代码分析助手，请用简洁清晰的语言解释代码。",
            model = model
        )
    }

    suspend fun translate(
        text: String,
        targetLang: String = "English",
        model: Model = Model.KIMI_K2_6
    ): Result<AiResponse> {
        return ask(
            prompt = "将以下文本翻译成$targetLang，只返回翻译结果：\n\n$text",
            systemPrompt = "你是一个专业翻译，只输出翻译结果，不加解释。",
            model = model
        )
    }

    suspend fun summarize(
        text: String,
        model: Model = Model.KIMI_K2_6
    ): Result<AiResponse> {
        return ask(
            prompt = "请简洁地总结以下内容：\n\n$text",
            systemPrompt = "你是一个内容总结助手，用简练的语言概括要点。",
            model = model
        )
    }

    private fun parseResponse(json: String): AiResponse {
        val root = JsonParser.parseString(json).asJsonObject
        val success = root.get("success")?.asBoolean ?: false
        if (!success) {
            val errors = root.getAsJsonArray("errors")
            val errorMsg = if (errors != null && errors.size() > 0) {
                errors[0].asJsonObject.get("message")?.asString ?: "Unknown error"
            } else "Unknown error"
            throw Exception("AI API error: $errorMsg")
        }
        val result = root.getAsJsonObject("result")
        val choices = result.getAsJsonArray("choices")
        val message = choices[0].asJsonObject.getAsJsonObject("message")
        val content = message.get("content")?.asString ?: ""
        val reasoning = message.get("reasoning_content")?.asString
        return AiResponse(content, reasoning)
    }
}
