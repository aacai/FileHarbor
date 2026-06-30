package zhiqiu.app.fileobservers.ui.screen.ai.provider

import zhiqiu.app.fileobservers.ui.screen.ai.model.AiMessage
import zhiqiu.app.fileobservers.ui.screen.ai.model.AiRole
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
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
                val json = Json.parseToJsonElement(value).jsonObject
                val type = json["type"]?.jsonPrimitive?.content ?: ""
                if (type == "content_block_delta") {
                    val delta = json["delta"]?.jsonObject
                    delta?.get("text")?.jsonPrimitive?.content?.takeIf { it.isNotEmpty() }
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
        val json = buildJsonObject {
            put("model", model)
            put("stream", config.stream)
            put("max_tokens", config.maxTokens)
            put("temperature", config.temperature)
            put("top_p", config.topP)

            systemPrompt?.let { prompt ->
                put("system", prompt)
            }

            val messagesArray = buildJsonArray {
                messages.forEach { msg ->
                    if (msg.role != AiRole.SYSTEM) {
                        add(buildJsonObject {
                            put("role", when (msg.role) {
                                AiRole.USER -> "user"
                                AiRole.ASSISTANT -> "assistant"
                                AiRole.SYSTEM -> "user"
                            })
                            if (msg.images.isNotEmpty()) {
                                put("content", buildJsonArray {
                                    add(buildJsonObject {
                                        put("type", "text")
                                        put("text", msg.content)
                                    })
                                    msg.images.forEach { imageUrl ->
                                        add(buildJsonObject {
                                            put("type", "image")
                                            put("source", buildJsonObject {
                                                put("type", "url")
                                                put("url", imageUrl)
                                            })
                                        })
                                    }
                                })
                            } else {
                                put("content", msg.content)
                            }
                        })
                    }
                }
            }
            put("messages", messagesArray)
        }
        return json.toString()
    }

    override fun parseResponse(response: String): String {
        val json = Json.parseToJsonElement(response).jsonObject
        val content = json["content"]?.jsonArray
        if (content != null && content.size > 0) {
            return content[0].jsonObject["text"]?.jsonPrimitive?.content ?: ""
        }
        return ""
    }
}
