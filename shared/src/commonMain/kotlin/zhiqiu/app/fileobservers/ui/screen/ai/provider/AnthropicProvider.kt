package zhiqiu.app.fileobservers.ui.screen.ai.provider

import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import zhiqiu.app.fileobservers.ui.screen.ai.model.AiMessage
import zhiqiu.app.fileobservers.ui.screen.ai.model.AiRole
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.mapNotNull
import java.io.OutputStreamWriter
import java.net.URL
import javax.net.ssl.HttpsURLConnection

class AnthropicProvider : AiChatProvider {

    override val id = "anthropic"
    override val name = "Anthropic"
    override val defaultBaseUrl = "https://api.anthropic.com/v1"
    override val defaultModels = listOf(
        "claude-sonnet-4-20250514" to "Claude Sonnet 4",
        "claude-3-5-sonnet-20241022" to "Claude 3.5 Sonnet",
        "claude-3-5-haiku-20241022" to "Claude 3.5 Haiku",
        "claude-3-opus-20240229" to "Claude 3 Opus"
    )

    override suspend fun chat(
        messages: List<AiMessage>,
        model: String,
        baseUrl: String,
        apiKey: String,
        systemPrompt: String?,
        config: AiConfig
    ): Result<String> = runCatching {
        val body = buildRequestBody(messages, model, systemPrompt, config.copy(stream = false))
        val headers = mapOf(
            "x-api-key" to apiKey,
            "anthropic-version" to "2023-06-01"
        )
        val response = sendRequest("$baseUrl/messages", body, headers, config.timeoutSeconds)
        parseResponse(response)
    }

    override fun chatStream(
        messages: List<AiMessage>,
        model: String,
        baseUrl: String,
        apiKey: String,
        systemPrompt: String?,
        config: AiConfig
    ): Flow<String> {
        val body = buildRequestBody(messages, model, systemPrompt, config.copy(stream = true))
        val headers = mapOf(
            "x-api-key" to apiKey,
            "anthropic-version" to "2023-06-01"
        )
        return sendStreamRequest("$baseUrl/messages", body, headers, config.timeoutSeconds)
            .mapNotNull { value ->
                val json = JsonParser.parseString(value).asJsonObject
                val type = json.get("type")?.asString ?: ""
                if (type == "content_block_delta") {
                    val delta = json.getAsJsonObject("delta")
                    delta?.get("text")?.asString?.takeIf { it.isNotEmpty() }
                } else {
                    null
                }
            }
    }

    override fun buildRequestBody(
        messages: List<AiMessage>,
        model: String,
        systemPrompt: String?,
        config: AiConfig
    ): String {
        val json = JsonObject().apply {
            addProperty("model", model)
            addProperty("stream", config.stream)
            addProperty("max_tokens", config.maxTokens)
            addProperty("temperature", config.temperature.toDouble())
            addProperty("top_p", config.topP.toDouble())

            systemPrompt?.let { prompt ->
                addProperty("system", prompt)
            }

            val messagesArray = JsonArray()
            messages.forEach { msg ->
                if (msg.role != AiRole.SYSTEM) {
                    messagesArray.add(JsonObject().apply {
                        addProperty("role", when (msg.role) {
                            AiRole.USER -> "user"
                            AiRole.ASSISTANT -> "assistant"
                            AiRole.SYSTEM -> "user"
                        })
                        if (msg.images.isNotEmpty()) {
                            val contentArray = JsonArray()
                            contentArray.add(JsonObject().apply {
                                addProperty("type", "text")
                                addProperty("text", msg.content)
                            })
                            msg.images.forEach { imageUrl ->
                                contentArray.add(JsonObject().apply {
                                    addProperty("type", "image")
                                    add("source", JsonObject().apply {
                                        addProperty("type", "url")
                                        addProperty("url", imageUrl)
                                    })
                                })
                            }
                            add("content", contentArray)
                        } else {
                            addProperty("content", msg.content)
                        }
                    })
                }
            }
            add("messages", messagesArray)
        }
        return json.toString()
    }

    override fun parseResponse(response: String): String {
        val json = JsonParser.parseString(response).asJsonObject
        val content = json.getAsJsonArray("content")
        if (content.size() > 0) {
            return content[0].asJsonObject.get("text").asString
        }
        return ""
    }
}
